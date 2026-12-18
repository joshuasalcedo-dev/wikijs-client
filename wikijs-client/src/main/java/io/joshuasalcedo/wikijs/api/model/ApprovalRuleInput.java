// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.UUID;

public record ApprovalRuleInput(
        String name,
        Boolean isEnabled,
        Match match,
        String path,
        List<UUID> submitterGroups,
        List<UUID> reviewerGroups
) {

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

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String name;
        private Boolean isEnabled;
        private Match match;
        private String path;
        private List<UUID> submitterGroups;
        private List<UUID> reviewerGroups;

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder match(Match match) {
            this.match = match;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder submitterGroups(List<UUID> submitterGroups) {
            this.submitterGroups = submitterGroups;
            return this;
        }

        public Builder reviewerGroups(List<UUID> reviewerGroups) {
            this.reviewerGroups = reviewerGroups;
            return this;
        }

        public ApprovalRuleInput build() {
            return new ApprovalRuleInput(name, isEnabled, match, path, submitterGroups, reviewerGroups);
        }
    }
}
