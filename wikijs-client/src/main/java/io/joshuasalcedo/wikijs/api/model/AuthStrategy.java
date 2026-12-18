// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param module Key of the module this strategy is an instance of.
/// @param config Values for the module props, completed with the module defaults for any prop that has none stored yet. A prop declared `sensitive` is write-only: where one holds a value it reads as a fixed mask instead, and sending that mask back leaves the stored secret alone.
public record AuthStrategy(
        UUID id,
        String module,
        String displayName,
        Boolean isEnabled,
        Boolean registration,
        String allowedEmailRegex,
        List<UUID> autoEnrollGroups,
        Map<String, Object> config
) {
}
