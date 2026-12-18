package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class WikiJsCliTest {

    private static final String SITE = "00000000-0000-0000-0000-000000000001";

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final List<String> authorizations = new CopyOnWriteArrayList<>();
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final StringWriter err = new StringWriter();
    private HttpServer server;
    private int status = 200;
    @TempDir
    private Path directory;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            authorizations.add(authorization == null ? "none" : authorization);
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add((exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " + body).strip());
            byte[] answer = (status == 200 ? "{\"id\":\"" + SITE + "\",\"title\":\"Größe\"}"
                    : "{\"ok\":false,\"error\":\"X\",\"statusCode\":403,\"message\":\"Not for you\"}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private CommandLine commandLine() {
        return WikiJsCli.commandLine(Map.of("WIKIJS_HOST", "http://localhost:" + server.getAddress().getPort() + "/",
                        "WIKIJS_PAT", "secret"), new PrintStream(out, true, StandardCharsets.UTF_8), store(),
                        () -> prompt("", ""))
                .setErr(new PrintWriter(err, true)).setOut(new PrintWriter(new StringWriter()));
    }

    private Credentials.Store store() {
        return new Credentials.Store(directory.resolve("home/.wikijs/credentials.json"));
    }

    private static AuthCommand.Prompt prompt(String host, String token) {
        return new AuthCommand.Prompt() {
            @Override
            public String line(String question) {
                return host;
            }

            @Override
            public String secret(String question) {
                return token;
            }
        };
    }

    /** Without anything in the environment. */
    private int runWith(AuthCommand.Prompt prompt, String... arguments) {
        return WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store(),
                () -> prompt).setErr(new PrintWriter(err, true)).execute(arguments);
    }

    @Test
    void signsInOnceForAllCommands() {
        String host = "http://localhost:" + server.getAddress().getPort();
        assertThat(runWith(null, "pages", "get")).isEqualTo(1);
        assertThat(err.toString()).contains("wikijs auth");
        // As copied from a browser.
        assertThat(runWith(prompt(host + "/en/home?x=1", " my-token "), "auth")).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("Found \"Größe\"", host + "/_profile/tokens")
                .doesNotContain("my-token");
        assertThat(authorizations.getFirst()).isEqualTo("none"); // Not before it is known to be a wiki.
        assertThat(store().read()).isEqualTo(new Credentials(host, "my-token"));

        assertThat(runWith(null, "sites", "get-by-site-idor-hostname", "--site-idor-hostname=current")).isZero();
        assertThat(authorizations.getLast()).isEqualTo("Bearer my-token");
        assertThat(runWith(prompt("", "new-token"), "auth")).isZero(); // Enter keeps the address.
        assertThat(store().read()).isEqualTo(new Credentials(host, "new-token"));
    }

    @Test
    void neverSendsTheSavedTokenToAnotherWiki() throws Exception {
        store().write(new Credentials("https://mine.example.com", "my-token"));
        assertThat(runWith(null, "--host=http://localhost:" + server.getAddress().getPort(), "sites", "get"))
                .isEqualTo(1);
        assertThat(err.toString()).contains("https://mine.example.com").doesNotContain("my-token");
        assertThat(requests).isEmpty();
    }

    @Test
    void savesNothingThatDoesNotWork() {
        String host = "localhost:" + server.getAddress().getPort();
        assertThat(runWith(prompt("http://" + host, ""), "auth")).isEqualTo(1);
        status = 401;
        assertThat(runWith(prompt("http://" + host, "x"), "auth")).isEqualTo(1);
        assertThat(runWith(prompt("http://localhost:1", "x"), "auth")).isEqualTo(1);
        assertThat(runWith(prompt("not an address", "x"), "auth")).isEqualTo(1);
        assertThat(err.toString()).contains("Nothing was entered", "There is no Wiki.js 3", "Cannot reach",
                "Not the address").doesNotContain("\tat ");
        assertThat(store().file()).doesNotExist();
    }

    private int run(String... arguments) {
        return commandLine().execute(arguments);
    }

    @Test
    void hasACommandWithHelpForEveryMethod() {
        int commands = 0;
        for (CommandLine group : commandLine().getSubcommands().values()) {
            for (CommandLine command : group.getSubcommands().values()) {
                assertThat(command.getUsageMessage()).contains("Usage: wikijs");
                commands++;
            }
        }
        assertThat(commands).isEqualTo(326 + 6); // And show and install of mcp, skill and agents.
    }

    @Test
    void usesTheCurrentSiteAndPrintsJson() {
        assertThat(run("pages", "get-search", "--query", "a b", "--tags-match=any", "--limit=5")).isZero();
        assertThat(requests.getFirst()).isEqualTo("GET /_api/sites/current");
        assertThat(requests.getLast()).startsWith("GET /_api/sites/" + SITE + "/pages/search?").contains("limit=5",
                "tagsMatch=any");
        assertThat(run("sites", "get-by-site-idor-hostname", "--site-idor-hostname=current")).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("\"title\" : \"Größe\"");
    }

    @Test
    void readsTheBodyFromAFileAndChangesFieldsInIt() throws Exception {
        Path body = Files.writeString(directory.resolve("body.json"), "{\"path\":\"a\",\"title\":\"Old\"}");
        Path content = Files.writeString(directory.resolve("page.md"), "# Größe");
        assertThat(run("pages", "post", "--site-id", SITE, "--body=@" + body, "--title=New", "--content=@" + content,
                "--tags=a, b", "--allow-comments=false")).isZero();
        assertThat(requests).singleElement().asString().contains("\"path\":\"a\"", "\"title\":\"New\"", "# Größe",
                "\"tags\":[\"a\",\"b\"]", "\"allowComments\":false");
    }

    @Test
    void neverChangesTheCurrentSiteWithoutItsId() {
        assertThat(run("sites", "delete-by-site-id")).isEqualTo(2);
        assertThat(err.toString()).contains("--site-id");
        assertThat(requests).isEmpty();
    }

    @Test
    void explainsWhatIsWrong() {
        assertThat(run("pages", "get-search", "--limit=many")).isEqualTo(2);
        assertThat(run("pages", "get-search", "--site-id=x")).isEqualTo(2);
        assertThat(err.toString()).contains("--limit").contains("--site-id").doesNotContain("\tat ");
        assertThat(requests).isEmpty();
        status = 403;
        assertThat(run("pages", "get")).isEqualTo(1);
        assertThat(err.toString()).contains("Not for you").doesNotContain("\tat ");
    }

    @Test
    void installsTheMcpServerNextToOthers() throws Exception {
        Path file = Files.writeString(directory.resolve("mcp.json"),
                "{\"other\":1,\"mcpServers\":{\"mine\":{\"url\":\"x\"}}}");
        assertThat(run("mcp", "install", "claude-code", "--file", file.toString())).isZero();
        String installed = Files.readString(file);
        assertThat(installed).contains("\"mine\"", "\"other\"", "/_mcp", "${WIKIJS_PAT}").doesNotContain("secret");

        assertThat(run("mcp", "install", "claude-code", "--file", file.toString())).isZero();
        assertThat(file).hasContent(installed);
        assertThat(run("--host=https://other.example.com", "mcp", "install", "claude-code", "--file",
                file.toString())).isEqualTo(1);
        assertThat(file).hasContent(installed);
        assertThat(run("--host=https://other.example.com", "mcp", "install", "claude-code", "--force", "--file",
                file.toString())).isZero();
        assertThat(file).content().contains("https://other.example.com/_mcp", "\"mine\"");
    }

    @Test
    void installsTheMcpServerForEveryTool() {
        for (McpCommand.Tool tool : McpCommand.Tool.values()) {
            Path file = directory.resolve("new/" + tool);
            assertThat(run("mcp", "install", tool.toString(), "--file", file.toString())).isZero();
            assertThat(file).content().contains("/_mcp");
        }
    }

    @Test
    void doesNotTouchAFileItCannotRead() throws Exception {
        Path json = Files.writeString(directory.resolve("settings.json"), "{ // mine\n}");
        assertThat(run("mcp", "install", "gemini", "--file", json.toString())).isEqualTo(1);
        assertThat(json).hasContent("{ // mine\n}");
        Path toml = Files.writeString(directory.resolve("config.toml"), "[mcp_servers.wiki]\nurl = \"x\"\n");
        assertThat(run("mcp", "install", "codex", "--file", toml.toString())).isEqualTo(1);
        assertThat(toml).hasContent("[mcp_servers.wiki]\nurl = \"x\"\n");
    }

    @Test
    void installsTheSkill() throws Exception {
        String home = System.setProperty("user.home", directory.toString());
        try {
            assertThat(run("skill", "install", "claude-code", "--user")).isZero();
            Path skill = directory.resolve(".claude/skills/wikijs/SKILL.md");
            assertThat(skill).content().startsWith("---\nname: wikijs");
            Files.writeString(skill, "mine");
            assertThat(run("skill", "install", "claude-code", "--user")).isEqualTo(1);
            assertThat(skill).hasContent("mine");
        } finally {
            System.setProperty("user.home", home);
        }
    }
}
