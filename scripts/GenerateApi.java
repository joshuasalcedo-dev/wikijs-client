import javax.lang.model.SourceVersion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Generates the io.joshuasalcedo.wikijs.api package of wikijs-client. Needs only a JDK; run it from the project root:
 *
 *   java scripts/GenerateApi.java           from the saved scripts/openapi.json
 *   java scripts/GenerateApi.java 3.10.1    from that Wiki.js version, started in a throwaway container
 */
class GenerateApi {

    private static final Path SPEC = Path.of("scripts/openapi.json");
    private static final Path OUTPUT = Path.of("wikijs-client/src/main/java/io/joshuasalcedo/wikijs/api");
    private static final String PACKAGE = "io.joshuasalcedo.wikijs.api";
    private static final String MARKER = "// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.";

    /** With more optional query parameters than this, they move into an options record. */
    private static final int MAX_INLINE_OPTIONAL = 2;

    private static final Map<String, String> IMPORTS = new TreeMap<>(Map.ofEntries(
            Map.entry("ApiRequest", "io.joshuasalcedo.wikijs.client.ApiRequest"),
            Map.entry("CompletableFuture", "java.util.concurrent.CompletableFuture"),
            Map.entry("JsonNode", "tools.jackson.databind.JsonNode"),
            Map.entry("JsonProperty", "com.fasterxml.jackson.annotation.JsonProperty"),
            Map.entry("JsonValue", "com.fasterxml.jackson.annotation.JsonValue"),
            Map.entry("List", "java.util.List"),
            Map.entry("Map", "java.util.Map"),
            Map.entry("OffsetDateTime", "java.time.OffsetDateTime"),
            Map.entry("Response", "org.asynchttpclient.Response"),
            Map.entry("ResponseHandler", "io.joshuasalcedo.wikijs.client.ResponseHandler"),
            Map.entry("TypeReference", "tools.jackson.core.type.TypeReference"),
            Map.entry("UUID", "java.util.UUID"),
            Map.entry("Upload", "io.joshuasalcedo.wikijs.client.Upload"),
            Map.entry("WikiJsClient", "io.joshuasalcedo.wikijs.client.WikiJsClient")));

    /** Component names a record may not use, besides keywords. */
    private static final Set<String> ILLEGAL_COMPONENTS = Set.of(
            "clone", "finalize", "getClass", "hashCode", "notify", "notifyAll", "toString", "wait");

    private final Json spec;
    private final Json schemas;
    private final Set<String> reservedTypeNames = new HashSet<>(IMPORTS.keySet());
    private final Set<String> requestRefs = new HashSet<>();
    private final Map<Path, String> files = new LinkedHashMap<>();

    private GenerateApi(Json spec) {
        this.spec = spec;
        this.schemas = spec.path("components").path("schemas");
        reservedTypeNames.addAll(Set.of(
                "String", "Long", "Double", "Boolean", "Object", "Void", "Override", "Record", "Enum", "Builder"));
        schemas.forEach(schema -> reservedTypeNames.add(title(schema)));
    }

    static void main(String[] args) throws Exception {
        if (args.length > 0) {
            Files.writeString(SPEC, fetchSpec(args[0]));
            System.out.println("Saved the spec of Wiki.js " + args[0] + " to " + SPEC);
        }
        GenerateApi generator = new GenerateApi(Json.parse(Files.readString(SPEC)));
        generator.generate();
        generator.write();
    }

    private void generate() {
        Map<String, List<Operation>> operationsByTag = readOperations();

        schemas.properties().forEach(entry -> {
            Json schema = entry.getValue();
            Json resolved = flatten(schema);
            if (isNamedType(resolved)) {
                String name = title(schema);
                boolean request = requestRefs.contains("#/components/schemas/" + entry.getKey());
                addFile("model", name, define(name, resolved, new Scope(request, Set.of(name)), false));
            }
        });

        operationsByTag.forEach((tag, operations) -> addFile("", apiClass(tag), apiSource(tag, operations)));
        addFile("", "WikiJsApi", entryPoint(operationsByTag.keySet()));

        System.out.println(operationsByTag.values().stream().mapToInt(List::size).sum() + " operations, "
                + files.size() + " files");
    }

    private void write() throws IOException {
        if (Files.exists(OUTPUT)) {
            List<Path> existing;
            try (var paths = Files.walk(OUTPUT)) {
                existing = paths.filter(path -> path.toString().endsWith(".java")).toList();
            }
            for (Path path : existing) {
                if (Files.readString(path).startsWith(MARKER)) {
                    Files.delete(path);
                }
            }
        }
        for (Map.Entry<Path, String> file : files.entrySet()) {
            Files.createDirectories(file.getKey().getParent());
            Files.writeString(file.getKey(), file.getValue());
        }
    }

    // ---- Operations ----

    private record Operation(String method, String path, Json node, String shortName, String longName) {
    }

    private Map<String, List<Operation>> readOperations() {
        Map<String, List<Operation>> byTag = new TreeMap<>();
        spec.path("paths").properties().forEach(path -> path.getValue().properties().forEach(entry -> {
            Json node = entry.getValue();
            byTag.computeIfAbsent(text(node.path("tags").path(0)), _ -> new ArrayList<>()).add(new Operation(
                    entry.getKey().toUpperCase(Locale.ROOT), path.getKey(), node,
                    methodName(entry.getKey(), path.getKey().replaceFirst("^/_api/sites/\\{siteId}/", "/"), false),
                    methodName(entry.getKey(), path.getKey(), true)));
            node.path("requestBody").path("content").forEach(content -> markRequestSchemas(content.path("schema")));
        }));
        return byTag;
    }

    /**
     * GET /_api/groups/{groupId}/users -> getGroupsUsers. A trailing parameter becomes ByGroupId;
     * the ones in between are only named when the short names of two operations clash.
     */
    private static String methodName(String method, String path, boolean allParameters) {
        StringBuilder name = new StringBuilder(method);
        String[] segments = path.replaceFirst("^/_api", "").substring(1).split("/");
        for (int i = 0; i < segments.length; i++) {
            if (!segments[i].startsWith("{")) {
                name.append(pascal(segments[i]));
            } else if (allParameters || i == segments.length - 1) {
                name.append("By").append(pascal(segments[i]));
            }
        }
        return name.toString();
    }

    private void markRequestSchemas(Json node) {
        if (node.path("$ref").isString()) {
            if (requestRefs.add(text(node.path("$ref")))) {
                markRequestSchemas(resolve(node));
            }
        }
        node.forEach(this::markRequestSchemas);
    }

    private String apiSource(String tag, List<Operation> operations) {
        Map<String, Long> nameCounts = operations.stream()
                .collect(Collectors.groupingBy(Operation::shortName, Collectors.counting()));
        Set<String> names = new HashSet<>();
        StringBuilder methods = new StringBuilder();
        Scope types = new Scope(false, Set.of(apiClass(tag)));

        for (Operation operation : operations) {
            String name = nameCounts.get(operation.shortName()) > 1 ? operation.longName() : operation.shortName();
            if (!names.add(name)) {
                throw new IllegalStateException("Duplicate method " + name + " for " + operation.path());
            }
            methods.append(method(name, operation, types));
        }
        return """
                public final class %1$s {

                    private final WikiJsClient client;

                    %1$s(WikiJsClient client) {
                        this.client = client;
                    }
                %2$s%3$s}
                """.formatted(apiClass(tag), methods, indent(String.join("", types.definitions)));
    }

    private String method(String name, Operation operation, Scope types) {
        Json node = operation.node();
        String description = text(node.path("description"));
        List<String> parameters = new ArrayList<>();
        List<String> docs = new ArrayList<>();
        Set<String> used = new HashSet<>(Set.of("body", "upload", "options", "handler"));
        StringBuilder request = new StringBuilder(
                "ApiRequest.of(\"" + operation.method() + "\", \"" + operation.path() + "\")");

        List<Json> all = list(node.path("parameters"));
        List<Json> optional = all.stream()
                .filter(p -> text(p.path("in")).equals("query") && !p.path("required").asBoolean(false)).toList();

        if (all.stream().anyMatch(p -> !p.path("schema").isObject())) {
            // The spec lists the keywords of a schema as if they were parameters, so the real names are unknown.
            parameters.add("Map<String, String> query");
            docs.add("@param query the query parameters");
            request.append(chain("query(query)"));
        } else {
            boolean useOptions = optional.size() > MAX_INLINE_OPTIONAL;
            List<Json> positional = new ArrayList<>(all.stream().filter(p -> !optional.contains(p))
                    .sorted((a, b) -> text(a.path("in")).compareTo(text(b.path("in")))).toList());
            if (!useOptions) {
                positional.addAll(optional);
            }
            for (Json parameter : positional) {
                String wireName = text(parameter.path("name"));
                String identifier = identifier(wireName, used);
                parameters.add(typeOf(parameter.path("schema"), pascal(name) + pascal(wireName), types)
                        + " " + identifier);
                String documentation = (optional.contains(parameter) ? "Optional, may be null. " : "")
                        + oneLine(parameter.path("description"));
                if (!documentation.isEmpty()) {
                    docs.add("@param " + identifier + " " + documentation);
                }
                request.append(chain(text(parameter.path("in")) + "(\"" + wireName + "\", " + identifier + ")"));
            }
            if (useOptions) {
                Json schema = Json.object().put("type", "object");
                Json properties = schema.putObject("properties");
                for (Json parameter : optional) {
                    Json property = parameter.path("schema").copy();
                    if (parameter.has("description") && !property.has("$ref")) {
                        property.set("description", parameter.path("description"));
                    }
                    properties.set(text(parameter.path("name")), property);
                }
                String type = typeOf(schema, pascal(name) + "Options", types.asRequest());
                parameters.add(type + " options");
                docs.add("@param options optional query parameters, may be null");
                for (Json parameter : optional) {
                    String wireName = text(parameter.path("name"));
                    request.append(chain("query(\"" + wireName + "\", options == null ? null : options."
                            + componentName(wireName) + "())"));
                }
            }
        }

        Json content = node.path("requestBody").path("content");
        if (content.isObject()) {
            boolean json = content.has("application/json");
            Json schema = content.path(json ? "application/json" : "application/x-www-form-urlencoded")
                    .path("schema");
            parameters.add(typeOf(schema, pascal(name) + "Request", types.asRequest()) + " body");
            docs.add("@param body the request body");
            request.append(chain(json ? "json(body)" : "form(body)"));
        } else if (isUpload(operation, description)) {
            parameters.add("Upload upload");
            docs.add("@param upload the file to send");
            request.append(chain("upload(upload)"));
        }

        String result = responseType(node.path("responses"), pascal(name) + "Response", types);
        if (node.path("responses").path("200").path("content").has("application/x-ndjson")) {
            request.append(chain("longRunning()"));
        }
        parameters.add("ResponseHandler<" + result + "> handler");
        docs.add("@param handler handler for this request, may be null");

        List<String> comment = new ArrayList<>(List.of(text(node.path("summary")), "",
                "`" + operation.method() + " " + operation.path() + "`", ""));
        if (!description.isEmpty()) {
            comment.addAll(List.of(description, ""));
        }
        comment.addAll(docs);
        return "\n" + indent(comment(comment) + """
                public CompletableFuture<%s> %s(
                        %s) {
                    return client.call(%s,
                            new TypeReference<>() {
                            }, handler);
                }
                """.formatted(result, name, String.join(",\n        ", parameters), request));
    }

    private static String chain(String call) {
        return "\n                    ." + call;
    }

    /** The spec leaves raw file bodies out of requestBody and only describes them in prose. */
    private static boolean isUpload(Operation operation, String description) {
        boolean upload = Set.of("POST", "PUT", "PATCH").contains(operation.method())
                && (description.contains("The body is the") || description.contains("octet-stream")
                || description.contains("multipart"));
        if (upload) {
            System.out.println("Upload: " + operation.method() + " " + operation.path());
        }
        return upload;
    }

    private String responseType(Json responses, String hint, Scope types) {
        for (Map.Entry<String, Json> response : responses.properties()) {
            if (!response.getKey().startsWith("2")) {
                continue;
            }
            if (response.getKey().equals("204")) {
                return "Void";
            }
            Json content = response.getValue().path("content");
            if (content.has("*/*")) {
                return "byte[]";
            }
            Json schema = content.path(content.has("application/json") ? "application/json" : "application/x-ndjson")
                    .path("schema");
            return schema.isMissingNode() ? "JsonNode" : typeOf(schema, hint, types);
        }
        return "Response"; // Only answers with a redirect.
    }

    private static String entryPoint(Set<String> tags) {
        StringBuilder fields = new StringBuilder();
        StringBuilder assignments = new StringBuilder();
        StringBuilder accessors = new StringBuilder();
        for (String tag : tags) {
            String type = apiClass(tag);
            String field = componentName(camel(tag)); // "Import" would be a keyword
            fields.append("    private final ").append(type).append(' ').append(field).append(";\n");
            assignments.append("        this.").append(field).append(" = new ").append(type).append("(client);\n");
            accessors.append("\n    public ").append(type).append(' ').append(field).append("() {\n        return ")
                    .append(field).append(";\n    }\n");
        }
        return "/// Entry point to every Wiki.js API group.\npublic final class WikiJsApi {\n\n" + fields
                + "\n    public WikiJsApi(WikiJsClient client) {\n" + assignments + "    }\n" + accessors + "}\n";
    }

    // ---- Types ----

    /** Collects the types nested in one class. A request scope gives its records builders. */
    private static final class Scope {
        final boolean request;
        final Set<String> usedNames;
        final List<String> definitions;

        Scope(boolean request, Set<String> enclosingNames) {
            this(request, new HashSet<>(enclosingNames), new ArrayList<>());
        }

        private Scope(boolean request, Set<String> usedNames, List<String> definitions) {
            this.request = request;
            this.usedNames = usedNames;
            this.definitions = definitions;
        }

        Scope asRequest() {
            return new Scope(true, usedNames, definitions);
        }
    }

    private String typeOf(Json original, String hint, Scope scope) {
        if (original.has("$ref")) {
            Json target = resolve(original);
            if (title(target).isEmpty()) {
                return typeOf(target, hint, scope);
            }
            return isNamedType(flatten(target)) ? title(target) : typeOf(target, title(target) + "Value", scope);
        }
        Json schema = flatten(original);
        if (isNamedType(schema)) {
            String name = hint;
            while (reservedTypeNames.contains(name) || scope.usedNames.contains(name)) {
                name += "Value";
            }
            scope.usedNames.add(name);
            Set<String> enclosing = new HashSet<>(scope.usedNames);
            scope.definitions.add("\n" + define(name, schema, new Scope(scope.request, enclosing), true));
            return name;
        }
        return switch (type(schema)) {
            case "string" -> switch (text(schema.path("format"))) {
                case "uuid" -> "UUID";
                case "date-time" -> "OffsetDateTime";
                default -> "String";
            };
            case "integer" -> "Long";
            case "number" -> "Double";
            case "boolean" -> "Boolean";
            case "array" -> "List<" + (schema.has("items")
                    ? typeOf(schema.path("items"), hint + "Item", scope) : "Object") + ">";
            case "object" -> "Map<String, " + (schema.path("additionalProperties").isObject()
                    ? typeOf(schema.path("additionalProperties"), hint + "Value", scope) : "Object") + ">";
            default -> "Object";
        };
    }

    /** Records and enums get a Java type of their own; everything else maps to an existing one. */
    private static boolean isNamedType(Json schema) {
        return isEnum(schema) || type(schema).equals("object") && !schema.path("properties").isEmpty();
    }

    private static boolean isEnum(Json schema) {
        return !schema.path("enum").isEmpty()
                && list(schema.path("enum")).stream().allMatch(value -> value.isString() || value.isNull());
    }

    /** The only type besides null, or an empty string when there is none or a choice. */
    private static String type(Json schema) {
        Json type = schema.path("type");
        if (type.isString()) {
            return type.asString();
        }
        List<String> types = list(type).stream().map(GenerateApi::text).filter(t -> !t.equals("null")).toList();
        return types.size() == 1 ? types.getFirst() : "";
    }

    /** Reduces allOf, oneOf and anyOf to a plain schema where Java has an equivalent. */
    private Json flatten(Json schema) {
        if (schema.has("$ref")) {
            return flatten(resolve(schema));
        }
        if (schema.has("allOf")) {
            return merge(schema, list(schema.path("allOf")));
        }
        if (schema.has("oneOf") || schema.has("anyOf")) {
            if (schema.has("type")) {
                return schema;
            }
            List<Json> variants = list(schema.path(schema.has("oneOf") ? "oneOf" : "anyOf")).stream()
                    .filter(variant -> !text(variant.path("type")).equals("null")).toList();
            if (variants.size() == 1) {
                return flatten(variants.getFirst());
            }
            if (variants.stream().allMatch(variant -> type(flatten(variant)).equals("object"))) {
                return merge(schema, variants);
            }
            Json result = Json.object();
            if (variants.stream().allMatch(variant -> type(flatten(variant)).equals("string"))) {
                result.put("type", "string");
            }
            return result;
        }
        return schema;
    }

    private Json merge(Json schema, List<Json> parts) {
        Json result = Json.object().put("type", "object");
        if (schema.has("description")) {
            result.set("description", schema.path("description"));
        }
        Json properties = result.putObject("properties");
        Set<String> required = new LinkedHashSet<>();
        boolean first = true;
        for (Json part : parts) {
            Json flat = flatten(part);
            Set<String> partRequired = list(flat.path("required")).stream().map(GenerateApi::text)
                    .collect(Collectors.toSet());
            if (schema.has("allOf") || first) {
                required.addAll(partRequired);
            } else {
                required.retainAll(partRequired);
            }
            first = false;
            flat.path("properties").properties().forEach(property -> {
                Json previous = properties.path(property.getKey());
                Json next = property.getValue();
                if (isEnum(previous) && isEnum(next)) {
                    Json union = previous.copy();
                    Set<Json> values = new LinkedHashSet<>(list(previous.path("enum")));
                    values.addAll(list(next.path("enum")));
                    Json array = union.putArray("enum");
                    values.forEach(array::add);
                    next = union;
                } else if (previous.isObject() && !type(previous).equals(type(next))) {
                    throw new IllegalStateException("Conflicting types for property " + property.getKey());
                }
                properties.set(property.getKey(), next);
            });
        }
        Json array = result.putArray("required");
        required.forEach(array::add);
        return result;
    }

    private String define(String name, Json schema, Scope scope, boolean nested) {
        return isEnum(schema) ? defineEnum(name, schema) : defineRecord(name, schema, scope);
    }

    private static String defineEnum(String name, Json schema) {
        List<String> values = list(schema.path("enum")).stream().filter(Json::isString).map(GenerateApi::text).toList();
        List<String> constants = values.stream().map(value -> constant(value, false)).toList();
        if (new HashSet<>(constants).size() < constants.size()) {
            constants = values.stream().map(value -> constant(value, true)).toList();
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) {
            lines.add(constants.get(i) + "(" + literal(values.get(i)) + ")");
        }
        return comment(List.of(text(schema.path("description")))) + """
                public enum %1$s {
                    %2$s;

                    private final String value;

                    %1$s(String value) {
                        this.value = value;
                    }

                    @JsonValue
                    public String value() {
                        return value;
                    }

                    @Override
                    public String toString() {
                        return value;
                    }
                }
                """.formatted(name, String.join(",\n    ", lines));
    }

    private String defineRecord(String name, Json schema, Scope scope) {
        Set<String> required = list(schema.path("required")).stream().map(GenerateApi::text).collect(Collectors.toSet());
        Map<String, String> components = new LinkedHashMap<>();
        List<String> declarations = new ArrayList<>();
        List<String> comment = new ArrayList<>(List.of(text(schema.path("description")), ""));

        schema.path("properties").properties().forEach(property -> {
            String wireName = property.getKey();
            String component = componentName(wireName);
            String type = typeOf(property.getValue(), pascal(wireName), scope);
            if (components.put(component, type) != null) {
                throw new IllegalStateException("Duplicate component " + component + " in " + name);
            }
            declarations.add((component.equals(wireName) && Character.isLowerCase(wireName.charAt(0))
                    ? "" : "@JsonProperty(" + literal(wireName) + ") ") + type + " " + component);
            String description = (scope.request && required.contains(wireName) ? "Required. " : "")
                    + oneLine(property.getValue().path("description"));
            if (!description.isBlank()) {
                comment.add("@param " + component + " " + description);
            }
        });

        String builder = scope.request ? "\n" + indent(builder(name, components)) : "";
        return comment(comment) + "public record " + name + "(\n        " + String.join(",\n        ", declarations)
                + "\n) {\n" + indent(String.join("", scope.definitions)) + builder + "}\n";
    }

    private static String builder(String name, Map<String, String> components) {
        StringBuilder source = new StringBuilder("""
                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                """);
        components.forEach((component, type) ->
                source.append("    private ").append(type).append(' ').append(component).append(";\n"));
        components.forEach((component, type) -> source.append(indent("""

                public Builder %1$s(%2$s %1$s) {
                    this.%1$s = %1$s;
                    return this;
                }
                """.formatted(component, type))));
        return source.append(indent("""

                public %1$s build() {
                    return new %1$s(%2$s);
                }
                """.formatted(name, String.join(", ", components.keySet())))).append("}\n").toString();
    }

    // ---- Source text ----

    private void addFile(String subPackage, String name, String source) {
        String packageName = subPackage.isEmpty() ? PACKAGE : PACKAGE + "." + subPackage;
        // Comments mention type names too, so look for imports in the code only.
        Set<String> words = source.lines().filter(line -> !line.strip().startsWith("///"))
                .flatMap(line -> Arrays.stream(line.split("\\W+"))).collect(Collectors.toSet());
        Set<String> imports = new TreeSet<>();
        IMPORTS.forEach((type, qualified) -> {
            if (words.contains(type)) {
                imports.add("import " + qualified + ";\n");
            }
        });
        if (subPackage.isEmpty()) {
            schemas.forEach(schema -> {
                if (words.contains(title(schema)) && isNamedType(flatten(schema))) {
                    imports.add("import " + PACKAGE + ".model." + title(schema) + ";\n");
                }
            });
        }
        files.put(OUTPUT.resolve(subPackage).resolve(name + ".java"), MARKER + "\npackage " + packageName + ";\n\n"
                + String.join("", imports) + (imports.isEmpty() ? "" : "\n") + source);
    }

    private static String comment(List<String> paragraphs) {
        String text = String.join("\n", paragraphs).strip();
        if (text.isEmpty()) {
            return "";
        }
        // Java reads unicode escapes even inside comments.
        return text.replace("\\u", "\\\\u").lines().map(line -> ("/// " + line).stripTrailing() + "\n")
                .collect(Collectors.joining());
    }

    private static String indent(String source) {
        return source.lines().map(line -> line.isEmpty() ? "\n" : "    " + line + "\n").collect(Collectors.joining());
    }

    private static String oneLine(Json node) {
        return text(node).replaceAll("\\s+", " ").strip();
    }

    private static String literal(String value) {
        return '"' + value.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    // ---- Names ----

    private static String apiClass(String tag) {
        return pascal(tag) + "Api";
    }

    private static String pascal(String text) {
        return Arrays.stream(text.split("[^A-Za-z0-9]+")).filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1)).collect(Collectors.joining());
    }

    /** "API Keys" -> apiKeys, "OAuth" -> oauth. */
    private static String camel(String text) {
        String[] words = text.split("[^A-Za-z0-9]+");
        return words[0].toLowerCase(Locale.ROOT)
                + pascal(String.join(" ", Arrays.copyOfRange(words, 1, words.length)));
    }

    private static String componentName(String wireName) {
        String name = wireName.replaceAll("[^A-Za-z0-9_]", "_");
        return SourceVersion.isKeyword(name) || ILLEGAL_COMPONENTS.contains(name) ? name + "_" : name;
    }

    private static String identifier(String wireName, Set<String> used) {
        String name = componentName(wireName);
        while (!used.add(name)) {
            name += "_";
        }
        return name;
    }

    /** "underReview" -> UNDER_REVIEW. Spelled out, separators keep DD/MM and DD.MM apart. */
    private static String constant(String value, boolean spellOut) {
        String text = spellOut
                ? value.replace("/", "_SLASH_").replace(".", "_DOT_").replace("-", "_DASH_") : value;
        String name = text.replaceAll("([a-z0-9])([A-Z])", "$1_$2").replaceAll("[^A-Za-z0-9]+", "_")
                .toUpperCase(Locale.ROOT);
        if (name.isEmpty()) {
            return "EMPTY";
        }
        return Character.isDigit(name.charAt(0)) ? "_" + name : name;
    }

    // ---- Spec access ----

    private Json resolve(Json reference) {
        // Usually a whole schema, but sometimes a part of one: "#/components/schemas/x/properties/y".
        String pointer = text(reference.path("$ref"));
        Json target = pointer.startsWith("#") ? spec.at(pointer.substring(1)) : spec.path("missing");
        if (target.isMissingNode()) {
            throw new IllegalStateException("Cannot resolve " + pointer);
        }
        return target;
    }

    private static String title(Json schema) {
        return pascal(text(schema.path("title")));
    }

    private static String text(Json node) {
        return node.isString() ? node.asString() : "";
    }

    private static List<Json> list(Json array) {
        return StreamSupport.stream(array.spliterator(), false).toList();
    }

    // ---- Wiki.js container ----

    /**
     * Starts Wiki.js with an empty database and returns its OpenAPI spec. The containers share one network
     * namespace without outside access, so no port is opened and nothing existing is touched.
     */
    private static String fetchSpec(String version) throws Exception {
        String database = "wikijs-spec-db-" + ProcessHandle.current().pid();
        String wiki = "wikijs-spec-" + ProcessHandle.current().pid();
        Thread cleanup = new Thread(() -> removeContainers(wiki, database));
        Runtime.getRuntime().addShutdownHook(cleanup); // Also when interrupted with Ctrl+C.

        docker(900, "pull", "-q", "postgres:17-alpine");
        docker(900, "pull", "-q", "requarks/wiki:" + version);
        docker(60, "run", "-d", "--name", database, "--network", "none", "--tmpfs", "/var/lib/postgresql/data",
                "-e", "POSTGRES_USER=wiki", "-e", "POSTGRES_PASSWORD=wiki", "-e", "POSTGRES_DB=wiki",
                "postgres:17-alpine");
        await("the database", () -> docker(10, "exec", database, "pg_isready", "-h", "127.0.0.1", "-U", "wiki"));
        docker(60, "run", "-d", "--name", wiki, "--network", "container:" + database,
                "-e", "DB_HOST=127.0.0.1", "-e", "DB_USER=wiki", "-e", "DB_PASS=wiki", "-e", "DB_NAME=wiki",
                "requarks/wiki:" + version);
        String spec = await("Wiki.js", () -> docker(10, "exec", wiki, "node", "-e",
                "fetch('http://127.0.0.1:3000/_api/json').then(async r => {"
                        + "if (!r.ok) throw r.status; process.stdout.write(await r.text()) })"));
        if (Json.parse(spec).path("paths").isEmpty()) {
            throw new IllegalStateException("Wiki.js " + version + " returned a spec without paths");
        }
        return spec;
    }

    private static void removeContainers(String... names) {
        for (String name : names) {
            try {
                docker(60, "rm", "-f", "-v", name);
            } catch (Exception e) {
                System.err.println("Could not remove container " + name + ": " + e.getMessage());
            }
        }
    }

    private interface Attempt {
        String run() throws Exception;
    }

    private static String await(String what, Attempt attempt) throws Exception {
        System.out.println("Waiting for " + what);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
        while (true) {
            try {
                return attempt.run();
            } catch (IllegalStateException e) {
                if (System.nanoTime() > deadline) {
                    throw new IllegalStateException("Gave up waiting for " + what, e);
                }
                Thread.sleep(1000);
            }
        }
    }

    private static String docker(int timeoutSeconds, String... arguments) throws Exception {
        List<String> command = new ArrayList<>(List.of("docker"));
        command.addAll(List.of(arguments));
        // A file instead of a pipe, so that a large answer cannot block the process.
        Path output = Files.createTempFile("docker", ".out");
        Path errors = Files.createTempFile("docker", ".err");
        try {
            Process process = new ProcessBuilder(command)
                    .redirectOutput(output.toFile()).redirectError(errors.toFile()).start();
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly().waitFor();
                throw new IllegalStateException("docker " + arguments[0] + " did not finish in "
                        + timeoutSeconds + " seconds");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("docker " + arguments[0] + ": " + Files.readString(errors).strip());
            }
            return Files.readString(output);
        } finally {
            Files.deleteIfExists(output);
            Files.deleteIfExists(errors);
        }
    }

    // ---- JSON ----

    /** A JSON value: a Map, List, String, Double, Boolean, or null. A missing value has the value MISSING. */
    private record Json(Object value) implements Iterable<Json> {

        private static final Object ABSENT = new Object();
        private static final Json MISSING = new Json(ABSENT);

        static Json object() {
            return new Json(new LinkedHashMap<String, Json>());
        }

        static Json parse(String text) {
            Parser parser = new Parser(text);
            Json result = parser.value();
            parser.end();
            return result;
        }

        @SuppressWarnings("unchecked")
        private Map<String, Json> map() {
            return isObject() ? (Map<String, Json>) value : Map.of();
        }

        @SuppressWarnings("unchecked")
        private List<Json> items() {
            return value instanceof List ? (List<Json>) value : List.of();
        }

        boolean isObject() {
            return value instanceof Map;
        }

        boolean isString() {
            return value instanceof String;
        }

        boolean isNull() {
            return value == null;
        }

        boolean isMissingNode() {
            return value == ABSENT;
        }

        boolean isEmpty() {
            return map().isEmpty() && items().isEmpty();
        }

        boolean has(String name) {
            return map().containsKey(name);
        }

        Json path(String name) {
            return map().getOrDefault(name, MISSING);
        }

        Json path(int index) {
            return index < items().size() ? items().get(index) : MISSING;
        }

        /** Follows a JSON pointer such as /components/schemas/x. */
        Json at(String pointer) {
            Json node = this;
            for (String part : pointer.substring(1).split("/")) {
                node = node.path(part.replace("~1", "/").replace("~0", "~"));
            }
            return node;
        }

        String asString() {
            return String.valueOf(value);
        }

        boolean asBoolean(boolean fallback) {
            return value instanceof Boolean bool ? bool : fallback;
        }

        Set<Map.Entry<String, Json>> properties() {
            return map().entrySet();
        }

        @Override
        public Iterator<Json> iterator() {
            return (isObject() ? map().values() : items()).iterator();
        }

        Json copy() {
            return new Json(new LinkedHashMap<>(map()));
        }

        void set(String name, Json child) {
            map().put(name, child);
        }

        Json put(String name, String text) {
            set(name, new Json(text));
            return this;
        }

        Json putObject(String name) {
            Json child = object();
            set(name, child);
            return child;
        }

        Json putArray(String name) {
            Json child = new Json(new ArrayList<Json>());
            set(name, child);
            return child;
        }

        void add(Json item) {
            items().add(item);
        }

        void add(String text) {
            add(new Json(text));
        }
    }

    private static final class Parser {
        private final String text;
        private int position;

        Parser(String text) {
            this.text = text;
        }

        Json value() {
            char next = peek();
            return switch (next) {
                case '{' -> object();
                case '[' -> array();
                case '"' -> new Json(string());
                default -> literal();
            };
        }

        void end() {
            while (position < text.length()) {
                if (!Character.isWhitespace(text.charAt(position++))) {
                    throw error();
                }
            }
        }

        private Json object() {
            Map<String, Json> members = new LinkedHashMap<>();
            position++;
            if (!skip('}')) {
                do {
                    peek();
                    String name = string();
                    expect(':');
                    members.put(name, value());
                } while (skip(','));
                expect('}');
            }
            return new Json(members);
        }

        private Json array() {
            List<Json> items = new ArrayList<>();
            position++;
            if (!skip(']')) {
                do {
                    items.add(value());
                } while (skip(','));
                expect(']');
            }
            return new Json(items);
        }

        private String string() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (true) {
                char c = read();
                if (c == '"') {
                    return result.toString();
                }
                if (c != '\\') {
                    result.append(c);
                    continue;
                }
                char escape = read();
                switch (escape) {
                    case 'b' -> result.append('\b');
                    case 'f' -> result.append('\f');
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'u' -> {
                        result.append((char) Integer.parseInt(text, position, position + 4, 16));
                        position += 4;
                    }
                    default -> result.append(escape);
                }
            }
        }

        private Json literal() {
            int start = position;
            while (position < text.length() && ",]} \t\r\n".indexOf(text.charAt(position)) < 0) {
                position++;
            }
            String literal = text.substring(start, position);
            return new Json(switch (literal) {
                case "true" -> true;
                case "false" -> false;
                case "null" -> null;
                default -> Double.valueOf(literal);
            });
        }

        private char read() {
            if (position >= text.length()) {
                throw error();
            }
            return text.charAt(position++);
        }

        private char peek() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
            if (position >= text.length()) {
                throw error();
            }
            return text.charAt(position);
        }

        private boolean skip(char expected) {
            if (peek() != expected) {
                return false;
            }
            position++;
            return true;
        }

        private void expect(char expected) {
            if (!skip(expected)) {
                throw error();
            }
        }

        private IllegalStateException error() {
            return new IllegalStateException("Invalid JSON at position " + position);
        }
    }
}
