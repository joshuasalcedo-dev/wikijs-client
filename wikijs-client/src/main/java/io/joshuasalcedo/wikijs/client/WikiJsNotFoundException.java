package io.joshuasalcedo.wikijs.client;

/** HTTP 404. */
public final class WikiJsNotFoundException extends WikiJsApiException {

    WikiJsNotFoundException(Details details) {
        super(details);
    }
}
