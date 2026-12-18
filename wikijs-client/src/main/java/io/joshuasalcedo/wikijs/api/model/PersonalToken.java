// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param keyShort Last characters of the token, to tell tokens apart. The token is not stored.
/// @param expiration RFC 3339 Date Time
/// @param lastUsedAt RFC 3339 Date Time. Approximate — recorded at most every few minutes — and null for a token never used.
/// @param isInvalidated Issued before the signing certificates were last regenerated, so its signature no longer verifies. Nothing about the token itself explains it, hence the flag.
/// @param client The MCP client this was granted to through OAuth — a connection made on a consent screen rather than a token made by hand. Null for a token made here. Its access tokens are accepted by `/_mcp` only, and deleting it disconnects the client.
/// @param createdAt RFC 3339 Date Time
public record PersonalToken(
        UUID id,
        String name,
        String keyShort,
        List<PersonalTokenScope> scopes,
        OffsetDateTime expiration,
        OffsetDateTime lastUsedAt,
        Boolean isInvalidated,
        Client client,
        OffsetDateTime createdAt
) {

    /// The MCP client this was granted to through OAuth — a connection made on a consent screen rather than a token made by hand. Null for a token made here. Its access tokens are accepted by `/_mcp` only, and deleting it disconnects the client.
    public record Client(
            UUID id,
            String name
    ) {
    }
}
