// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param state `pending` until an event reaches it, then the outcome of the most recent delivery.
/// @param lastErrorMessage Why the last delivery failed. Null unless the state is `error`.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
public record Hook(
        UUID id,
        String name,
        List<String> events,
        String url,
        Boolean includeMetadata,
        Boolean includeContent,
        Boolean acceptUntrusted,
        String authHeader,
        State state,
        String lastErrorMessage,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    /// `pending` until an event reaches it, then the outcome of the most recent delivery.
    public enum State {
        PENDING("pending"),
        SUCCESS("success"),
        ERROR("error");

        private final String value;

        State(String value) {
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
