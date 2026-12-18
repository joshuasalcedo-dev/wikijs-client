package io.joshuasalcedo.wikijs.client;

import java.util.concurrent.TimeoutException;

/** No complete answer arrived: the wiki is unreachable, or it took too long. The request may have been carried out. */
public final class WikiJsConnectionException extends WikiJsException {

    WikiJsConnectionException(String request, Throwable cause) {
        super(request + " got no answer: " + cause, cause);
    }

    public boolean isTimeout() {
        return getCause() instanceof TimeoutException;
    }
}
