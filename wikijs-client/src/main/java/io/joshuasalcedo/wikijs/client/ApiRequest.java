package io.joshuasalcedo.wikijs.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

/** Describes one typed API call. Used by the generated API classes. */
public final class ApiRequest {

    final String method;
    Object jsonBody;
    Object formBody;
    Upload upload;
    boolean longRunning;
    private String path;
    private final StringBuilder query = new StringBuilder();

    private ApiRequest(String method, String path) {
        this.method = method;
        this.path = path;
    }

    public static ApiRequest of(String method, String pathTemplate) {
        return new ApiRequest(method, pathTemplate);
    }

    /** Fills in a {placeholder} of the path. */
    public ApiRequest path(String name, Object value) {
        String text = Objects.requireNonNull(value, name).toString();
        // These would silently address a different endpoint.
        if (text.isBlank() || text.equals(".") || text.equals("..")) {
            throw new IllegalArgumentException("invalid " + name + ": '" + text + "'");
        }
        path = path.replace("{" + name + "}", encode(text));
        return this;
    }

    /** Adds a query parameter. Null is left out, and a collection repeats the parameter. */
    public ApiRequest query(String name, Object value) {
        if (value instanceof Collection<?> values) {
            values.forEach(item -> query(name, item));
        } else if (value != null) {
            query.append(query.isEmpty() ? '?' : '&').append(encode(name)).append('=').append(encode(value.toString()));
        }
        return this;
    }

    public ApiRequest query(Map<String, ?> values) {
        if (values != null) {
            values.forEach(this::query);
        }
        return this;
    }

    public ApiRequest json(Object body) {
        this.jsonBody = body;
        return this;
    }

    public ApiRequest form(Object body) {
        this.formBody = body;
        return this;
    }

    public ApiRequest upload(Upload body) {
        this.upload = Objects.requireNonNull(body, "upload");
        this.longRunning = true;
        return this;
    }

    public ApiRequest longRunning() {
        this.longRunning = true;
        return this;
    }

    /** Without the query, which may hold tokens. */
    String path() {
        return path;
    }

    String pathAndQuery() {
        return path + query;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
