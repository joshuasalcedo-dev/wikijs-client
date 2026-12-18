package io.joshuasalcedo.wikijs.client;

/** HTTP 403: the token lacks a scope or permission, or the operation refuses personal access tokens. */
public final class WikiJsForbiddenException extends WikiJsApiException {

    WikiJsForbiddenException(Details details) {
        super(details);
    }
}
