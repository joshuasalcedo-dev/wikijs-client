package io.joshuasalcedo.wikijs.client;

/**
 * A request that failed. Every failed call ends in one of these, so a {@code switch} over them can be complete.
 * {@link java.util.concurrent.CompletableFuture#join} wraps it in a CompletionException; a {@link ResponseHandler}
 * receives it directly.
 */
public abstract sealed class WikiJsException extends RuntimeException
        permits WikiJsApiException, WikiJsConnectionException, WikiJsInvalidResponseException {

    WikiJsException(String message, Throwable cause) {
        super(message, cause);
    }
}
