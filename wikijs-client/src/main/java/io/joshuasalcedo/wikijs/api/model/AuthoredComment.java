// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param parentId The comment this one answers, or null for one that starts a thread.
/// @param excerpt The start of the markdown source, cut at a fixed length with no regard for its syntax -- enough for a line or two of preview, never the whole comment. Empty for a comment whose annotations say everything.
/// @param annotationCount How many passages of the article it annotates.
public record AuthoredComment(
        UUID id,
        UUID parentId,
        String excerpt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        Long annotationCount,
        UUID pageId,
        String pageTitle,
        String pagePath,
        String pageLocale
) {
}
