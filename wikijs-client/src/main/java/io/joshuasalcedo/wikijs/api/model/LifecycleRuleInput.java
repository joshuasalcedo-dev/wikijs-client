// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.UUID;

/// @param id The rule being kept or changed. Absent, null, or not one of this page’s: a new rule.
/// @param name Required.
/// @param trigger Required. `contentAge`: days since the body last changed or the page was last marked reviewed. `commentAge`: days since the last comment (or the page’s creation) or the last review. `interval`: every so many days, from the rule’s creation and then from its last firing. The first two fire once each time their clock runs out.
/// @param triggerDays Required.
/// @param actions Required.
public record LifecycleRuleInput(
        UUID id,
        String name,
        Trigger trigger,
        Long triggerDays,
        List<LifecycleAction> actions
) {

    /// `contentAge`: days since the body last changed or the page was last marked reviewed. `commentAge`: days since the last comment (or the page’s creation) or the last review. `interval`: every so many days, from the rule’s creation and then from its last firing. The first two fire once each time their clock runs out.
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

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private UUID id;
        private String name;
        private Trigger trigger;
        private Long triggerDays;
        private List<LifecycleAction> actions;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder trigger(Trigger trigger) {
            this.trigger = trigger;
            return this;
        }

        public Builder triggerDays(Long triggerDays) {
            this.triggerDays = triggerDays;
            return this;
        }

        public Builder actions(List<LifecycleAction> actions) {
            this.actions = actions;
            return this;
        }

        public LifecycleRuleInput build() {
            return new LifecycleRuleInput(id, name, trigger, triggerDays, actions);
        }
    }
}
