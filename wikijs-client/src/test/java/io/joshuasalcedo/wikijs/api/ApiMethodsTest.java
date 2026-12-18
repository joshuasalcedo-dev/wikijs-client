package io.joshuasalcedo.wikijs.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Calls every generated method against a server that behaves as the OpenAPI spec says: the request has to carry every
 * argument to the right place, and the typed result has to keep everything in the response.
 */
class ApiMethodsTest {

    private static final JsonMapper JSON = JsonMapper.builder()
            .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(NON_NULL)).build();
    private static final Path SOURCES = Path.of("src/main/java/io/joshuasalcedo/wikijs/api");
    /** Needs escaping in a path, a query, and JSON. */
    private static final String TEXT = "a b/ü?&+%\"";
    private static final byte[] UPLOAD = {0, 1, 2, (byte) 255};

    private record Operation(String method, String path, JsonNode spec) {
    }

    private static JsonNode spec;
    private static HttpServer server;
    private static WikiJsClient client;

    /** The operation being called. The server fails the test through {@link #problems}. */
    private static volatile Operation operation;
    private static volatile JsonNode expectedResponse;
    private static final List<String> problems = new ArrayList<>();

    @BeforeAll
    static void start() throws IOException {
        spec = JSON.readTree(Path.of("../scripts/openapi.json").toFile());
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", ApiMethodsTest::answer);
        server.start();
        client = WikiJsClient.create(
                new ClientConfiguration("http://localhost:" + server.getAddress().getPort(), "token"));
    }

    @AfterAll
    static void stop() throws IOException {
        client.close();
        server.stop(0);
    }

    @TestFactory
    List<DynamicTest> everyMethod() throws Exception {
        List<DynamicTest> tests = new ArrayList<>();
        WikiJsApi api = new WikiJsApi(client);
        for (Method accessor : publicMethods(WikiJsApi.class)) {
            Object group = accessor.invoke(api);
            String source = Files.readString(SOURCES.resolve(group.getClass().getSimpleName() + ".java"));
            for (Method method : publicMethods(group.getClass())) {
                tests.add(DynamicTest.dynamicTest(accessor.getName() + "." + method.getName(),
                        () -> call(group, method, source)));
            }
        }
        return tests;
    }

    @Test
    void everyOperationHasAMethod() throws Exception {
        int operations = 0;
        for (JsonNode path : spec.path("paths")) {
            operations += path.size();
        }
        int methods = 0;
        for (Method accessor : publicMethods(WikiJsApi.class)) {
            methods += publicMethods(accessor.getReturnType()).size();
        }
        assertEquals(operations, methods);
    }

    private static List<Method> publicMethods(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()) && !method.isSynthetic()).toList();
    }

    private static void call(Object group, Method method, String source) throws Exception {
        // The names of the parameters and the operation are only in the source.
        Matcher declaration = Pattern.compile(" " + method.getName()
                + "\\(\\s*([^)]*)\\)[^;]*?ApiRequest\\.of\\(\"(\\w+)\", \"([^\"]+)\"").matcher(source);
        assertTrue(declaration.find(), "declaration");
        String verb = declaration.group(2).toLowerCase();
        String path = declaration.group(3);
        operation = new Operation(verb, path, spec.path("paths").path(path).path(verb));
        assertTrue(operation.spec.isObject(), "in the spec");
        expectedResponse = null;
        problems.clear();

        String[] names = declaration.group(1).split(",\\s*\\n\\s*");
        Parameter[] parameters = method.getParameters();
        Object[] arguments = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            String name = names[i].strip();
            arguments[i] = argument(parameters[i], name.substring(name.lastIndexOf(' ') + 1));
        }
        Object result = ((CompletableFuture<?>) method.invoke(group, arguments)).get(10, TimeUnit.SECONDS);

        assertEquals(List.of(), problems);
        if (expectedResponse != null && !(result instanceof byte[])) {
            assertEquals(expectedResponse, JSON.readTree(JSON.writeValueAsString(result)));
        }
    }

    private static Object argument(Parameter parameter, String name) {
        if (parameter.getType() == Upload.class) {
            return Upload.of(UPLOAD, "application/octet-stream");
        }
        if (parameter.getType() == ResponseHandler.class) {
            return null;
        }
        JsonNode value = null;
        if (name.equals("body")) {
            value = sample(operation.spec.path("requestBody").path("content").iterator().next().path("schema"));
        } else if (name.equals("options")) {
            ObjectNode options = JsonNodeFactory.instance.objectNode();
            for (JsonNode candidate : operation.spec.path("parameters")) {
                if (candidate.path("in").asString().equals("query") && !candidate.path("required").asBoolean(false)) {
                    options.set(candidate.path("name").asString(), sample(candidate.path("schema")));
                }
            }
            value = options;
        } else if (parameter.getType() == Map.class) {
            return Map.of("client_id", TEXT);
        } else {
            for (JsonNode candidate : operation.spec.path("parameters")) {
                if (candidate.path("name").asString().equals(name)) {
                    value = sample(candidate.path("schema"));
                }
            }
        }
        if (value == null) {
            throw new IllegalStateException("The spec has no parameter " + name);
        }
        return JSON.readValue(JSON.writeValueAsString(value), JSON.constructType(parameter.getParameterizedType()));
    }

    // ---- Server ----

    private static void answer(HttpExchange exchange) throws IOException {
        try (exchange) {
            byte[] body = exchange.getRequestBody().readAllBytes();
            try {
                checkPath(exchange);
                checkQuery(exchange);
                checkBody(exchange, body);
                check("authorization", "Bearer token", exchange.getRequestHeaders().getFirst("Authorization"));
            } catch (RuntimeException e) {
                problems.add(e.toString());
            }
            respond(exchange);
        }
    }

    private static void check(String what, Object expected, Object actual) {
        if (!expected.equals(actual)) {
            problems.add(what + ": expected " + expected + " but got " + actual);
        }
    }

    private static void checkPath(HttpExchange exchange) {
        check("method", operation.method.toUpperCase(), exchange.getRequestMethod());
        StringBuilder expected = new StringBuilder();
        for (String part : operation.path.substring(1).split("/")) {
            expected.append('/').append(part.startsWith("{")
                    ? text(parameter(part.substring(1, part.length() - 1)).path("schema")) : part);
        }
        String[] actual = exchange.getRequestURI().getRawPath().substring(1).split("/");
        check("path", expected.toString(), "/" + String.join("/", Arrays.stream(actual)
                .map(part -> URLDecoder.decode(part, StandardCharsets.UTF_8)).toList()));
        check("path parts", operation.path.substring(1).split("/").length, actual.length);
    }

    private static JsonNode parameter(String name) {
        for (JsonNode parameter : operation.spec.path("parameters")) {
            if (parameter.path("name").asString().equals(name)) {
                return parameter;
            }
        }
        throw new IllegalStateException("The spec has no parameter " + name);
    }

    private static void checkQuery(HttpExchange exchange) {
        Map<String, String> actual = new TreeMap<>();
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null) {
            for (String part : query.split("&")) {
                String[] pair = part.split("=", 2);
                actual.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
            }
        }
        Map<String, String> expected = new TreeMap<>();
        for (JsonNode parameter : operation.spec.path("parameters")) {
            if (!parameter.path("schema").isObject()) {
                return; // The spec describes the query of this operation wrongly, so the method takes a Map.
            }
            if (parameter.path("in").asString().equals("query")) {
                expected.put(parameter.path("name").asString(), text(parameter.path("schema")));
            }
        }
        if (operation.path.equals("/_api/oauth/authorize") && operation.method.equals("get")) {
            expected = Map.of("client_id", TEXT);
        }
        check("query", expected, actual);
    }

    private static String text(JsonNode schema) {
        JsonNode value = sample(schema);
        return value.isArray() ? value.get(0).asString() : value.asString();
    }

    private static void checkBody(HttpExchange exchange, byte[] body) {
        JsonNode content = operation.spec.path("requestBody").path("content");
        String type = String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type"));
        if (content.has("application/json")) {
            check("content type", true, type.startsWith("application/json"));
            check("body", sample(content.path("application/json").path("schema")), JSON.readTree(body));
        } else if (content.has("application/x-www-form-urlencoded")) {
            check("content type", true, type.startsWith("application/x-www-form-urlencoded"));
            var names = new TreeSet<String>();
            for (String part : new String(body, StandardCharsets.UTF_8).split("&")) {
                names.add(part.split("=")[0]);
            }
            check("form", new TreeSet<>(sample(content.iterator().next().path("schema")).propertyNames()), names);
        } else if (body.length > 0) {
            check("content type", "application/octet-stream", type);
            assertArrayEquals(UPLOAD, body);
        }
    }

    /** Answers with the first response in the spec. */
    private static void respond(HttpExchange exchange) throws IOException {
        Map.Entry<String, JsonNode> response = operation.spec.path("responses").properties().iterator().next();
        int status = Integer.parseInt(response.getKey());
        JsonNode content = response.getValue().path("content");
        byte[] body = {};
        if (status != 204 && status < 300) {
            if (content.has("application/json")) {
                expectedResponse = sample(content.path("application/json").path("schema"));
                body = JSON.writeValueAsBytes(expectedResponse);
            } else if (content.isMissingNode()) {
                expectedResponse = JSON.readTree("{\"free\":[1]}");
                body = JSON.writeValueAsBytes(expectedResponse);
            } else {
                body = "{\"line\":1}\n{\"line\":2}".getBytes(StandardCharsets.UTF_8);
            }
        }
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        exchange.getResponseBody().write(body);
    }

    // ---- Sample values ----

    /** A value with everything the schema allows. */
    private static JsonNode sample(JsonNode schema) {
        JsonNodeFactory factory = JsonNodeFactory.instance;
        if (schema.has("$ref")) {
            return sample(spec.at(schema.path("$ref").asString().substring(1)));
        }
        if (schema.has("allOf") || schema.has("oneOf") && !schema.has("type")) {
            ObjectNode result = factory.objectNode();
            for (JsonNode part : schema.path(schema.has("allOf") ? "allOf" : "oneOf")) {
                if (part.has("$ref") || part.has("properties")) {
                    result.setAll((ObjectNode) sample(part));
                }
            }
            return result;
        }
        if (schema.has("anyOf") && !schema.has("type")) {
            for (JsonNode choice : schema.path("anyOf")) {
                if (!choice.path("type").asString("").equals("null")) {
                    return sample(choice);
                }
            }
        }
        for (JsonNode value : schema.path("enum")) {
            if (!value.isNull()) {
                return value;
            }
        }
        return switch (type(schema.path("type"))) {
            case "string" -> factory.stringNode(switch (schema.path("format").asString("")) {
                case "uuid" -> "123e4567-e89b-12d3-a456-426614174000";
                case "date-time" -> "2026-01-02T03:04:05.678Z";
                default -> TEXT;
            });
            case "integer" -> factory.numberNode(9_000_000_000L); // More than an int.
            case "number" -> factory.numberNode(1.5);
            case "boolean" -> factory.booleanNode(true);
            case "array" -> {
                ArrayNode result = factory.arrayNode();
                yield result.add(schema.has("items") ? sample(schema.path("items")) : factory.stringNode("x"));
            }
            case "object" -> {
                ObjectNode result = factory.objectNode();
                schema.path("properties").properties().forEach(
                        property -> result.set(property.getKey(), sample(property.getValue())));
                if (result.isEmpty()) {
                    JsonNode additional = schema.path("additionalProperties");
                    result.set("any", additional.isObject() ? sample(additional) : factory.stringNode("x"));
                }
                yield result;
            }
            default -> factory.stringNode("untyped");
        };
    }

    private static String type(JsonNode type) {
        if (type.isString()) {
            return type.asString();
        }
        for (JsonNode choice : type) {
            if (!choice.asString().equals("null")) {
                return choice.asString();
            }
        }
        return "";
    }
}
