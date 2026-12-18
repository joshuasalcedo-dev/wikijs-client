// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param handle The handle this user is mentioned by, without the `@`, or an empty string if they have not set one. Public because it is written into every comment that mentions them.
/// @param timezone IANA time zone name, or an empty string for a user who never picked one — in which case there is no local time to show for them.
/// @param lastLoginAt RFC 3339 Date Time, or null if the user has never logged in
public record PublicUserProfile(
        UUID id,
        String name,
        Boolean hasAvatar,
        String handle,
        String location,
        String jobTitle,
        String pronouns,
        String timezone,
        OffsetDateTime lastLoginAt
) {
}
