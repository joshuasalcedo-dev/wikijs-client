// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

/// @param mode Required. Applies regardless of what the CSP mode is. `NONE` is `X-Frame-Options: DENY` and `SELF` is `SAMEORIGIN`, on every response as before. `ORIGINS` is `frame-ancestors 'self'` plus `origins` on HTML documents, and no `X-Frame-Options`, which cannot express a list. Applies at once.
/// @param origins Required. CSP host or scheme sources, such as `https://intranet.example.com` or `https://*.example.com`.
public record FramingSettings(
        Mode mode,
        List<String> origins
) {

    /// Applies regardless of what the CSP mode is. `NONE` is `X-Frame-Options: DENY` and `SELF` is `SAMEORIGIN`, on every response as before. `ORIGINS` is `frame-ancestors 'self'` plus `origins` on HTML documents, and no `X-Frame-Options`, which cannot express a list. Applies at once.
    public enum Mode {
        NONE("NONE"),
        SELF("SELF"),
        ORIGINS("ORIGINS");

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

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private Mode mode;
        private List<String> origins;

        public Builder mode(Mode mode) {
            this.mode = mode;
            return this;
        }

        public Builder origins(List<String> origins) {
            this.origins = origins;
            return this;
        }

        public FramingSettings build() {
            return new FramingSettings(mode, origins);
        }
    }
}
