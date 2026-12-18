// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;
import java.util.Map;

/// @param pendingRenders Imported pages waiting on the render queue.
/// @param unrenderable Imported pages this wiki has no server-side renderer for. They keep their placeholder until somebody opens and saves them.
public record ImportSummary(
        Map<String, Long> progress,
        List<String> warnings,
        Long pendingRenders,
        Long unrenderable
) {
}
