package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.spring.wikijs.test.WikiJsContainer;
import io.joshuasalcedo.wikijs.client.PageHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** With a real Wiki.js. */
class WikiJsCliIT {

    @TempDir
    private Path directory;

    @Test
    void writesFindsAndDeletesAPage() throws Exception {
        try (WikiJsContainer container = new WikiJsContainer()) {
            container.start();
            Path content = Files.writeString(directory.resolve("page.md"), "# Größe");

            String id = run(container, "pages", "post", "--path=guides/cli", "--title=CLI", "--editor=markdown",
                    "--locale=en", "--content=@" + content).at("/page/id").asString();
            assertThat(run(container, "pages", "get-by-page-id-or-hash", "--page-id-or-hash", id, "--with-content")
                    .path("content").asString()).isEqualTo("# Größe");
            assertThat(run(container, "pages", "get-search", "--path=guides").path("totalHits").asInt()).isEqualTo(1);
            run(container, "pages", "delete-by-page-id", "--page-id", id);
            assertThat(run(container, "pages", "get-search", "--path=guides").path("totalHits").asInt()).isZero();
        }
    }

    @Test
    void addsPagesFromFiles() throws Exception {
        try (WikiJsContainer container = new WikiJsContainer()) {
            container.start();
            Path markdown = Files.writeString(directory.resolve("a.md"), "```\n# no\n```\n# Größe\n\nSome **bold** text");
            Path asciidoc = Files.writeString(directory.resolve("b.adoc"), "= Guide\n\nSome *bold* text");
            Path html = Files.writeString(directory.resolve("c.html"), "<html><head><title>A &amp; B</title></head>"
                    + "<body><p>Some <strong>bold</strong> text</p></body></html>");

            assertThat(text(container, "add", markdown.toString(), "--path=/files/a", "--tags=x,y")).startsWith("Created files/a");
            for (String start : List.of("Created", "Updated")) {
                assertThat(text(container, "add", markdown.toString(), "--path=/Other Files/_My  page - 1"))
                        .startsWith(start + " other-files/my-page-1 ");
            }
            assertThat(text(container, "add", asciidoc.toString(), "--path=files/b")).startsWith("Created files/b");
            assertThat(text(container, "add", html.toString(), "--path=files/c")).startsWith("Created files/c");
            assertThat(page(container, "files/a").path("title").asString()).isEqualTo("Größe");
            assertThat(page(container, "files/b").path("title").asString()).isEqualTo("Guide");
            assertThat(page(container, "files/c").path("title").asString()).isEqualTo("A & B");
            for (String path : List.of("files/a", "files/b", "files/c")) {
                assertThat(rendered(container, path, "bold")).as(path).contains("<strong>bold</strong>");
            }

            Files.writeString(markdown, "# Other\n\nNow *changed*");
            assertThat(text(container, "add", markdown.toString(), "--path=files/a")).startsWith("Updated files/a");
            assertThat(rendered(container, "files/a", "changed")).contains("<em>changed</em>");
            assertThat(page(container, "files/a").path("title").asString()).isEqualTo("Größe");
            assertThat(run(container, "pages", "get-search", "--path=files").path("totalHits").asInt()).isEqualTo(3);
        }
    }

    @Test
    void signsInWithATokenAndWithAnApiKey() {
        try (WikiJsContainer container = new WikiJsContainer()) {
            container.start();
            var store = new Credentials.Store(directory.resolve("credentials.json"));
            for (String token : List.of("wrong", container.wiki().userToken(), container.wiki().apiKey())) {
                AuthCommand.Prompt prompt = new AuthCommand.Prompt() {
                    @Override
                    public String line(String question) {
                        return container.wiki().url();
                    }

                    @Override
                    public String secret(String question) {
                        return question.startsWith("API key") ? "" : token;
                    }
                };
                boolean works = !token.equals("wrong");
                assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, () -> prompt).execute("auth"))
                        .isEqualTo(works ? 0 : 1);
                assertThat(Files.exists(store.file())).isEqualTo(works);
                if (works) {
                    assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null)
                            .execute("pages", "get-search", "--limit=1")).isZero();
                }
            }
        }
    }

    @Test
    void connectsAnAiToolWithTheSavedLogin() throws Exception {
        try (WikiJsContainer container = new WikiJsContainer()) {
            container.start();
            var store = new Credentials.Store(directory.resolve("credentials.json"));
            store.write(new Credentials(container.wiki().url(), container.wiki().userToken()));
            assertThat(mcp(store).at("/error/message").asString()).contains("not enabled");

            Map<String, String> admin = Map.of("WIKIJS_HOST", container.wiki().url(),
                    "WIKIJS_PAT", container.wiki().apiKey());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            WikiJsCli.commandLine(admin, new PrintStream(out, true, StandardCharsets.UTF_8), null, null)
                    .execute("system", "get-mcp");
            Path body = Files.write(directory.resolve("mcp.json"), out.toByteArray());
            assertThat(WikiJsCli.commandLine(admin, System.out, null, null)
                    .execute("system", "put-mcp", "--body=@" + body, "--is-enabled=true")).isZero();

            assertThat(mcp(store).at("/result/tools").size()).isPositive();

            // The administration, with the saved API key.
            String[] add = {"sites", "post", "--hostname=jui.example.com", "--title=JUI"};
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute(add)).isEqualTo(1);
            store.write(new Credentials(container.wiki().url(), container.wiki().userToken(), container.wiki().apiKey()));
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute(add)).isZero();
            out.reset();
            assertThat(WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store, null)
                    .execute("sites", "get")).isZero();
            assertThat(out.toString(StandardCharsets.UTF_8)).containsOnlyOnce("jui.example.com");

            // Pages on the new site, and not on the main one.
            Path page = Files.writeString(directory.resolve("start.md"), "# Start");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null)
                    .execute("add", page.toString(), "--path=start", "--site=jui.example.com")).isZero();
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null)
                    .execute("add", page.toString(), "--path=start", "--site=jiu.example.com")).isEqualTo(1);
            assertThat(run(container, "pages", "get-search", "--path=start", "--site=jui.example.com")
                    .path("totalHits").asInt()).isEqualTo(1);
            assertThat(run(container, "pages", "get-search", "--path=start").path("totalHits").asInt()).isZero();

            // MCP on another site, which has the address of this computer as its name.
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null)
                    .execute("sites", "post", "--hostname=127.0.0.1", "--title=Second")).isZero();
            assertThat(mcp(store, "--site=127.0.0.1").at("/result/tools").size()).isPositive();
            assertThat(mcp(store, "--site=nope.example.com").at("/error/message").asString()).contains("There is no site");
        }
    }

    private static JsonNode mcp(Credentials.Store store, String... options) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        var in = System.in;
        try {
            System.setIn(new ByteArrayInputStream("{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/list\"}\n"
                    .getBytes(StandardCharsets.UTF_8)));
            assertThat(WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store, null)
                    .execute(Stream.concat(Stream.of("mcp", "run"), Stream.of(options)).toArray(String[]::new))).isZero();
        } finally {
            System.setIn(in);
        }
        JsonNode answer = new JsonMapper().readTree(out.toString(StandardCharsets.UTF_8));
        assertThat(answer.path("id").asInt()).isEqualTo(7);
        return answer;
    }

    private static JsonNode page(WikiJsContainer container, String path) {
        return run(container, "pages", "get-by-page-id-or-hash", "--page-id-or-hash", PageHash.of(path));
    }

    /** The wiki renders one page after another, in a browser of its own. */
    private static String rendered(WikiJsContainer container, String path, String expected) throws Exception {
        String html = "";
        for (int i = 0; i < 60 && !html.contains(expected); i++) {
            Thread.sleep(i == 0 ? 0 : 500);
            html = page(container, path).path("render").asString("");
        }
        return html;
    }

    private static JsonNode run(WikiJsContainer container, String... arguments) {
        String text = text(container, arguments);
        return new JsonMapper().readTree(text.isBlank() ? "null" : text);
    }

    private static String text(WikiJsContainer container, String... arguments) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int status = WikiJsCli.commandLine(Map.of("WIKIJS_HOST", container.wiki().url(),
                "WIKIJS_PAT", container.wiki().userToken()), new PrintStream(out, true, StandardCharsets.UTF_8), null, null)
                .execute(arguments);
        assertThat(status).isZero();
        return out.toString(StandardCharsets.UTF_8);
    }
}
