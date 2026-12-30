package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class InitCommandTest {

    @TempDir
    Path temp;

    @Test
    void initCreatesPageProvisionsCustomAssistantAndUploadsAvatar() throws Exception {
        UUID siteId = UUID.fromString("10000000-0000-0000-0000-000000000001");
        UUID ownerId = UUID.fromString("10000000-0000-0000-0000-000000000002");
        UUID pageId = UUID.fromString("10000000-0000-0000-0000-000000000003");
        UUID groupId = UUID.fromString("10000000-0000-0000-0000-000000000004");
        UUID strategyId = UUID.fromString("10000000-0000-0000-0000-000000000005");
        UUID botId = UUID.fromString("10000000-0000-0000-0000-000000000006");

        AtomicReference<String> profileBody = new AtomicReference<>();
        AtomicReference<String> avatarType = new AtomicReference<>();
        AtomicReference<Integer> avatarBytes = new AtomicReference<>(0);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        String host = "http://127.0.0.1:" + port;

        server.createContext("/_api/users/whoami", ex -> respond(ex, "{\"id\":\"" + ownerId + "\"}", null));
        server.createContext("/_api/users/" + ownerId, ex -> respond(ex,
                "{\"id\":\"" + ownerId + "\",\"name\":\"Joshua\",\"email\":\"admin@local.wiki\",\"groups\":[]}", null));
        server.createContext("/_api/users/profile/avatar", ex -> {
            avatarType.set(ex.getRequestHeaders().getFirst("Content-Type"));
            avatarBytes.set(ex.getRequestBody().readAllBytes().length);
            respond(ex, "{\"ok\":true}", null);
        });
        server.createContext("/_api/users/profile/tokens",
                ex -> respond(ex, "{\"token\":\"bot-token-xyz\"}", null));
        server.createContext("/_api/users/profile", ex -> {
            profileBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(ex, "{\"ok\":true}", null);
        });
        server.createContext("/_api/users", ex -> {
            if ("GET".equalsIgnoreCase(ex.getRequestMethod())) {
                respond(ex, "{\"users\":[],\"total\":0}", null);
            } else {
                respond(ex, "{\"ok\":true,\"id\":\"" + botId + "\"}", null);
            }
        });
        server.createContext("/_api/sites/current", ex -> respond(ex,
                "{\"id\":\"" + siteId + "\",\"hostname\":\"127.0.0.1\",\"title\":\"Local\"}", null));
        server.createContext("/_api/sites/" + siteId + "/auth/strategies", ex -> respond(ex,
                "[{\"id\":\"" + strategyId + "\",\"activeStrategy\":{\"strategy\":{\"key\":\"local\"}}}]", null));
        server.createContext("/_api/sites/" + siteId + "/auth/login",
                ex -> respond(ex, "{\"ok\":true}", "jwt=bot; Path=/"));
        server.createContext("/_api/sites/" + siteId + "/auth/logout",
                ex -> respond(ex, "{\"ok\":true}", null));
        server.createContext("/_api/sites/" + siteId + "/pages", ex -> {
            if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
                respond(ex, "{\"page\":{\"id\":\"" + pageId + "\",\"path\":\"projects/demo-app\",\"title\":\"Demo App\",\"editor\":\"markdown\"}}", null);
            } else {
                byte[] bytes = "{\"error\":\"notFound\",\"message\":\"Page not found\"}".getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(404, bytes.length);
                ex.getResponseBody().write(bytes);
                ex.close();
            }
        });
        server.createContext("/_api/groups", ex -> {
            if ("GET".equalsIgnoreCase(ex.getRequestMethod())) {
                respond(ex, "[{\"id\":\"" + groupId + "\",\"name\":\"AI assistants\"}]", null);
            } else {
                respond(ex, "{\"id\":\"" + groupId + "\"}", null);
            }
        });
        server.start();

        try {
            Path projectDir = temp.resolve("demo-app");
            Files.createDirectories(projectDir);
            Files.writeString(projectDir.resolve("pom.xml"), "<project/>");
            Path avatarFile = temp.resolve("my-bot.png");
            Files.write(avatarFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 1, 2, 3, 4});

            Path fakeBin = temp.resolve("bin");
            Files.createDirectories(fakeBin);
            Path fakeClaude = fakeBin.resolve(System.getProperty("os.name").toLowerCase().contains("win") ? "claude.cmd" : "claude");
            Files.writeString(fakeClaude, "@echo off\n");
            fakeClaude.toFile().setExecutable(true);

            Credentials.Store store = new Credentials.Store(temp.resolve("credentials.json"));
            store.write(new Credentials(host, "owner-pat", "admin-key"));

            Deque<String> answers = new ArrayDeque<>(List.of(
                    "Demo App",                // workspace name
                    "projects/demo-app",       // page path
                    "1",                       // select assistant #1 (claude)
                    "Claude Reviewer",         // display name
                    "claude-rev",              // @handle
                    "Code Reviewer",           // role
                    avatarFile.toString()      // custom avatar path
            ));
            AuthCommand.Prompt prompt = new AuthCommand.Prompt() {
                @Override public String line(String q) { return answers.removeFirst(); }
                @Override public String secret(String q) { return ""; }
            };

            ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
            PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
            Map<String, String> env = Map.of("PATH", fakeBin.toString(), "PATHEXT", ".CMD;.EXE");
            var cli = WikiJsCli.commandLine(env, out, store, () -> prompt);

            int exit = cli.execute("init", "--dir", projectDir.toString());
            assertEquals(0, exit, outBuf.toString(StandardCharsets.UTF_8));

            LocalWorkspace.WorkspaceConfig cfg = LocalWorkspace.readWorkspace(projectDir);
            assertEquals("Demo App", cfg.projectName());
            assertEquals("projects/demo-app", cfg.rootPath());
            assertEquals(pageId, cfg.rootPageId());
            assertEquals(1, cfg.assistants().size());
            LocalWorkspace.AssistantConfig bot = cfg.assistants().getFirst();
            assertEquals("claude-rev", bot.handle());
            assertEquals("Claude Reviewer", bot.name());
            assertEquals("Code Reviewer", bot.role());
            assertEquals(botId, bot.userId());

            assertNotNull(profileBody.get());
            assertTrue(profileBody.get().contains("\"handle\":\"claude-rev\""));
            assertTrue(profileBody.get().contains("\"name\":\"Claude Reviewer\""));
            assertEquals("image/png", avatarType.get());
            assertEquals(8, avatarBytes.get());
            assertEquals("bot-token-xyz", store.read().assistants().get("claude-rev"));
        } finally {
            server.stop(0);
        }
    }

    private static void respond(HttpExchange ex, String json, String cookie) throws java.io.IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        if (cookie != null) ex.getResponseHeaders().add("Set-Cookie", cookie);
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
