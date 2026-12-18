package io.joshuasalcedo.spring.wikijs.test;

import io.joshuasalcedo.wikijs.api.APIKeysApi;
import io.joshuasalcedo.wikijs.api.ApprovalsApi;
import io.joshuasalcedo.wikijs.api.AssetsApi;
import io.joshuasalcedo.wikijs.api.CommentsApi;
import io.joshuasalcedo.wikijs.api.GlossaryApi;
import io.joshuasalcedo.wikijs.api.GroupsApi;
import io.joshuasalcedo.wikijs.api.LiveNotesApi;
import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.SitesApi;
import io.joshuasalcedo.wikijs.api.TreeApi;
import io.joshuasalcedo.wikijs.api.UsersApi;
import io.joshuasalcedo.wikijs.api.WebhooksApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.ApiKeyExpiration;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsApiException;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsForbiddenException;
import io.joshuasalcedo.wikijs.client.WikiJsUnauthorizedException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

/**
 * Calls every method of the client against a real Wiki.js, with calls built from the OpenAPI spec. Each has to either
 * return its typed result or fail with the exception for an answer of the wiki. An answer that does not fit its type
 * fails the test, and so does a refusal of a method that is not in refused.txt. That file has the reason for each, such
 * as that the wiki wants a session instead of a token. What the wiki answered is in target/every-method.txt.
 */
class EveryMethodIT {

    private static final JsonMapper JSON = new JsonMapper();
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;
    private static final Path SOURCES = Path.of("../wikijs-client/src/main/java/io/joshuasalcedo/wikijs/api");
    private static final Path REPORT = Path.of("target/every-method.txt");
    private static final String UNKNOWN_ID = "00000000-0000-4000-8000-000000000000";
    private static final List<String> ORDER = List.of("GET", "PUT", "PATCH", "POST", "DELETE");

    /** These make every token, or the page the others use, unusable. */
    private static final List<String> LAST = List.of(
            "/_api/sites/{siteId}/pages/{pageId}/edit-lock", "/_api/system/sessions/invalidate",
            "/_api/system/certificates");

    private record Call(String verb, String path, JsonNode operation, String group, Method method, String[] names) {
    }

    private static final WikiJsContainer container = new WikiJsContainer();
    private static final Map<String, String> values = new HashMap<>();
    private static final Map<String, String> report = new TreeMap<>();
    private static final Map<String, String> refused = new HashMap<>();
    private static JsonNode spec;
    private static WikiJsClient administrator;
    private static WikiJsClient user;
    private static byte[] image;
    private static int count;

    @BeforeAll
    static void start() throws Exception {
        spec = JSON.readTree(Path.of("../scripts/openapi.json").toFile());
        for (String line : Files.readAllLines(Path.of("src/test/resources/refused.txt"))) {
            String[] parts = line.split(" -> ", 2);
            refused.put(parts[0], parts[1]);
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(64, 48, BufferedImage.TYPE_INT_RGB), "png", png);
        image = png.toByteArray();

        container.start();
        administrator = WikiJsClient.create(container.wiki().asAdministrator());
        user = WikiJsClient.create(container.wiki().asUser());
        createContent();
    }

    @AfterAll
    static void stop() throws Exception {
        administrator.close();
        user.close();
        container.stop();
        Files.write(REPORT, report.entrySet().stream().map(line -> line.getKey() + " -> " + line.getValue()).toList());
    }

    /** Something for every kind of ID. The container is thrown away, and with it whatever the calls leave behind. */
    private static void createContent() {
        WikiJsApi admin = new WikiJsApi(administrator);
        WikiJsApi api = new WikiJsApi(user);
        UUID site = admin.sites().getSites(null).join().getFirst().id();
        value("siteId", site);
        value("otherSiteId", admin.sites().postSites(SitesApi.PostSitesRequest.builder()
                .hostname("other.example.com").title("Other").build(), null).join().id());
        UUID page = api.pages().postPages(site, PagesApi.PostPagesRequest.builder().path("test").title("Test")
                .alias("test-alias").editor("markdown").content("Hello").render("<p>Hello</p>").locale("en")
                .tags(List.of("test")).allowComments(true).build(), null).join().page().id();
        value("pageId", page);
        value("pageIdOrHash", page);
        values.put("alias", "test-alias");
        create("userId", () -> admin.users().postUsers(UsersApi.PostUsersRequest.builder().name("Test")
                .email("test@example.com").password("A-long-Passw0rd").build(), null).join());
        create("groupId", () -> admin.groups().postGroups(
                GroupsApi.PostGroupsRequest.builder().name("Test").build(), null).join());
        create("folderId", () -> api.tree().postTreeFolders(site, TreeApi.PostTreeFoldersRequest.builder()
                .pathName("folder").title("Folder").locale("en").build(), null).join());
        create("assetId", () -> api.assets().postAssets(site, "test.png",
                AssetsApi.PostAssetsOptions.builder().build(), Upload.of(image, "image/png"), null).join());
        create("commentId", () -> api.comments().postPagesComments(site, page,
                CommentsApi.PostPagesCommentsRequest.builder().content("Hello").build(), null).join());
        create("termId", () -> api.glossary().postGlossary(site, GlossaryApi.PostGlossaryRequest.builder()
                .locale("en").term("Term").definition("Meaning").build(), null).join());
        create("ruleId", () -> admin.approvals().postApprovalsRules(site, ApprovalsApi.PostApprovalsRulesRequest
                .builder().name("Test").match(ApprovalsApi.PostApprovalsRulesRequest.Match.START).path("drafts")
                .submitterGroups(List.of(UUID.fromString(values.get("groupId"))))
                .reviewerGroups(List.of(UUID.fromString(values.get("groupId")))).build(), null).join());
        create("hookId", () -> admin.webhooks().postHooks(WebhooksApi.PostHooksRequest.builder().name("Test")
                .events(List.of(WebhooksApi.PostHooksRequest.EventsItem.PAGE_CREATE)).url("https://example.com")
                .build(),
                null).join());
        create("key", () -> api.liveNotes().postNotes(site,
                LiveNotesApi.PostNotesRequest.builder().key("test").build(), null).join());
        first("versionId", () -> api.pages().getPagesHistory(site, page, null).join());
        first("strategyId", () -> admin.authentication().getAuthenticationStrategies(null).join());
        first("scheduleId", () -> admin.scheduler().getSchedulerSchedule(null).join());
        first("jobId", () -> admin.scheduler().getSchedulerUpcoming(null).join());
        create("keyId", () -> admin.apiKeys().postApiKeys(APIKeysApi.PostApiKeysRequest.builder().name("Test")
                .expiration(ApiKeyExpiration._7D).groups(List.of(UUID.fromString(values.get("groupId")))).build(),
                null).join());
        createPage(api, site, "blog");
        createPage(api, site, "feedback");
        create("ideaId", () -> api.pages().postFeedbackIdeas(site, PagesApi.PostFeedbackIdeasRequest.builder()
                .path("feedback").locale("en").title("Idea").content("Idea").render("<p>Idea</p>").build(), null)
                .join());
        values.put("expectedUpdatedAt", admin.glossary().getGlossaryByTermId(site,
                UUID.fromString(values.get("termId")), null).join().updatedAt().toString());
        values.put("navId", values.get("siteId"));
        values.put("siteIdorHostname", values.get("siteId"));
    }

    private static void createPage(WikiJsApi api, UUID site, String editor) {
        create(editor, () -> api.pages().postPages(site, PagesApi.PostPagesRequest.builder().path(editor).title(editor)
                .editor(editor).content("").locale("en").build(), null).join());
    }

    private static void value(String name, Object value) {
        values.put(name, value.toString());
    }

    /** The answer holds the ID at the top, or in the record it wraps. */
    private static void create(String name, Callable<?> call) {
        JsonNode answer;
        try {
            answer = JSON.valueToTree(call.call());
        } catch (Exception e) {
            report.put("(setup) " + name, String.valueOf(e.getCause()));
            return;
        }
        String field = name.equals("key") ? "key" : "id";
        JsonNode id = answer.path(field);
        for (JsonNode child : answer) {
            if (!id.isString()) {
                id = child.path(field);
            }
        }
        if (id.isString()) {
            values.put(name, id.asString());
        } else {
            report.put("(setup) " + name, "no " + field + " in " + answer);
        }
    }

    private static void first(String name, Callable<List<?>> call) {
        create(name, () -> call.call().getFirst());
    }

    // ---- Calls ----

    @TestFactory
    List<DynamicTest> everyMethod() throws Exception {
        List<Call> calls = new ArrayList<>();
        for (Method accessor : publicMethods(WikiJsApi.class)) {
            Class<?> group = accessor.getReturnType();
            String source = Files.readString(SOURCES.resolve(group.getSimpleName() + ".java"));
            for (Method method : publicMethods(group)) {
                Matcher declaration = Pattern.compile(" " + method.getName()
                        + "\\(\\s*([^)]*)\\)[^;]*?ApiRequest\\.of\\(\"(\\w+)\", \"([^\"]+)\"").matcher(source);
                if (!declaration.find()) {
                    throw new IllegalStateException(method.toString());
                }
                String[] names = Arrays.stream(declaration.group(1).split(",\\s*\\n\\s*"))
                        .map(String::strip).map(name -> name.substring(name.lastIndexOf(' ') + 1))
                        .toArray(String[]::new);
                String path = declaration.group(3);
                calls.add(new Call(declaration.group(2), path,
                        spec.path("paths").path(path).path(declaration.group(2).toLowerCase()),
                        accessor.getName(), method, names));
            }
        }
        // Reading first and deleting last, and what belongs to something before the thing itself.
        calls.sort(Comparator.comparing((Call call) -> LAST.indexOf(call.path))
                .thenComparing(call -> ORDER.indexOf(call.verb))
                .thenComparing(call -> call.verb.equals("DELETE") ? -call.path.split("/").length : 0)
                .thenComparing(Call::path));
        return calls.stream().map(call -> DynamicTest.dynamicTest(
                call.group + "." + call.method.getName(), () -> check(call))).toList();
    }

    private static List<Method> publicMethods(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()) && !method.isSynthetic()).toList();
    }

    /** As a user, or with the API key where the wiki refuses personal access tokens. */
    private static void check(Call call) throws Exception {
        String name = call.group + "." + call.method.getName();
        Throwable failure = send(call, user);
        if (failure instanceof WikiJsUnauthorizedException || failure instanceof WikiJsForbiddenException) {
            Throwable withKey = send(call, administrator);
            if (!(withKey instanceof WikiJsUnauthorizedException) && !(withKey instanceof WikiJsForbiddenException)) {
                failure = withKey;
            }
        }
        if (failure == null) {
            report.put(name, "OK");
        } else if (failure instanceof WikiJsApiException answer) {
            report.put(name, answer.statusCode() + " " + answer.error() + ": " + answer.serverMessage());
            if (!refused.containsKey(name)) {
                throw new AssertionError(answer);
            }
        } else {
            report.put(name, "FAILED " + failure);
            throw new AssertionError(failure);
        }
    }

    private static Throwable send(Call call, WikiJsClient client) throws Exception {
        WikiJsApi api = new WikiJsApi(client);
        Object group = WikiJsApi.class.getMethod(call.group).invoke(api);
        Parameter[] parameters = call.method.getParameters();
        Object[] arguments = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            arguments[i] = argument(call, parameters[i], call.names[i]);
        }
        try {
            ((CompletableFuture<?>) call.method.invoke(group, arguments)).get(60, TimeUnit.SECONDS);
            return null;
        } catch (ExecutionException e) {
            return e.getCause();
        }
    }

    private static Object argument(Call call, Parameter parameter, String name) {
        if (parameter.getType() == ResponseHandler.class || name.equals("options")) {
            return null;
        }
        if (parameter.getType() == Upload.class) {
            return Upload.of(image, "image/png");
        }
        if (parameter.getType() == Map.class && !name.equals("body")) {
            return Map.of();
        }
        JsonNode value = null;
        if (name.equals("body")) {
            JsonNode schema = call.operation.path("requestBody").path("content").iterator().next().path("schema");
            value = sample("", schema, 0);
            if (value.isEmpty() && value.isObject()) {
                value = current(call, schema);
            }
        } else if (name.equals("siteId") && call.verb.equals("DELETE") && call.path.endsWith("{siteId}")) {
            value = NODES.stringNode(values.get("otherSiteId")); // The last site cannot be deleted.
        } else if (name.equals("pageId") && call.path.contains("/feedback/")) {
            value = NODES.stringNode(values.getOrDefault("ideaId", UNKNOWN_ID));
        } else if (name.equals("path") && call.path.contains("/feedback/")) {
            value = NODES.stringNode("feedback");
        } else if (name.equals("path") && call.path.contains("/blogs/")) {
            value = NODES.stringNode("blog");
        } else if (name.equals("name") && call.path.contains("/glossary/")) {
            value = NODES.stringNode("Term");
        } else {
            for (JsonNode candidate : call.operation.path("parameters")) {
                if (candidate.path("name").asString().equals(name)) {
                    if (candidate.path("in").asString().equals("query")
                            && !candidate.path("required").asBoolean(false)) {
                        return null;
                    }
                    value = sample(name, candidate.path("schema"), 0);
                }
            }
        }
        return JSON.convertValue(value, JSON.constructType(parameter.getParameterizedType()));
    }

    /** Where every field is optional: what the wiki has now, or else the title or name. */
    private static JsonNode current(Call call, JsonNode schema) {
        while (schema.has("$ref")) {
            schema = spec.at(schema.path("$ref").asString().substring(1));
        }
        ObjectNode result = NODES.objectNode();
        String path = Pattern.compile("\\{(\\w+)}").matcher(call.path)
                .replaceAll(match -> values.getOrDefault(match.group(1), UNKNOWN_ID));
        for (WikiJsClient client : List.of(administrator, user)) {
            var answer = client.send("GET", path, null, null).join();
            if (answer.getStatusCode() == 200 && result.isEmpty()) {
                JsonNode now = JSON.readTree(answer.getResponseBody());
                for (String field : schema.path("properties").propertyNames()) {
                    if (now.has(field) && !now.path(field).isNull() && fits(now.path(field),
                            schema.path("properties").path(field))) {
                        result.set(field, now.path(field));
                    }
                }
            }
        }
        for (String field : List.of("title", "name")) {
            if (result.isEmpty() && schema.path("properties").has(field)) {
                result.put(field, "Test");
            }
        }
        return result;
    }

    /** The wiki answers some fields in another form than it accepts. */
    private static boolean fits(JsonNode value, JsonNode schema) {
        String type = schema.path("type").asString("");
        return (!type.equals("object") || value.isObject()) && (!type.equals("array") || value.isArray());
    }

    // ---- Values ----

    /** The smallest value the schema allows, with IDs of things that exist. */
    private static JsonNode sample(String name, JsonNode schema, int depth) {
        while (schema.has("$ref")) {
            schema = spec.at(schema.path("$ref").asString().substring(1));
        }
        for (String choice : List.of("oneOf", "anyOf")) {
            if (schema.has(choice) && !schema.has("properties")) {
                return sample(name, schema.path(choice).path(0), depth);
            }
        }
        if (schema.has("allOf")) {
            ObjectNode merged = NODES.objectNode();
            JsonNode parts = schema.path("allOf");
            // A part may only say what is required of the properties in another.
            ObjectNode properties = NODES.objectNode();
            ArrayNode required = NODES.arrayNode();
            for (JsonNode part : parts) {
                JsonNode resolved = part.has("$ref") ? spec.at(part.path("$ref").asString().substring(1)) : part;
                resolved.path("properties").properties().forEach(
                        property -> properties.set(property.getKey(), property.getValue()));
                resolved.path("required").forEach(required::add);
            }
            merged.put("type", "object").set("properties", properties);
            merged.set("required", required);
            return sample(name, merged, depth);
        }
        if (name.equals("isEditLocked")) {
            return NODES.booleanNode(false);
        }
        if (schema.has("enum")) {
            return schema.path("enum").path(0);
        }
        String type = schema.path("type").isArray()
                ? schema.path("type").path(0).asString() : schema.path("type").asString("string");
        return switch (type) {
            case "object" -> {
                ObjectNode result = NODES.objectNode();
                for (JsonNode required : schema.path("required")) {
                    JsonNode property = schema.path("properties").path(required.asString());
                    result.set(required.asString(), sample(required.asString(), property, depth + 1));
                }
                for (String group : List.of("submitterGroups", "reviewerGroups")) {
                    if (!result.isEmpty() && schema.path("properties").has(group)) {
                        result.putArray(group).add(values.get("groupId"));
                    }
                }
                yield result;
            }
            case "array" -> {
                ArrayNode result = NODES.arrayNode();
                if (schema.path("minItems").asInt(0) > 0 && depth < 6) {
                    result.add(sample(name, schema.path("items"), depth + 1));
                }
                yield result;
            }
            case "boolean" -> NODES.booleanNode(true);
            case "integer", "number" -> NODES.numberNode(schema.path("minimum").asLong(1));
            case "null" -> NODES.nullNode();
            default -> NODES.stringNode(text(name, schema));
        };
    }

    private static String text(String name, JsonNode schema) {
        if (values.containsKey(name)) {
            return values.get(name);
        }
        return switch (schema.path("format").asString("")) {
            case "uuid" -> name.equals("groups") ? values.getOrDefault("groupId", UNKNOWN_ID) : UNKNOWN_ID;
            case "email" -> "someone@example.com";
            case "date-time" -> "2030-01-01T00:00:00.000Z";
            default -> switch (name) {
                case "path", "pathName", "folderPath" -> "test" + ++count;
                case "ref" -> "test";
                case "module" -> "local";
                case "securityCode" -> "123456";
                case "digest" -> "0".repeat(64);
                case "locale", "code" -> "en";
                case "editor" -> "markdown";
                case "fileName" -> "test.png";
                case "prefix" -> "mdi";
                case "icons" -> "mdi:home";
                case "url" -> "https://example.com";
                case "hostname" -> "new.example.com";
                case "password", "newPassword" -> "Another-Passw0rd";
                default -> "test1";
            };
        };
    }
}
