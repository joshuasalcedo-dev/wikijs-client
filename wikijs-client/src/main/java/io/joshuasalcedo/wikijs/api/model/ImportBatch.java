// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;

/// @param skipped Records the import passed over — already present with overwrite off, missing a page to hang off, or incomplete. Never a failure.
public record ImportBatch(
        Long imported,
        Long skipped,
        List<String> warnings
) {
}
