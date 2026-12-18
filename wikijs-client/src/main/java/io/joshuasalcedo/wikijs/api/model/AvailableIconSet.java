// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;

/// @param total How many icons the set holds upstream.
/// @param palette Whether the icons carry their own colors, in which case they cannot be recolored.
/// @param samples A few icon names from the set, for a preview.
public record AvailableIconSet(
        String prefix,
        String name,
        Long total,
        String author,
        String license,
        String category,
        Boolean palette,
        List<String> samples,
        Boolean isAdded
) {
}
