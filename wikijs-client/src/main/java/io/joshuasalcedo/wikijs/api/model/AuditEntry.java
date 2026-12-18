// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/// @param ts RFC 3339 Date Time
/// @param action What was done, camelCase. A translation key rather than a sentence — the interface looks it up as `admin.audit.actions.<action>`.
/// @param clientIP Address the request came from.
/// @param userId The account that acted, while it exists. Null once it is deleted, and null for an action nobody was signed in for — the name and email on `meta.actor` are what the entry is read by then.
/// @param meta What the action touched, plus an `actor` block holding the email, display name and address the requester had at the time. Never carries a secret, and never the content of a change — a page edit records the `pageHistory` version its change produced instead.
public record AuditEntry(
        UUID id,
        OffsetDateTime ts,
        AuditKind kind,
        String action,
        String clientIP,
        UUID userId,
        Map<String, Object> meta
) {
}
