package io.joshuasalcedo.spring.wikijs.graphql;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import org.asynchttpclient.Response;
import tools.jackson.databind.JsonNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Makes a GraphQL schema of the classes of the client: every method of {@link WikiJsApi} is a query or, if it changes
 * something, a mutation, and every record and enum is a type. So the schema always has what the client has.
 */
final class WikiGraphQlSchema {

    /** A method, also as a field that takes some of its parameters from the object it belongs to. */
    record Operation(String field, Method group, Method method, Set<String> given, String summary,
                     Set<String> required) {

        boolean reads() {
            return method.getName().startsWith("get");
        }

        Type answer() {
            return ((ParameterizedType) method.getGenericReturnType()).getActualTypeArguments()[0];
        }

        List<Parameter> arguments() {
            return Arrays.stream(method.getParameters())
                    .filter(parameter -> parameter.getType() != ResponseHandler.class
                            && !given.contains(parameter.getName())).toList();
        }
    }

    private final List<Operation> operations = new ArrayList<>();
    /** Fields that connect the types: the name of a type, and what it leads to. */
    private final Map<String, List<Operation>> links = new LinkedHashMap<>();
    private final Map<String, String> definitions = new LinkedHashMap<>();
    private final Map<String, Type> owners = new HashMap<>();

    WikiGraphQlSchema() {
        Map<String, String[]> descriptions = readDescriptions();
        for (Method group : publicMethods(WikiJsApi.class)) {
            for (Method method : publicMethods(group.getReturnType())) {
                String[] columns = descriptions.get(group.getName() + "." + method.getName());
                String name = method.getName();
                operations.add(new Operation("wiki" + Character.toUpperCase(name.charAt(0)) + name.substring(1),
                        group, method, Set.of(), columns[1], Set.of(columns[2].split(","))));
            }
        }
        links.put("WikiSite", List.of(link("search", "getPagesSearch", "siteId"), link("tree", "getTree", "siteId"),
                link("tags", "getSitesBySiteIdTags", "siteId"), link("asset", "getAssetsByAssetId", "siteId")));
        links.put("WikiPage", List.of(link("backlinks", "getPagesBacklinks", "siteId", "pageId"),
                link("comments", "getPagesComments", "siteId", "pageId"),
                link("history", "getPagesHistory", "siteId", "pageId")));
    }

    private static Map<String, String[]> readDescriptions() {
        try (BufferedReader lines = new BufferedReader(new InputStreamReader(
                WikiJsApi.class.getResourceAsStream("operations.tsv"), StandardCharsets.UTF_8))) {
            return lines.lines().map(line -> line.split("\t", -1))
                    .collect(Collectors.toMap(columns -> columns[0], columns -> columns));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<Method> publicMethods(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()) && !method.isSynthetic())
                .sorted(Comparator.comparing(Method::getName)).toList();
    }

    private Operation link(String field, String method, String... given) {
        Operation operation = operations.stream().filter(candidate -> candidate.method.getName().equals(method))
                .findFirst().orElseThrow();
        return new Operation(field, operation.group, operation.method, Set.of(given), operation.summary,
                operation.required);
    }

    List<Operation> operations() {
        return operations;
    }

    Map<String, List<Operation>> links() {
        return links;
    }

    // ---- Schema ----

    /** The schema, in the language of GraphQL. */
    String print(boolean mutations) {
        definitions.clear();
        StringBuilder result = new StringBuilder("""
                extend type Query {
                    "A site, or the one at the configured address. Null if there is none."
                    wiki(siteId: ID): WikiSite
                """);
        operations.stream().filter(Operation::reads).forEach(operation -> result.append(field(operation)));
        result.append("}\n");
        if (mutations) {
            result.append("\nextend type Mutation {\n");
            operations.stream().filter(operation -> !operation.reads())
                    .forEach(operation -> result.append(field(operation)));
            result.append("}\n");
        }
        result.append("""

                extend type WikiSite {
                    "The page at a path, such as guides/install. Null if there is none, or the token may not read it."
                    page(path: String!, locale: String): WikiPage
                """);
        links.get("WikiSite").forEach(operation -> result.append(field(operation)));
        result.append("}\n\nextend type WikiPage {\n");
        links.get("WikiPage").forEach(operation -> result.append(field(operation)));
        result.append("""
                }

                extend type WikiGetPagesSearchResponse_ResultsItem {
                    "The whole page. One more request to the wiki for every result."
                    page: WikiPage
                }

                scalar WikiLong

                scalar WikiJson

                "An answer that is not JSON, such as a redirect."
                type WikiRawResponse {
                    status: Int
                    location: String
                    body: String
                }

                "A file to upload."
                input WikiUpload {
                    contentType: String!
                    base64: String!
                }
                """);
        definitions.values().forEach(definition -> result.append('\n').append(definition));
        return result.toString();
    }

    private String field(Operation operation) {
        String arguments = operation.arguments().stream().map(parameter -> parameter.getName() + ": "
                + typeOf(parameter.getParameterizedType(), true) + (isRequired(operation, parameter) ? "!" : ""))
                .collect(Collectors.joining(", "));
        return "    \"" + operation.summary.replace("\\", "\\\\").replace("\"", "\\\"") + "\"\n    "
                + operation.field + (arguments.isEmpty() ? "" : "(" + arguments + ")") + ": "
                + typeOf(operation.answer(), false) + "\n";
    }

    private static boolean isRequired(Operation operation, Parameter parameter) {
        return parameter.getType() == Upload.class || operation.required.contains(parameter.getName())
                || parameter.getName().equals("body")
                && operation.required.stream().anyMatch(name -> name.startsWith("body."));
    }

    private String typeOf(Type type, boolean input) {
        if (type instanceof ParameterizedType generic) {
            return generic.getRawType() == List.class
                    ? "[" + typeOf(generic.getActualTypeArguments()[0], input) + "]" : "WikiJson";
        }
        Class<?> simple = (Class<?>) type;
        if (simple.isEnum() || simple.isRecord()) {
            return define(simple, input);
        }
        if (simple == String.class || simple == OffsetDateTime.class || simple == byte[].class) {
            return "String";
        } else if (simple == Boolean.class || simple == Void.class) {
            return "Boolean";
        } else if (simple == Long.class) {
            return "WikiLong";
        } else if (simple == Double.class) {
            return "Float";
        } else if (simple == UUID.class) {
            return "ID";
        } else if (simple == Object.class || simple == JsonNode.class) {
            return "WikiJson";
        } else if (simple == Response.class) {
            return "WikiRawResponse";
        } else if (simple == Upload.class) {
            return "WikiUpload";
        }
        throw new IllegalStateException("No GraphQL type for " + type);
    }

    private String define(Class<?> type, boolean input) {
        String name = nameOf(type);
        if (type.isRecord() && input && !name.matches(".*(Input|Request|Options)")) {
            name += "Input"; // GraphQL does not allow one type for both directions.
        }
        if (definitions.containsKey(name)) {
            if (owners.get(name) != type) {
                throw new IllegalStateException("Two classes are named " + name);
            }
            return name;
        }
        owners.put(name, type);
        definitions.put(name, ""); // Types may contain themselves.
        String body = type.isEnum()
                ? Arrays.stream(type.getEnumConstants()).map(constant -> "    " + ((Enum<?>) constant).name() + "\n")
                .collect(Collectors.joining())
                : Arrays.stream(type.getRecordComponents()).map(component -> component(component, input))
                .collect(Collectors.joining());
        definitions.put(name, (type.isEnum() ? "enum " : input ? "input " : "type ") + name + " {\n" + body + "}\n");
        return name;
    }

    private String component(RecordComponent component, boolean input) {
        return "    " + component.getName() + ": " + typeOf(component.getGenericType(), input) + "\n";
    }

    /** "Page" becomes "WikiPage", and "PagesApi.PostPagesRequest.Blog" becomes "WikiPostPagesRequest_Blog". */
    private static String nameOf(Class<?> type) {
        StringBuilder name = new StringBuilder();
        for (Class<?> part = type; part != null; part = part.getEnclosingClass()) {
            if (part.isRecord() || part.isEnum()) {
                name.insert(0, part.getSimpleName() + (name.isEmpty() ? "" : "_"));
            }
        }
        return "Wiki" + name;
    }
}
