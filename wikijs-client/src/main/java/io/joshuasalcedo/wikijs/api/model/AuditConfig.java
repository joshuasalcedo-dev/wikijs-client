// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;

/// @param retentionDays How many days of log to keep. Entries older than this are deleted daily by the `purgeAuditLog` task. Zero keeps everything for ever, and anything else is at least 30 — see the PUT for why there is a floor.
/// @param total How many entries the log currently holds.
/// @param oldestEntry When the oldest entry was recorded, or null when the log is empty.
public record AuditConfig(
        Long retentionDays,
        Long total,
        OffsetDateTime oldestEntry
) {
}
