// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;

/// @param id The WebAuthn credential ID, base64url-encoded.
/// @param name What the user called it, e.g. the device it lives on.
/// @param siteHostname The hostname it was registered against. A passkey only works on that host, so this is stored rather than resolved from the site, which may since have been renamed.
/// @param createdAt RFC 3339 Date Time
public record Passkey(
        String id,
        String name,
        String siteHostname,
        OffsetDateTime createdAt
) {
}
