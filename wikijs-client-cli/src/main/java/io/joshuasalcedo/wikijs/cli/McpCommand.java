package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.McpConfig;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executors;

/** The tools start "wikijs mcp run", so they use the saved login, and their files never have the token in them. */
@Command(name = "mcp", mixinStandardHelpOptions = true,
        description = "Connect AI tools to the MCP server of the wiki.")
final class McpCommand {

    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
    private static final JsonMapper LINE = new JsonMapper();
    private static final String NAME = "wiki";
    /** Also reaches the tools that do not have the skill. */
    private static final String RULES = """


            Discussing:
            - A talk, discussion, question, opinion, proposal or review is a comment, not a page. Post it with \
            post_comment on the page it is about, and answer an existing comment with its parentId.
            - Create a page only for documentation, or when the person asks for a page. If you cannot comment, say so \
            instead of creating a page.
            - Ask the person before moving or deleting anything, and name each page.

            Finding your way:
            - graph_search is the fastest way to a passage. graph_overview shows the structure of the wiki, graph_neighbors \
            what a page is connected to, and graph_path how two things are related.

            Data models:
            - To design a schema, entities or a database, start with schema_search. It knows the words of the person from the \
            glossary and the types of schema.org. Check the result with schema_check before you show it.

            The wikijs program:
            - Run it yourself with wikijs_command. Do not tell the person to run what you can run, and prefer it to a \
            shell, where it would use the account of the person.
            - The folders of sites are in .wikijs/sites in the home directory. Run "site sync" before you work with files \
            there and after you changed them, then say what it did.
            - If the person corrects you or an agent, suggest one sentence to remember. If they agree, save it with \
            "agent learn".
            - If they state a rule for how their project is built, follow it, and offer once, at the end of the work, to have \
            the agent wiki-conventions-builder keep it. Give that agent what was said, because it cannot see your conversation.
            - If the project has a conventions.yml, run conventions_check after you changed code and before a commit, and \
            repair what you broke. Also check the philosophy it names yourself. Say so if you break a rule on purpose.
            - Write diagrams in Mermaid, in a code block with that language, and run mermaid_check before you save them.
            - If they ask for a pattern, an architecture or the best way to build something, read the conventions first, and \
            use the agent wiki-pattern-builder if you have it. Once they have decided, ask: "Should this become a \
            convention of the codebase?" If so, have wiki-conventions-builder write it.
            - Files of the project can have pages of the wiki between comments that start with "wiki:". Change the page, not \
            the file, then run "repo sync" with the directory of the project.""";

    /** What an administrator can turn off for everyone, and how Wiki.js calls it. */
    enum Feature {
        DELETE("destructive"), ASSETS("assets"), EDIT("edit"), COMMENTS("comments"), SUGGEST("suggest"),
        GLOSSARY("glossary"), NAVIGATION("navigation"), HISTORY("history"),
        /** These two are only kept on this computer. */
        SITES(null), BULK_DELETE(null);

        private final String key;

        Feature(String key) {
            this.key = key;
        }

        @Override
        public String toString() {
            return name().toLowerCase().replace('_', '-');
        }
    }

    private final WikiJsCli cli;
    private final PrintStream out;
    /** Where the site answers, if one was given, and for which address of the wiki that was found out. */
    private volatile Map.Entry<String, String> siteAddress;

    McpCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "show", mixinStandardHelpOptions = true, description = "Print the configuration for a tool.")
    void show(@Parameters(paramLabel = "TOOL",
            description = "claude, codex, copilot, cursor, gemini, windsurf or antigravity.")
              String tool) {
        AiTool found = AiTool.of(tool);
        Credentials saved = cli.credentials() == null ? null : cli.credentials().read();
        out.print(configuration(found, saved != null && saved.assistants().containsKey(found.toString())));
    }

    @Command(name = "allow", mixinStandardHelpOptions = true,
            description = "Turn on what AI tools can do, such as deleting. For every tool, and everyone on the wiki.",
            footer = {"",
                    "Two are only for the AI tools on this computer, and off at first: \"sites\" to create, change and"
                    + " delete sites, and \"bulk-delete\" for folders and many pages at once.",
                    "Each account still only does what its groups allow. Needs the API key of \"wikijs auth\"."})
    void allow(@Parameters(paramLabel = "WHAT", arity = "0..*", description = "${COMPLETION-CANDIDATES}. Without"
            + " one, it shows what is on. \"delete\" is also for moving.") List<Feature> features) throws IOException {
        change(features, true);
    }

    @Command(name = "deny", mixinStandardHelpOptions = true, description = "Turn off what \"allow\" turns on.")
    void deny(@Parameters(paramLabel = "WHAT", arity = "1..*", description = "${COMPLETION-CANDIDATES}.")
              List<Feature> features) throws IOException {
        change(features, false);
    }

    private void change(List<Feature> features, boolean on) throws IOException {
        // Null with a token from the environment, which may be an API key.
        WikiJsClient administration = cli.administrationClient();
        try (WikiJsClient client = administration != null ? administration : cli.client()) {
            WikiJsApi api = new WikiJsApi(client);
            ObjectNode settings = JSON.valueToTree(api.system().getSystemMcp(null).join());
            ObjectNode tools = settings.withObject("/tools");
            if (features != null && !features.isEmpty()) {
                AiCommands.permit(cli, features.stream().filter(feature -> feature.key == null).toList(), on);
                List<Feature> shared = features.stream().filter(feature -> feature.key != null).toList();
                if (!shared.isEmpty()) {
                    shared.forEach(feature -> tools.put(feature.key, on));
                    api.system().putSystemMcp(JSON.treeToValue(settings, McpConfig.class), null).join();
                }
            }
            for (Feature feature : Feature.values()) {
                boolean isOn = feature.key == null ? AiCommands.may(cli, feature)
                        : tools.path(feature.key).asBoolean(false);
                out.printf("%-13s%s%n", feature, isOn ? "on" : "off");
            }
        }
    }

    @Command(name = "install", mixinStandardHelpOptions = true,
            description = "Add the wiki to AI tools, for all your projects. Their other servers stay as they are.",
            footer = {"", "Without a TOOL, it finds the tools on this computer and lets you choose.",
                    "Each tool gets an account of its own on the wiki, so comments and pages have its name. That needs"
                            + " the API key of \"wikijs auth\". Its token is saved in the same file as yours."})
    void install(
            @Parameters(paramLabel = "TOOL", arity = "0..*",
                    description =
                            "claude, codex, copilot, cursor, gemini, windsurf or antigravity.") List<String> names,
            @Option(names = "--file", description = "Another file than the usual one of the tool.") Path file,
            @Option(names = "--force", description = "Replace a different server named \"wiki\".") boolean force,
            @Option(names = "--can", description = "What a new account may do: \"same\" as you, or \"write\", which is"
                    + " read, comment and write pages. Asked for if left out.") AiAccount.Rights rights,
            @Option(names = "--as-me", description = "Use your own account. What the tool writes has your name.")
            boolean asMe)
            throws IOException, InterruptedException {
        cli.login(); // Says so if there is none.
        List<AiTool> tools = names == null || names.isEmpty() ? choose(cli, out, "mcp")
                : names.stream().map(AiTool::of).distinct().toList();
        if (file != null && tools.size() != 1) {
            throw new CliException("--file is for one tool");
        }
        List<String> problems = new ArrayList<>();
        for (AiTool tool : tools) {
            try {
                boolean own = !asMe && account(tool, rights);
                install(tool, file != null ? file : tool.file(), force, own);
                check(tool, own);
            } catch (CliException e) { // The others still get it.
                problems.add(tool + ": " + e.getMessage());
            } catch (CompletionException e) {
                if (!(e.getCause() instanceof WikiJsException)) {
                    throw e;
                }
                problems.add(tool + ": " + e.getCause().getMessage());
            }
        }
        if (!problems.isEmpty()) {
            throw new CliException(String.join("\n", problems));
        }
        out.println("Restart the tools that are open.");
    }

    private void check(AiTool tool, boolean own) throws InterruptedException {
        try (HttpClient client = http()) {
            JsonNode answer = send(client, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}", own ? tool
                    : null);
            out.println(tool + ": " + (answer != null && answer.has("error")
                    ? "but the wiki does not let it in yet: " + answer.at("/error/message").asString()
                    : "the wiki lets it in"));
        }
    }

    /** @return whether the tool has an account of its own now; otherwise it uses the one of the user */
    private boolean account(AiTool tool, AiAccount.Rights rights) throws IOException, InterruptedException {
        Credentials saved = cli.credentials() == null ? null : cli.credentials().read();
        String host = cli.host();
        boolean signedIn = saved != null && saved.host().equalsIgnoreCase(host);
        String token = signedIn ? saved.assistants().get(tool.toString()) : null;
        if (token != null && AiAccount.works(host, token)) {
            if (saved.apiKey() != null) {
                try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(host, saved.apiKey()))) {
                    new AiAccount(client, host, cli.prompt(), out).offerPicture(tool, token);
                }
            }
            return true;
        }
        if (!signedIn || saved.apiKey() == null) {
            if (token != null) {
                throw new CliException("The wiki no longer accepts its token, and a new one needs an API key."
                        + " Run \"wikijs auth\" to add one");
            }
            out.println(tool + ": uses your account, so what it writes has your name. For an account of its own, add an"
                    + " API key with \"wikijs auth\" and run this again.");
            return false;
        }
        String owner;
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(host, saved.token()))) {
            owner = new WikiJsApi(client).users().getUsersWhoami(null).join().path("id").asString("");
        }
        if (owner.isEmpty()) {
            throw new CliException(
                    "The wiki does not say who you are. Run \"wikijs auth\" with a personal access token");
        }
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(host, saved.apiKey()))) {
            token = new AiAccount(client, host, cli.prompt(), out).token(tool, UUID.fromString(owner), rights);
        }
        cli.credentials().write(saved.withAssistant(tool.toString(), token));
        return true;
    }

    static List<AiTool> choose(WikiJsCli cli, PrintStream out, String command) {
        List<AiTool> all = List.of(AiTool.values());
        List<AiTool> found = all.stream().filter(AiTool::isFound).toList();
        AuthCommand.Prompt prompt = cli.prompt();
        List<Integer> picked = prompt.pick("Which AI tools?", all.stream()
                .map(tool -> new Picker.Choice(tool.toString(),
                tool.isFound() ? "found on this computer" : "", tool.isFound())).toList());
        if (picked != null) {
            if (picked.isEmpty()) {
                throw new CliException("Nothing was chosen, so nothing was installed");
            }
            return picked.stream().map(all::get).toList();
        }
        out.println("AI tools:");
        for (AiTool tool : all) {
            out.printf("  %d. %-13s%s%n", tool.ordinal() + 1, tool, tool.isFound() ? "found" : "");
        }
        out.println("To skip this question, name them: wikijs " + command + " install claude codex");
        String answer = prompt.line("Which ones? Numbers or names"
                + (found.isEmpty() ? "" : ", or Enter for " + AiTool.names(found)) + ": ");
        if (answer == null || answer.isBlank()) {
            if (answer == null || found.isEmpty()) {
                throw new CliException("Nothing was chosen, so nothing was installed");
            }
            return found;
        }
        return Arrays.stream(answer.strip().split("[\\s,]+")).map(item -> item.matches("[1-" + all.size() + "]")
                ? all.get(Integer.parseInt(item) - 1) : AiTool.of(item)).distinct().toList();
    }

    private void install(AiTool tool, Path target, boolean force, boolean own) throws IOException {
        String current = Files.exists(target) ? Files.readString(target) : "";
        // What this program wrote before the tool had its own account, or the other way around.
        String old = configuration(tool, !own);
        String changed = tool == AiTool.CODEX ? addToml(current, configuration(tool, own), old, target)
                : addJson(current, configuration(tool, own), old, target, force);
        if (changed.equals(current)) {
            out.println(tool + ": already installed in " + target);
            return;
        }
        TextFiles.write(target, changed);
        out.println(tool + ": installed in " + target);
    }

    private String configuration(AiTool tool, boolean own) {
        List<String> command = command();
        List<String> arguments = new ArrayList<>(command.subList(1, command.size()));
        arguments.addAll(List.of("mcp", "run"));
        if (own) {
            arguments.add("--as=" + tool);
        }
        if (cli.hostOption() != null) {
            arguments.add("--host=" + cli.host());
        }
        if (cli.hasSite()) {
            arguments.add("--site=" + cli.site());
        }
        if (tool == AiTool.CODEX) {
            // A string in JSON is also one in TOML.
            return "[mcp_servers." + NAME + "]\ncommand = " + LINE.writeValueAsString(command.getFirst())
                    + "\nargs = " + LINE.writeValueAsString(arguments) + "\n";
        }
        ObjectNode root = JSON.createObjectNode();
        ObjectNode server = root.putObject("mcpServers").putObject(NAME);
        if (tool == AiTool.CLAUDE || tool == AiTool.COPILOT) {
            server.put("type", "stdio");
        }
        server.put("command", command.getFirst());
        ArrayNode list = server.putArray("args");
        arguments.forEach(list::add);
        if (tool == AiTool.COPILOT) {
            server.putArray("tools").add("*");
        }
        return JSON.writeValueAsString(root) + "\n";
    }

    /** How to start this program. With its full path, because not every tool sees the same PATH. */
    static List<String> command() {
        String program = System.getProperty("jpackage.app-path");
        if (program != null) {
            return List.of(program);
        }
        try {
            return List.of(ProcessHandle.current().info().command().orElse("java"), "-jar",
                    Path.of(McpCommand.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    @Command(name = "run", mixinStandardHelpOptions = true,
            description = "Pass messages between an AI tool and the wiki. The tools start this themselves.")
    void run(@Option(names = "--as", paramLabel = "TOOL", description = "Use the account of this tool, not yours.")
             String name) throws IOException {
        AiTool tool = name == null ? null : AiTool.of(name);
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        // Closing the executor waits for the answers that are still missing.
        try (HttpClient client = http(); var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.isBlank()) {
                    continue;
                }
                String message = line;
                executor.submit(() -> {
                    JsonNode answer = answer(client, message, tool);
                    if (answer != null) {
                        synchronized (out) {
                            out.print(LINE.writeValueAsString(answer) + "\n"); // One line for each message.
                            out.flush();
                        }
                    }
                    return null;
                });
            }
        }
    }

    /** Adds the tools of this program to those of the wiki, so that one server has them all. */
    private JsonNode answer(HttpClient client, String message, AiTool tool) throws InterruptedException, IOException {
        JsonNode request = read(message);
        String method = request == null ? "" : request.path("method").asString("");
        String name = request == null ? "" : request.at("/params/name").asString("");
        boolean command = name.equals(AiCommands.NAME);
        if (method.equals("tools/call") && request.has("id")
                && (command || name.equals(ConventionsTool.NAME) || name.equals(MermaidTool.NAME)
                        || name.startsWith(GraphCommand.PREFIX)
                        || name.startsWith(SchemaCommand.PREFIX))) {
            ObjectNode answer = LINE.createObjectNode().put("jsonrpc", "2.0");
            answer.set("id", request.get("id"));
            JsonNode arguments = request.at("/params/arguments");
            answer.set("result", command ? AiCommands.call(cli, tool, arguments)
                    : name.equals(ConventionsTool.NAME) ? ConventionsTool.call(arguments)
                    : name.equals(MermaidTool.NAME) ? MermaidTool.call(PluginCommand.home(cli).resolve("tools/mermaid"),
                    arguments)
                    : name.startsWith(SchemaCommand.PREFIX) ? SchemaCommand.call(cli, tool, name, arguments)
                    : GraphCommand.call(cli, tool, name, arguments));
            return answer;
        }
        String refusal = method.equals("tools/call") && request.has("id") ? AiCommands.refusal(cli, name) : null;
        if (refusal != null) {
            ObjectNode answer = LINE.createObjectNode().put("jsonrpc", "2.0");
            answer.set("id", request.get("id"));
            answer.set("result", AiCommands.result(refusal, true));
            return answer;
        }
        JsonNode answer = send(client, message, tool);
        if (method.equals("tools/list") && answer != null && answer.at("/result/tools") instanceof ArrayNode tools
                && !answer.at("/result").has("nextCursor")
                && tools.valueStream().anyMatch(item -> item.path("name").asString("").equals("get_page"))) {
            tools.addAll(GraphCommand.tools()).addAll(SchemaCommand.tools())
                    .add(ConventionsTool.tool()).add(MermaidTool.tool()).add(AiCommands.tool());
        }
        return answer;
    }

    private static HttpClient http() {
        // Wiki.js refuses the offer of HTTP/2 that Java makes otherwise.
        return HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /** Wiki.js takes the site from the address, so each one has to be asked at its own. */
    private String address(HttpClient client, String host) throws IOException, InterruptedException {
        String name = cli.site();
        if (name == null) {
            return host;
        }
        var known = siteAddress;
        if (known != null && known.getKey().equals(host)) {
            return known.getValue();
        }
        JsonNode site = name.matches("[a-z0-9.-]+") ? site(client, host, name + "?strict=true") : null;
        if (site == null) {
            throw new CliException("There is no site " + name + ". \"wikijs sites get\" lists them");
        }
        String hostname = site.path("hostname").asString(name);
        URI wiki = URI.create(host);
        String address = hostname.equals("*") ? host
                : wiki.getScheme() + "://" + hostname + (wiki.getPort() < 0 ? "" : ":" + wiki.getPort());
        // The token must not go to something else that answers there.
        JsonNode found;
        try {
            found = site(client, address, "current");
        } catch (IOException e) {
            found = null;
        }
        if (found == null || !found.path("id").equals(site.path("id"))) {
            throw new CliException(address + " does not lead to this site of the wiki, so nothing was sent there."
                    + " Check where its address points to");
        }
        siteAddress = Map.entry(host, address);
        return address;
    }

    /** Anyone may ask this, so it goes without the token. Null if there is none. */
    private static JsonNode site(HttpClient client, String address, String name)
            throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(address + "/_api/sites/" + name))
                .timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
        JsonNode site = response.statusCode() == 200 ? read(response.body()) : null;
        return site != null && site.has("id") ? site : null;
    }

    /** @return the answer, an error with the ID of the message if there is none, or null if none is expected */
    private JsonNode send(HttpClient client, String message, AiTool tool) throws InterruptedException {
        String problem;
        try {
            // Each time, so that a new "wikijs auth" works without a restart.
            Credentials login = tool == null ? cli.login() : cli.login(tool);
            HttpResponse<String> response = client.send(
                    HttpRequest.newBuilder(URI.create(address(client, login.host()) + "/_mcp"))
                    .timeout(Duration.ofMinutes(5))
                    .header("Authorization", "Bearer " + login.token())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json, text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(message)).build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 202) {
                return null;
            }
            JsonNode answer = read(response.body());
            if (response.statusCode() == 200 && answer != null) {
                if (answer.get("result") instanceof ObjectNode result && result.has("serverInfo")) {
                    result.put("instructions", (result.path("instructions").asString("") + RULES
                            + SiteCommand.forAi(cli, login)).strip());
                }
                return answer;
            }
            String text = answer == null ? "" : answer.at("/error/message").asString("");
            problem = text.isEmpty() ? login.host() + " answered with HTTP " + response.statusCode() : text;
        } catch (CliException e) {
            problem = e.getMessage();
        } catch (IOException e) {
            problem = "Cannot reach the wiki" + (e.getMessage() == null ? "" : ": " + e.getMessage());
        }
        JsonNode request = read(message);
        if (request != null && request.isObject() && !request.has("id")) {
            return null;
        }
        ObjectNode answer = LINE.createObjectNode().put("jsonrpc", "2.0");
        answer.set("id", request == null || request.get("id") == null ? LINE.nullNode() : request.get("id"));
        answer.putObject("error").put("code", -32603).put("message", problem);
        return answer;
    }

    private static JsonNode read(String text) {
        try {
            JsonNode node = LINE.readTree(text);
            return node == null || !node.isContainer() ? null : node;
        } catch (JacksonException e) {
            return null;
        }
    }

    private static String addJson(String current, String configuration, String old, Path target, boolean force) {
        ObjectNode root;
        try {
            JsonNode parsed = current.isBlank() ? JSON.createObjectNode() : JSON.readTree(current);
            if (!(parsed instanceof ObjectNode object)) {
                throw new CliException(target + " is not a JSON object, so it was not changed");
            }
            root = object;
        } catch (JacksonException e) {
            // Such as comments, which would be lost.
            throw new CliException(target + " is not plain JSON, so it was not changed. Add this to it:\n\n"
                    + configuration);
        }
        JsonNode existing = root.get("mcpServers");
        if (existing != null && !existing.isObject()) {
            throw new CliException("\"mcpServers\" in " + target + " is not an object, so it was not changed");
        }
        ObjectNode servers = existing == null ? root.putObject("mcpServers") : (ObjectNode) existing;
        JsonNode server = JSON.readTree(configuration).at("/mcpServers/" + NAME);
        if (server.equals(servers.get(NAME))) {
            return current;
        }
        if (servers.has(NAME) && !force && !JSON.readTree(old).at("/mcpServers/" + NAME).equals(servers.get(NAME))) {
            throw new CliException(target + " already has a different server named \"" + NAME
                    + "\". Use --force to replace it");
        }
        servers.set(NAME, server);
        return JSON.writeValueAsString(root) + "\n";
    }

    private static String addToml(String current, String configuration, String old, Path target) {
        if (current.replace("\r\n", "\n").contains(configuration.strip())) {
            return current;
        }
        if (current.replace("\r\n", "\n").contains(old.strip())) {
            return current.replace("\r\n", "\n").replace(old.strip(), configuration.strip());
        }
        if (current.contains("mcp_servers." + NAME) || current.contains("mcp_servers.\"" + NAME)) {
            throw new CliException(target + " already has a different server named \"" + NAME
                    + "\". Replace it with this:\n\n" + configuration);
        }
        return current.isBlank() ? configuration : current.stripTrailing() + "\n\n" + configuration;
    }
}
