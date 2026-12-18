// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.Map;

/// @param key Required.
/// @param config Values for the props the module declares. Unknown keys are dropped and read-only props are ignored.
public record AnalyticsProviderInput(
        String key,
        Boolean isEnabled,
        Map<String, Object> config
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String key;
        private Boolean isEnabled;
        private Map<String, Object> config;

        public Builder key(String key) {
            this.key = key;
            return this;
        }

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder config(Map<String, Object> config) {
            this.config = config;
            return this;
        }

        public AnalyticsProviderInput build() {
            return new AnalyticsProviderInput(key, isEnabled, config);
        }
    }
}
