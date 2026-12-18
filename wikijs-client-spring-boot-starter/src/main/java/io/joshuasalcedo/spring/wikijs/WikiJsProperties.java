package io.joshuasalcedo.spring.wikijs;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the Wiki.js client.
 *
 * @param enabled whether to create the client
 * @param host    address of the wiki, such as https://wiki.example.com
 * @param token   personal access token or API key
 */
@ConfigurationProperties("wikijs")
public record WikiJsProperties(@DefaultValue("true") boolean enabled, String host, String token) {

    /** Leaves out the token, so that it does not end up in logs. */
    @Override
    public String toString() {
        return "WikiJsProperties[enabled=" + enabled + ", host=" + host + "]";
    }
}
