// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param updatedAt When the page last changed, which is what watching it is about.
/// @param watchedAt When the caller started watching it.
public record WatchedPage(
        UUID pageId,
        String path,
        String locale,
        String title,
        String description,
        String icon,
        OffsetDateTime updatedAt,
        OffsetDateTime watchedAt
) {
}
