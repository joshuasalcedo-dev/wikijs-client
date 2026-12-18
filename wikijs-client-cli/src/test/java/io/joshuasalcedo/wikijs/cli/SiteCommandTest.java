package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/** With a wiki at localhost and a Cloudflare that both are only pretended. */
class SiteCommandTest {

    private static final String ID = "00000000-0000-0000-0000-000000000001";
    private static final String RULES = "{\"config\":{\"warp-routing\":{\"enabled\":true},\"ingress\":["
            + "{\"hostname\":\"localhost\",\"service\":\"http://wiki:3000\",\"originRequest\":{\"noTLSVerify\":true}},"
            + "{\"service\":\"http_status:404\"}]}}";

    private final Map<String, String> answers = new ConcurrentHashMap<>();
    private final List<String> changes = new CopyOnWriteArrayList<>();
    private final List<String> leaks = new CopyOnWriteArrayList<>();
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final StringWriter err = new StringWriter();
    /** What is chosen from each list, by a part of its title. */
    private final Map<String, Integer> choices = new HashMap<>();
    private final Map<String, String> lines = new HashMap<>();
    private String key = "my-key";
    private List<String> action = List.of("site", "init");
    private HttpServer server;
    @TempDir
    private Path directory;

    @BeforeEach
    void start() throws Exception {
        answers.put("/cf/zones?name=example.com",
                "[{\"id\":\"z1\",\"name\":\"example.com\",\"account\":{\"id\":\"a1\"}}]");
        answers.put("/cf/accounts/a1/cfd_tunnel?is_deleted=false&per_page=100", "[{\"id\":\"t0\"},{\"id\":\"t1\"}]");
        answers.put("/cf/accounts/a1/cfd_tunnel/t0/configurations", "{\"config\":null}");
        answers.put("/cf/accounts/a1/cfd_tunnel/t1/configurations", RULES);
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().toString();
            boolean cloudflare = path.startsWith("/cf/");
            String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            if (cloudflare != "Bearer cf-token".equals(authorization)) {
                leaks.add(path);
            }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int status = 200;
            String answer;
            if (!exchange.getRequestMethod().equals("GET")) {
                changes.add(exchange.getRequestMethod() + " " + path + " " + body);
                answer = cloudflare ? "{\"success\":true,\"result\":{}}"
                        : answers.getOrDefault("POST " + path, "{\"ok\":true}");
            } else if (cloudflare) {
                answer = "{\"success\":true,\"result\":" + answers.getOrDefault(path, "[]") + "}";
            } else {
                answer = answers.get(path);
                if (answer == null) {
                    status = 404;
                    answer = "{\"ok\":false,\"error\":\"NotFoundError\",\"statusCode\":404,\"message\":\"No site\"}";
                }
            }
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
        assertThat(leaks).isEmpty(); // Each token goes only where it belongs.
    }

    private int init(String confirmation, String token, String... arguments) throws Exception {
        String address = "http://localhost:" + server.getAddress().getPort();
        var store = new Credentials.Store(directory.resolve("home/credentials.json"));
        store.write(new Credentials(address, "my-token", key));
        AuthCommand.Prompt prompt = new AuthCommand.Prompt() {
            @Override
            public Integer one(String title, List<Picker.Choice> offered) {
                out.writeBytes((title + offered + "\n").getBytes(StandardCharsets.UTF_8));
                return choices.entrySet().stream().filter(entry -> title.contains(entry.getKey()))
                        .map(Map.Entry::getValue).findFirst().orElse(null);
            }

            @Override
            public String line(String question) {
                for (var entry : lines.entrySet()) {
                    if (question.startsWith(entry.getKey())) {
                        return entry.getValue();
                    }
                }
                return question.startsWith("Hostname") ? "https://Docs.example.com/en/home"
                        : question.startsWith("Title") ? "Größe" : question.startsWith("Folder")
                        ? directory.resolve("wiki").toString() : confirmation;
            }

            @Override
            public String secret(String question) {
                return token;
            }
        };
        Map<String, String> environment = new HashMap<>(Map.of("WIKIJS_CLOUDFLARE_API", address + "/cf"));
        List<String> command = new java.util.ArrayList<>(action);
        command.addAll(List.of(arguments));
        return WikiJsCli.commandLine(environment, new PrintStream(out, true, StandardCharsets.UTF_8), store,
                () -> prompt).setErr(new PrintWriter(err, true)).execute(command.toArray(String[]::new));
    }

    private String output() {
        return out.toString(StandardCharsets.UTF_8);
    }

    @Test
    void createsTheSiteTheTunnelRuleTheRecordAndTheFolder() throws Exception {
        assertThat(init("y", " cf-token ")).isZero();
        assertThat(changes).hasSize(3);
        assertThat(changes.get(0)).startsWith("POST /_api/sites ").contains("docs.example.com", "Größe");
        // The new rule is like the one of the wiki, and everything else stays.
        assertThat(changes.get(1)).isEqualTo("PUT /cf/accounts/a1/cfd_tunnel/t1/configurations "
                + RULES.replace("\"ingress\":[", "\"ingress\":[{\"hostname\":\"docs.example.com\",\"service\":"
                + "\"http://wiki:3000\",\"originRequest\":{\"noTLSVerify\":true}},"));
        assertThat(changes.get(2)).startsWith("POST /cf/zones/z1/dns_records ")
                .contains("\"CNAME\"", "\"docs.example.com\"", "t1.cfargotunnel.com", "\"proxied\":true");
        Path wiki = directory.resolve("wiki");
        assertThat(wiki.resolve("index/index.md")).content().startsWith("# Größe");
        assertThat(wiki.resolve("[files]/catalog.json")).content().isEqualTo("[]\n");
        assertThat(wiki.resolve("[scripts]/InitializeFilePath.java")).exists();
        assertThat(wiki.resolve(".site/site.toml")).content().contains("docs.example.com")
                .doesNotContain("cf-token", "my-token", "my-key");
        assertThat(output() + err).contains("api-tokens").doesNotContain("cf-token", "my-key");
    }

    @Test
    void changesNothingWithoutAYes() throws Exception {
        assertThat(init("", "cf-token")).isEqualTo(1);
        assertThat(output()).contains("create the site", "http://wiki:3000", "index.md");
        assertThat(changes).isEmpty();
        assertThat(directory.resolve("wiki")).doesNotExist();
    }

    @Test
    void keepsWhatIsThere() throws Exception {
        answers.put("/_api/sites/docs.example.com?strict=true", "{\"id\":\"" + ID + "\",\"title\":\"Old\"}");
        answers.put("/cf/accounts/a1/cfd_tunnel/t1/configurations", RULES.replace("{\"service\":\"http_s",
                "{\"hostname\":\"docs.example.com\",\"service\":\"http://wiki:3000\"},{\"service\":\"http_s"));
        answers.put("/cf/zones/z1/dns_records?name=docs.example.com",
                "[{\"type\":\"CNAME\",\"content\":\"t1.cfargotunnel.com\"}]");
        Path page = directory.resolve("wiki/index/index.md");
        Files.createDirectories(page.getParent());
        Files.writeString(page, "mine");
        assertThat(init("y", "cf-token")).isZero();
        assertThat(changes).isEmpty();
        assertThat(page).hasContent("mine");
        assertThat(init("no", "cf-token")).isZero(); // Has nothing left to ask.
        assertThat(output()).contains("Everything is there already");
    }

    @Test
    void doesNotTakeAHostnameFromSomethingElse() throws Exception {
        answers.put("/cf/zones/z1/dns_records?name=docs.example.com", "[{\"type\":\"A\",\"content\":\"1.2.3.4\"}]");
        assertThat(init("y", "cf-token")).isEqualTo(1);
        assertThat(err.toString()).contains("already has a DNS record, A 1.2.3.4");
        answers.put("/cf/zones?name=example.com", "[]");
        assertThat(init("y", "cf-token")).isEqualTo(1);
        assertThat(err.toString()).contains("sees no domain");
        assertThat(init("y", "cf-token", "--hostname=not a host")).isEqualTo(1);
        assertThat(changes).isEmpty();
        assertThat(directory.resolve("wiki")).doesNotExist();
    }

    @Test
    void saysWhatToAddForATunnelInAFile() throws Exception {
        answers.put("/cf/accounts/a1/cfd_tunnel/t1/configurations", "{\"config\":null}");
        assertThat(init("y", "cf-token")).isEqualTo(1);
        assertThat(err.toString()).contains("No Cloudflare tunnel");
        assertThat(changes).isEmpty();
        Cloudflare.Plan plan;
        answers.put("/cf/zones?name=wiki.example.com", "[]");
        answers.put("/cf/zones/z1/dns_records?name=wiki.example.com",
                "[{\"type\":\"CNAME\",\"content\":\"t9.cfargotunnel.com\"}]");
        try (Cloudflare cloudflare = new Cloudflare(
                "http://localhost:" + server.getAddress().getPort() + "/cf", "cf-token")) {
            plan = cloudflare.plan("docs.example.com", "wiki.example.com");
            assertThat(plan.inFile()).isTrue();
            cloudflare.apply(plan);
        }
        assertThat(changes).singleElement().asString().contains("dns_records", "t9.cfargotunnel.com");
    }

    @Test
    void worksWithoutCloudflare() throws Exception {
        assertThat(init("y", "")).isZero();
        assertThat(changes).singleElement().asString().startsWith("POST /_api/sites ");
        assertThat(init("y", "unused", "--no-cloudflare", directory.resolve("other").toString())).isZero();
        assertThat(directory.resolve("other/index/index.md")).exists();
        changes.clear();
        Path quiet = directory.resolve("quiet");
        assertThat(init("no", "unused", "--yes", "--hostname=a.example.com", quiet.toString())).isZero();
        assertThat(quiet.resolve(".site/site.toml")).exists();
        assertThat(changes).singleElement().asString().startsWith("POST /_api/sites ");
        assertThat(init("no", "unused", "--yes")).isEqualTo(1);
    }

    private void existingSite() {
        String site = "{\"id\":\"" + ID + "\",\"hostname\":\"old.example.com\",\"title\":\"Old\"}";
        answers.put("/_api/sites", "[" + site + "]");
        answers.put("/_api/sites/old.example.com?strict=true", site);
        answers.put("/_api/sites/" + ID + "/tree/graph", "{\"locale\":\"en\",\"folders\":[],\"links\":[],\"pages\":["
                + "{\"id\":\"" + ID + "\",\"locale\":\"en\",\"path\":\"guides/install\",\"title\":\"Install\"},"
                + "{\"id\":\"" + ID + "\",\"locale\":\"en\",\"path\":\"guides\",\"title\":\"Guides\"}]}");
        answers.put("POST /_api/sites/" + ID + "/pages", "{\"ok\":true,\"page\":{\"id\":\"" + ID
                + "\",\"path\":\"guides/install/first-steps\"}}");
        choices.put("Which site", 1);
    }

    @Test
    void addsAPageBelowOneThatIsThere() throws Exception {
        existingSite();
        choices.put("What do you want", 1);
        choices.put("Where", 2);
        lines.putAll(Map.of("Title of the page", "First steps!", "Path", "", "File", ""));
        assertThat(init("", "")).as(output() + err).isZero();
        assertThat(output()).contains("old.example.com", "guides/install",
                "https://old.example.com/guides/install/first-steps");
        assertThat(changes.getFirst()).startsWith("POST /_api/sites/" + ID + "/pages ")
                .contains("\"guides/install/first-steps\"", "\"First steps!\"", "# First steps!");
        assertThat(changes).noneMatch(change -> change.startsWith("POST /_api/sites "));

        changes.clear(); // One that is there is not replaced.
        lines.put("Path", "Guides");
        assertThat(init("", "")).isEqualTo(1);
        assertThat(err.toString()).contains("There is a page at guides already");
        assertThat(changes).isEmpty();
    }

    @Test
    void makesAFolderOfASiteThatIsThere() throws Exception {
        existingSite();
        choices.put("What do you want", 0);
        assertThat(init("y", "cf-token")).as(output() + err).isZero();
        assertThat(changes).isEmpty(); // Neither a new site nor Cloudflare.
        assertThat(directory.resolve("wiki/.site/site.toml")).content().contains("old.example.com", "Old");
        // It is not in "sites", and is found all the same.
        assertThat(directory.resolve("home/config.toml")).content().contains("folders = [", "watchSeconds");
        assertThat(WikiJsCli.commandLine(Map.of(), new PrintStream(out, true, StandardCharsets.UTF_8),
                new Credentials.Store(directory.resolve("home/credentials.json")), () -> null).execute("site", "list"))
                .isZero();
        assertThat(output()).contains("old.example.com  \"Old\"\n    " + directory.resolve("wiki"));
    }

    @Test
    void listsFoldersWithoutAnApiKey() throws Exception {
        key = null;
        TextFiles.write(directory.resolve("home/sites/docs/.site/site.toml"),
                "hostname = \"docs.example.com\"\ntitle = \"Docs\"\n");
        action = List.of("site", "list");
        assertThat(init("", null)).as(err.toString()).isZero();
        assertThat(output()).contains("docs.example.com  \"Docs\"", "add an API key").doesNotContain("not found");
    }

    @Test
    void searchesAListByTyping() {
        List<Picker.Choice> pages = List.of(new Picker.Choice("Install", "guides/install", false),
                new Picker.Choice("Install", "server/install", false), new Picker.Choice("Home", "home", false));
        assertThat(Picker.matching(pages, "")).containsExactly(0, 1, 2);
        assertThat(Picker.matching(pages, "SERV inst")).containsExactly(1);
        assertThat(Picker.matching(pages, "x")).isEmpty();
    }
}
