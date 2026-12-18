// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param mode The scale. Only ratings given on it are counted.
/// @param count How many readers have rated the page.
/// @param average Mean rating: 1 to 5 for stars, -1 to 1 for thumbs. 0 when nobody has rated.
/// @param up Thumbs up. Always 0 under stars.
/// @param down Thumbs down. Always 0 under stars.
public record PageRatingSummary(
        Mode mode,
        Long count,
        Double average,
        Long up,
        Long down
) {

    /// The scale. Only ratings given on it are counted.
    public enum Mode {
        THUMBS("thumbs"),
        STARS("stars");

        private final String value;

        Mode(String value) {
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
}
