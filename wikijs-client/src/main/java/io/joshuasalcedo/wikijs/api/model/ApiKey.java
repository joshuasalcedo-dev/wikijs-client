// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param keyShort Last characters of the token, to tell keys apart. The token is not stored.
/// @param groups IDs of the groups this key draws its permissions from.
/// @param expiration RFC 3339 Date Time
/// @param isInvalidated Issued before the signing certificates were last regenerated, so its signature no longer verifies. Not a state anybody set — it is the key's age against the keypair's, and unlike revocation it applies to every key at once.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
public record ApiKey(
        UUID id,
        String name,
        String keyShort,
        List<UUID> groups,
        OffsetDateTime expiration,
        Boolean isRevoked,
        Boolean isInvalidated,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
