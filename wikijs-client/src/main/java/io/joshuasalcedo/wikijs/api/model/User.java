// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param isProvisioned Whether a SCIM client owns this account. Set by the first provisioning write, so an account created here is adopted by a directory that later claims it — and it is what gates deprovisioning: `DELETE /_scim/v2/Users/:id` answers 404 for an account no directory owns.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
/// @param lastLoginAt RFC 3339 Date Time, or null if the user has never logged in
/// @param handle The name this user is mentioned by in a comment, without the `@`. An empty string for somebody who has not set one.
/// @param auth Authentication providers linked to this user. Secrets are never included — `config.isPasswordSet` and `config.isTfaSetup` report their state instead.
/// @param groups Groups this user belongs to.
public record User(
        UUID id,
        String name,
        String email,
        Boolean hasAvatar,
        Boolean isSystem,
        Boolean isActive,
        Boolean isVerified,
        Boolean isProvisioned,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime lastLoginAt,
        String handle,
        Map<String, Object> meta,
        Map<String, Object> prefs,
        List<AuthItem> auth,
        List<GroupsItem> groups
) {

    public record AuthItem(
            UUID authId,
            String authName,
            String strategyKey,
            String strategyIcon,
            Map<String, Object> config
    ) {
    }

    public record GroupsItem(
            UUID id,
            String name
    ) {
    }
}
