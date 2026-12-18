import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/**
 * Sends invalid requests to every operation of Wiki.js and saves the distinct errors it answers with to
 * scripts/errors.json, because the OpenAPI spec leaves them out. Also lists the errors in the source code of Wiki.js
 * that this did not trigger, most of which need a certain state. Needs a JDK and Docker; run it from the project root:
 *
 *   java scripts/CaptureErrors.java 3.10.1
 *
 * It only ever talks to a Wiki.js that it starts in a throwaway container.
 */
class CaptureErrors {

    private static final Path OUTPUT = Path.of("scripts/errors.json");
    private static final int PARALLEL = 6;
    private static final int TIMEOUT_SECONDS = 20;
    private static final String UNKNOWN_ID = "00000000-0000-4000-8000-000000000000";
    private static final Pattern PARAMETER = Pattern.compile("\\{(\\w+)}");
    private static final Pattern SECRET = Pattern.compile("\"(?:key|token)\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern NAMED_ERROR = Pattern.compile("new CustomError\\(\\s*'(\\w+)'");
    private static final Pattern ERROR_CODE = Pattern.compile("['\"](ERR_[A-Z_]+)['\"]");
    /** Ids and times, which differ in every run. */
    private static final Pattern VOLATILE = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}|\\d{4}-\\d\\d-\\d\\dT[\\d:.]+Z");

    private record Call(String kind, String method, String path, String token, String contentType, String body) {
    }

    /** Without an answer, the status is 0 and the body says why. */
    private record Answer(Call call, int status, String contentType, String retryAfter, String body) {
    }

    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
    private final ConcurrentLinkedQueue<Answer> answers = new ConcurrentLinkedQueue<>();
    private final String url;
    private final Json spec;
    private String siteId;
    private String strategyId;
    private String apiKey;
    private String limitedToken;
    /** Has every scope. Some operations refuse API keys, because those do not belong to a user. */
    private String userToken;

    private CaptureErrors(WikiContainer wiki) {
        this.url = wiki.url();
        this.spec = Json.parse(wiki.spec());
    }

    static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Usage: java scripts/CaptureErrors.java <Wiki.js version>");
            System.exit(2);
        }
        try (WikiContainer wiki = WikiContainer.start(args[0])) {
            CaptureErrors capture = new CaptureErrors(wiki);
            capture.signIn();
            // Access first: those calls change nothing, while a call with the API key might.
            capture.sendAll(capture.accessCalls());
            capture.sendAll(capture.invalidCalls());
            capture.sendSpecialCases();
            capture.report(args[0], wiki.source());
        }
    }

    // ---- Setup ----

    private void signIn() throws Exception {
        siteId = text(get("/_api/sites/current", null).path("id"));
        strategyId = text(get("/_api/sites/" + siteId + "/auth/strategies", null).path(0).path("id"));
        HttpResponse<String> login = http.send(HttpRequest.newBuilder(uri("/_api/sites/" + siteId + "/auth/login"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(login(WikiContainer.ADMIN_PASSWORD))).build(),
                HttpResponse.BodyHandlers.ofString());
        String cookie = login.headers().firstValue("set-cookie").orElseThrow(
                () -> new IllegalStateException("Login failed: " + login.body())).split(";")[0];

        String administrators = "";
        for (Json group : get("/_api/groups", cookie)) {
            if (text(group.path("name")).equals("Administrators")) {
                administrators = text(group.path("id"));
            }
        }
        apiKey = createSecret(cookie, "/_api/api-keys",
                "{\"name\":\"errors\",\"expiration\":\"7d\",\"groups\":[\"" + administrators + "\"]}");
        limitedToken = createPersonalToken(cookie, "[\"glossary:read\"]");
        String tokenPath = "/paths/~1_api~1users~1profile~1tokens/post/requestBody/content/application~1json/schema";
        userToken = createPersonalToken(cookie,
                flatten(spec.at(tokenPath + "/properties/scopes/items")).path("enum").toString());

        // A new Wiki.js has its API turned off.
        send(new Call("API turned off", "GET", "/_api/sites", apiKey, null, null));
        HttpResponse<String> enabled = http.send(HttpRequest.newBuilder(uri("/_api/system/api"))
                .header("Cookie", cookie).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"isEnabled\":true}")).build(),
                HttpResponse.BodyHandlers.ofString());
        if (enabled.statusCode() != 200) {
            throw new IllegalStateException("Could not turn on the API: " + enabled.body());
        }
    }

    private Json get(String path, String cookie) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path));
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException(path + " answered " + response.statusCode() + ": " + response.body());
        }
        return Json.parse(response.body());
    }

    private String createPersonalToken(String cookie, String scopes) throws Exception {
        return createSecret(cookie, "/_api/users/profile/tokens",
                "{\"name\":\"errors\",\"expiration\":\"7d\",\"scopes\":" + scopes + "}");
    }

    private String createSecret(String cookie, String path, String body) throws Exception {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(uri(path)).header("Cookie", cookie)
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
        var secret = SECRET.matcher(response.body());
        if (response.statusCode() >= 300 || !secret.find()) {
            throw new IllegalStateException(path + " answered " + response.statusCode() + ": " + response.body());
        }
        return secret.group(1);
    }

    private String login(String password) {
        return "{\"strategyId\":\"" + strategyId + "\",\"username\":\"" + WikiContainer.ADMIN_EMAIL
                + "\",\"password\":\"" + password + "\"}";
    }

    // ---- Calls ----

    private interface OperationVisitor {
        void visit(String method, String path, Json operation);
    }

    private void forEachOperation(OperationVisitor visitor) {
        spec.path("paths").properties().forEach(path -> path.getValue().properties().forEach(entry ->
                visitor.visit(entry.getKey().toUpperCase(Locale.ROOT), path.getKey(), entry.getValue())));
    }

    private List<Call> accessCalls() {
        List<Call> calls = new ArrayList<>();
        forEachOperation((method, path, operation) -> {
            Json schema = jsonBody(operation);
            String type = schema.isMissingNode() ? null : "application/json";
            String body = schema.isMissingNode() ? null : sample(schema, 0).toString();
            String target = fill(path);
            calls.add(new Call("no token", method, target, null, type, body));
            calls.add(new Call("invalid token", method, target, "not-a-token", type, body));
            calls.add(new Call("token without the scope", method, target, limitedToken, type, body));
        });
        return calls;
    }

    private List<Call> invalidCalls() {
        List<Call> calls = new ArrayList<>();
        forEachOperation((method, path, operation) -> {
            Json schema = jsonBody(operation);
            boolean hasBody = !schema.isMissingNode();
            String type = hasBody ? "application/json" : null;
            String valid = hasBody ? sample(schema, 0).toString() : null;
            String target = fill(path);

            if (path.contains("{")) {
                calls.add(new Call("malformed id", method, PARAMETER.matcher(path).replaceAll("not-an-id"),
                        apiKey, type, valid));
                // With only a site in the path, the site itself has to be the unknown one.
                String unknown = target.contains(UNKNOWN_ID) ? target : target.replace(siteId, UNKNOWN_ID);
                calls.add(new Call("unknown id", method, unknown, apiKey, type, valid));
                calls.add(new Call("unknown id", method, unknown, userToken, type, valid));
            }
            for (Json parameter : operation.path("parameters")) {
                String kind = text(parameter.path("schema").path("type"));
                if (text(parameter.path("in")).equals("query") && !kind.equals("string") && !kind.isEmpty()) {
                    calls.add(new Call("invalid query", method,
                            target + "?" + text(parameter.path("name")) + "=%7Bx", apiKey, type, valid));
                    break;
                }
            }
            if (hasBody) {
                calls.add(new Call("malformed JSON", method, target, apiKey, type, "{\"a\":"));
                calls.add(new Call("body is a list", method, target, apiKey, type, "[]"));
                calls.add(new Call("wrong content type", method, target, apiKey, "text/xml", "<a/>"));
                if (!flatten(schema).path("required").isEmpty()) {
                    calls.add(new Call("missing fields", method, target, apiKey, type, "{}"));
                }
                Json wrong = Json.object();
                flatten(schema).path("properties").properties().forEach(
                        property -> wrong.set(property.getKey(), Json.parse("{\"wrong\": [true]}")));
                if (!wrong.isEmpty()) {
                    calls.add(new Call("wrong types", method, target, apiKey, type, wrong.toString()));
                }
            }
        });
        return calls;
    }

    /** Errors that need a certain state, one after the other. */
    private void sendSpecialCases() {
        String site = "/_api/sites/" + siteId;
        String page = "{\"path\":\"errors\",\"title\":\"Errors\",\"editor\":\"markdown\",\"content\":\"x\","
                + "\"locale\":\"en\"}";
        String user = "{\"name\":\"Errors\",\"email\":\"errors@example.com\",\"password\":\"A-long-Passw0rd\"}";
        for (String kind : List.of("setup", "duplicate")) {
            sendPage(kind, site, page);
            sendJson(kind, "POST", "/_api/users", user);
            sendJson(kind, "POST", "/_api/groups", "{\"name\":\"Errors\"}");
            sendJson(kind, "POST", "/_api/sites", "{\"hostname\":\"errors.example.com\",\"title\":\"Errors\"}");
        }
        sendPage("unusable value", site, page.replace("\"errors\"", "\"../a b?#\""));
        sendPage("unusable value", site, page.replace("markdown", "no-such-editor"));
        sendPage("unusable value", site, page.replace("\"en\"", "\"xx\""));
        sendPage("too large", site, page.replace("\"x\"", "\"" + "x".repeat(30_000_000) + "\""));
        send(new Call("no such route", "GET", "/_api/no-such-route", apiKey, null, null));
        send(new Call("no such method", "DELETE", "/_api/json", apiKey, null, null));
        for (int i = 0; i < 30; i++) {
            send(new Call("repeated wrong password", "PUT", site + "/auth/login", null, "application/json",
                    login("wrong")));
        }
    }

    private void sendPage(String kind, String site, String body) {
        send(new Call(kind, "POST", site + "/pages", userToken, "application/json", body));
    }

    private void sendJson(String kind, String method, String path, String body) {
        send(new Call(kind, method, path, apiKey, "application/json", body));
    }

    /** The real site, and unknown ids for everything else, so that no call can hit something that exists. */
    private String fill(String path) {
        return PARAMETER.matcher(path).replaceAll(match -> match.group(1).equals("siteId") ? siteId : UNKNOWN_ID);
    }

    // ---- Request bodies ----

    private static Json jsonBody(Json operation) {
        return operation.path("requestBody").path("content").path("application/json").path("schema");
    }

    /** Follows references, merges allOf, and takes the first choice of oneOf and anyOf. */
    private Json flatten(Json schema) {
        while (schema.has("$ref")) {
            schema = spec.at(text(schema.path("$ref")).substring(1));
        }
        List<Json> parts = new ArrayList<>();
        schema.path("allOf").forEach(parts::add);
        for (String choice : List.of("oneOf", "anyOf")) {
            if (schema.has(choice)) {
                parts.add(schema.path(choice).path(0));
            }
        }
        if (parts.isEmpty()) {
            return schema;
        }
        Json result = schema.copy();
        Json own = Json.object();
        own.set("properties", schema.path("properties"));
        own.set("required", schema.path("required"));
        parts.add(own);
        Json properties = result.putObject("properties");
        Json required = result.putArray("required");
        for (Json part : parts) {
            Json flat = part == own ? own : flatten(part);
            flat.properties().stream().filter(entry -> !List.of("properties", "required").contains(entry.getKey()))
                    .forEach(entry -> result.set(entry.getKey(), entry.getValue()));
            flat.path("properties").properties().forEach(entry -> properties.set(entry.getKey(), entry.getValue()));
            flat.path("required").forEach(required::add);
        }
        return result;
    }

    /** A small value that satisfies most schemas, so that the request fails for the intended reason. */
    private Json sample(Json schema, int depth) {
        Json flat = flatten(schema);
        if (!flat.path("enum").isEmpty()) {
            return flat.path("enum").path(0);
        }
        String type = text(flat.path("type"));
        if (type.equals("object") || !flat.path("properties").isEmpty()) {
            Json result = Json.object();
            if (depth < 6) {
                flat.path("required").forEach(name -> result.set(text(name),
                        sample(flat.path("properties").path(text(name)), depth + 1)));
            }
            return result;
        }
        return switch (type) {
            case "array" -> {
                Json result = Json.object().putArray("items");
                if (flat.has("minItems") && depth < 6) {
                    result.add(sample(flat.path("items"), depth + 1));
                }
                yield result;
            }
            case "boolean" -> Json.parse("true");
            case "integer", "number" -> flat.has("minimum") ? flat.path("minimum") : Json.parse("1");
            default -> Json.parse('"' + switch (text(flat.path("format"))) {
                case "uuid" -> UNKNOWN_ID;
                case "email" -> "nobody@example.com";
                case "date-time" -> "2030-01-01T00:00:00.000Z";
                case "uri" -> "https://example.com";
                default -> "example1";
            } + '"');
        };
    }

    // ---- Sending ----

    private void sendAll(List<Call> calls) throws Exception {
        System.out.println("Sending " + calls.size() + " requests");
        try (ExecutorService executor = Executors.newFixedThreadPool(PARALLEL)) {
            List<Future<?>> pending = new ArrayList<>();
            calls.forEach(call -> pending.add(executor.submit(() -> send(call))));
            for (Future<?> future : pending) {
                future.get();
            }
        }
    }

    private void send(Call call) {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(call.path())).method(call.method(), call.body() == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(call.body()));
        if (call.token() != null) {
            request.header("Authorization", "Bearer " + call.token());
        }
        if (call.contentType() != null) {
            request.header("Content-Type", call.contentType());
        }
        var future = http.sendAsync(request.build(), HttpResponse.BodyHandlers.ofString());
        try {
            // Not the timeout of the request, which does not cover a body that never ends.
            HttpResponse<String> response = future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            answers.add(new Answer(call, response.statusCode(),
                    response.headers().firstValue("content-type").orElse("none"),
                    response.headers().firstValue("retry-after").orElse(null), response.body()));
        } catch (TimeoutException e) {
            future.cancel(true);
            answers.add(new Answer(call, 0, "none", null, "No complete answer in " + TIMEOUT_SECONDS + " seconds"));
        } catch (Exception e) {
            answers.add(new Answer(call, 0, "none", null, String.valueOf(e.getCause())));
        }
    }

    private URI uri(String path) {
        return URI.create(url + path);
    }

    // ---- Report ----

    private void report(String version, String source) throws Exception {
        Map<String, List<Answer>> groups = new TreeMap<>();
        Map<String, Integer> counts = new TreeMap<>();
        Map<String, TreeSet<String>> accepted = new TreeMap<>();
        for (Answer answer : answers) {
            String kind = answer.call().kind();
            counts.merge(String.format("%-26s%4d", kind, answer.status()), 1, Integer::sum);
            if (answer.status() >= 400 || answer.status() == 0) {
                groups.computeIfAbsent(answer.status() + " " + answer.contentType() + " " + stable(answer.body()),
                        _ -> new ArrayList<>()).add(answer);
            } else if (!kind.equals("setup")) {
                accepted.computeIfAbsent(kind, _ -> new TreeSet<>()).add(describe(answer.call()));
            }
        }

        Json result = Json.object().put("wikiVersion", version);
        Json errors = result.putArray("errors");
        groups.values().forEach(group -> {
            Answer first = group.getFirst();
            Json error = Json.object();
            error.set("status", Json.parse(String.valueOf(first.status())));
            error.put("contentType", first.contentType());
            if (first.retryAfter() != null) {
                error.put("retryAfter", first.retryAfter());
            }
            error.set("body", body(stable(first.body())));
            Json causes = error.putArray("causes");
            group.stream().map(answer -> answer.call().kind()).distinct().sorted().forEach(causes::add);
            Json requests = error.putArray("requests");
            group.stream().map(answer -> describe(answer.call())).distinct().sorted().forEach(requests::add);
            errors.add(error);
        });
        Json acceptedAnyway = result.putObject("acceptedAnyway");
        accepted.forEach((kind, calls) -> {
            Json list = acceptedAnyway.putArray(kind);
            calls.forEach(list::add);
        });
        Set<String> triggered = new TreeSet<>();
        groups.values().forEach(group -> {
            Json body = body(group.getFirst().body());
            triggered.add(text(body.path("error")));
            triggered.add(text(body.path("message")));
        });
        Set<String> known = errorsIn(source);
        Json notTriggered = result.putArray("notTriggered");
        List<String> missed = known.stream().filter(name -> !triggered.contains(name)).toList();
        missed.forEach(notTriggered::add);
        Files.writeString(OUTPUT, result + "\n");

        counts.forEach((name, count) -> System.out.println(name + "  x" + count));
        System.out.println("The source code names " + known.size() + " errors, of which "
                + missed.size() + " were not triggered");
        System.out.println(answers.size() + " requests, " + groups.size() + " distinct errors, saved to " + OUTPUT);
    }

    /** Names such as pageDuplicatePath, and codes such as ERR_LOGIN_FAILED, which come as the message. */
    private static Set<String> errorsIn(String source) {
        Set<String> names = new TreeSet<>();
        for (Pattern pattern : List.of(NAMED_ERROR, ERROR_CODE)) {
            pattern.matcher(source).results().forEach(match -> names.add(match.group(1)));
        }
        return names;
    }

    private static String stable(String body) {
        return VOLATILE.matcher(body).replaceAll("*");
    }

    private String describe(Call call) {
        return call.method() + " " + call.path().replace(siteId, "{siteId}").replace(UNKNOWN_ID, "{id}");
    }

    /** The parsed body, or its beginning as text if it is not JSON. */
    private static Json body(String text) {
        try {
            return Json.parse(text);
        } catch (RuntimeException e) {
            return Json.object().put("text", text.substring(0, Math.min(500, text.length()))).path("text");
        }
    }

    private static String text(Json node) {
        return node.isString() ? node.asString() : "";
    }
}
