package io.joshuasalcedo.spring.wikijs.graphql;

import graphql.execution.DataFetcherResult;
import graphql.schema.DataFetcher;
import graphql.schema.DataFetchingEnvironment;
import graphql.schema.idl.RuntimeWiring;
import io.joshuasalcedo.spring.wikijs.graphql.WikiGraphQlSchema.Operation;
import io.joshuasalcedo.wikijs.api.PagesApi.GetPagesByPageIdOrHashOptions;
import io.joshuasalcedo.wikijs.api.PagesApi.GetPagesSearchResponse;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.client.PageHash;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import org.asynchttpclient.Response;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Calls the method of the client that belongs to a field. Every fetcher returns the future of the client, so no thread
 * waits for the wiki. The ID of the site is kept as local context, for the fields that lead on from a page.
 */
final class WikiGraphQlFetchers {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** Something in the query has the wrong form. */
    static final class InvalidInputException extends RuntimeException {
        InvalidInputException(String message) {
            super(message);
        }
    }

    private final WikiJsApi api;
    private final WikiGraphQlSchema schema;

    WikiGraphQlFetchers(WikiJsApi api, WikiGraphQlSchema schema) {
        this.api = api;
        this.schema = schema;
    }

    void addTo(RuntimeWiring.Builder wiring, boolean mutations) {
        wiring.scalar(WikiGraphQlScalars.LONG).scalar(WikiGraphQlScalars.JSON);
        add(wiring, "Query", "wiki", this::wiki);
        for (Operation operation : schema.operations()) {
            if (operation.reads() || mutations) {
                add(wiring, operation.reads() ? "Query" : "Mutation", operation.field(),
                        environment -> call(operation, environment, Map.of()));
            }
        }
        add(wiring, "WikiSite", "page", environment -> page(environment.<Site>getSource().id(),
                PageHash.of(environment.getArgument("path")), environment.getArgument("locale"), environment));
        add(wiring, "WikiGetPagesSearchResponse_ResultsItem", "page", environment -> page(site(environment),
                environment.<GetPagesSearchResponse.ResultsItem>getSource().id().toString(), null, environment));
        for (Operation operation : schema.links().get("WikiSite")) {
            add(wiring, "WikiSite", operation.field(), environment -> call(operation, environment,
                    Map.of("siteId", environment.<Site>getSource().id())));
        }
        for (Operation operation : schema.links().get("WikiPage")) {
            add(wiring, "WikiPage", operation.field(), environment -> call(operation, environment,
                    Map.of("siteId", site(environment), "pageId", environment.<Page>getSource().id())));
        }
    }

    private static void add(RuntimeWiring.Builder wiring, String type, String field, DataFetcher<?> fetcher) {
        wiring.type(type, builder -> builder.dataFetcher(field, fetcher));
    }

    private CompletableFuture<Site> wiki(DataFetchingEnvironment environment) {
        String id = environment.getArgument("siteId");
        return orNull(api.sites().getSitesBySiteIdorHostname(id == null ? "current" : id, null, null));
    }

    private CompletableFuture<DataFetcherResult<Object>> page(
            UUID siteId, String idOrHash, String locale, DataFetchingEnvironment environment) {
        boolean withContent = environment.getSelectionSet().contains("content");
        var options = new GetPagesByPageIdOrHashOptions(withContent ? true : null, locale, null);
        return orNull(api.pages().getPagesByPageIdOrHash(siteId, idOrHash, options, null))
                .thenApply(page -> inSite(siteId, page));
    }

    private static UUID site(DataFetchingEnvironment environment) {
        if (environment.getLocalContext() instanceof UUID siteId) {
            return siteId;
        }
        throw new InvalidInputException("The site of this page is not known");
    }

    private CompletableFuture<DataFetcherResult<Object>> call(
            Operation operation, DataFetchingEnvironment environment, Map<String, Object> given) throws Exception {
        Parameter[] parameters = operation.method().getParameters();
        Object[] arguments = new Object[parameters.length];
        UUID siteId = environment.getLocalContext() instanceof UUID context ? context : null;
        for (int i = 0; i < parameters.length; i++) {
            String name = parameters[i].getName();
            arguments[i] = given.containsKey(name) ? given.get(name)
                    : input(environment.getArgument(name), parameters[i].getParameterizedType(), name);
            if (name.equals("siteId") && arguments[i] instanceof UUID id) {
                siteId = id;
            }
        }
        UUID site = siteId;
        CompletableFuture<?> answer;
        try {
            answer = (CompletableFuture<?>) operation.method().invoke(operation.group().invoke(api), arguments);
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof Exception cause ? cause : e;
        }
        return (operation.reads() ? orNull(answer) : answer)
                .thenApply(value -> inSite(site, operation.answer() == Void.class ? true : output(value)));
    }

    private static DataFetcherResult<Object> inSite(UUID siteId, Object data) {
        return DataFetcherResult.newResult().data(data).localContext(siteId).build();
    }

    /** What does not exist is null in GraphQL, and not an error. */
    private static <T> CompletableFuture<T> orNull(CompletableFuture<T> future) {
        return future.exceptionallyCompose(error -> {
            Throwable cause = error instanceof CompletionException && error.getCause() != null
                    ? error.getCause() : error;
            return cause instanceof WikiJsNotFoundException
                    ? CompletableFuture.completedFuture(null) : CompletableFuture.failedFuture(cause);
        });
    }

    private static Object output(Object value) {
        return switch (value) {
            case byte[] bytes -> Base64.getEncoder().encodeToString(bytes);
            case JsonNode json -> JSON.convertValue(json, Object.class);
            case Response response -> {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("status", response.getStatusCode());
                result.put("location", response.getHeader("Location"));
                result.put("body", response.getResponseBody());
                yield result;
            }
            case null, default -> value;
        };
    }

    // ---- Input ----

    private static Object input(Object value, Type type, String name) {
        if (value == null) {
            return null;
        }
        try {
            if (type instanceof ParameterizedType generic) {
                if (generic.getRawType() != List.class) {
                    return JSON.convertValue(value, JSON.constructType(type));
                }
                List<Object> items = new ArrayList<>();
                for (Object item : (List<?>) value) {
                    items.add(input(item, generic.getActualTypeArguments()[0], name));
                }
                return items;
            }
            Class<?> simple = (Class<?>) type;
            if (simple == UUID.class) {
                return UUID.fromString(value.toString());
            } else if (simple == OffsetDateTime.class) {
                return OffsetDateTime.parse(value.toString());
            } else if (simple == JsonNode.class) {
                return JSON.valueToTree(value);
            } else if (simple == Upload.class) {
                Map<?, ?> upload = (Map<?, ?>) value;
                return Upload.of(Base64.getDecoder().decode((String) upload.get("base64")),
                        (String) upload.get("contentType"));
            } else if (simple.isEnum()) {
                return Arrays.stream(simple.getEnumConstants())
                        .filter(constant -> ((Enum<?>) constant).name().equals(value)).findFirst().orElseThrow();
            } else if (simple.isRecord()) {
                return record((Map<?, ?>) value, simple);
            }
            return value;
        } catch (IllegalArgumentException | DateTimeException | JacksonException e) {
            throw new InvalidInputException("Invalid value for " + name + ": " + e.getMessage());
        }
    }

    private static Object record(Map<?, ?> fields, Class<?> type) {
        RecordComponent[] components = type.getRecordComponents();
        Object[] values = new Object[components.length];
        Class<?>[] types = new Class<?>[components.length];
        for (int i = 0; i < components.length; i++) {
            types[i] = components[i].getType();
            values[i] = input(fields.get(components[i].getName()), components[i].getGenericType(),
                    components[i].getName());
        }
        try {
            return type.getDeclaredConstructor(types).newInstance(values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create " + type, e);
        }
    }
}
