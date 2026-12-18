// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param users How many user accounts a directory currently owns.
/// @param groups How many groups a directory currently owns.
/// @param lastRequest The last SCIM request THIS instance answered. Held in memory, so it is empty after a restart and, in a high-availability set, says nothing about what the other instances have served.
public record ScimStatus(
        Long users,
        Long groups,
        LastRequest lastRequest
) {

    /// The last SCIM request THIS instance answered. Held in memory, so it is empty after a restart and, in a high-availability set, says nothing about what the other instances have served.
    public record LastRequest(
            String at,
            String method,
            String path,
            Long status,
            String message
    ) {
    }
}
