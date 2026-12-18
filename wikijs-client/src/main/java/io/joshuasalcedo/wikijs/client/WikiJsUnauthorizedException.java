package io.joshuasalcedo.wikijs.client;

/** HTTP 401: the token is not valid, the API is turned off, or an API key was used where a user is needed. */
public final class WikiJsUnauthorizedException extends WikiJsApiException {

    WikiJsUnauthorizedException(Details details) {
        super(details);
    }
}
