// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/// @param category What kind of notification this is: `watchedPage`, `watchedPageComment`, `commentReply`, `mention`, `reviewRequested`, `pageCreated` or `pageDeleted`.
/// @param variant What happened, within the category — `edited`, `moved`, `published`, `unpublished`, `scheduled`, `deleted`, `new`, `updated`, `created`, `restored`. The latest one, for an entry that absorbed several events.
/// @param count How many events this entry stands for. A page saved ten times while nobody looked is one entry with a count of ten.
/// @param pageId The page it is about, while that page exists.
/// @param commentId The comment it is about, while that comment exists.
/// @param actorId Who did it, while their account exists. Null for a guest, whose name is in `data.actorName`.
/// @param data A snapshot of what the entry is about, taken when it happened, so that it can still be drawn after the page has moved or gone: `page` (`id`, `title`, `path`, `locale`), `actorName`, `variants` (every variant absorbed), `previousPath`, `submissionId`, `origin` (`import` or `bulk` when nobody did it by hand), and `excerpt` — a comment’s first lines, present only while the comment exists. A comment on a password-protected page this session has not unlocked carries `excerptWithheld: true` instead of `excerpt`.
/// @param updatedAt When the entry last absorbed an event, which is what the inbox sorts by.
public record Notification(
        UUID id,
        String category,
        String variant,
        Long count,
        UUID pageId,
        UUID commentId,
        UUID actorId,
        Map<String, Object> data,
        Boolean isRead,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
