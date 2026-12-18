// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param experimental Unfinished features are offered in the interface.
/// @param authDebug Login and account creation attempts are logged in detail.
/// @param sqlLog Every database query is logged.
public record SystemFlags(
        Boolean experimental,
        Boolean authDebug,
        Boolean sqlLog
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private Boolean experimental;
        private Boolean authDebug;
        private Boolean sqlLog;

        public Builder experimental(Boolean experimental) {
            this.experimental = experimental;
            return this;
        }

        public Builder authDebug(Boolean authDebug) {
            this.authDebug = authDebug;
            return this;
        }

        public Builder sqlLog(Boolean sqlLog) {
            this.sqlLog = sqlLog;
            return this;
        }

        public SystemFlags build() {
            return new SystemFlags(experimental, authDebug, sqlLog);
        }
    }
}
