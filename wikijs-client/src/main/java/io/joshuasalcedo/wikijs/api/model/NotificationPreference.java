// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param section The heading the Profile screen lists it under.
/// @param email The choice as stored, which has no effect while `emailAllowed` is false.
/// @param emailAllowed Whether the administrator lets this category be emailed. False while its section is in-app only; the screen hides the email choice then, and a change to it is ignored.
public record NotificationPreference(
        String key,
        Section section,
        Boolean inApp,
        Boolean email,
        Boolean emailAllowed,
        Defaults defaults
) {

    /// The heading the Profile screen lists it under.
    public enum Section {
        WATCHING("watching"),
        DISCUSSIONS("discussions"),
        REVIEWS("reviews"),
        EVERYTHING("everything");

        private final String value;

        Section(String value) {
            this.value = value;
        }

        @JsonValue
        public String value() {
            return value;
        }

        @Override
        public String toString() {
            return value;
        }
    }

    public record Defaults(
            Boolean inApp,
            Boolean email
    ) {
    }
}
