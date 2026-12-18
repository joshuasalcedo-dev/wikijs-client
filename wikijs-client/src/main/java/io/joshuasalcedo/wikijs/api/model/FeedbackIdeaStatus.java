// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param commentId The comment posted with the latest change, while it exists.
public record FeedbackIdeaStatus(
        FeedbackStatus status,
        OffsetDateTime updatedAt,
        UUID updatedById,
        String updatedByName,
        UUID commentId
) {
}
