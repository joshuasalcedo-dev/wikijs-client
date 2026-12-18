package io.joshuasalcedo.wikijs.client;

/** Neither success nor an error, such as a redirect to a login page. */
public final class WikiJsUnexpectedStatusException extends WikiJsApiException {

    WikiJsUnexpectedStatusException(Details details) {
        super(details);
    }
}
