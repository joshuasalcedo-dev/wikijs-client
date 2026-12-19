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
import java.util.UUID;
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
            Path markdown = Files.writeString(directory.resolve("a.md"),
                    "```\n# no\n```\n# Größe\n\nSome **bold** text");
            Path asciidoc = Files.writeString(directory.resolve("b.adoc"), "= Guide\n\nSome *bold* text");
            Path html = Files.writeString(directory.resolve("c.html"), "<html><head><title>A &amp; B</title></head>"
                    + "<body><p>Some <strong>bold</strong> text</p></body></html>");

            assertThat(text(container, "add", markdown.toString(), "--path=/files/a", "--tags=x,y"))
                    .startsWith("Created files/a");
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
            store.write(new Credentials(container.wiki().url(), container.wiki().userToken(), container.wiki()
                    .apiKey()));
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
            assertThat(mcp(store, "--site=nope.example.com").at("/error/message").asString())
                    .contains("There is no site");
        }
    }

    @Test
    void syncsTheFolderOfASiteBothWays() throws Exception {
        try (WikiJsContainer container = new WikiJsContainer()) {
            container.start();
            Path home = Files.createDirectories(directory.resolve(".wikijs"));
            var store = new Credentials.Store(home.resolve("credentials.json"));
            store.write(new Credentials(container.wiki().url(), container.wiki().userToken(), container.wiki()
                    .apiKey()));
            assertThat(site(store, 0, "init", "--yes", "--no-cloudflare", "--hostname=docs.example.com"))
                    .contains("create home in the wiki");
            Path folder = home.resolve("sites/docs.example.com");
            assertThat(home.resolve("config.toml")).exists();
            assertThat(site(store, 0, "sync")).contains("Nothing to do");

            // A new page with files, in all ways to write a link.
            Files.writeString(folder.resolve("[files]/my logo.svg"), "<svg xmlns='http://www.w3.org/2000/svg'/>");
            Path guide = Files.createDirectories(folder.resolve("guides/install")).resolve("index.md");
            Files.writeString(guide.resolveSibling("next.csv"), "next");
            Files.writeString(guide.resolveSibling("secret.csv"), "not shown by any page");
            Files.writeString(guide,
                    "# Install\n\n![a](../../[files]/my%20logo.svg) ![b](<E:/old/[files]/my logo.svg>) "
                    + "[c](next.csv) [home](../../index/index.md#top) [web](https://example.com)\n\n"
                    + "`![d](../../[files]/my%20logo.svg)`\n");
            assertThat(site(store, 0, "sync", "--dry-run")).contains("would create guides/install");
            assertThat(folder.resolve("sitemap.json")).content().doesNotContain("guides/install");
            assertThat(site(store, 0, "sync")).contains("upload [files]/my logo.svg", "upload guides/install/next.csv",
                    "create guides/install").doesNotContain("secret.csv");
            JsonNode sitemap = new JsonMapper().readTree(folder.resolve("sitemap.json"));
            String logo = sitemap.path("files").path("[files]/my logo.svg").path("url").asString();
            assertThat(logo).startsWith("/_files/files/").endsWith(".svg");
            String content = page(store, "guides/install").path("content").asString();
            assertThat(content).contains("![a](" + logo + ")", "![b](<" + logo + ">)",
                    "[c](/_files/guides/install/next.csv)",
                    "[home](/#top)", "[web](https://example.com)", "`![d](../../[files]/my%20logo.svg)`");
            assertThat(folder.resolve("[files]/catalog.json")).content().contains("my logo.svg", logo);
            try (var http = java.net.http.HttpClient.newBuilder().version(java.net.http.HttpClient.Version.HTTP_1_1)
                    .build()) {
                String id = sitemap.path("files").path("[files]/my logo.svg").path("id").asString();
                assertThat(id).isNotEmpty();
                var answer = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(container.wiki().url()
                                + "/_api/sites/" + siteId(store) + "/assets/" + id + "/content"))
                        .header("Authorization", "Bearer " + container.wiki().userToken()).build(),
                        java.net.http.HttpResponse.BodyHandlers.ofString());
                assertThat(answer.body()).contains("<svg");
            }
            assertThat(site(store, 0, "sync")).contains("Nothing to do");

            // Changed in the wiki: comes here, with links to the files here.
            Path other = Files.writeString(directory.resolve("other.md"), "# Install\n\nNew ![a](" + logo + ")\n");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute("add", other.toString(),
                    "--path=guides/install", "--site=docs.example.com")).isZero();
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute("add", other.toString(),
                    "--path=from-wiki", "--site=docs.example.com")).isZero();
            assertThat(site(store, 0, "sync")).contains("from the wiki").doesNotContain("in the wiki");
            assertThat(guide).content().contains("New ![a](../../[files]/my%20logo.svg)");
            assertThat(folder.resolve("from-wiki/index.md")).content().contains("New");
            assertThat(site(store, 0, "sync")).contains("Nothing to do");

            // Changed on both sides: nothing is lost.
            Files.writeString(guide, "# Install\n\nMine\n");
            Files.writeString(other, "# Install\n\nTheirs\n");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute("add", other.toString(),
                    "--path=guides/install", "--site=docs.example.com")).isZero();
            assertThat(site(store, 1, "sync")).contains("changed in the folder and in the wiki");
            assertThat(guide).content().contains("Mine");
            assertThat(page(store, "guides/install").path("content").asString()).contains("Theirs");
            assertThat(site(store, 0, "sync", "--keep=mine")).contains("update guides/install in the wiki");
            assertThat(page(store, "guides/install").path("content").asString()).contains("Mine");

            // Deleted here: only with --delete and a yes. Ignored: never leaves the folder.
            Files.delete(folder.resolve("from-wiki/index.md"));
            assertThat(site(store, 0, "sync")).contains("use --delete");
            assertThat(page(store, "from-wiki").path("content").asString()).contains("New");
            assertThat(site(store, 0, "sync", "--delete")).contains("delete from-wiki in the wiki");
            Path settings = folder.resolve(".site/site.toml");
            Files.writeString(settings, Files.readString(settings).replace("ignore = []", "ignore = [\"talks\"]"));
            Files.writeString(Files.createDirectories(folder.resolve("talks/one")).resolve("index.md"), "# Internal");
            assertThat(site(store, 0, "sync")).contains("Nothing to do").doesNotContain("talks");

            // The title follows the heading, and the skill has the pages and the instructions.
            Files.writeString(guide, "# Setup\n\nMine\n");
            assertThat(site(store, 0, "sync")).contains("update guides/install");
            assertThat(page(store, "guides/install").path("title").asString()).isEqualTo("Setup");
            Files.writeString(folder.resolve("AGENTS.md"), "# Instructions\n\nBe brief.\n\n## Words\n\nSay wiki.\n");
            assertThat(site(store, 0, "sync")).contains("Nothing to do");
            assertThat(site(store, 0, "skill")).contains("docs-example-com");
            assertThat(folder.resolve(".site/skill/docs-example-com/SKILL.md")).content()
                    .startsWith("---\nname: docs-example-com\ndescription: \"").contains("Be brief.", "### Words",
                            "- [Setup](https://docs.example.com/guides/install)").doesNotContain("talks", "Internal");

            // The graph: links, tags and terms, and it follows a change.
            Files.writeString(Files.createDirectories(folder.resolve("ops/backup")).resolve("index.md"),
                    "# Backup\n\nIntro\n\n## Nightly\n\nThe Größe of the zebrafish dump. See "
                    + "[setup](../../guides/install/index.md).\n\n"
                            + "```sh\n# no heading\n```\n");
            Files.writeString(Files.createDirectories(folder.resolve("alone")).resolve("index.md"),
                    "# Alone\n\nNothing\n");
            assertThat(site(store, 0, "sync")).contains("create ops/backup");
            JsonNode found = waitForGraph(store, "zebrafish");
            assertThat(found.at("/results/0/path").asString()).isEqualTo("ops/backup");
            assertThat(found.at("/results/0/heading").asString()).isEqualTo("Nightly");
            assertThat(found.at("/results/0/text").asString()).contains("# no heading");
            assertThat(json(store, "graph", "search", "grosse zebra\"* OR", "--site=docs.example.com").at("/results")
                    .size())
                    .isPositive(); // Nothing in a question is syntax.
            JsonNode around = json(store, "graph", "neighbors", "ops/backup", "--site=docs.example.com");
            assertThat(around.path("neighbors").toString())
                    .contains("page:guides/install", "\"edge\":\"link\"", "folder:ops");
            assertThat(around.path("sections").toString()).isEqualTo("[\"Backup\",\"Nightly\"]");
            assertThat(json(store, "graph", "path", "Backup", "https://docs.example.com/guides/install",
                    "--site=docs.example.com")
                    .path("path").size()).isEqualTo(2);
            assertThat(json(store, "graph", "overview", "--site=docs.example.com").path("examplesWithoutLinks")
                    .toString())
                    .contains("alone").doesNotContain("ops/backup");

            // Watching: a file that is saved appears in the wiki by itself.
            Files.writeString(home.resolve("config.toml"), "watchSeconds = 600"); // So it is not the timer.
            var output = new ByteArrayOutputStream();
            Thread watcher = Thread.ofVirtual().start(() -> WikiJsCli.commandLine(Map.of(),
                    new PrintStream(output, true, StandardCharsets.UTF_8), store, null)
                    .execute("site", "sync", "--watch"));
            waitFor(output, "Watching");
            Files.writeString(Files.createDirectories(folder.resolve("saved")).resolve("index.md"), "# Saved");
            waitFor(output, "create saved in the wiki");
            watcher.interrupt();
            watcher.join(java.time.Duration.ofSeconds(20));
            assertThat(watcher.isAlive()).isFalse();
            assertThat(page(store, "saved").path("content").asString()).contains("# Saved");
        }
    }

    private static String command(Credentials.Store store, boolean fails, String... words) {
        JsonNode result = call(store, "tools/call", "{\"name\":\"wikijs_command\",\"arguments\":{\"arguments\":"
                + new JsonMapper().writeValueAsString(words) + "}}", "--as=claude").path("result");
        String text = result.at("/content/0/text").asString("");
        assertThat(result.path("isError").asBoolean(false)).as(text).isEqualTo(fails);
        return text;
    }

    /** The wiki finds the links of a page in the background. */
    private static JsonNode waitForGraph(Credentials.Store store, String words) throws Exception {
        for (int i = 0; ; i++) {
            JsonNode found = json(store, "graph", "search", words, "--site=docs.example.com");
            boolean linked = json(store, "graph", "neighbors", "ops/backup", "--site=docs.example.com").toString()
                    .contains("\"link\"");
            if (linked || i == 20) {
                return found;
            }
            try (var files = Files.list(store.file().resolveSibling("cache"))) {
                for (Path file : files.toList()) {
                    Files.delete(file); // Or the next one would come after a minute.
                }
            }
            Thread.sleep(500);
        }
    }

    private static void waitFor(ByteArrayOutputStream output, String text) throws InterruptedException {
        for (int i = 0; i < 100 && !output.toString(StandardCharsets.UTF_8).contains(text); i++) {
            Thread.sleep(200);
        }
        assertThat(output.toString(StandardCharsets.UTF_8)).contains(text);
    }

    private static String site(Credentials.Store store, int status, String... arguments) {
        AuthCommand.Prompt yes = new AuthCommand.Prompt() {
            @Override
            public String line(String question) {
                return "y";
            }

            @Override
            public String secret(String question) {
                return "";
            }
        };
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int result = WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store, () ->
                yes)
                .execute(Stream.concat(Stream.of("site"), Stream.of(arguments)).toArray(String[]::new));
        String text = out.toString(StandardCharsets.UTF_8);
        assertThat(result).as(text).isEqualTo(status);
        return text;
    }

    private static JsonNode json(Credentials.Store store, String... arguments) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertThat(WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store, null)
                .execute(arguments)).isZero();
        return new JsonMapper().readTree(out.toByteArray());
    }

    private static String siteId(Credentials.Store store) {
        return siteId(store, "docs.example.com");
    }

    private static String siteId(Credentials.Store store, String site) {
        return json(store, "sites", "get-by-site-idor-hostname", "--site-idor-hostname=" + site)
                .path("id").asString();
    }

    private static JsonNode page(Credentials.Store store, String path) {
        return json(store, "pages", "get-by-page-id-or-hash", "--site=docs.example.com", "--with-content",
                "--page-id-or-hash=" + io.joshuasalcedo.wikijs.client.PageHash.of(path));
    }

    @Test
    void givesEachAiToolItsOwnAccount() throws Exception {
        try (WikiJsContainer container = new WikiJsContainer()) {
            container.start();
            var store = new Credentials.Store(directory.resolve("credentials.json"));
            var mine = new Credentials(container.wiki().url(), container.wiki().userToken(), container.wiki().apiKey());
            store.write(mine);
            ByteArrayOutputStream mcp = new ByteArrayOutputStream();
            assertThat(WikiJsCli.commandLine(Map.of(), new PrintStream(mcp, true, StandardCharsets.UTF_8), store, null)
                    .execute("system", "get-mcp")).isZero();
            Path body = Files.write(directory.resolve("mcp.json"), mcp.toByteArray());
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null)
                    .execute("system", "put-mcp", "--body=@" + body, "--is-enabled=true")).isZero();
            Path page = Files.writeString(directory.resolve("start.md"), "# Start");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null)
                    .execute("add", page.toString(), "--path=start")).isZero();

            assertThat(install(store, "claude", "")).contains("your groups: Administrators",
                    "created the account claude@", "claude: has its logo", "lets it in"); // Enter: the same rights.
            assertThat(install(store, "cursor", "2")).contains("created the account cursor@", "lets it in");
            assertThat(directory.resolve("claude.json")).content().contains("--as=claude")
                    .doesNotContain(store.read().assistants().get("claude"));
            assertThat(install(store, "claude", "")).doesNotContain("account"); // The saved token still works.

            assertThat(call(store, "initialize",
            "{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{},\"clientInfo\":"
                    + "{\"name\":\"t\",\"version\":\"1\"}}", "--as=claude").at("/result/instructions").asString())
                    .contains("Search before creating", "is a comment, not a page", "Sites of the person",
                    "- https://");
            for (String tool : List.of("claude", "cursor")) {
                succeeds(store, tool, "post_comment", "{\"path\":\"start\",\"content\":\"From " + tool + "\"}");
                succeeds(store, tool, "create_page", "{\"path\":\"by-" + tool
                        + "\",\"title\":\"X\",\"content\":\"Text\",\"reason\":\"Test\"}");
            }
            assertThat(call(store, "tools/call", "{\"name\":\"list_comments\",\"arguments\":{\"path\":\"start\"}}")
                    .toString())
                    .contains("Claude (AI)", "Cursor (AI)", "From claude", "From cursor");

            // The graph is there as well, and only has what the account may read.
            JsonNode graph = call(store, "tools/call",
                    "{\"name\":\"graph_search\",\"arguments\":{\"query\":\"start\"}}", "--as=cursor");
            assertThat(graph.at("/result/content/0/text").asString()).as(graph.toString())
                    .contains("\"path\":\"start\"");
            assertThat(call(store, "tools/call", "{\"name\":\"graph_neighbors\",\"arguments\":{\"node\":\"nope\"}}",
                    "--as=cursor")
                    .at("/result/isError").asBoolean(false)).isTrue();

            // The glossary and schema.org, for data models.
            JsonNode schema = call(store, "tools/call",
                    "{\"name\":\"schema_search\",\"arguments\":{\"query\":\"postal address\"}}",
                    "--as=cursor");
            assertThat(schema.at("/result/content/0/text").asString("")).contains("PostalAddress")
                    .doesNotContain("could not be read");
            assertThat(call(store, "tools/list", "{}", "--as=cursor").toString())
                    .contains("\"schema_check\"", "\"schema_type\"");

            // It can run the program itself, but not give itself more rights, or send its token elsewhere.
            assertThat(command(store, true, "site", "sync")).contains("There is no folder of a site");
            assertThat(command(store, false, "users", "get-whoami")).contains("Claude (AI)");
            assertThat(command(store, false, "--help")).contains("graph", "site");
            assertThat(command(store, false, "agent", "list")).contains("wiki-discovery");
            assertThat(command(store, false, "mcp", "allow", "--help")).contains("Usage");
            assertThat(command(store, true, "mcp", "allow", "delete")).contains("is for the user");
            assertThat(command(store, true, "wiki", "build", "--github", "--push")).contains("is for the user");
            assertThat(command(store, true, "auth", "logout")).doesNotContain("Signed out");
            assertThat(command(store, true, "site", "init")).contains("would ask a person");
            assertThat(command(store, true, "users", "get-whoami", "--host=http://localhost:1"))
                    .contains("--host cannot");
            assertThat(command(store, true, "users", "get-whoami", "-o", "x.json")).contains("--output cannot");
            assertThat(command(store, true, "site", "sync", "--watch")).contains("--watch cannot");
            for (String[] words : List.of(new String[]{"sites", "post", "--title=x", "--hostname=x.example.com"},
                    new String[]{"site", "init", "--yes", "--hostname=x.example.com"},
                    new String[]{"sites", "delete-by-site-id", "--site-id=" + UUID.randomUUID()})) {
                assertThat(command(store, true, words)).contains("wikijs mcp allow sites");
            }
            assertThat(command(store, true, "users", "post", "--body={}")).contains("is for the user");
            assertThat(command(store, true, "system", "put-security", "--body={}")).contains("is for the user");
            String id = siteId(store, "current");
            assertThat(command(store, true, "sites", "put-by-site-id", "--site-id=" + id,
                    "--body={\"\\u0068ostname\":\"x\"}"))
                    .contains("wikijs mcp allow sites");
            command(store, false, "sites", "put-by-site-id", "--site-id=" + id, "--title=Managed");
            command(store, false, "glossary", "post", "--term=Managed", "--definition=By the AI", "--locale=en");
            command(store, false, "system", "post-cache-flush");
            assertThat(call(store, "tools/call", "{\"name\":\"delete_folder\",\"arguments\":{\"path\":\"x\"}}",
                    "--as=claude").toString())
                    .contains("wikijs mcp allow bulk-delete");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null)
                    .execute("mcp", "allow", "sites", "bulk-delete")).isZero();
            assertThat(command(store, false, "site", "init", "--yes", "--hostname=x.example.com"))
                    .contains("The wiki has the site.");
            assertThat(store.file().resolveSibling("config.toml")).content()
                    .contains("aiMay = [\"sites\", \"bulk-delete\"]", "watchSeconds = 20");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute("mcp", "deny", "bulk-delete"))
                    .isZero();
            assertThat(store.file().resolveSibling("config.toml")).content().contains("aiMay = [\"sites\"]");
            for (int i = 0; i < 6; i++) {
                assertThat(call(store, "tools/call", "{\"name\":\"delete_page\",\"arguments\":{\"path\":\"nothing\"}}",
                        "--as=claude").toString()
                        .contains("allow bulk-delete")).isEqualTo(i == 5);
            }
            AiCommands.forgetDeleted();

            // The agents only name tools that exist.
            String names = mcp(store, "--as=claude").toString();
            for (AgentCommand.Agent agent : AgentCommand.defaults()) {
                for (String tool : agent.tools()) {
                    assertThat(!tool.startsWith("wiki/") || names.contains("\"name\":\"" + tool.substring(5) + "\""))
                            .as(agent.name() + " " + tool).isTrue();
                }
            }

            // Deleting: once it is allowed, and only for the account with the rights.
            assertThat(mcp(store, "--as=claude").toString()).contains("post_comment").doesNotContain("delete_page");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute("mcp", "allow", "delete"))
                    .isZero();
            assertThat(mcp(store, "--as=claude").toString()).contains("delete_page", "post_comment");
            assertThat(delete(store, "cursor", "by-claude").at("/result/isError").asBoolean(false)).isTrue();
            JsonNode deleted = delete(store, "claude", "by-cursor");
            assertThat(deleted.at("/result/isError").asBoolean(deleted.has("error"))).as(deleted.toString()).isFalse();
            assertThat(run(container, "pages", "get-search", "--path=by-").toString()).contains("by-claude")
                    .doesNotContain("by-cursor");
            assertThat(WikiJsCli.commandLine(Map.of(), System.out, store, null).execute("mcp", "deny", "delete"))
                    .isZero();
            assertThat(mcp(store, "--as=claude").toString()).doesNotContain("delete_page");

            // Another computer, where the token is not known: the account is only taken over when the user agrees.
            String first = store.read().assistants().get("claude");
            store.write(mine);
            assertThat(install(store, "claude", "y")).contains("already has the account \"Claude (AI)\"",
                    "Administrators", "uses the account");
            assertThat(AiAccount.works(container.wiki().url(), first)).isTrue(); // The first computer is not cut off.

            // An account from before there were pictures. The one of the administrator has none either.
            store.write(mine.withAssistant("gemini", mine.token()));
            assertThat(install(store, "gemini", "")).doesNotContain("has its logo");
            assertThat(install(store, "gemini", "y")).contains("gemini: has its logo", "lets it in");
            assertThat(json(store, "users", "get-profile").path("hasAvatar").asBoolean()).isTrue();
            assertThat(AiAccount.works(container.wiki().url(), mine.token())).isTrue();
        }
    }

    private static void succeeds(Credentials.Store store, String tool, String name, String arguments) {
        JsonNode answer = call(store, "tools/call", "{\"name\":\"" + name + "\",\"arguments\":" + arguments + "}",
                "--as=" + tool);
        assertThat(answer.at("/result/isError").asBoolean(answer.has("error"))).as(answer.toString()).isFalse();
    }

    private static JsonNode delete(Credentials.Store store, String tool, String path) {
        return call(store, "tools/call", "{\"name\":\"delete_page\",\"arguments\":{\"path\":\"" + path + "\"}}",
                "--as=" + tool);
    }

    private String install(Credentials.Store store, String tool, String answer) {
        AuthCommand.Prompt prompt = new AuthCommand.Prompt() {
            @Override
            public String line(String question) {
                return answer;
            }

            @Override
            public String secret(String question) {
                return answer;
            }
        };
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertThat(WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store, () ->
                prompt)
                .execute("mcp", "install", tool, "--file=" + directory.resolve(tool + ".json"))).isZero();
        return out.toString(StandardCharsets.UTF_8);
    }

    private static JsonNode mcp(Credentials.Store store, String... options) {
        return call(store, "tools/list", "{}", options);
    }

    private static JsonNode call(Credentials.Store store, String method, String parameters, String... options) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        var in = System.in;
        try {
            System.setIn(new ByteArrayInputStream(("{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"" + method
                    + "\",\"params\":" + parameters + "}\n")
                    .getBytes(StandardCharsets.UTF_8)));
            assertThat(WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store, null)
                    .execute(Stream.concat(Stream.of("mcp", "run"), Stream.of(options)).toArray(String[]::new)))
                    .isZero();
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
                "WIKIJS_PAT", container.wiki().userToken()), new PrintStream(out, true, StandardCharsets.UTF_8), null,
                null)
                .execute(arguments);
        assertThat(status).isZero();
        return out.toString(StandardCharsets.UTF_8);
    }
}
