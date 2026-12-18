// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

/// @param isEnabled Whether the SCIM 2.0 endpoint is served at `/_scim/v2`. Off, every path under it answers 404 whatever credential is presented.
/// @param deleteAction `deactivate` (the default) answers `DELETE /Users/:id` by clearing the account's sessions and group memberships while keeping the row, so authorship on pages and history survives. `delete` removes the row outright.
/// @param emailSource Where a provisioned account's email address is read from. `userName` is what every connector sends and is right wherever the login name is the mailbox; `emails` reads the primary entry of `emails[]` instead.
/// @param allowGroupCreate Whether `POST /Groups` may create a wiki group. A group created this way holds the same starting permissions as one created in the admin area and grants nothing beyond them. Off, a directory may only manage the membership of groups that already exist here.
/// @param rateLimitEnabled Whether requests to `/_scim/v2` are rate limited per client address. Counted against the same postgres-backed counter the login limit uses, so instances behind a load balancer share one budget.
/// @param rateLimitMax Requests one address may make within the window. Set well above what a sync costs: a directory's first run is every user it has, back to back.
/// @param rateLimitWindow Length of the window, as a number and a unit — `30s`, `1m`, `1h`.
/// @param rateLimitBan How long an address is refused once it goes over, in the same notation. Short by default, so a connector that trips the limit recovers on its next cycle instead of leaving provisioning broken.
/// @param ipAllowList Addresses allowed to reach `/_scim/v2`, as single addresses or CIDR subnets (`203.0.113.4`, `203.0.113.0/24`, `2001:db8::/32`). EMPTY means no restriction, leaving the bearer token as the only thing in front of the endpoint. What an address means depends on `security.trustProxy`.
public record ScimConfig(
        Boolean isEnabled,
        DeleteAction deleteAction,
        EmailSource emailSource,
        Boolean allowGroupCreate,
        Boolean rateLimitEnabled,
        Long rateLimitMax,
        String rateLimitWindow,
        String rateLimitBan,
        List<String> ipAllowList
) {

    /// `deactivate` (the default) answers `DELETE /Users/:id` by clearing the account's sessions and group memberships while keeping the row, so authorship on pages and history survives. `delete` removes the row outright.
    public enum DeleteAction {
        DEACTIVATE("deactivate"),
        DELETE("delete");

        private final String value;

        DeleteAction(String value) {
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

    /// Where a provisioned account's email address is read from. `userName` is what every connector sends and is right wherever the login name is the mailbox; `emails` reads the primary entry of `emails[]` instead.
    public enum EmailSource {
        USER_NAME("userName"),
        EMAILS("emails");

        private final String value;

        EmailSource(String value) {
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

        private Boolean isEnabled;
        private DeleteAction deleteAction;
        private EmailSource emailSource;
        private Boolean allowGroupCreate;
        private Boolean rateLimitEnabled;
        private Long rateLimitMax;
        private String rateLimitWindow;
        private String rateLimitBan;
        private List<String> ipAllowList;

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder deleteAction(DeleteAction deleteAction) {
            this.deleteAction = deleteAction;
            return this;
        }

        public Builder emailSource(EmailSource emailSource) {
            this.emailSource = emailSource;
            return this;
        }

        public Builder allowGroupCreate(Boolean allowGroupCreate) {
            this.allowGroupCreate = allowGroupCreate;
            return this;
        }

        public Builder rateLimitEnabled(Boolean rateLimitEnabled) {
            this.rateLimitEnabled = rateLimitEnabled;
            return this;
        }

        public Builder rateLimitMax(Long rateLimitMax) {
            this.rateLimitMax = rateLimitMax;
            return this;
        }

        public Builder rateLimitWindow(String rateLimitWindow) {
            this.rateLimitWindow = rateLimitWindow;
            return this;
        }

        public Builder rateLimitBan(String rateLimitBan) {
            this.rateLimitBan = rateLimitBan;
            return this;
        }

        public Builder ipAllowList(List<String> ipAllowList) {
            this.ipAllowList = ipAllowList;
            return this;
        }

        public ScimConfig build() {
            return new ScimConfig(isEnabled, deleteAction, emailSource, allowGroupCreate, rateLimitEnabled, rateLimitMax, rateLimitWindow, rateLimitBan, ipAllowList);
        }
    }
}
