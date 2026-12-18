// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param folderPath Slash-separated path of the folder holding this one. Empty at the site root.
/// @param hue How far the folder icon is rotated around the colour wheel, in degrees. Absent on a folder left the colour every folder starts out.
public record Folder(
        UUID id,
        String folderPath,
        String fileName,
        String title,
        String locale,
        Long childrenCount,
        Long hue,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
