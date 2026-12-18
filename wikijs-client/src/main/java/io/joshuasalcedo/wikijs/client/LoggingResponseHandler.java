package io.joshuasalcedo.wikijs.client;

import org.asynchttpclient.Response;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.RecordComponent;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Writes one readable line per request, such as {@code GET /_api/sites/1/pages/2 -> Page 2 (35 ms)}.
 * Of the response only its type and ID are logged, never its contents.
 */
public final class LoggingResponseHandler<T> implements ResponseHandler<T> {

    private final Consumer<String> output;

    /** Logs to the console. */
    public LoggingResponseHandler() {
        this(System.out::println);
    }

    /** Logs elsewhere, for example {@code new LoggingResponseHandler<>(log::info)}. */
    public LoggingResponseHandler(Consumer<String> output) {
        this.output = Objects.requireNonNull(output, "output");
    }

    @Override
    public void onResponse(T response) {
        output.accept(identity(response));
    }

    @Override
    public void onResponse(RequestInfo request, T response) {
        output.accept(request + " -> " + identity(response) + " (" + request.duration().toMillis() + " ms)");
    }

    @Override
    public void onError(Throwable error) {
        output.accept("FAILED: " + reason(error));
    }

    @Override
    public void onError(RequestInfo request, Throwable error) {
        output.accept(request + " -> FAILED: " + reason(error) + " (" + request.duration().toMillis() + " ms)");
    }

    private static String identity(Object response) {
        return switch (response) {
            case null -> "no content";
            case Response raw -> "HTTP " + raw.getStatusCode();
            case byte[] bytes -> bytes.length + " bytes";
            case Collection<?> items when items.isEmpty() -> "empty list";
            case Collection<?> items -> items.size() + " x " + items.iterator().next().getClass().getSimpleName();
            case Record item -> recordIdentity(item);
            default -> response.getClass().getSimpleName();
        };
    }

    /** "Page 123", also when the page is wrapped, as in the answer to creating one. */
    private static String recordIdentity(Record item) {
        Object id = component(item, "id");
        if (id != null) {
            return item.getClass().getSimpleName() + " " + id;
        }
        for (RecordComponent component : item.getClass().getRecordComponents()) {
            if (component(item, component.getName()) instanceof Record nested && component(nested, "id") != null) {
                return recordIdentity(nested);
            }
        }
        return item.getClass().getSimpleName();
    }

    private static Object component(Record item, String name) {
        try {
            for (RecordComponent component : item.getClass().getRecordComponents()) {
                if (component.getName().equals(name)) {
                    return component.getAccessor().invoke(item);
                }
            }
        } catch (ReflectiveOperationException e) {
            // Not readable from here, so it is logged without an ID.
        }
        return null;
    }

    private static String reason(Throwable error) {
        if (!(error instanceof WikiJsApiException api)) {
            return error.getClass().getSimpleName() + ": " + error.getMessage();
        }
        String message = "";
        try {
            message = JsonMapper.shared().readTree(api.responseBody()).path("message").asString("");
        } catch (JacksonException e) {
            // Not JSON, for example an error page of a proxy. The status has to do.
        }
        return "HTTP " + api.statusCode() + (message.isEmpty() ? "" : " " + message);
    }
}
