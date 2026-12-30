package io.joshuasalcedo.wikijs.cli;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.joshuasalcedo.wikijs.api.model.Comment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ListenCommandTest {

    @TempDir
    Path temp;

    @Test
    void mentionExtractionSkipsSelfAndDuplicates() {
        UUID claudeId = UUID.randomUUID();
        UUID agyId = UUID.randomUUID();
        var cfg = new LocalWorkspace.WorkspaceConfig(
                "http://127.0.0.1:3030", UUID.randomUUID(), UUID.randomUUID(), "projects/demo", "Demo",
                List.of(
                        new LocalWorkspace.AssistantConfig("claude", "Claude", "Arch", "claude", List.of("claude", "-p"), claudeId, ""),
                        new LocalWorkspace.AssistantConfig("agy", "AGY", "Eng", "agy", List.of("agy", "-p"), agyId, "")
                ));

        Comment fromClaude = new Comment(UUID.randomUUID(), null, "@claude @agy @agy thoughts?", null, null,
                claudeId, "Claude", false, "claude", false, false, List.of(), null);
        var targets = ListenCommand.extractMentionedAssistants(fromClaude, cfg);
        assertEquals(List.of("agy"), targets.stream().map(LocalWorkspace.AssistantConfig::handle).toList());
    }

    @Test
    void trailingBotTurnGuardStopsPingPong() {
        UUID owner = UUID.randomUUID();
        UUID botA = UUID.randomUUID();
        UUID botB = UUID.randomUUID();
        List<Comment> thread = List.of(
                new Comment(UUID.randomUUID(), null, "@a hi", null, null, owner, "Me", false, "me", false, false, List.of(), null),
                new Comment(UUID.randomUUID(), null, "@b hi", null, null, botA, "A", false, "a", false, false, List.of(), null),
                new Comment(UUID.randomUUID(), null, "@a hi", null, null, botB, "B", false, "b", false, false, List.of(), null)
        );
        assertEquals(2, ListenCommand.countTrailingBotTurns(thread, Set.of(botA, botB)));
    }

    @Test
    void sanitizeReplyScrubsSecrets() {
        String out = ListenCommand.sanitizeReply("Found sk-1234567890abcdef and password=supersecret!");
        assertFalse(out.contains("sk-1234567890abcdef"));
        assertFalse(out.contains("supersecret"));
        assertTrue(out.contains("[redacted]"));
    }

    @Test
    void listenOncePostsNestedReplyWithAssistantTokenAndPersistsState() throws Exception {
        UUID siteId = UUID.fromString("20000000-0000-0000-0000-000000000001");
        UUID pageId = UUID.fromString("20000000-0000-0000-0000-000000000002");
        UUID ownerId = UUID.fromString("20000000-0000-0000-0000-000000000003");
        UUID claudeId = UUID.fromString("20000000-0000-0000-0000-000000000004");
        UUID strangerId = UUID.fromString("20000000-0000-0000-0000-000000000005");
        UUID humanCommentId = UUID.fromString("20000000-0000-0000-0000-000000000010");
        UUID strangerCommentId = UUID.fromString("20000000-0000-0000-0000-000000000011");

        List<String> postedAuth = new ArrayList<>();
        List<String> postedBodies = new ArrayList<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        String host = "http://127.0.0.1:" + port;

        server.createContext("/_api/users/whoami", ex -> respond(ex, "{\"id\":\"" + ownerId + "\"}"));
        server.createContext("/_api/sites/" + siteId + "/pages/" + pageId + "/comments", ex -> {
            if ("GET".equalsIgnoreCase(ex.getRequestMethod())) {
                String json = """
                        {
                          "comments": [
                            {"id":"%s","parentId":null,"content":"@claude review pom.xml","authorId":"%s","authorName":"Joshua","isDeleted":false},
                            {"id":"%s","parentId":null,"content":"@claude ignore stranger","authorId":"%s","authorName":"Stranger","isDeleted":false}
                          ],
                          "mentions": [],
                          "total": 2
                        }
                        """.formatted(humanCommentId, ownerId, strangerCommentId, strangerId);
                respond(ex, json);
            } else {
                postedAuth.add(ex.getRequestHeaders().getFirst("Authorization"));
                postedBodies.add(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                respond(ex, "{\"id\":\"" + UUID.randomUUID() + "\",\"parentId\":\"" + humanCommentId + "\",\"content\":\"ok\"}");
            }
        });
        server.createContext("/_api/sites/" + siteId + "/pages/" + pageId, ex ->
                respond(ex, "{\"id\":\"" + pageId + "\",\"path\":\"projects/demo\",\"title\":\"Demo\",\"editor\":\"markdown\",\"content\":\"# Demo\"}"));
        server.start();

        try {
            LocalWorkspace.WorkspaceConfig cfg = new LocalWorkspace.WorkspaceConfig(
                    host, siteId, pageId, "projects/demo", "Demo",
                    List.of(new LocalWorkspace.AssistantConfig(
                            "claude", "Claude", "Architect", "claude", List.of("claude", "-p"), claudeId, "")));
            LocalWorkspace.writeWorkspace(temp, cfg);

            Credentials.Store store = new Credentials.Store(temp.resolve("credentials.json"));
            store.write(new Credentials(host, "owner-pat", "admin-key", Map.of("claude", "claude-secret-pat")));

            ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
            PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
            var cli = WikiJsCli.commandLine(Map.of(), out, store, () -> { throw new AssertionError("no prompt"); });
            ListenCommand cmd = (ListenCommand) cli.getSubcommands().get("listen").getCommand();
            cmd.runner = (assistant, prompt, wd, timeout) -> "LGTM from @" + assistant.handle() + " (no secrets: sk-1234567890abcdef)";

            int exit = cli.execute("listen", "--dir", temp.toString(), "--once");
            assertEquals(0, exit, outBuf.toString(StandardCharsets.UTF_8));
            assertEquals(1, postedBodies.size(), "Only allowlisted human comment should trigger reply");
            assertEquals("Bearer claude-secret-pat", postedAuth.getFirst());
            assertTrue(postedBodies.getFirst().contains("\"parentId\":\"" + humanCommentId + "\""));
            assertTrue(postedBodies.getFirst().contains("[redacted]"));
            assertFalse(postedBodies.getFirst().contains("sk-1234567890abcdef"));

            var state = ListenCommand.readState(temp);
            assertTrue(state.seenCommentIds().contains(humanCommentId.toString()));
            assertTrue(state.seenCommentIds().contains(strangerCommentId.toString()));
        } finally {
            server.stop(0);
        }
    }

    private static void respond(HttpExchange ex, String json) throws java.io.IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}
