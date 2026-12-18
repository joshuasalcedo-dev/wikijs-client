package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Lets an AI tool run the commands of this program, with its own account. Not those that would give it more rights, or
 * that get around what "wikijs mcp deny" turned off.
 */
final class AiCommands {

    static final String NAME = "wikijs_command";
    private static final Set<String> ALLOWED = Set.of("site", "agent", "graph", "add", "schema", "plugin", "repo",
            "wiki", "talk");
    /** Managing what is in the wiki. Not who may do what, or an AI could give itself more rights. */
    private static final Set<String> MANAGED = Set.of("pages", "navigation", "comments", "glossary", "assets", "tree",
            "icons", "locales", "notifications", "sites", "system");
    private static final Pattern UPKEEP = Pattern.compile("post-(cache-flush|check-for-update|search-rebuild"
            + "|page-links-rebuild|page-ratings-rebuild|page-renders.*|content-fixes.*|empty-folders-purge)"
            + "|put-(content-fixes|page-renders)-by-page-id");
    /** Where an API key may be needed. */
    private static final Set<String> KEY = Set.of("site", "sites", "system", "locales", "icons");
    private static final Set<String> REFUSED = Set.of("auth", "mcp", "view", "skill", "agents");
    /** Set to what to say when a command would create a site. */
    static final String NO_NEW_SITES = "WIKIJS_NO_NEW_SITES";
    private static final String ASK = " needs the permission of the user. If they want it, they run this in a terminal:"
            + " wikijs mcp allow ";
    private static final int MOST = 60_000;
    private static final int DELETES = 5;
    private static final Deque<Instant> DELETED = new ArrayDeque<>();
    private static final JsonMapper JSON = new JsonMapper();

    private AiCommands() {
    }

    private static Path configuration(WikiJsCli cli) throws IOException {
        return SiteCommand.configuration((cli.credentials() == null ? Credentials.Store.inHome() : cli.credentials())
                .file()
                .toAbsolutePath().getParent());
    }

    static boolean may(WikiJsCli cli, McpCommand.Feature feature) throws IOException {
        return SiteSync.toml(configuration(cli)).path("aiMay").valueStream()
                .anyMatch(value -> value.asString("").equals(feature.toString()));
    }

    static void permit(WikiJsCli cli, List<McpCommand.Feature> features, boolean on) throws IOException {
        if (features.isEmpty()) {
            return;
        }
        List<String> allowed = new ArrayList<>();
        for (McpCommand.Feature feature : List.of(McpCommand.Feature.SITES, McpCommand.Feature.BULK_DELETE)) {
            if (features.contains(feature) ? on : may(cli, feature)) {
                allowed.add(feature.toString());
            }
        }
        SiteCommand.setting(configuration(cli), "aiMay", allowed,
                "What AI tools may do without you. Changed with \"wikijs mcp allow\" and \"deny\".");
    }

    /** Why a tool of the wiki cannot be used now, or null. Deleting page after page is also deleting in bulk. */
    static String refusal(WikiJsCli cli, String name) throws IOException {
        if (!name.equals("delete_folder") && !name.equals("delete_page")
                || may(cli, McpCommand.Feature.BULK_DELETE)) {
            return null;
        }
        synchronized (DELETED) {
            DELETED.removeIf(time -> time.isBefore(Instant.now().minusSeconds(600)));
            if (name.equals("delete_page") && DELETED.size() < DELETES) {
                DELETED.add(Instant.now());
                return null;
            }
        }
        return "Deleting folders, or more than " + DELETES + " things in 10 minutes," + ASK
                + McpCommand.Feature.BULK_DELETE;
    }

    static void forgetDeleted() {
        synchronized (DELETED) {
            DELETED.clear();
        }
    }

    static JsonNode tool() {
        try (InputStream in = AiCommands.class.getResourceAsStream("command-tool.json")) {
            return JSON.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The result of a "tools/call". */
    static ObjectNode call(WikiJsCli cli, AiTool tool, JsonNode arguments) {
        String text;
        boolean failed = true;
        try {
            Credentials login = tool == null ? cli.login() : cli.login(tool);
            List<String> words = new ArrayList<>();
            for (JsonNode word : arguments.path("arguments")) {
                words.add(word.asString(""));
            }
            if (!words.isEmpty() && words.getFirst().equals("wikijs")) {
                words.removeFirst();
            }
            var out = new ByteArrayOutputStream();
            // The messages of MCP go through the real output, so nothing else may. And there is nobody to ask.
            PrintStream print = new PrintStream(out, true, StandardCharsets.UTF_8);
            Map<String, String> environment = new HashMap<>(Map.of("WIKIJS_HOST", login.host(), "WIKIJS_PAT",
                    login.token()));
            if (!may(cli, McpCommand.Feature.SITES)) {
                environment.put(NO_NEW_SITES, "Creating a site" + ASK + McpCommand.Feature.SITES);
            }
            // The wiki refuses tokens for some settings. The key of the user is only for an account with the same
            // rights.
            Credentials saved = cli.credentials() == null ? null : cli.credentials().read();
            if (!words.isEmpty() && KEY.contains(words.getFirst()) && saved != null && saved.apiKey() != null
                    && saved.host().equalsIgnoreCase(login.host()) && isAdministrator(login)) {
                environment.put("WIKIJS_API_KEY", saved.apiKey());
            }
            CommandLine command = WikiJsCli.commandLine(environment, print, cli.credentials(), () -> {
                        throw new CliException(
                                "This would ask a person. Give all answers as options, see --help, or tell"
                                + " the user to run it in a terminal");
                    });
            command.setOut(new PrintWriter(print, true));
            command.setErr(new PrintWriter(print, true));
            check(cli, command, words);
            int status = command.execute(words.toArray(String[]::new));
            text = out.toString(StandardCharsets.UTF_8).strip();
            if (text.length() > MOST) {
                text = text.substring(0, MOST) + "\n... (cut off: " + (text.length() - MOST) + " more characters)";
            }
            text = text.isEmpty() ? "Done." : text;
            failed = status != 0;
        } catch (CliException | WikiJsException | IOException e) {
            text = String.valueOf(e.getMessage());
        }
        return result(text, failed);
    }

    static ObjectNode result(String text, boolean failed) {
        ObjectNode result = JSON.createObjectNode();
        result.putArray("content").addObject().put("type", "text").put("text", text);
        return failed ? result.put("isError", true) : result;
    }

    private static void check(WikiJsCli cli, CommandLine command, List<String> words) throws IOException {
        List<CommandLine.ParseResult> parsed;
        try {
            parsed = command.parseArgs(words.toArray(String[]::new)).asCommandLineList().stream()
                    .map(CommandLine::getParseResult).toList();
        } catch (CommandLine.ParameterException e) {
            return; // Running it says what is wrong, and does nothing.
        }
        if (parsed.size() == 1 || parsed.stream().anyMatch(CommandLine.ParseResult::isUsageHelpRequested)) {
            return;
        }
        List<String> names = parsed.stream().skip(1).map(part -> part.commandSpec().name()).toList();
        String full = "wikijs " + String.join(" ", names);
        if (REFUSED.contains(names.getFirst()) || full.equals("wikijs plugin install")
                || names.getFirst().equals("talk") && !full.equals("wikijs talk about")) {
            throw new CliException("\"" + full + "\" is for the user. Tell them what to run in a terminal, and why");
        }
        String group = names.getFirst();
        String last = names.getLast();
        boolean local = ALLOWED.contains(group);
        boolean reads = !local && last.startsWith("get");
        if (!local && !reads && (!MANAGED.contains(group) || last.equals("put-mcp")
                || group.equals("system") && !UPKEEP.matcher(last).matches())) {
            throw new CliException("\"" + full
                    + "\" is about accounts, rights or the server, and that is for the user. Tell"
                    + " them what to run in a terminal, and why");
        }
        Set<String> options = parsed.stream().flatMap(part -> part.matchedOptions().stream())
                .map(CommandLine.Model.OptionSpec::longestName).collect(Collectors.toSet());
        for (String option : List.of("--host", "--output", "--watch", "--install")) {
            if (options.contains(option)) {
                throw new CliException(option + " cannot be used here");
            }
        }
        if (group.equals("wiki") && options.contains("--push")) {
            throw new CliException(
                    "--push puts the pages on GitHub, where others can read them, and that is for the user. Build"
                    + " without it, show them what there is, and tell them to run it with --push in a terminal");
        }
        if (words.stream().anyMatch(word -> word.matches("(--?[^=]+=)?@?-"))) {
            throw new CliException("There is no standard input here");
        }
        if ((reads || group.equals("sites")) && words.stream().anyMatch(word -> word.matches("(?s)(--?[^=]+=)?@.*"))) {
            throw new CliException("Values from files cannot be used here");
        }
        if (local || reads) {
            return;
        }
        if (group.equals("sites") && (Set.of("post", "delete-by-site-id").contains(last)
                || changesHostname(parsed.getLast()))
                && !may(cli, McpCommand.Feature.SITES)) {
            throw new CliException("Creating or deleting a site, or changing its hostname," + ASK
                    + McpCommand.Feature.SITES);
        }
        if (group.equals("pages") && Set.of("delete-by-page-id", "put-path").contains(last)) {
            throw new CliException(
                    "Use the tools delete_page and move_page. If you do not have them, the user can turn them on"
                    + " in a terminal: wikijs mcp allow delete");
        }
        boolean bulk = last.endsWith("purge") || group.equals("tree") && last.startsWith("delete");
        String refusal = bulk ? refusal(cli, "delete_folder") : last.startsWith("delete") ? refusal(cli, "delete_page")
                : null;
        if (refusal != null) {
            throw new CliException(refusal);
        }
    }

    private static boolean changesHostname(CommandLine.ParseResult command) {
        if (command.hasMatchedOption("--hostname")) {
            return true;
        }
        String body = command.matchedOptionValue("--body", "");
        try {
            return !body.isBlank() && JSON.readTree(body).has("hostname");
        } catch (JacksonException e) {
            return false; // Then running it fails as well.
        }
    }

    static boolean isAdministrator(Credentials login) throws IOException {
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(login.host(), login.token()))) {
            return new WikiJsApi(client).users().getUsersWhoami(null).join().path("permissions").valueStream()
                    .anyMatch(permission -> permission.asString("").equals("manage:system"));
        } catch (CompletionException e) {
            return false; // The command says what is wrong.
        }
    }
}
