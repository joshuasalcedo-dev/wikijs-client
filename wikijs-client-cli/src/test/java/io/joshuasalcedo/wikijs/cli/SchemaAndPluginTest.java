package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** With a wiki at localhost that only has a glossary. */
class SchemaAndPluginTest {

    private static final String ID = "00000000-0000-0000-0000-000000000001";
    private static final String TERM = "\"id\":\"" + ID
            + "\",\"term\":\"Client\",\"aliases\":[\"Customer\"],\"expansion\":\"\"";
    private static final String DESIGN = """
            models:
              - name: Customer
                schemaOrg: Person
                fields:
                  - {name: number, type: text, identity: true, required: true}
                  - {name: email, schemaOrg: email, required: true}
              - name: Order
                fields:
                  - {name: number, type: text, identity: true, required: true}
                  - {name: client, type: model, model: customer, required: true}
                  - {name: price, type: decimal, scale: 2}
                  - {name: quantity, type: integer, min: "1"}
                  - {name: total, type: decimal, scale: 2, computed: "double(value.quantity) * value.price"}
                  - {name: status, lifecycle: order-status}
                rules:
                  - {expression: "value.price >= 0.0", message: The price cannot be negative}
            lifecycles:
              - id: order-status
                name: Order status
                states: [{code: draft, phase: NEW}, {code: sent, phase: DONE}]
                transitions: [{code: send, from: [draft], to: sent}]
            """;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final StringWriter err = new StringWriter();
    private String glossary = "[{" + TERM + "}]";
    private HttpServer server;
    @TempDir
    private Path directory;

    private String page = "# Rules\n\nSee [Java](/java).\n\n```\n# not a heading\n```\n";

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String answer = path.contains("/pages/") ? "{\"id\":\"" + ID
                    + "\",\"path\":\"rules\",\"editor\":\"markdown\",\"content\":"
                            + new JsonMapper().writeValueAsString(page) + "}"
                    : path.endsWith("/glossary") ? glossary
                    : path.contains("/glossary/") ? "{" + TERM + ",\"definition\":\"A person who buys something.\"}"
                    : "{\"id\":\"" + ID + "\",\"title\":\"Docs\",\"locales\":{\"primary\":\"en\",\"active\":[\"en\"]}}";
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        store().write(new Credentials("http://localhost:" + server.getAddress().getPort(), "my-token"));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private Credentials.Store store() {
        return new Credentials.Store(directory.resolve(".wikijs/credentials.json"));
    }

    private int run(String... arguments) {
        out.reset();
        err.getBuffer().setLength(0);
        String home = System.setProperty("user.home", directory.toString());
        try {
            return WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8), store(), () ->
                    null)
                    .setErr(new PrintWriter(err)).execute(arguments);
        } finally {
            System.setProperty("user.home", home);
        }
    }

    private JsonNode answer() {
        return new JsonMapper().readTree(out.toString(StandardCharsets.UTF_8));
    }

    @Test
    void findsTypesWithTheWordsOfTheGlossary() {
        assertThat(run("schema", "search", "customers")).as(err.toString()).isZero();
        assertThat(answer().at("/terms/0/term").asString()).isEqualTo("Client");
        assertThat(answer().at("/terms/0/definition").asString()).contains("buys");
        // Only the definition has that word.
        assertThat(answer().path("types").valueStream().map(type -> type.path("type").asString())).contains("Person");

        assertThat(run("schema", "search", "postal", "address", "--limit", "3")).isZero();
        assertThat(answer().at("/types/0/type").asString()).isEqualTo("PostalAddress");
        assertThat(answer().path("otherTerms").toString()).isEqualTo("[\"Client\"]");
    }

    @Test
    void showsWhatATypeHas() {
        assertThat(run("schema", "type", "person", "email")).isZero();
        assertThat(answer().path("type").asString()).isEqualTo("Person");
        assertThat(answer().path("properties").valueStream().map(property -> property.path("name").asString()))
                .contains("email").doesNotContain("birthDate");
        assertThat(run("schema", "type", "Nope")).isEqualTo(1);
        assertThat(err.toString()).contains("no type Nope");
    }

    @Test
    void checksADesignAndWritesCode() throws Exception {
        Path file = Files.writeString(directory.resolve("shop.yml"), DESIGN);
        Path code = directory.resolve("code");
        int status = run("schema", "check", file.toString(), "--write", "java", "--package", "shop", "--to",
                code.toString());
        assertThat(status).as(out + " " + err).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("Customer: the glossary calls this \\\"Client\\\"");
        try (var files = Files.walk(code)) {
            assertThat(files.map(Path::toString).filter(path -> path.endsWith("Order.java")).toList()).hasSize(1);
        }
        assertThat(run("schema", "check", file.toString(), "--write", "java", "--package", "shop", "--to",
                code.toString()))
                .isEqualTo(1); // Nothing is replaced.
        assertThat(err.toString()).contains("exists already");
        assertThat(run("schema", "check", file.toString(), "--write", "sql", "--to", code.toString()))
                .as(err.toString()).isZero();
        assertThat(run("schema", "check", file.toString(), "--write", "java", "--package", "../x")).isEqualTo(1);
    }

    @Test
    void showsAllProblemsOfADesignAtOnce() throws Exception {
        Path file = Files.writeString(directory.resolve("shop.yml"),
                DESIGN.replace("value.price >= 0.0", "price >= 0.0")
                .replace("schemaOrg: email", "schemaOrg: nope").replace("model: customer", "model: supplier")
                .replace("- name: Order\n", "- name: Order\n    term: Ordre\n"));
        assertThat(run("schema", "check", file.toString())).isEqualTo(1);
        assertThat(answer().path("problems").toString()).contains("no property 'nope'", "supplier", "price", "Ordre");

        Files.writeString(file, "models: [{name: A, fields: [{name: b, tpye: text}]}]");
        assertThat(run("schema", "check", file.toString())).isEqualTo(1);
        assertThat(err.toString()).contains("models[0].fields[0]", "tpye");

        glossary = "[]";
        Files.writeString(file, DESIGN);
        assertThat(run("schema", "check", file.toString())).isZero();
        assertThat(answer().path("note").asString()).contains("empty");
    }

    @Test
    void buildsThePlugin() throws Exception {
        assertThat(run("plugin", "build")).as(err.toString()).isZero();
        Path home = directory.resolve(".wikijs");
        Path plugin = home.resolve("plugins/build/plugins/wikijs");
        assertThat(home.resolve("plugins/build/.claude-plugin/marketplace.json")).content()
                .contains("\"wikijs-local\"", "./plugins/wikijs");
        assertThat(home.resolve("plugins/build/.agents/plugins/marketplace.json")).content().contains("\"local\"");
        assertThat(plugin.resolve("agents/wiki-schema-builder.md")).content().contains("mcp__wiki__schema_check");
        for (String skill : java.util.List.of("wikijs", "design-patterns", "mermaid", "schema-model", "value-object")) {
            assertThat(plugin.resolve("skills/" + skill + "/SKILL.md")).content().contains("name: " + skill);
        }

        // A lesson is in it right away, and so is a skill that was changed.
        assertThat(run("agent", "learn", "all", "Be kind.")).isZero();
        assertThat(plugin.resolve("agents/wiki-improver.md")).content().contains("Be kind.");
        TextFiles.write(home.resolve("skills/value-object/SKILL.md"), "mine");
        TextFiles.write(home.resolve("plugins/small.yml"), "name: small\ndescription: Two things\nversion: 2.0.0\n"
                + "agents: [wiki-discovery]\nskills: [value-object]\n");
        assertThat(run("plugin", "build")).isZero();
        assertThat(plugin.resolve("skills/value-object/SKILL.md")).hasContent("mine");
        Path small = home.resolve("plugins/build/plugins/small");
        assertThat(small.resolve("agents").toFile().list()).containsExactly("wiki-discovery.md");
        assertThat(small.resolve(".claude-plugin/plugin.json")).content().contains("2.0.0");

        // What is no longer in the plugin goes away, and what somebody else made stays.
        TextFiles.write(home.resolve("plugins/small.yml"),
                "name: small\ndescription: One thing\nskills: [value-object]\n");
        assertThat(run("plugin", "build", "small")).isZero();
        assertThat(small.resolve("agents").toFile().list()).isEmpty();
        Path other = directory.resolve("other");
        TextFiles.write(other.resolve("plugins/small/notes.txt"), "keep");
        assertThat(run("plugin", "build", "small", "--to", other.toString())).isEqualTo(1);
        assertThat(err.toString()).contains("is not from here");
        assertThat(other.resolve("plugins/small")).isDirectoryContaining("glob:**notes.txt");

        TextFiles.write(home.resolve("plugins/small.yml"), "name: small\ndescription: x\nagents: [nope]\n");
        assertThat(run("plugin", "build")).isEqualTo(1);
        assertThat(err.toString()).contains("no agent nope");
    }

    @Test
    void keepsAPageInAFileUpToDate() throws Exception {
        Path readme = Files.writeString(directory.resolve("repo.md"), "# Mine\r\n\r\nText\r\n");
        String project = directory.toString();
        assertThat(run("repo", "add", "rules", readme.toString(), "--site=docs.example.com")).as(err.toString())
                .isZero();
        String added = Files.readString(readme);
        assertThat(added).startsWith("# Mine\r\n\r\nText\r\n\r\n<!-- wiki: docs.example.com/rules ")
                .contains("## Rules\r\n", "[Java](https://docs.example.com/java)", "\r\n# not a heading\r\n")
                .endsWith("<!-- /wiki -->\r\n").doesNotContain("\r\r");
        assertThat(run("repo", "add", "https://docs.example.com/rules?x=1", readme.toString())).isEqualTo(1);
        assertThat(run("repo", "sync", project)).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("up to date");

        page = "# Rules\n\nNew $1\n";
        Files.writeString(readme, Files.readString(readme) + "\r\nMore\r\n");
        assertThat(run("repo", "sync", project, "--check")).isEqualTo(1);
        assertThat(readme).content().doesNotContain("New");
        assertThat(run("repo", "sync", project)).as(err.toString()).isZero();
        assertThat(readme).content().startsWith("# Mine\r\n\r\nText").contains("New $1").endsWith("\r\nMore\r\n")
                .doesNotContain("Java");

        // What somebody changed here is not lost.
        Files.writeString(readme, Files.readString(readme).replace("New $1", "Changed here"));
        assertThat(run("repo", "sync", project)).isEqualTo(1);
        assertThat(err.toString()).contains("was changed in the file");
        assertThat(readme).content().contains("Changed here");
        assertThat(run("repo", "sync", project, "--force")).isZero();
        assertThat(readme).content().contains("New $1");
        assertThat(run("repo", "add", "rules", "x.txt")).isEqualTo(1);
    }

    /** Claude Code would otherwise have each agent twice. */
    @Test
    void doesNotInstallAgentsThatThePluginHas() throws Exception {
        assertThat(run("agent", "install", "claude")).isZero();
        Path agent = directory.resolve(".claude/agents/wiki-discovery.md");
        assertThat(agent).exists();
        Files.delete(agent);
        TextFiles.write(directory.resolve(".claude/settings.json"),
                "{\"enabledPlugins\":{\"wikijs@wikijs-local\":true}}");
        assertThat(run("agent", "install", "claude")).isZero();
        assertThat(agent).doesNotExist();
        assertThat(out.toString(StandardCharsets.UTF_8)).contains("in its plugin");
    }
}
