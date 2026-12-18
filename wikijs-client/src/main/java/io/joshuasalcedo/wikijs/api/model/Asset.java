// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.UUID;

/// @param fileExt Lowercase, without the dot.
/// @param fileSize In bytes.
/// @param folderPath Slash-separated, without a leading or trailing slash. Empty at the site root.
/// @param hasPreview Whether a thumbnail was generated, and `/_thumb/<id>.webp` will serve one.
/// @param width Images only — in pixels, as displayed. Absent when the dimensions could not be read, which is the case for anything uploaded while the Sharp extension was missing.
/// @param height Images only — in pixels, as displayed.
public record Asset(
        UUID id,
        String fileName,
        String fileExt,
        Kind kind,
        String mimeType,
        Long fileSize,
        String folderPath,
        String title,
        Boolean hasPreview,
        Long width,
        Long height,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public enum Kind {
        DOCUMENT("document"),
        IMAGE("image"),
        OTHER("other");

        private final String value;

        Kind(String value) {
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
