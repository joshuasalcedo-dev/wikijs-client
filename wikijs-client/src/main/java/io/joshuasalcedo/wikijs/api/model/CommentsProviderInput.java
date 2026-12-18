// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.Map;

/// @param key Required.
/// @param config Values for the props the module declares. Unknown keys are dropped, read-only props are ignored, and a sensitive prop sent back as the mask keeps the value already stored.
public record CommentsProviderInput(
        String key,
        Map<String, Object> config
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String key;
        private Map<String, Object> config;

        public Builder key(String key) {
            this.key = key;
            return this;
        }

        public Builder config(Map<String, Object> config) {
            this.config = config;
            return this;
        }

        public CommentsProviderInput build() {
            return new CommentsProviderInput(key, config);
        }
    }
}
