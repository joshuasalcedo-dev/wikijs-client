package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.concurrent.CompletionException;

/** The graph of the wiki, for people here and for AI tools through "wikijs mcp run". */
@Command(name = "graph", mixinStandardHelpOptions = true,
        description = "Search the wiki fast, and see how its pages, tags and terms are connected.",
        footer = {"",
                "It is a copy in .wikijs/cache in your home directory, which is brought up to date when it is used.",
                "AI tools that are connected with \"wikijs mcp install\" have the same."})
final class GraphCommand {

    static final String PREFIX = "graph_";
    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
    /** How old the copy may be. */
    private static final long SECONDS = 60;

    private final WikiJsCli cli;
    private final PrintStream out;

    GraphCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "search", mixinStandardHelpOptions = true, description = "Find the passages that fit best.")
    void search(@Parameters(paramLabel = "WORDS", arity = "1..*") String[] words,
                @Option(names = "--limit", defaultValue = "8", description = "Default: 8.") int limit)
                throws Exception {
        print("search", JSON.createObjectNode().put("query", String.join(" ", words)).put("limit", limit));
    }

    @Command(name = "neighbors", mixinStandardHelpOptions = true,
            description = "Show what is around a page, tag or term.")
    void neighbors(@Parameters(paramLabel = "NODE", description = "A path, address, title, tag or term.") String node,
                   @Option(names = "--depth", defaultValue = "1", description = "1 to 3. Default: 1.") int depth)
            throws Exception {
        print("neighbors", JSON.createObjectNode().put("node", node).put("depth", depth));
    }

    @Command(name = "path", mixinStandardHelpOptions = true, description = "Show how two of them are connected.")
    void path(@Parameters(index = "0", paramLabel = "FROM") String from,
            @Parameters(index = "1", paramLabel = "TO") String to)
            throws Exception {
        print("path", JSON.createObjectNode().put("from", from).put("to", to));
    }

    @Command(name = "overview", mixinStandardHelpOptions = true,
            description = "Show the main pages, what belongs together, and pages without links.")
    void overview() throws Exception {
        print("overview", JSON.createObjectNode());
    }

    private void print(String question, ObjectNode arguments) throws Exception {
        out.println(JSON.writeValueAsString(ask(cli, null, question, arguments)));
    }

    /** @param tool whose account asks, or null for the one of the user */
    private static ObjectNode ask(WikiJsCli cli, AiTool tool, String question, JsonNode arguments)
            throws IOException, SQLException {
        Credentials login = tool == null ? cli.login() : cli.login(tool);
        URI wiki = URI.create(login.host());
        String site = cli.site();
        String address = site == null ? login.host()
                : wiki.getScheme() + "://" + site + (wiki.getPort() < 0 ? "" : ":" + wiki.getPort());
        // One for each account, because each may read something else.
        Path home = (cli.credentials() == null ? Credentials.Store.inHome() : cli.credentials()).file().toAbsolutePath()
                .getParent();
        Path file = home.resolve("cache").resolve(URI.create(address).getAuthority().replaceAll("[^A-Za-z0-9.-]", "_")
                + "-"
                + (tool == null ? "me" : tool) + "-" + hash(login.host() + " " + login.token()) + ".db");
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(login.host(), login.token()));
             WikiGraph graph = new WikiGraph(file, address)) {
            WikiJsApi api = new WikiJsApi(client);
            String since = null;
            try {
                graph.refresh(api, cli.siteId(api), SECONDS);
            } catch (CompletionException e) {
                since = graph.since(e);
                if (since == null) {
                    throw e;
                }
            }
            ObjectNode answer = switch (question) {
                case "search" -> graph.search(text(arguments, "query"), number(arguments, "limit", 8, 30));
                case "neighbors" -> graph.neighbors(text(arguments, "node"), number(arguments, "depth", 1, 3), 60);
                case "path" -> graph.path(text(arguments, "from"), text(arguments, "to"));
                case "overview" -> graph.overview();
                default -> throw new CliException("There is no tool " + PREFIX + question);
            };
            return since == null ? answer : answer.put("note", "The wiki cannot be reached. This is how it was at "
                    + since);
        }
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8)), 0, 4);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String text(JsonNode arguments, String name) {
        String value = arguments.path(name).asString("");
        if (value.isBlank()) {
            throw new CliException("\"" + name + "\" is missing");
        }
        return value;
    }

    private static int number(JsonNode arguments, String name, int otherwise, int most) {
        return Math.clamp(arguments.path(name).asInt(otherwise), 1, most);
    }

    // For AI tools

    static ArrayNode tools() {
        try (InputStream in = GraphCommand.class.getResourceAsStream("graph-tools.json")) {
            return (ArrayNode) JSON.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The result of a "tools/call". What goes wrong is also one, so that the AI can read it. */
    static ObjectNode call(WikiJsCli cli, AiTool tool, String name, JsonNode arguments) {
        ObjectNode result = JSON.createObjectNode();
        String text;
        try {
            text = new JsonMapper().writeValueAsString(ask(cli, tool, name.substring(PREFIX.length()), arguments));
        } catch (CompletionException e) {
            if (!(e.getCause() instanceof WikiJsException)) {
                throw e;
            }
            text = e.getCause().getMessage();
            result.put("isError", true);
        } catch (CliException | WikiJsException | IOException | SQLException e) {
            text = String.valueOf(e.getMessage());
            result.put("isError", true);
        }
        result.putArray("content").addObject().put("type", "text").put("text", text);
        return result;
    }
}
