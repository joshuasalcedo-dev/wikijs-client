package io.joshuasalcedo.wikijs.client;

/**
 * Receives the outcome of requests, either of a single one or, registered with the {@link ResponsePublisher},
 * of many. Always called asynchronously on a virtual thread, so it may block.
 *
 * @param <T> what the request returns
 */
@FunctionalInterface
public interface ResponseHandler<T> {

    /** Called with the result. May be null when the server sends no body. */
    void onResponse(T response);

    /**
     * Called when the request failed: no connection, a timeout, an unreadable body or, for typed calls,
     * an HTTP error status ({@link WikiJsApiException}).
     */
    default void onError(Throwable error) {
    }

    /** Override this instead of {@link #onResponse(Object)} to also learn which request was answered. */
    default void onResponse(RequestInfo request, T response) {
        onResponse(response);
    }

    /** Override this instead of {@link #onError(Throwable)} to also learn which request failed. */
    default void onError(RequestInfo request, Throwable error) {
        onError(error);
    }
}
