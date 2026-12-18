package io.joshuasalcedo.wikijs.client;

/** The request succeeded, but the answer is not what this version of the client expects, such as a login page. */
public final class WikiJsInvalidResponseException extends WikiJsException {

    private final String responseBody;

    WikiJsInvalidResponseException(String request, String responseBody, Throwable cause) {
        super(request + " answered something unexpected: " + WikiJsApiException.excerpt(responseBody), cause);
        this.responseBody = responseBody;
    }

    public String responseBody() {
        return responseBody;
    }
}
