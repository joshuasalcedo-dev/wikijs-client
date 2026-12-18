package io.joshuasalcedo.wikijs.client;

import com.sun.net.httpserver.HttpServer;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import org.asynchttpclient.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WikiJsExceptionTest {

    private HttpServer server;
    private WikiJsClient client;
    private volatile int status;
    private volatile String body;
    private volatile Map<String, String> headers = Map.of();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            headers.forEach(exchange.getResponseHeaders()::set);
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        client = client(server.getAddress().getPort());
    }

    @AfterEach
    void stop() throws IOException {
        client.close();
        server.stop(0);
    }

    private static WikiJsClient client(int port) {
        return WikiJsClient.create(new ClientConfiguration("http://localhost:" + port, "token"));
    }

    private static WikiJsException failureOf(WikiJsClient client) {
        AtomicReference<Throwable> handled = new AtomicReference<>();
        CompletionException thrown = assertThrows(CompletionException.class,
                () -> new WikiJsApi(client).sites().getSites(new ResponseHandler<List<Site>>() {
                    @Override
                    public void onResponse(List<Site> response) {
                    }

                    @Override
                    public void onError(Throwable error) {
                        handled.set(error);
                    }
                }).join());
        assertSame(thrown.getCause(), handled.get());
        return assertInstanceOf(WikiJsException.class, thrown.getCause());
    }

    private WikiJsException answer(int status, String body) {
        this.status = status;
        this.body = body;
        return failureOf(client);
    }

    /** Complete without a default, which only compiles because the exceptions are sealed. */
    private static String name(WikiJsException exception) {
        return switch (exception) {
            case WikiJsBadRequestException _ -> "BadRequest";
            case WikiJsUnauthorizedException _ -> "Unauthorized";
            case WikiJsForbiddenException _ -> "Forbidden";
            case WikiJsNotFoundException _ -> "NotFound";
            case WikiJsConflictException _ -> "Conflict";
            case WikiJsLockedException _ -> "Locked";
            case WikiJsRateLimitException _ -> "RateLimit";
            case WikiJsServerException _ -> "Server";
            case WikiJsUnexpectedStatusException _ -> "UnexpectedStatus";
            case WikiJsConnectionException _ -> "Connection";
            case WikiJsInvalidResponseException _ -> "InvalidResponse";
        };
    }

    @ParameterizedTest
    @CsvSource({
            "302, UnexpectedStatus", "400, BadRequest", "401, Unauthorized", "403, Forbidden", "404, NotFound",
            "405, BadRequest", "409, Conflict", "413, BadRequest", "415, BadRequest", "422, BadRequest", "423, Locked",
            "429, RateLimit", "500, Server", "502, Server", "503, Server", "504, Server"})
    void everyStatusHasItsException(int status, String expected) {
        var exception = assertInstanceOf(WikiJsApiException.class, answer(status,
                "{\"ok\":false,\"error\":\"someError\",\"statusCode\":" + status + ",\"message\":\"Some message.\"}"));
        assertEquals(expected, name(exception));
        assertEquals(status, exception.statusCode());
        assertEquals("someError", exception.error());
        assertEquals("Some message.", exception.serverMessage());
        assertEquals("GET /_api/sites answered HTTP " + status + ": Some message.", exception.getMessage());
    }

    @ParameterizedTest
    @CsvSource({
            "userCreateDuplicateEmail, Conflict", "userUpdateDuplicateEmail, Conflict",
            "siteCreateDuplicateHostname, Conflict", "siteUpdateDuplicateCatchAll, Conflict",
            "groupUpdateDuplicateRuleId, BadRequest", "lifecycleDuplicateAction, BadRequest",
            "pageLocaleRelationDuplicate, BadRequest"})
    void duplicatesAnsweredWith400AreConflicts(String error, String expected) {
        assertEquals(expected, name(answer(400, "{\"error\":\"" + error + "\",\"message\":\"x\"}")));
    }

    /** Replays what scripts/CaptureErrors.java got from a real Wiki.js. */
    @Test
    void understandsEveryCapturedError() {
        JsonNode errors = new JsonMapper().readTree(Path.of("../scripts/errors.json").toFile()).path("errors");
        assertFalse(errors.isEmpty());
        for (JsonNode error : errors) {
            int status = error.path("status").asInt();
            var exception = assertInstanceOf(WikiJsApiException.class, answer(status, error.path("body").toString()));
            assertEquals(status, exception.statusCode());
            assertEquals(error.path("body").path("error").asString(), exception.error());
            assertEquals(error.path("body").path("message").asString(), exception.serverMessage());
        }
    }

    @Test
    void readsRetryAfter() {
        headers = Map.of("Retry-After", "900");
        assertEquals(Duration.ofMinutes(15), ((WikiJsRateLimitException) answer(429, "{}")).retryAfter());
        headers = Map.of("Retry-After", "Fri, 18 Dec 2026 12:00:00 GMT");
        assertNull(((WikiJsRateLimitException) answer(429, "{}")).retryAfter());
    }

    @Test
    void copesWithAnswersOfAProxy() {
        var html = (WikiJsServerException) answer(502, "<html>Bad gateway</html>");
        assertNull(html.error());
        assertEquals("<html>Bad gateway</html>", html.serverMessage());
        assertEquals("", ((WikiJsServerException) answer(504, "")).serverMessage());

        headers = Map.of("Location", "https://login.example.com");
        assertEquals("redirects to https://login.example.com",
                ((WikiJsUnexpectedStatusException) answer(302, "")).serverMessage());
    }

    @Test
    void reportsAnAnswerThatIsNotJson() {
        var exception = assertInstanceOf(WikiJsInvalidResponseException.class, answer(200, "<html>Log in</html>"));
        assertEquals("<html>Log in</html>", exception.responseBody());
        assertInstanceOf(WikiJsInvalidResponseException.class, answer(200, "{\"not\":\"a list\"}"));
    }

    @Test
    void reportsAnUnreachableWiki() throws IOException {
        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }
        try (WikiJsClient unreachable = client(unusedPort)) {
            assertFalse(assertInstanceOf(WikiJsConnectionException.class, failureOf(unreachable)).isTimeout());
            var raw = assertThrows(CompletionException.class,
                    () -> unreachable.send("GET", "/", null, null).join());
            assertInstanceOf(WikiJsConnectionException.class, raw.getCause());
        }
    }

    @Test
    void recognizesTimeouts() {
        assertTrue(new WikiJsConnectionException("GET /", new TimeoutException()).isTimeout());
    }

    @Test
    void rawRequestsReturnTheErrorResponse() {
        status = 404;
        body = "{}";
        Response response = client.send("GET", "/", null, null).join();
        assertEquals(404, response.getStatusCode());
    }
}
