// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.UUID;

/// @param state `active` while running, `interrupted` when the run was cut short rather than failing on its own.
/// @param attempt Which attempt this execution was, starting at 1.
/// @param executedBy ID of the instance that ran the job.
/// @param createdAt RFC 3339 Date Time — when the job was queued
/// @param startedAt RFC 3339 Date Time
/// @param completedAt RFC 3339 Date Time, or null while the job has not finished
public record SchedulerJob(
        UUID id,
        String task,
        State state,
        Boolean useWorker,
        Boolean wasScheduled,
        Long attempt,
        Long maxRetries,
        String lastErrorMessage,
        String executedBy,
        OffsetDateTime createdAt,
        OffsetDateTime startedAt,
        OffsetDateTime completedAt
) {

    /// `active` while running, `interrupted` when the run was cut short rather than failing on its own.
    public enum State {
        ACTIVE("active"),
        COMPLETED("completed"),
        FAILED("failed"),
        INTERRUPTED("interrupted");

        private final String value;

        State(String value) {
            this.value = value;
        }

        @JsonValue
        public String value() {
            return value;
        }

        @Override
        public String toString() {
            return value;
        }
    }
}
