// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param isProvisioned Whether a SCIM client owns this account. Set by the first provisioning write, so an account created here is adopted by a directory that later claims it — and it is what gates deprovisioning: `DELETE /_scim/v2/Users/:id` answers 404 for an account no directory owns.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
/// @param lastLoginAt RFC 3339 Date Time, or null if the user has never logged in
public record UserCore(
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
        OffsetDateTime lastLoginAt
) {
}
