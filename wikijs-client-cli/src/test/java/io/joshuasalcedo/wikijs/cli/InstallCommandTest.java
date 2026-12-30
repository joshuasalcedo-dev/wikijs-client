package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class InstallCommandTest {

    @TempDir
    Path temp;

    @Test
    void composeYamlContainsPostgres17AndLocalBinding() {
        String yaml = InstallCommand.composeYaml("requarks/wiki:3.10.1", 3035, "admin@local.wiki", "p'ass");
        assertTrue(yaml.contains("postgres:17-alpine"));
        assertTrue(yaml.contains("requarks/wiki:3.10.1"));
        assertTrue(yaml.contains("\"127.0.0.1:3035:3000\""));
        assertTrue(yaml.contains("wikijs_local_pgdata:/var/lib/postgresql/data"));
        assertTrue(yaml.contains("'p''ass'"));
    }

    @Test
    void installWritesComposeBootstrapsAndSavesLocalCredentials() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        server.createContext("/_api/sites/current", ex -> {
            byte[] body = "{\"id\":\"00000000-0000-0000-0000-000000000001\"}".getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.start();

        try {
            Path fakeBin = temp.resolve("bin");
            Files.createDirectories(fakeBin);
            Path fakeDocker = fakeBin.resolve(System.getProperty("os.name").toLowerCase().contains("win") ? "docker.cmd" : "docker");
            Files.writeString(fakeDocker, "@echo off\n");
            fakeDocker.toFile().setExecutable(true);

            Path installDir = temp.resolve("local-wiki");
            Path defaultCreds = temp.resolve("default-credentials.json");
            ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
            PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
            Map<String, String> env = Map.of("PATH", fakeBin.toString(), "PATHEXT", ".CMD;.EXE");

            var cli = WikiJsCli.commandLine(env, out, new Credentials.Store(defaultCreds),
                    () -> { throw new AssertionError("should not prompt in --yes mode"); });
            InstallCommand cmd = (InstallCommand) cli.getSubcommands().get("install").getCommand();
            List<List<String>> ran = new ArrayList<>();
            cmd.runner = (command, wd) -> {
                ran.add(command);
                return new InstallCommand.CommandResult(0, "27.0.0");
            };
            cmd.bootstrapper = (url, email, password) -> new Credentials(url, "pat-123", "key-456");
            cmd.readinessTimeout = Duration.ofSeconds(5);
            cmd.pollInterval = Duration.ofMillis(50);
            cmd.autoPickPort = false;

            int exit = cli.execute("install", "--dir", installDir.toString(), "--port", String.valueOf(port),
                    "--yes", "--no-default");
            assertEquals(0, exit, outBuf.toString(StandardCharsets.UTF_8));
            assertTrue(Files.isRegularFile(installDir.resolve("docker-compose.yml")));
            assertTrue(Files.isRegularFile(installDir.resolve("credentials.json")));
            assertTrue(Files.isRegularFile(installDir.resolve("instance.json")));
            assertFalse(Files.exists(defaultCreds), "--no-default must leave default credentials untouched");
            assertEquals(2, ran.size());
            assertTrue(ran.get(1).contains("up"));

            Credentials saved = new Credentials.Store(installDir.resolve("credentials.json")).read();
            assertEquals("http://127.0.0.1:" + port, saved.host());
            assertEquals("pat-123", saved.token());
            assertEquals("key-456", saved.apiKey());
            assertTrue(outBuf.toString(StandardCharsets.UTF_8).contains("Local Wiki.js is ready!"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void interactiveDaemonDownOffersToWriteComposeFile() throws Exception {
        Path fakeBin = temp.resolve("bin-down");
        Files.createDirectories(fakeBin);
        Path fakeDocker = fakeBin.resolve(System.getProperty("os.name").toLowerCase().contains("win") ? "docker.cmd" : "docker");
        Files.writeString(fakeDocker, "@echo off\n");
        fakeDocker.toFile().setExecutable(true);

        Path installDir = temp.resolve("local-wiki-down");
        Path defaultCreds = temp.resolve("default-creds-down.json");
        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
        Map<String, String> env = Map.of("PATH", fakeBin.toString(), "PATHEXT", ".CMD;.EXE");

        var answers = new java.util.ArrayDeque<>(List.of(
                "1",                  // write compose now
                "3033",               // port
                "me@local.wiki",      // email
                "",                   // auto-generate password
                "1",                  // isolated profile
                "Y"                   // proceed
        ));
        AuthCommand.Prompt prompt = new AuthCommand.Prompt() {
            @Override public String line(String q) { return answers.removeFirst(); }
            @Override public String secret(String q) { return answers.removeFirst(); }
        };

        var cli = WikiJsCli.commandLine(env, out, new Credentials.Store(defaultCreds), () -> prompt);
        InstallCommand cmd = (InstallCommand) cli.getSubcommands().get("install").getCommand();
        cmd.runner = (command, wd) -> new InstallCommand.CommandResult(1, "Cannot connect to Docker daemon");

        int exit = cli.execute("install", "--dir", installDir.toString());
        assertEquals(0, exit, outBuf.toString(StandardCharsets.UTF_8));
        assertTrue(Files.isRegularFile(installDir.resolve("docker-compose.yml")));
        assertTrue(Files.isRegularFile(installDir.resolve("instance.json")));
        assertTrue(Files.readString(installDir.resolve("docker-compose.yml")).contains("127.0.0.1:3033:3000"));
        assertTrue(outBuf.toString(StandardCharsets.UTF_8).contains("Compose file is ready!"));
    }

    @Test
    void bootstrapHttpCallsLoginEnableApiAndMintsTokens() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        String siteId = "00000000-0000-0000-0000-000000000001";
        String stratId = "00000000-0000-0000-0000-000000000002";
        String adminGroupId = "00000000-0000-0000-0000-000000000003";

        server.createContext("/_api/sites/current", ex -> respond(ex, "{\"id\":\"" + siteId + "\"}", null));
        server.createContext("/_api/sites/" + siteId + "/auth/strategies",
                ex -> respond(ex, "[{\"id\":\"" + stratId + "\"}]", null));
        server.createContext("/_api/sites/" + siteId + "/auth/login",
                ex -> respond(ex, "{\"ok\":true}", "jwt=abc; Path=/"));
        server.createContext("/_api/system/api", ex -> respond(ex, "{\"ok\":true}", null));
        server.createContext("/_api/groups",
                ex -> respond(ex, "[{\"id\":\"" + adminGroupId + "\",\"name\":\"Administrators\"}]", null));
        server.createContext("/_api/api-keys", ex -> respond(ex, "{\"key\":\"admin-api-key\"}", null));
        server.createContext("/_api/json", ex -> respond(ex,
                "{\"components\":{\"schemas\":{\"PersonalTokenScope\":{\"title\":\"PersonalTokenScope\",\"enum\":[\"pages:write\",\"comments:write\"]}}}}", null));
        server.createContext("/_api/users/profile/tokens", ex -> respond(ex, "{\"token\":\"user-pat-token\"}", null));
        server.start();

        try {
            Credentials creds = InstallCommand.bootstrapHttp("http://127.0.0.1:" + port, "admin@local.wiki", "secret");
            assertEquals("user-pat-token", creds.token());
            assertEquals("admin-api-key", creds.apiKey());
        } finally {
            server.stop(0);
        }
    }

    private static void respond(com.sun.net.httpserver.HttpExchange ex, String json, String setCookie) throws java.io.IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        if (setCookie != null) ex.getResponseHeaders().add("Set-Cookie", setCookie);
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
