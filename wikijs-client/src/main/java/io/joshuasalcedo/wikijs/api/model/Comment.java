// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param parentId The comment this one answers, or null for one that starts a thread. Replies are one level deep: answering a reply attaches the answer to that reply’s own parent.
/// @param content Markdown source, as it was typed. There is no stored HTML — a comment is rendered in the reader’s browser with raw HTML disabled.
/// @param updatedAt Later than `createdAt` for a comment that has been edited.
/// @param authorId Null for a guest, and null again once the account behind it is deleted.
/// @param authorHandle The handle this author is mentioned by, or null if they have not set one.
/// @param isDeleted Whether this is the placeholder a deleted comment leaves for its replies. It carries nothing of what was deleted: empty content, no author, no annotations.
/// @param annotations The passages of the article this comment is about, in the order they were picked. Only a comment that starts a thread has any.
/// @param statusChange The status change this comment was posted with, on a feedback board’s idea — the comment explaining why an idea moved. Null for every other comment.
public record Comment(
        UUID id,
        UUID parentId,
        String content,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        UUID authorId,
        String authorName,
        Boolean authorHasAvatar,
        String authorHandle,
        Boolean isGuest,
        Boolean isDeleted,
        List<CommentAnnotation> annotations,
        StatusChange statusChange
) {

    /// The status change this comment was posted with, on a feedback board’s idea — the comment explaining why an idea moved. Null for every other comment.
    public record StatusChange(
            FeedbackStatus from,
            FeedbackStatus to
    ) {
    }
}
