package io.joshuasalcedo.wikijs.client;

/** The server answered a typed call with an unexpected status. */
public final class WikiJsApiException extends RuntimeException {

    private final int statusCode;
    private final String responseBody;

    public WikiJsApiException(String request, int statusCode, String responseBody) {
        super(request + " answered HTTP " + statusCode + ": "
                + responseBody.substring(0, Math.min(responseBody.length(), 500)));
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    public int statusCode() {
        return statusCode;
    }

    public String responseBody() {
        return responseBody;
    }
}
