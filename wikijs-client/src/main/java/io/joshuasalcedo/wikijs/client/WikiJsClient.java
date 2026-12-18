package io.joshuasalcedo.wikijs.client;

import org.asynchttpclient.AsyncHttpClient;
import org.asynchttpclient.Dsl;
import org.asynchttpclient.Request;
import org.asynchttpclient.RequestBuilder;
import org.asynchttpclient.Response;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Function;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * HTTP client for Wiki.js. Usually a singleton: call {@link #initialize} once, then {@link #getInstance} anywhere.
 * {@link #create} makes separate clients, for example for a second wiki.
 */
public final class WikiJsClient implements AutoCloseable {

    /** For uploads and streamed answers, which can outlast the default request timeout. */
    private static final Duration LONG_TIMEOUT = Duration.ofMinutes(30);

    private static final JsonMapper JSON = JsonMapper.builder()
            .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(NON_NULL))
            // A newer server may send enum values this client does not know yet.
            .enable(EnumFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
            .build();

    private static final Executor ASYNC = Executors.newVirtualThreadPerTaskExecutor();

    private static WikiJsClient instance;

    private final ClientConfiguration configuration;
    private final String baseUrl;
    private final AsyncHttpClient httpClient;
    private final ResponsePublisher publisher = new ResponsePublisher();

    private WikiJsClient(ClientConfiguration configuration) {
        this.configuration = configuration;
        this.baseUrl = toBaseUrl(configuration.host());
        requireText(configuration.personalAccessToken(), "personalAccessToken");
        this.httpClient = Dsl.asyncHttpClient(Dsl.config()
                .setConnectTimeout(Duration.ofSeconds(5))
                .setRequestTimeout(Duration.ofSeconds(30)));
    }

    /** Creates a client that is independent of the singleton. The caller closes it. */
    public static WikiJsClient create(ClientConfiguration configuration) {
        return new WikiJsClient(Objects.requireNonNull(configuration, "configuration"));
    }

    /**
     * Creates the singleton. Repeating the call with an equal configuration returns the existing instance.
     *
     * @throws IllegalStateException if already initialized with a different configuration
     */
    public static synchronized WikiJsClient initialize(ClientConfiguration configuration) {
        Objects.requireNonNull(configuration, "configuration");
        if (instance == null) {
            instance = new WikiJsClient(configuration);
        } else if (!instance.configuration.equals(configuration)) {
            throw new IllegalStateException("WikiJsClient is already initialized with a different configuration");
        }
        return instance;
    }

    /** @throws IllegalStateException if {@link #initialize} has not been called */
    public static synchronized WikiJsClient getInstance() {
        if (instance == null) {
            throw new IllegalStateException("WikiJsClient is not initialized; call initialize(configuration) first");
        }
        return instance;
    }

    /**
     * Sends an authenticated request and returns the raw response, whatever its status.
     *
     * @param path     path relative to the configured host, starting with "/"
     * @param jsonBody JSON body, or null for none
     * @param handler handler for this request, or null for none
     * @return future that completes after the handler, if any, has been called. It only fails, with
     *         {@link WikiJsConnectionException}, if there is no answer.
     */
    public CompletableFuture<Response> send(
            String method, String path, String jsonBody, ResponseHandler<Response> handler) {
        RequestBuilder builder = requestBuilder(method, path);
        if (jsonBody != null) {
            setJson(builder, jsonBody);
        }
        return execute(builder.build(), Response.class, Function.identity(), handler);
    }

    /**
     * Sends a typed request. Used by the generated API classes. An HTTP error status fails the call
     * with a {@link WikiJsApiException}, and any other failure with another {@link WikiJsException}.
     *
     * @param handler handler for this request, or null for none
     */
    public <T> CompletableFuture<T> call(ApiRequest request, TypeReference<T> type, ResponseHandler<T> handler) {
        RequestBuilder builder = requestBuilder(request.method, request.pathAndQuery());
        if (request.jsonBody != null) {
            setJson(builder, JSON.writeValueAsString(request.jsonBody));
        } else if (request.formBody != null) {
            Map<String, Object> form = JSON.convertValue(request.formBody, new TypeReference<>() {
            });
            form.forEach((name, value) -> builder.addFormParam(name, String.valueOf(value)));
        } else if (request.upload != null) {
            builder.setHeader("Content-Type", request.upload.contentType);
            if (request.upload.file != null) {
                builder.setBody(request.upload.file.toFile());
            } else {
                builder.setBody(request.upload.bytes);
            }
        }
        if (request.longRunning) {
            builder.setRequestTimeout(LONG_TIMEOUT).setReadTimeout(LONG_TIMEOUT);
        }
        return execute(builder.build(), rawClass(type.getType()),
                response -> decode(request, response, type), handler);
    }

    /** Decodes and notifies on a virtual thread, so callers never run on, or block, an HTTP I/O thread. */
    private <T> CompletableFuture<T> execute(
            Request request, Class<?> type, Function<Response, T> decoder, ResponseHandler<T> handler) {
        long start = System.nanoTime();
        return httpClient.executeRequest(request).toCompletableFuture().handleAsync((response, error) -> {
            T result = null;
            Throwable failure = error instanceof CompletionException && error.getCause() != null
                    ? error.getCause() : error;
            if (failure != null) {
                failure = new WikiJsConnectionException(describe(request), failure);
            } else {
                try {
                    result = decoder.apply(response);
                } catch (WikiJsException e) {
                    failure = e;
                } catch (JacksonException e) {
                    failure = new WikiJsInvalidResponseException(describe(request), response.getResponseBody(), e);
                }
            }
            RequestInfo info = new RequestInfo(request.getMethod(), request.getUri().getPath(),
                    Duration.ofNanos(System.nanoTime() - start));
            publisher.publish(info, type, result, failure);
            if (handler != null) {
                ResponsePublisher.call(handler, info, result, failure);
            }
            if (failure != null) {
                throw new CompletionException(failure);
            }
            return result;
        }, ASYNC);
    }

    /** Without the query, which may hold search terms. */
    private static String describe(Request request) {
        return request.getMethod() + " " + request.getUri().getPath();
    }

    private static Class<?> rawClass(Type type) {
        return type instanceof ParameterizedType parameterized
                ? (Class<?>) parameterized.getRawType() : (Class<?>) type;
    }

    @SuppressWarnings("unchecked")
    private static <T> T decode(ApiRequest request, Response response, TypeReference<T> reference) {
        Type type = reference.getType();
        int status = response.getStatusCode();
        boolean raw = type == Response.class;
        if (status < 200 || status >= (raw ? 400 : 300)) {
            throw WikiJsApiException.of(request.method + " " + request.path(), status,
                    response.getHeader("Retry-After"), response.getHeader("Location"), response.getResponseBody());
        }
        if (raw) {
            return (T) response;
        }
        if (type == byte[].class) {
            return (T) response.getResponseBodyAsBytes();
        }
        if (type == Void.class || !response.hasResponseBody()) {
            return null;
        }
        String body = response.getResponseBody();
        // Text endpoints answer with HTML, XML or NDJSON, and only sometimes with a JSON string.
        if (type == String.class && !body.startsWith("\"")) {
            return (T) body;
        }
        return JSON.readValue(body, reference);
    }

    /** Where to register handlers that receive the outcome of every request. */
    public ResponsePublisher publisher() {
        return publisher;
    }

    /** Configuration for connecting AI tools to this wiki over MCP. */
    public McpSetup mcp() {
        return new McpSetup(baseUrl + "/_mcp");
    }

    /** Closes the connections. If this is the singleton, it can be initialized again. */
    @Override
    public void close() throws IOException {
        synchronized (WikiJsClient.class) {
            if (instance == this) {
                instance = null;
            }
        }
        httpClient.close();
        publisher.close();
    }

    private RequestBuilder requestBuilder(String method, String path) {
        requireText(method, "method");
        // The leading slash also keeps the token from being sent to a different host.
        if (path == null || !path.startsWith("/")) {
            throw new IllegalArgumentException("path must start with '/'");
        }
        return new RequestBuilder(method)
                .setUrl(baseUrl + path)
                .setHeader("Authorization", "Bearer " + configuration.personalAccessToken())
                .setHeader("Accept", "application/json, */*;q=0.5");
    }

    private static void setJson(RequestBuilder builder, String json) {
        builder.setHeader("Content-Type", "application/json; charset=UTF-8").setBody(json);
    }

    private static String toBaseUrl(String host) {
        String url = requireText(host, "host").strip();
        if (!url.contains("://")) {
            url = "https://" + url;
        }
        return url.replaceAll("/+$", "");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
