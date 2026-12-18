// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param name What the rule is called in the admin list.
/// @param isEnabled A disabled rule keeps its configuration but covers nothing.
/// @param match How `path` is compared: the same modes group page rules use. `TAG` matches a page carrying any of the listed tags, `TAGALL` one carrying all of them.
/// @param path The pattern, without a leading slash. A comma-separated list of tags for the tag modes.
/// @param submitterGroups IDs of the groups whose members may submit edit suggestions.
/// @param reviewerGroups IDs of the groups that review those submissions, and are notified when one comes in.
/// @param createdAt RFC 3339 Date Time
/// @param updatedAt RFC 3339 Date Time
public record ApprovalRule(
        UUID id,
        String name,
        Boolean isEnabled,
        Match match,
        String path,
        List<UUID> submitterGroups,
        List<UUID> reviewerGroups,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    /// How `path` is compared: the same modes group page rules use. `TAG` matches a page carrying any of the listed tags, `TAGALL` one carrying all of them.
    public enum Match {
        START("START"),
        EXACT("EXACT"),
        SUBTREE("SUBTREE"),
        END("END"),
        REGEX("REGEX"),
        TAG("TAG"),
        TAGALL("TAGALL");

        private final String value;

        Match(String value) {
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
