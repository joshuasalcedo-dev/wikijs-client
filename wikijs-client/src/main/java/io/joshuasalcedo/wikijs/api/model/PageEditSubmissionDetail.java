// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
/// @param isStale The page has changed since this was written against it, so accepting it wholesale would undo whatever changed in between.
/// @param content What the suggestion proposes the page should say.
/// @param pageContent What it currently says.
/// @param patch Unified diff against the page as it stood when the suggestion was made.
public record PageEditSubmissionDetail(
        UUID id,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        Boolean isStale,
        PageValue page,
        Author author,
        String content,
        String pageContent,
        String patch
) {

    public record PageValue(
            UUID id,
            String path,
            String title,
            String locale
    ) {
    }

    /// @param id Null for a guest, who has no account.
    public record Author(
            String id,
            String name,
            String email,
            Boolean isGuest
    ) {
    }
}
