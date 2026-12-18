// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param categories The board’s category tags this idea carries, in the board’s order.
/// @param viewerVoted Whether the requester holds an upvote on it. Always false for a guest.
/// @param commentsCount Comments in its discussion. 0 where the site does not use the built-in provider.
/// @param authorId Who submitted it: the page’s creator, not its last editor.
/// @param lastActivityAt The latest of an edit, a status change and a comment.
public record FeedbackIdea(
        UUID id,
        String path,
        String title,
        String description,
        FeedbackStatus status,
        List<String> categories,
        List<String> tags,
        Long upvotes,
        Boolean viewerVoted,
        Long commentsCount,
        UUID authorId,
        String authorName,
        OffsetDateTime createdAt,
        OffsetDateTime lastActivityAt
) {
}
