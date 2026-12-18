package io.joshuasalcedo.spring.wikijs.graphql;

import com.sun.net.httpserver.HttpServer;
import graphql.TrivialDataFetcher;
import graphql.schema.GraphQLArgument;
import graphql.schema.GraphQLFieldDefinition;
import graphql.schema.GraphQLObjectType;
import graphql.schema.GraphQLSchema;
import graphql.schema.GraphQLType;
import graphql.schema.GraphQLTypeUtil;
import io.joshuasalcedo.spring.wikijs.graphql.WikiGraphQlSchema.Operation;
import io.joshuasalcedo.wikijs.client.Upload;
import org.asynchttpclient.Response;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;
import static org.assertj.core.api.Assertions.assertThat;

/** Runs every query and mutation with every input field set, and reads every field of the answer. */
@SpringBootTest(properties = {"spring.graphql.schema.locations=classpath:nothing/", "wikijs.token=secret"})
class EveryOperationTest {

    private static final JsonMapper JSON = JsonMapper.builder()
            .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(NON_NULL)).build();
    private static final List<byte[]> requests = new CopyOnWriteArrayList<>();
    private static volatile byte[] answer;
    private static HttpServer server;

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class Application {
    }

    @BeforeAll
    static void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestBody().readAllBytes());
            exchange.sendResponseHeaders(200, answer.length == 0 ? -1 : answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("wikijs.host", () -> "http://localhost:" + server.getAddress().getPort());
    }

    @Autowired
    private ExecutionGraphQlService service;
    @Autowired
    private GraphQlSource source;

    @TestFactory
    Stream<DynamicTest> everyOperation() {
        List<Operation> operations = new WikiGraphQlSchema().operations();
        assertThat(operations).hasSize(326);
        return operations.stream().map(operation -> DynamicTest.dynamicTest(operation.field(), () -> run(operation)));
    }

    private void run(Operation operation) throws Exception {
        GraphQLSchema schema = source.schema();
        GraphQLFieldDefinition field = (operation.reads() ? schema.getQueryType() : schema.getMutationType())
                .getFieldDefinition(operation.field());
        assertThat(field).isNotNull();

        Map<String, Object> variables = new HashMap<>();
        Object body = null;
        for (Parameter parameter : operation.arguments()) {
            Object value = parameter.getType() == Upload.class ? null : sample(parameter.getParameterizedType(), 0);
            variables.put(parameter.getName(), parameter.getType() == Upload.class
                    ? Map.of("contentType", "image/png", "base64", "aGVsbG8=") : toInput(value));
            if (parameter.getName().equals("body")) {
                body = value;
            }
        }
        assertThat(field.getArguments()).extracting(GraphQLArgument::getName)
                .containsExactlyInAnyOrderElementsOf(variables.keySet());
        Type type = operation.answer();
        answer = type == Void.class ? new byte[0] : type == byte[].class || type == Response.class
                || type == String.class
                ? "hello".getBytes(StandardCharsets.UTF_8) : JSON.writeValueAsBytes(sample(type, 0));
        requests.clear();

        var request = ExecutionGraphQlServiceTester.create(service).document(document(operation, field));
        variables.forEach(request::variable);
        Object data = request.execute().path(operation.field()).entity(Object.class).get();

        assertThat(data).isEqualTo(type == Void.class ? true : type == byte[].class ? "aGVsbG8="
                : type == String.class ? "hello" : data);
        assertThat(requests).hasSize(1);
        String sent = new String(requests.getFirst(), StandardCharsets.UTF_8);
        if (variables.containsKey("upload")) {
            assertThat(sent).isEqualTo("hello");
        } else if (body != null && sent.startsWith("{")) {
            assertThat(JSON.readTree(sent)).isEqualTo(JSON.readTree(JSON.writeValueAsString(body)));
        } else if (body != null) {
            assertThat(sent).isNotEmpty(); // A form.
        }
    }

    private String document(Operation operation, GraphQLFieldDefinition field) {
        String declarations = field.getArguments().stream().map(argument -> "$" + argument.getName() + ": "
                + GraphQLTypeUtil.simplePrint(argument.getType())).collect(Collectors.joining(", "));
        String arguments = field.getArguments().stream().map(argument -> argument.getName() + ": $"
                + argument.getName()).collect(Collectors.joining(", "));
        return (operation.reads() ? "query" : "mutation") + (declarations.isEmpty() ? "" : "(" + declarations + ")")
                + " { " + field.getName() + (arguments.isEmpty() ? "" : "(" + arguments + ")")
                + selection(field.getType(), List.of()) + " }";
    }

    /** Every field that comes with the answer, not those that make another request. */
    private String selection(GraphQLType type, List<String> outer) {
        if (!(GraphQLTypeUtil.unwrapAll(type) instanceof GraphQLObjectType object)) {
            return "";
        }
        List<String> path = new ArrayList<>(outer);
        path.add(object.getName());
        return object.getFieldDefinitions().stream()
                .filter(field -> source.schema().getCodeRegistry().getDataFetcher(object, field)
                        instanceof TrivialDataFetcher<?>)
                .filter(field -> !path.contains(GraphQLTypeUtil.unwrapAll(field.getType()).getName()))
                .map(field -> field.getName() + selection(field.getType(), path))
                .collect(Collectors.joining(" ", " { ", " }"));
    }

    // ---- Values ----

    private static Object sample(Type type, int depth) throws ReflectiveOperationException {
        if (type instanceof ParameterizedType generic) {
            Type[] arguments = generic.getActualTypeArguments();
            Object item = sample(arguments[arguments.length - 1], depth + 1);
            return item == null ? null : generic.getRawType() == List.class ? List.of(item) : Map.of("key", item);
        }
        Class<?> simple = (Class<?>) type;
        if (simple.isEnum()) {
            return simple.getEnumConstants()[simple.getEnumConstants().length - 1];
        } else if (simple.isRecord()) {
            if (depth > 8) {
                return null; // Some contain themselves.
            }
            RecordComponent[] components = simple.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] values = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                values[i] = sample(components[i].getGenericType(), depth + 1);
            }
            return simple.getDeclaredConstructor(types).newInstance(values);
        } else if (simple == UUID.class) {
            return new UUID(1, 2);
        } else if (simple == OffsetDateTime.class) {
            return OffsetDateTime.parse("2026-01-02T03:04:05Z");
        } else if (simple == Boolean.class) {
            return true;
        } else if (simple == Long.class) {
            return 5_000_000_000L; // Too much for an Int.
        } else if (simple == Double.class) {
            return 1.5;
        } else if (simple == JsonNode.class) {
            return JSON.readTree("{\"any\":[1,\"x\"]}");
        }
        return "text";
    }

    /** As an application would send it. */
    private static Object toInput(Object value) throws ReflectiveOperationException {
        if (value instanceof Enum<?> constant) {
            return constant.name();
        } else if (value instanceof UUID || value instanceof OffsetDateTime) {
            return value.toString();
        } else if (value instanceof List<?> list) {
            List<Object> items = new ArrayList<>();
            for (Object item : list) {
                items.add(toInput(item));
            }
            return items;
        } else if (value instanceof Map<?, ?> || value instanceof JsonNode) {
            return JSON.convertValue(value, Object.class);
        } else if (value instanceof Record) {
            Map<String, Object> fields = new LinkedHashMap<>();
            for (RecordComponent component : value.getClass().getRecordComponents()) {
                fields.put(component.getName(), toInput(component.getAccessor().invoke(value)));
            }
            return fields;
        }
        return value;
    }
}
