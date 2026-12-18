package io.joshuasalcedo.wikijs.client;

/** HTTP 423: the page, or a page in the folder, is locked. */
public final class WikiJsLockedException extends WikiJsApiException {

    WikiJsLockedException(Details details) {
        super(details);
    }
}
