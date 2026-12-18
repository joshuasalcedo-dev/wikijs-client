// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param key Directory name under `modules/extensions`.
/// @param website Where the extension itself is documented. Empty when not declared.
/// @param isInstalled Whether it was found on this system. Always false when incompatible.
/// @param isInstallable Whether the admin area can install it, rather than it being installed by hand.
/// @param isCompatible Whether this platform and architecture can run it at all.
public record Extension(
        String key,
        String title,
        String description,
        String website,
        Boolean isInstalled,
        Boolean isInstallable,
        Boolean isCompatible
) {
}
