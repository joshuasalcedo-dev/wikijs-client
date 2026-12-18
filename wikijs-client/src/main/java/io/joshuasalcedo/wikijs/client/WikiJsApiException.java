package io.joshuasalcedo.wikijs.client;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.regex.Pattern;

/** The server answered a typed call with an error status. */
public abstract sealed class WikiJsApiException extends WikiJsException
        permits WikiJsBadRequestException, WikiJsUnauthorizedException, WikiJsForbiddenException,
        WikiJsNotFoundException, WikiJsConflictException, WikiJsLockedException, WikiJsRateLimitException,
        WikiJsServerException, WikiJsUnexpectedStatusException {

    private static final JsonMapper JSON = new JsonMapper();

    /** Wiki.js answers 400 to these, and 409 to other duplicates. */
    private static final Pattern DUPLICATE = Pattern.compile("(user|site)\\w+Duplicate(Email|Hostname|CatchAll)");

    /** What went wrong, read from the response. */
    record Details(String request, int statusCode, String error, String message, String responseBody) {
    }

    private final Details details;

    WikiJsApiException(Details details) {
        super(details.request + " answered HTTP " + details.statusCode + ": " + details.message, null);
        this.details = details;
    }

    /**
     * @param retryAfter the Retry-After header, or null
     * @param location   the Location header, or null
     */
    static WikiJsApiException of(String request, int status, String retryAfter, String location, String body) {
        JsonNode json = parse(body);
        String error = json.path("error").asString(null);
        String message = json.path("message").asString(null);
        if (message == null) {
            message = location != null ? "redirects to " + location : excerpt(body);
        }
        Details details = new Details(request, status, error, message, body);
        if (status == 400 && error != null && DUPLICATE.matcher(error).matches()) {
            return new WikiJsConflictException(details);
        }
        return switch (status) {
            case 401 -> new WikiJsUnauthorizedException(details);
            case 403 -> new WikiJsForbiddenException(details);
            case 404 -> new WikiJsNotFoundException(details);
            case 409 -> new WikiJsConflictException(details);
            case 423 -> new WikiJsLockedException(details);
            case 429 -> new WikiJsRateLimitException(details, retryAfter);
            default -> status >= 500 ? new WikiJsServerException(details)
                    : status >= 400 ? new WikiJsBadRequestException(details)
                    : new WikiJsUnexpectedStatusException(details);
        };
    }

    /** A proxy in front of the wiki may answer with something other than JSON. */
    private static JsonNode parse(String body) {
        try {
            return JSON.readTree(body);
        } catch (JacksonException e) {
            return JSON.missingNode();
        }
    }

    static String excerpt(String body) {
        return body.substring(0, Math.min(body.length(), 500));
    }

    public int statusCode() {
        return details.statusCode;
    }

    /** Name of the error, such as {@code pageDuplicatePath} or {@code NotFoundError}. Null if the wiki gave none. */
    public String error() {
        return details.error;
    }

    /** What the wiki says about it, without the request. Login errors have a code here, such as ERR_LOGIN_FAILED. */
    public String serverMessage() {
        return details.message;
    }

    /** The whole body. Some errors have more in it, such as the current version of a changed glossary term. */
    public String responseBody() {
        return details.responseBody;
    }
}
