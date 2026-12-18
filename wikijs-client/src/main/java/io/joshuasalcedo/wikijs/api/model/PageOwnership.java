// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

/// Who a page is owned by. `creator` means the user who created it, and is what a page with no owners is; otherwise one of the two lists names the owners and the other is empty.
public record PageOwnership(
        Mode mode,
        List<UserLookup> users,
        List<GroupLookup> groups
) {

    public enum Mode {
        CREATOR("creator"),
        USERS("users"),
        GROUPS("groups");

        private final String value;

        Mode(String value) {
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
