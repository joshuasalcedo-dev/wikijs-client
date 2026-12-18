package io.joshuasalcedo.wikijs.client;

/** The wiki does not accept the input: HTTP 400, 413, 415, 422, or another 4xx without an exception of its own. */
public final class WikiJsBadRequestException extends WikiJsApiException {

    WikiJsBadRequestException(Details details) {
        super(details);
    }
}
