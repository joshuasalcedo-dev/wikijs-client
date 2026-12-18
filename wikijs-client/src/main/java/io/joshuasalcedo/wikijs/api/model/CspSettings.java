// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Map;

/// @param mode Required. `REPORT_ONLY` sends the policy as `Content-Security-Policy-Report-Only`: nothing is blocked, and what would have been is reported. Applies at once, to the next document served.
/// @param directives Required. Directive name to its sources, e.g. `{ "img-src": ["'self'", "https:"] }`. What the wiki's own features need is added to it per site as it is sent, where the policy restricts the resource concerned. `frame-ancestors` is the framing setting's and `report-to` is not supported.
public record CspSettings(
        Mode mode,
        Map<String, List<String>> directives
) {

    /// `REPORT_ONLY` sends the policy as `Content-Security-Policy-Report-Only`: nothing is blocked, and what would have been is reported. Applies at once, to the next document served.
    public enum Mode {
        OFF("OFF"),
        REPORT_ONLY("REPORT_ONLY"),
        ENFORCE("ENFORCE");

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
        private Map<String, List<String>> directives;

        public Builder mode(Mode mode) {
            this.mode = mode;
            return this;
        }

        public Builder directives(Map<String, List<String>> directives) {
            this.directives = directives;
            return this;
        }

        public CspSettings build() {
            return new CspSettings(mode, directives);
        }
    }
}
