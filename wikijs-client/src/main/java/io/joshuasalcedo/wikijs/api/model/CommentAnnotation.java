// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param position Where it comes in its comment, from 0.
/// @param note What was said about the passage. Markdown, rendered the way a comment is.
/// @param resolvedAt When it was marked done, or null while it is open.
/// @param resolvedByName Who marked it done, while that account exists.
public record CommentAnnotation(
        UUID id,
        UUID commentId,
        Long position,
        String note,
        CommentAnchor anchor,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime resolvedAt,
        UUID resolvedById,
        String resolvedByName
) {
}
