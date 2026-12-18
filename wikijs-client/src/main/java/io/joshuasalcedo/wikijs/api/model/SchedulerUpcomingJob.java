// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/// @param useWorker True when the task runs in a worker thread rather than in-process.
/// @param retries How many attempts have already failed. Zero on a first attempt.
/// @param waitUntil RFC 3339 Date Time, or null to run at the next opportunity
/// @param isScheduled True when the job was created from a cron entry rather than on demand.
/// @param createdBy ID of the instance that queued the job.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
public record SchedulerUpcomingJob(
        UUID id,
        String task,
        Boolean useWorker,
        Long retries,
        Long maxRetries,
        OffsetDateTime waitUntil,
        Boolean isScheduled,
        String createdBy,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
