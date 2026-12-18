// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param module Only on create, and only a module that exists on disk. Cannot be changed after.
/// @param displayName Defaults to the module title on create.
/// @param registration Whether an account is created for somebody who has none yet. For the providers that sign users in elsewhere (OpenID Connect, Google, GitHub) that happens on the way through a first successful sign-in; for the local module it is what puts the registration form on the login screen.
/// @param allowedEmailRegex Must be a valid regular expression. Limits which addresses an account may be created for, and applies where registration does — a pattern that will not compile allows nobody.
/// @param autoEnrollGroups Groups a self-registered user joins, whether they registered on the login screen or arrived through a provider. The guests group is refused.
/// @param config Values for the module props. Validated against what the module declares: an unknown key is dropped, a wrong type is refused, and a read-only prop keeps its stored value. A sensitive prop sent back as the mask it was read as keeps its stored value too; send a new value to replace the secret, or an empty string to remove it. On create there is nothing to keep, so the mask leaves the prop unset.
public record AuthStrategyInput(
        String module,
        String displayName,
        Boolean isEnabled,
        Boolean registration,
        String allowedEmailRegex,
        List<UUID> autoEnrollGroups,
        Map<String, Object> config
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String module;
        private String displayName;
        private Boolean isEnabled;
        private Boolean registration;
        private String allowedEmailRegex;
        private List<UUID> autoEnrollGroups;
        private Map<String, Object> config;

        public Builder module(String module) {
            this.module = module;
            return this;
        }

        public Builder displayName(String displayName) {
            this.displayName = displayName;
            return this;
        }

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder registration(Boolean registration) {
            this.registration = registration;
            return this;
        }

        public Builder allowedEmailRegex(String allowedEmailRegex) {
            this.allowedEmailRegex = allowedEmailRegex;
            return this;
        }

        public Builder autoEnrollGroups(List<UUID> autoEnrollGroups) {
            this.autoEnrollGroups = autoEnrollGroups;
            return this;
        }

        public Builder config(Map<String, Object> config) {
            this.config = config;
            return this;
        }

        public AuthStrategyInput build() {
            return new AuthStrategyInput(module, displayName, isEnabled, registration, allowedEmailRegex, autoEnrollGroups, config);
        }
    }
}
