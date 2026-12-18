package io.joshuasalcedo.wikijs.client;

/**
 * The request clashes with what exists, such as a page at the same path: HTTP 409, and duplicates answered with 400.
 */
public final class WikiJsConflictException extends WikiJsApiException {

    WikiJsConflictException(Details details) {
        super(details);
    }
}
