// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param namespace The UUIDv5 namespace this import derives its record ids in.
/// @param progress Records written so far, per stream.
public record ImportSession(
        UUID id,
        UUID namespace,
        String source,
        List<SitesItem> sites,
        List<String> includes,
        Boolean overwrite,
        HtmlConversion htmlConversion,
        Editor editor,
        State state,
        Map<String, Long> progress,
        List<String> warnings,
        String createdAt,
        String updatedAt
) {

    public record SitesItem(
            String sourceId,
            UUID siteId
    ) {
    }

    public enum HtmlConversion {
        MARKDOWN("markdown"),
        HTML("html");

        private final String value;

        HtmlConversion(String value) {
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

    public enum Editor {
        VISUAL("visual"),
        MARKDOWN("markdown");

        private final String value;

        Editor(String value) {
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

    public enum State {
        OPEN("open"),
        FINISHED("finished"),
        FAILED("failed");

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
