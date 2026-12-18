package io.joshuasalcedo.wikijs.cli;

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
import java.util.concurrent.Executors;

/** The tools start "wikijs mcp run", so they use the saved login, and their files never have the token in them. */
@Command(name = "mcp", mixinStandardHelpOptions = true,
        description = "Connect AI tools to the MCP server of the wiki.")
final class McpCommand {

    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
    private static final JsonMapper LINE = new JsonMapper();
    private static final String NAME = "wiki";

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
        out.print(configuration(AiTool.of(tool)));
    }

    @Command(name = "install", mixinStandardHelpOptions = true,
            description = "Add the wiki to AI tools, for all your projects. Their other servers stay as they are.",
            footer = {"", "Without a TOOL, it finds the tools on this computer and lets you choose.",
                    "The tools use what \"wikijs auth\" saved."})
    void install(
            @Parameters(paramLabel = "TOOL", arity = "0..*",
                    description = "claude, codex, copilot, cursor, gemini, windsurf or antigravity.") List<String> names,
            @Option(names = "--file", description = "Another file than the usual one of the tool.") Path file,
            @Option(names = "--force", description = "Replace a different server named \"wiki\".") boolean force)
            throws IOException, InterruptedException {
        cli.login(); // Says so if there is none.
        List<AiTool> tools = names == null || names.isEmpty() ? choose()
                : names.stream().map(AiTool::of).distinct().toList();
        if (file != null && tools.size() != 1) {
            throw new CliException("--file is for one tool");
        }
        List<String> problems = new ArrayList<>();
        for (AiTool tool : tools) {
            try {
                install(tool, file != null ? file : tool.file(), force);
            } catch (CliException e) { // The others still get it.
                problems.add(tool + ": " + e.getMessage());
            }
        }
        if (!problems.isEmpty()) {
            throw new CliException(String.join("\n", problems));
        }
        try (HttpClient client = http()) {
            JsonNode answer = send(client, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}");
            out.println(answer != null && answer.has("error")
                    ? "But the wiki does not let them in yet: " + answer.at("/error/message").asString()
                    : "The wiki lets them in. Restart the tools that are open.");
        }
    }

    private List<AiTool> choose() {
        List<AiTool> all = List.of(AiTool.values());
        List<AiTool> found = all.stream().filter(AiTool::isFound).toList();
        out.println("AI tools:");
        for (AiTool tool : all) {
            out.printf("  %d. %-13s%s%n", tool.ordinal() + 1, tool, tool.isFound() ? "found" : "");
        }
        out.println("To skip this question, name them: wikijs mcp install claude codex");
        String answer = cli.prompt().line("Which ones? Numbers or names"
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

    private void install(AiTool tool, Path target, boolean force) throws IOException {
        String current = Files.exists(target) ? Files.readString(target) : "";
        String changed = tool == AiTool.CODEX ? addToml(current, configuration(tool), target)
                : addJson(current, configuration(tool), target, force);
        if (changed.equals(current)) {
            out.println(tool + ": already installed in " + target);
            return;
        }
        TextFiles.write(target, changed);
        out.println(tool + ": installed in " + target);
    }

    private String configuration(AiTool tool) {
        List<String> command = command();
        List<String> arguments = new ArrayList<>(command.subList(1, command.size()));
        arguments.addAll(List.of("mcp", "run"));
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
    private static List<String> command() {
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
    void run() throws IOException {
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        // Closing the executor waits for the answers that are still missing.
        try (HttpClient client = http(); var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.isBlank()) {
                    continue;
                }
                String message = line;
                executor.submit(() -> {
                    JsonNode answer = send(client, message);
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
    private JsonNode send(HttpClient client, String message) throws InterruptedException {
        String problem;
        try {
            Credentials login = cli.login(); // Each time, so that a new "wikijs auth" works without a restart.
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(address(client, login.host()) + "/_mcp"))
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

    private static String addJson(String current, String configuration, Path target, boolean force) {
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
        if (servers.has(NAME) && !force) {
            throw new CliException(target + " already has a different server named \"" + NAME
                    + "\". Use --force to replace it");
        }
        servers.set(NAME, server);
        return JSON.writeValueAsString(root) + "\n";
    }

    private static String addToml(String current, String configuration, Path target) {
        if (current.replace("\r\n", "\n").contains(configuration.strip())) {
            return current;
        }
        if (current.contains("mcp_servers." + NAME) || current.contains("mcp_servers.\"" + NAME)) {
            throw new CliException(target + " already has a different server named \"" + NAME
                    + "\". Replace it with this:\n\n" + configuration);
        }
        return current.isBlank() ? configuration : current.stripTrailing() + "\n\n" + configuration;
    }
}
