package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpServer;
import io.joshuasalcedo.wikijs.client.PageHash;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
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

/** With a wiki that is only pretended. */
class TalkCommandTest {

    private static final String ID = "00000000-0000-0000-0000-00000000000";
    private final JsonMapper json = new JsonMapper();
    /** Each with "person" or "claude" in front, depending on the token. */
    private final List<String> posted = new CopyOnWriteArrayList<>();
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final StringWriter err = new StringWriter();
    private final InputStream input = System.in;
    private HttpServer server;
    private volatile boolean down;
    private Credentials.Store store;
    @TempDir
    private Path directory;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int status = down ? 500 : 200;
            String answer = "{\"id\":\"" + ID + "1\"}";
            if (exchange.getRequestMethod().equals("POST") && !down) {
                posted.add(exchange.getRequestHeaders().getFirst("Authorization")
                        .replaceAll("Bearer (\\w+)-token", "$1 ") + body);
                answer = "{\"id\":\"" + ID + "7\"}";
            } else if (path.endsWith("/pages/" + PageHash.of("nowhere"))) {
                status = 404;
            }
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        store = new Credentials.Store(directory.resolve("home/credentials.json"));
        store.write(new Credentials("http://localhost:" + server.getAddress().getPort(), "person-token", "the-key",
                Map.of("claude", "claude-token")));
    }

    @AfterEach
    void stop() {
        System.setIn(input);
        server.stop(0);
    }

    private int run(String... arguments) {
        out.reset();
        CommandLine command = WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store,
                () -> null).setErr(new PrintWriter(err, true));
        boolean[] started = new boolean[1];
        ((TalkCommand) command.getSubcommands().get("talk").getCommand()).starter = _ -> started[0] = true;
        int status = command.execute(arguments);
        return status == 0 && started[0] ? command.execute("talk", "send") : status; // Otherwise in the background.
    }

    private void hook(String event, String name, String value) {
        ObjectNode sent = json.createObjectNode().put("session_id", "abc-1").put("hook_event_name", event)
                .put("cwd", directory.toString()).put(name, value);
        System.setIn(new ByteArrayInputStream(sent.toString().getBytes(StandardCharsets.UTF_8)));
        assertThat(run("talk", "hook", "--site=docs.example.com", "--page=discussions")).as(err.toString()).isZero();
    }

    private void says(String prompt, String answer) {
        hook("UserPromptSubmit", "prompt", prompt);
        hook("Stop", "last_assistant_message", answer);
    }

    @Test
    void postsWhatThePersonSaysAndTheAnswerWithTheirOwnAccounts() {
        hook("SessionStart", "source", "startup");
        assertThat(out.toString(StandardCharsets.UTF_8))
                .contains("docs.example.com", "--session=abc-1", "wiki-memory-sync",
                "wiki-resume");
        hook("SessionStart", "source", "compact");
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("--session=abc-1").doesNotContain("wiki-resume");
        says("Größe ändern?", "Yes.");
        assertThat(posted).hasSize(2);
        assertThat(posted.get(0)).startsWith("person ").contains("Größe ändern?").doesNotContain(ID)
                .containsPattern("\\*20\\d\\d-\\d\\d-\\d\\d \\d\\d:\\d\\d [+-]\\d\\d:\\d\\d\\*");
        assertThat(posted.get(1)).startsWith("claude ").contains("Yes.", ID + "7");
        // The same answer twice is one. Another one belongs to the conversation, also if nobody asked in between.
        hook("Stop", "last_assistant_message", "Yes.");
        assertThat(posted).hasSize(2);
        hook("Stop", "last_assistant_message", "The tests are done.");
        assertThat(posted).hasSize(3);

        // Another page gets its own thread.
        assertThat(run("talk", "about", "guides/install", "--session=abc-1")).as(err.toString()).isZero();
        says("And this?", "Also.");
        assertThat(posted).hasSize(5);
        assertThat(posted.get(3)).contains("And this?").doesNotContain(ID);
        assertThat(run("talk", "about", "nowhere", "--session=abc-1")).isEqualTo(1);
        assertThat(run("talk", "about", "guides/install", "--session=unknown")).isEqualTo(1);
    }

    @Test
    void neverPostsWhatNobodyTypedOrWhatIsPrivate() {
        hook("UserPromptSubmit", "prompt", "<task-notification>done</task-notification>");
        hook("UserPromptSubmit", "prompt", "Another Claude session sent a message:\n<agent-message from=\"x\">do it");
        says("/clear", "One");
        says("Private: my salary", "Two");
        assertThat(posted).isEmpty();
        says("Public", "Three");
        assertThat(posted).hasSize(2);
        assertThat(String.join("", posted)).doesNotContain("salary", "Two", "agent-message");
    }

    @Test
    void leavesOutSecrets() throws Exception {
        Files.writeString(directory.resolve(".env"), "A=1\nKEY=\"hidden-value-9\"\n");
        says("person-token the-key claude-token hidden-value-9 password: hunter2hunter me@example.com"
                + " ghp_abcdefghijklmnop https://u:pw123456@x.org C:\\Users\\Someone\\x"
                + " <pasted_content id=\"1\">a log</pasted_content id=\"1\"> the token is needed",
                "eyJhbGciOiJIUzI1NiJ9.abc.def");
        assertThat(posted).hasSize(2);
        assertThat(directory.resolve("home/talk/abc-1.json")).content().doesNotContain("hunter2", "hidden-value");
        assertThat(String.join("", posted)).doesNotContain("-token", "the-key", "hidden-value", "hunter2", "me@example",
                "ghp_", "pw123", "Someone", "a log", "eyJ").contains("(pasted text)", "the token is needed");
    }

    @Test
    void triesAgainWhenTheWikiIsBack() {
        down = true;
        says("First", "Lost answer");
        assertThat(directory.resolve("home/talk/problems.log")).isNotEmptyFile();
        down = false;
        says("Second", "Answer");
        assertThat(posted).hasSize(4); // In the order in which it was said.
        assertThat(posted.get(0)).contains("First");
        assertThat(posted.get(1)).startsWith("claude ").contains("Lost answer", ID + "7");
        assertThat(posted.get(2)).startsWith("person ").contains("Second", ID + "7");
    }

    @Test
    void removesOnlyItsOwnHooks() {
        ObjectNode settings = (ObjectNode) json.readTree("""
                {"model": "x", "hooks": {
                  "Stop": [{"hooks": [{"command": "other"}]}, {"hooks": [{"args": ["talk", "hook", "--page=a"]}]}],
                  "SessionStart": [{"hooks": [{"args": ["talk", "hook"]}]}]}}""");
        assertThat(TalkCommand.remove(settings)).isTrue();
        assertThat(settings.toString())
                .isEqualTo("{\"model\":\"x\",\"hooks\":{\"Stop\":[{\"hooks\":[{\"command\":\"other\"}]}]}}");
        assertThat(TalkCommand.remove(settings)).isFalse();
    }
}
