// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param authorId Who last wrote the rule, and who its actions are carried out as.
/// @param fireCount How many times the rule has fired, which a `remove` action counts towards.
/// @param lastOutcome How the last firing went.
public record LifecycleRule(
        UUID id,
        String name,
        Trigger trigger,
        Long triggerDays,
        List<LifecycleAction> actions,
        UUID authorId,
        String authorName,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        OffsetDateTime lastFiredAt,
        Long fireCount,
        LastOutcome lastOutcome
) {

    public enum Trigger {
        CONTENT_AGE("contentAge"),
        COMMENT_AGE("commentAge"),
        INTERVAL("interval");

        private final String value;

        Trigger(String value) {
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

    /// How the last firing went.
    public record LastOutcome(
            Status status,
            String message,
            OffsetDateTime at
    ) {

        public enum Status {
            APPLIED("applied"),
            SKIPPED("skipped"),
            FAILED("failed");

            private final String value;

            Status(String value) {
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
}
