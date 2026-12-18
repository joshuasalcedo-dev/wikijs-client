package io.joshuasalcedo.wikijs.test;

import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * A new Wiki.js that is ready for tests: its API is turned on, and it has a token of each kind.
 *
 * @param url       address of the wiki
 * @param apiKey    API key of the administrators, for the administration area
 * @param userToken personal access token of the administrator with every scope, for anything that acts as a user,
 *                  such as saving pages
 */
public record TestWiki(String url, String apiKey, String userToken) {

    private static final JsonMapper JSON = new JsonMapper();

    /**
     * Signs in and sets up the wiki. Only for a throwaway wiki: it turns on the API and creates tokens.
     *
     * @param email    the ADMIN_EMAIL the wiki was started with
     * @param password the ADMIN_PASS the wiki was started with
     */
    public static TestWiki prepare(String url, String email, String password) {
        // With a session, because the client only has tokens and the first one cannot be made with a token.
        try (HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            Session session = new Session(http, url + "/_api");
            String site = "/sites/" + session.send("GET", "/sites/current", null).path("id").asString();
            String strategy = session.send("GET", site + "/auth/strategies", null).path(0).path("id").asString();
            session.send("PUT", site + "/auth/login",
                    Map.of("strategyId", strategy, "username", email, "password", password));
            session.send("PUT", "/system/api", Map.of("isEnabled", true));

            ArrayNode administrators = JSON.createArrayNode();
            for (JsonNode group : session.send("GET", "/groups", null)) {
                if (group.path("name").asString().equals("Administrators")) {
                    administrators.add(group.path("id"));
                }
            }
            String apiKey = session.send("POST", "/api-keys",
                    Map.of("name", "test", "expiration", "7d", "groups", administrators)).path("key").asString();
            JsonNode scopes = session.send("GET", "/json", null)
                    .at("/components/schemas").valueStream()
                    .filter(schema -> schema.path("title").asString("").equals("PersonalTokenScope"))
                    .findFirst().orElseThrow().path("enum");
            String userToken = session.send("POST", "/users/profile/tokens",
                    Map.of("name", "test", "expiration", "7d", "scopes", scopes)).path("token").asString();
            return new TestWiki(url, apiKey, userToken);
        }
    }

    /** Configuration of a client that acts as the administrator's user. */
    public ClientConfiguration asUser() {
        return new ClientConfiguration(url, userToken);
    }

    /** Configuration of a client that may use the administration area, but is not a user. */
    public ClientConfiguration asAdministrator() {
        return new ClientConfiguration(url, apiKey);
    }

    private static final class Session {
        private final HttpClient http;
        private final String url;
        private String cookie = "";

        Session(HttpClient http, String url) {
            this.http = http;
            this.url = url;
        }

        JsonNode send(String method, String path, Object body) {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url + path))
                    .timeout(Duration.ofSeconds(30)).header("Cookie", cookie)
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
            if (body != null) {
                request.header("Content-Type", "application/json");
            }
            HttpResponse<String> response;
            try {
                response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            } catch (IOException e) {
                throw new IllegalStateException(method + " " + path + " got no answer", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
            if (response.statusCode() >= 300) {
                throw new IllegalStateException(
                        method + " " + path + " answered HTTP " + response.statusCode() + ": " + response.body());
            }
            List<String> cookies = response.headers().allValues("set-cookie");
            if (!cookies.isEmpty()) {
                cookie = cookies.getFirst().split(";")[0];
            }
            return JSON.readTree(response.body());
        }
    }
}
