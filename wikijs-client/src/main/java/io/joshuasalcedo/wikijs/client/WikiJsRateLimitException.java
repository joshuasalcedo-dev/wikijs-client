package io.joshuasalcedo.wikijs.client;

import java.time.Duration;

/** HTTP 429: too many attempts. */
public final class WikiJsRateLimitException extends WikiJsApiException {

    private final Duration retryAfter;

    WikiJsRateLimitException(Details details, String retryAfter) {
        super(details);
        this.retryAfter = retryAfter != null && retryAfter.matches("\\d{1,9}")
                ? Duration.ofSeconds(Long.parseLong(retryAfter)) : null;
    }

    /** How long to wait before the next attempt, or null if the wiki did not say. */
    public Duration retryAfter() {
        return retryAfter;
    }
}
