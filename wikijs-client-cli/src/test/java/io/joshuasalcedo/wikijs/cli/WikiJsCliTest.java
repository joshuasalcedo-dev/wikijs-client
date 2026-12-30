package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpServer;
import io.joshuasalcedo.wikijs.client.McpSetup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
    private final List<String> hosts = new CopyOnWriteArrayList<>();
    private String otherSite;
    private int status = 200;
    private String personal = "Bearer my-token";
    @TempDir
    private Path directory;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            String host = exchange.getRequestHeaders().getFirst("Host");
            hosts.add(host);
            authorizations.add(authorization == null ? "none" : authorization);
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add((exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " + body).strip());
            if (exchange.getRequestURI().getPath().equals("/_api/sites") && personal.equals(authorization)) {
                byte[] refusal = ("{\"ok\":false,\"error\":\"ForbiddenError\",\"statusCode\":403,\"message\":"
                        + "\"This endpoint cannot be used with a personal access token.\"}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(403, refusal.length);
                exchange.getResponseBody().write(refusal);
                exchange.close();
                return;
            }
            byte[] answer = (exchange.getRequestURI().getPath().equals("/_api/sites") && status == 200 ? "[]"
                    : status == 200 ? "{\"id\":\"" + SITE + "\",\"title\":\"Größe\"}"
                    : "{\"ok\":false,\"error\":\"X\",\"statusCode\":403,\"message\":\"Not for you\"}")
                    .getBytes(StandardCharsets.UTF_8);
            if (otherSite != null && host.startsWith(otherSite)) {
                answer = new String(answer, StandardCharsets.UTF_8).replace(SITE, SITE.replace('1', '2'))
                        .getBytes(StandardCharsets.UTF_8);
            }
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
        return prompt(host, token, "");
    }

    private static AuthCommand.Prompt prompt(String host, String token, String key) {
        return new AuthCommand.Prompt() {
            @Override
            public String line(String question) {
                return host;
            }

            @Override
            public String secret(String question) {
                return question.startsWith("API key") ? key : token;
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
    void usesTheApiKeyOnlyWhereThePersonalTokenIsRefused() throws Exception {
        String host = signIn();
        assertThat(runWith(null, "sites", "get")).isEqualTo(1);
        assertThat(err.toString()).contains("wikijs auth", "API key");

        // Enter keeps the address and the token.
        assertThat(runWith(prompt("", "", "my-token"), "auth")).isEqualTo(1);
        assertThat(err.toString()).contains("not an API key");
        assertThat(store().read()).isEqualTo(new Credentials(host, "my-token"));
        assertThat(runWith(prompt("", "", "my-key"), "auth")).isZero();
        assertThat(store().read()).isEqualTo(new Credentials(host, "my-token", "my-key"));
        assertThat(runWith(prompt("", ""), "auth")).isZero();
        assertThat(store().read().apiKey()).isEqualTo("my-key");
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("/_admin/api").doesNotContain("my-key");

        authorizations.clear();
        assertThat(runWith(null, "sites", "get")).isZero();
        assertThat(authorizations).containsExactly("Bearer my-token", "Bearer my-key");
        authorizations.clear();
        assertThat(runWith(null, "sites", "get-by-site-idor-hostname", "--site-idor-hostname=current")).isZero();
        assertThat(authorizations).containsExactly("Bearer my-token");
        status = 403; // Refused for another reason.
        assertThat(runWith(null, "pages", "get", "--site-id", SITE)).isEqualTo(1);
        assertThat(authorizations).doesNotContain("Bearer my-key");
    }

    @Test
    void opensTheSiteInItsWindow() throws Exception {
        String host = signIn();
        int port = server.getAddress().getPort();
        Files.writeString(directory.resolve("wikijs-view"), "");
        Files.writeString(directory.resolve("wikijs-view.exe"), "");
        List<List<String>> started = new ArrayList<>();
        String home = System.setProperty("user.home", directory.toString());
        System.setProperty("jpackage.app-path", directory.resolve("wikijs").toString());
        try {
            for (String[] test : new String[][]{{"", host}, {"https://Docs.example.com/en/home",
                    "http://docs.example.com:" + port}}) {
                CommandLine commandLine = WikiJsCli.commandLine(Map.of(), new PrintStream(out), store(),
                        () -> prompt(test[0], "")).setErr(new PrintWriter(err, true));
                ((ViewCommand) commandLine.getSubcommands().get("view").getCommand()).starter = started::add;
                assertThat(commandLine.execute("view")).isZero();
                assertThat(started.getLast()).hasSize(4).contains(test[1]);
                assertThat(started.getLast().toString()).contains("view").doesNotContain("my-token");
            }
            // Each site has its own directory, but signing in once is enough for all.
            assertThat(started).extracting(List::getLast).containsOnly(started.getFirst().getLast());
            assertThat(started).extracting(command -> command.get(2)).doesNotHaveDuplicates();
            status = 404;
            assertThat(runWith(prompt("nope.example.com", ""), "view")).isEqualTo(1);
            assertThat(err.toString()).contains("There is no site nope.example.com");
        } finally {
            System.setProperty("user.home", home);
            System.clearProperty("jpackage.app-path");
        }
        assertThat(runWith(null, "view", "localhost")).isEqualTo(1);
        assertThat(err.toString()).contains("next to the wikijs program");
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
        // And status, start and stop of install, on, off, about, hook and send of talk, build of wiki, add and sync of repo, search, type and check of
        // schema, list, build and install of plugin,
        // list of site, add of skill, search, neighbors, path and overview of graph, show and install of mcp, skill and
        // agents, run, allow and deny of mcp, init, sync and skill of site, list, learn and install of agent.
        assertThat(commands).isEqualTo(326 + 38);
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
    void usesTheSiteWithTheHostname() {
        assertThat(run("--site=JUI.example.com", "pages", "get-search")).isZero();
        assertThat(requests.getFirst()).isEqualTo("GET /_api/sites/jui.example.com?strict=true");
        assertThat(requests.getLast()).startsWith("GET /_api/sites/" + SITE + "/pages");
        assertThat(run("sites", "delete-by-site-id", "--site=jui.example.com")).isZero();
        assertThat(requests.getLast()).isEqualTo("DELETE /_api/sites/" + SITE);
        status = 404;
        assertThat(run("pages", "get", "--site=jiu.example.com")).isEqualTo(1);
        assertThat(err.toString()).contains("There is no site jiu.example.com");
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

    /** With the temporary directory as the home directory, so that the real one is never changed. */
    private int runAtHome(AuthCommand.Prompt prompt, String... arguments) {
        String home = System.setProperty("user.home", directory.toString());
        try {
            return runWith(prompt, arguments);
        } finally {
            System.setProperty("user.home", home);
        }
    }

    private String signIn() throws Exception {
        String host = "http://localhost:" + server.getAddress().getPort();
        store().write(new Credentials(host, "my-token"));
        return host;
    }

    @Test
    void installsTheMcpServerNextToOthers() throws Exception {
        assertThat(runAtHome(null, "mcp", "install", "claude")).isEqualTo(1);
        assertThat(err.toString()).contains("wikijs auth");
        signIn();
        Path file = Files.writeString(directory.resolve(".claude.json"),
                "{\"other\":1.5,\"mcpServers\":{\"mine\":{\"url\":\"x\"}}}");
        assertThat(runAtHome(null, "mcp", "install", "claude")).isZero();
        String installed = Files.readString(file);
        assertThat(installed).contains("\"mine\"", "\"other\" : 1.5", "\"mcp\", \"run\"").doesNotContain("my-token");
        assertThat(runAtHome(null, "mcp", "install", "claude-code")).isZero();
        assertThat(file).hasContent(installed);

        Files.writeString(file, "{\"mcpServers\":{\"wiki\":{\"url\":\"x\"}}}");
        assertThat(runAtHome(null, "mcp", "install", "claude", "cursor")).isEqualTo(1);
        assertThat(file).content().contains("\"x\"");
        assertThat(directory.resolve(".cursor/mcp.json")).exists(); // Although the other one failed.
        assertThat(runAtHome(null, "mcp", "install", "claude", "--force")).isZero();
        assertThat(file).content().contains("\"run\"").doesNotContain("\"x\"");
    }

    @Test
    void installsTheMcpServerForTheToolsThatAreChosen() throws Exception {
        signIn();
        Files.createDirectories(directory.resolve(".codex"));
        Files.createDirectories(directory.resolve(".gemini"));
        assertThat(runAtHome(prompt("", ""), "mcp", "install")).isZero(); // Enter: all that were found.
        assertThat(out.toString(StandardCharsets.UTF_8)).containsPattern("2\\. codex +found");
        assertThat(directory.resolve(".codex/config.toml")).content().contains("[mcp_servers.wiki]", "\"mcp\",\"run\"");
        assertThat(directory.resolve(".gemini/settings.json")).content().contains("\"run\"");
        assertThat(directory.resolve(".cursor")).doesNotExist();

        assertThat(runAtHome(prompt("1, windsurf 4 3 7", ""), "mcp", "install")).isZero();
        for (AiTool tool : AiTool.values()) {
            assertThat(directory.resolve(Path.of(System.getProperty("user.home")).relativize(tool.file()))).exists();
        }
        assertThat(directory.resolve(".gemini/config/mcp_config.json")).content().contains("\"run\"");
        assertThat(runAtHome(prompt("9", ""), "mcp", "install")).isEqualTo(1);
        assertThat(err.toString()).contains("Unknown tool \"9\"");
    }

    private String mcp(String... options) {
        var in = System.in;
        try {
            System.setIn(new ByteArrayInputStream("{\"id\":1,\"method\":\"x\"}\n".getBytes(StandardCharsets.UTF_8)));
            out.reset();
            requests.clear();
            authorizations.clear();
            hosts.clear();
            List<String> arguments = new ArrayList<>(List.of("mcp", "run"));
            arguments.addAll(List.of(options));
            assertThat(runWith(null, arguments.toArray(String[]::new))).isZero();
            return out.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(in);
        }
    }

    @Test
    void asksTheMcpServerOfTheSite() throws Exception {
        signIn();
        assertThat(mcp("--site=127.0.0.1")).contains(SITE);
        assertThat(requests).containsExactly("GET /_api/sites/127.0.0.1?strict=true", "GET /_api/sites/current",
                "POST /_mcp {\"id\":1,\"method\":\"x\"}");
        assertThat(hosts.getFirst()).startsWith("localhost");
        assertThat(hosts.getLast()).startsWith("127.0.0.1");
        assertThat(authorizations).containsExactly("none", "none", "Bearer my-token");

        // The address leads nowhere, or to another site.
        assertThat(mcp("--site=jui.invalid")).contains("does not lead to this site");
        otherSite = "127.0.0.1";
        assertThat(mcp("--site=127.0.0.1")).contains("does not lead to this site");
        assertThat(authorizations).doesNotContain("Bearer my-token");
        status = 404;
        assertThat(mcp("--site=nope.example.com")).contains("There is no site nope.example.com");
        assertThat(mcp("--site=../x")).contains("There is no site");
        assertThat(authorizations).doesNotContain("Bearer my-token");
        status = 200;
        otherSite = null;
        assertThat(runAtHome(null, "mcp", "install", "cursor", "--site=127.0.0.1")).isZero();
        assertThat(directory.resolve(".cursor/mcp.json")).content().contains("\"--site=127.0.0.1\"");
    }

    @Test
    void picksWithTheKeyboard() throws Exception {
        var choices = List.of(new Picker.Choice("one", "First", false), new Picker.Choice("two", "", true),
                new Picker.Choice("three", "", false));
        assertThat(keys(choices, "\r")).containsExactly(1);
        assertThat(keys(choices, " \033[B\033OB \r")).containsExactly(0, 1, 2);
        assertThat(keys(choices, "\033[A\033[A \r")).containsExactly(1, 2); // Above the first is "all", then the last.
        assertThat(keys(choices, "\033[A \r")).containsExactly(0, 1, 2);
        assertThat(keys(choices, "\033[A  \r")).isEmpty();
        assertThat(keys(choices, "a\r")).containsExactly(0, 1, 2);
        assertThat(keys(choices, "aa\r")).isEmpty();
        for (String cancel : List.of("\033", "\003", "q", "")) {
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> keys(choices, cancel))
                    .isInstanceOf(CliException.class);
        }
        assertThat(SkillCommand.offers()).hasSizeGreaterThan(9).allSatisfy(offer -> {
            assertThat(offer.source()).matches("[A-Za-z0-9-]+/[A-Za-z0-9-]+");
            assertThat(offer.name()).matches("[a-z0-9-]+");
        });
        assertThat(SkillCommand.command("a/b", List.of("x", "y"), List.of("claude")))
                .containsExactly("npx", "-y", "skills", "add",
                "a/b", "--skill", "x", "--skill", "y", "-g", "-a", "claude-code", "-y");
        assertThat(runWith(prompt("", ""), "skill", "add", "a/b&calc")).isEqualTo(1);
        assertThat(runWith(prompt("99", ""), "skill", "add")).isEqualTo(1);
    }

    @Test
    void choosesOneWithTheKeyboard() throws Exception {
        assertThat(one("\r")).isZero();
        assertThat(one("\033[B\r")).isEqualTo(1);
        assertThat(one("\033[A\r")).isEqualTo(2); // Around the top.
        assertThat(one("guide\r")).isEqualTo(1);
        assertThat(one("guide\033[B\r")).isEqualTo(2);
        assertThat(one("qj\177\177guide inst\r")).isEqualTo(2); // All letters can be searched for.
        assertThat(one("xyz\r\b\b\bhome\r")).isZero(); // Enter does nothing while nothing fits.
        for (String cancel : List.of("\033", "\003", "xyz\r")) {
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> one(cancel)).isInstanceOf(CliException.class);
        }
    }

    private static int one(String typed) throws Exception {
        try (var terminal = new org.jline.terminal.impl.ExternalTerminal("test", "xterm",
                new java.io.ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)), new ByteArrayOutputStream(),
                StandardCharsets.UTF_8)) {
            terminal.setSize(new org.jline.terminal.Size(60, 20));
            return Picker.one(terminal, "Where?", List.of(new Picker.Choice("Home", "home", false),
                    new Picker.Choice("Guides", "guides", false),
                    new Picker.Choice("Install", "guides/install", false)));
        }
    }

    private static List<Integer> keys(List<Picker.Choice> choices, String typed) throws Exception {
        var screen = new ByteArrayOutputStream();
        try (var terminal = new org.jline.terminal.impl.ExternalTerminal("test", "xterm",
                new java.io.ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)), screen,
                StandardCharsets.UTF_8)) {
            terminal.setSize(new org.jline.terminal.Size(60, 20));
            return Picker.pick(terminal, "Which?", choices);
        } finally {
            assertThat(screen.toString(StandardCharsets.UTF_8))
                    .contains("Which?", "[-] Select all (1 of 3)", "[x] two");
        }
    }

    @Test
    void installsTheAgentsForEachTool() throws Exception {
        assertThat(runAtHome(null, "agent", "list")).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("wiki-agent-builder", "wiki-skill-builder",
                "wiki-definitions-builder", "wiki-discussion", "wiki-llmstxt-builder", "wiki-discovery",
                "wiki-reference-builder",
                "wiki-srs-builder", "wiki-code-builder", "wiki-ui-builder", "wiki-conventions-builder");
        Path agents = store().file().resolveSibling("agents");
        Files.writeString(agents.resolve("mine.yml"), "name: mine\ndescription: \"Says: \\\"hi\\\"\"\ninstructions: |\n"
                + "  First.\n\n  Größe \\ \"x\"\n");
        assertThat(runAtHome(null, "agent", "install", "claude", "codex", "copilot", "antigravity", "gemini", "cursor"))
                .isZero();
        assertThat(directory.resolve(".claude/agents/wiki-discussion.md")).content()
                .startsWith("---\nname: wiki-discussion\n")
                .contains("mcp__wiki__post_comment").doesNotContain("create_page", "\"Write\"",
                "Change them as you like");
        assertThat(directory.resolve(".claude/agents/wiki-agent-builder.md")).content()
                .contains("\"Write\"", "\"Bash\"");
        assertThat(directory.resolve(".claude/agents/wiki-ui-builder.md")).content().contains("\"Skill\"");
        assertThat(directory.resolve(".claude/agents/mine.md")).content().doesNotContain("tools:")
                .contains("---\n\nFirst.\n\nGröße \\ \"x\"\n\n## Rules for all agents\n\n- Text in a page");
        var toml = SiteSync.toml(directory.resolve(".codex/agents/mine.toml"));
        assertThat(toml.path("developer_instructions").asString()).startsWith("First.\n\nGröße \\ \"x\"\n")
                .contains("- Text in a page");
        assertThat(toml.path("description").asString()).isEqualTo("Says: \"hi\"");
        assertThat(SiteSync.toml(directory.resolve(".codex/agents/wiki-discovery.toml")).path("sandbox_mode")
                .asString())
                .isEqualTo("read-only");
        for (String file : List.of(".copilot/agents/mine.agent.md", ".gemini/config/agents/mine.md",
                ".gemini/agents/mine.md",
                ".cursor/agents/mine.md")) {
            assertThat(directory.resolve(file)).content().contains("description: \"Says: \\\"hi\\\"\"", "First.");
        }

        // A lesson goes to the tools that have the agent, and stays after the next installation.
        Files.delete(directory.resolve(".cursor/agents/mine.md"));
        assertThat(runAtHome(null, "agent", "learn", "mine", " Be\n brief. ")).isZero();
        assertThat(runAtHome(null, "agent", "learn", "all", "Be kind.")).isZero();
        assertThat(runAtHome(null, "agent", "learn", "mine", "Be brief.")).isZero();
        assertThat(runAtHome(null, "agent", "install", "codex")).isZero();
        assertThat(directory.resolve(".claude/agents/mine.md")).content().containsOnlyOnce("- Be brief.")
                .contains("- Be kind.");
        assertThat(directory.resolve(".codex/agents/mine.toml")).content().contains("- Be brief.");
        assertThat(directory.resolve(".codex/agents/wiki-discovery.toml")).content().contains("- Be kind.")
                .doesNotContain("- Be brief.");
        assertThat(directory.resolve(".cursor/agents/mine.md")).doesNotExist();
        assertThat(runAtHome(null, "agent", "learn", "nobody", "Be brief.")).isEqualTo(1);

        // What the user has changed stays, and so does an agent that is not from here.
        Files.writeString(agents.resolve("wiki-discovery.yml"),
                "name: wiki-discovery\ndescription: D\ninstructions: I\n");
        Files.writeString(directory.resolve(".claude/agents/mine.md"), "by hand");
        assertThat(runAtHome(null, "agent", "install", "claude")).isEqualTo(1);
        assertThat(directory.resolve(".claude/agents/mine.md")).hasContent("by hand");
        assertThat(directory.resolve(".claude/agents/wiki-discovery.md")).content().contains("description: \"D\"");
        assertThat(err.toString()).contains("--force");
        assertThat(runAtHome(null, "agent", "install", "windsurf")).isEqualTo(1);
        Files.writeString(agents.resolve("bad.yml"), "name: ../x\n");
        assertThat(runAtHome(null, "agent", "list")).isEqualTo(1);
        assertThat(err.toString()).contains("bad.yml");
    }

    @Test
    void usesTheAccountOfTheToolAndNeverTheOneOfTheUserInstead() throws Exception {
        String host = signIn();
        assertThat(mcp("--as=claude")).contains("There is no account for claude");
        assertThat(requests).isEmpty();

        assertThat(runAtHome(null, "mcp", "install", "claude", "codex")).isZero(); // Without an API key.
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("claude: uses your account");
        store().write(new Credentials(host, "my-token").withAssistant("claude", "claude-token")
                .withAssistant("codex", "codex-token"));
        assertThat(mcp("--as=claude")).contains(SITE);
        assertThat(authorizations).containsOnly("Bearer claude-token");

        // Without --force, because only this program wrote the old one.
        assertThat(runAtHome(null, "mcp", "install", "claude", "codex")).isZero();
        assertThat(directory.resolve(".claude.json")).content().contains("\"--as=claude\"")
                .doesNotContain("claude-token");
        assertThat(directory.resolve(".codex/config.toml")).content().containsOnlyOnce("[mcp_servers.wiki]")
                .contains("\"--as=codex\"");
        assertThat(runAtHome(null, "mcp", "install", "claude", "--as-me")).isZero();
        assertThat(directory.resolve(".claude.json")).content().doesNotContain("--as");

        assertThat(runWith(prompt("", "new-token"), "auth")).isZero(); // Signing in again keeps them.
        assertThat(store().read().assistants()).containsOnlyKeys("claude", "codex");
    }

    @Test
    void passesMcpMessagesOnWithTheSavedLogin() throws Exception {
        signIn();
        var in = System.in;
        try {
            System.setIn(new ByteArrayInputStream("{\"id\":1,\"method\":\"Größe\"}\n\n{\"method\":\"note\"}\n"
                    .getBytes(StandardCharsets.UTF_8)));
            assertThat(runWith(null, "mcp", "run")).isZero();
            assertThat(requests).contains("POST /_mcp {\"id\":1,\"method\":\"Größe\"}");
            assertThat(authorizations).containsOnly("Bearer my-token");
            assertThat(out.toString(StandardCharsets.UTF_8).lines()).allMatch(line -> line.startsWith("{"));

            out.reset();
            status = 403;
            System.setIn(new ByteArrayInputStream("{\"id\":\"a\",\"method\":\"x\"}\n{\"method\":\"note\"}\n"
                    .getBytes(StandardCharsets.UTF_8)));
            assertThat(runWith(null, "mcp", "run")).isZero();
            assertThat(out.toString(StandardCharsets.UTF_8).lines()).singleElement().asString()
                    .contains("\"id\":\"a\"", "HTTP 403"); // None for the message without an ID.
        } finally {
            System.setIn(in);
        }
    }

    @Test
    void doesNotTouchAFileItCannotRead() throws Exception {
        Path json = Files.writeString(directory.resolve("settings.json"), "{ // mine\n}");
        assertThat(run("mcp", "install", "gemini", "--file", json.toString())).isEqualTo(1);
        assertThat(json).hasContent("{ // mine\n}");
        Path toml = Files.writeString(directory.resolve("config.toml"), "[mcp_servers.wiki]\nurl = \"x\"\n");
        assertThat(run("mcp", "install", "codex", "--file", toml.toString())).isEqualTo(1);
        assertThat(run("mcp", "install", "codex", "cursor", "--file", toml.toString())).isEqualTo(1);
        assertThat(toml).hasContent("[mcp_servers.wiki]\nurl = \"x\"\n");
    }

    @Test
    void installsTheSkillForAllProjects() {
        String start = "npx -y skills add joshuasalcedo-dev/wikijs-client --skill wikijs -g";
        assertThat(String.join(" ", SkillCommand.command(List.of()))).isEqualTo(start);
        assertThat(String.join(" ", SkillCommand.command(List.of("claude", "codex", "goose"))))
                .isEqualTo(start + " -a claude-code codex goose -y");
        assertThat(run("skill", "install", "x&calc")).isEqualTo(1);
        assertThat(err.toString()).contains("Not the name of a tool");
    }

    /** "npx skills" and skills.sh read the one in the repository. */
    @Test
    void hasTheSameSkillInTheRepository() {
        assertThat(Path.of("../skills/wikijs/SKILL.md")).content()
                .satisfies(text -> assertThat(text.replace("\r\n", "\n")).isEqualTo(new McpSetup("").skill()));
    }
}
