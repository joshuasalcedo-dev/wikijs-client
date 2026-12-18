package io.joshuasalcedo.wikijs.client;

import java.time.Duration;

/**
 * The request an outcome belongs to.
 *
 * @param path     without the query, which may hold tokens
 * @param duration from sending the request to having its result
 */
public record RequestInfo(String method, String path, Duration duration) {

    @Override
    public String toString() {
        return method + " " + path;
    }
}
