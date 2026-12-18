package io.joshuasalcedo.wikijs.property;

public record ClientConfiguration(
        String host,
        String personalAccessToken
) {

    /** Leaves out the token, so that it does not end up in logs. */
    @Override
    public String toString() {
        return "ClientConfiguration[host=" + host + "]";
    }
}
