// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param task Task name, matching a file under `tasks/simple/` or `tasks/workers/`.
/// @param cron Cron expression, evaluated in UTC.
/// @param type Where the entry comes from, e.g. `system`.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
public record SchedulerTask(
        UUID id,
        String task,
        String cron,
        String type,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
