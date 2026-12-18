package io.joshuasalcedo.wikijs.client;

/** HTTP 5xx: Wiki.js, something it depends on, or a proxy in front of it failed. */
public final class WikiJsServerException extends WikiJsApiException {

    WikiJsServerException(Details details) {
        super(details);
    }
}
