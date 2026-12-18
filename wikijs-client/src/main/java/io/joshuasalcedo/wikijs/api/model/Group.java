// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param isSystem System groups cannot be deleted.
/// @param userCount Number of users assigned to this group.
/// @param isProvisioned Whether a SCIM client owns this group. See the same field on `UserCore`; it gates deletion through the provisioning endpoint in the same way.
/// @param isElevated Whether this group carries a permission that administers the wiki (`write:users`, `manage:users`, `write:groups`, `manage:groups`, `manage:scim`, `manage:system`). Membership of such a group is itself a privilege, so only `manage:system` may move a user in or out of one. A flag rather than the permissions themselves, so that a caller who may not read a group can still be told which ones are out of bounds.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
/// @param permissions Global permissions granted to members of this group.
/// @param tfaRequired Whether every member must sign in with two-factor authentication.
public record Group(
        UUID id,
        String name,
        Boolean isSystem,
        Double userCount,
        Boolean isProvisioned,
        Boolean isElevated,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<String> permissions,
        List<GroupRule> rules,
        String redirectOnLogin,
        String redirectOnFirstLogin,
        String redirectOnLogout,
        Boolean tfaRequired
) {
}
