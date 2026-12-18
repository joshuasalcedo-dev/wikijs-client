// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.UUID;

/// @param reason `nameTaken`: another term already holds one of the names. `stale`: somebody saved the term after the caller opened it.
/// @param field For `nameTaken`, which of the caller’s fields holds the name.
/// @param name For `nameTaken`, the name that is held.
/// @param holder For `nameTaken`, the term holding it.
public record GlossaryConflict(
        Boolean ok,
        Long statusCode,
        String error,
        String message,
        Reason reason,
        Field field,
        String name,
        Holder holder,
        GlossaryTerm current
) {

    /// `nameTaken`: another term already holds one of the names. `stale`: somebody saved the term after the caller opened it.
    public enum Reason {
        NAME_TAKEN("nameTaken"),
        STALE("stale");

        private final String value;

        Reason(String value) {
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

    /// For `nameTaken`, which of the caller’s fields holds the name.
    public enum Field {
        TERM("term"),
        ALIASES("aliases");

        private final String value;

        Field(String value) {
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

    /// For `nameTaken`, the term holding it.
    public record Holder(
            UUID id,
            String term
    ) {
    }
}
