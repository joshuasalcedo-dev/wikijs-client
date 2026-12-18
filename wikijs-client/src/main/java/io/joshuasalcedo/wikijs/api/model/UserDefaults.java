// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param timezone IANA time zone name, e.g. `America/New_York`.
/// @param dateFormat Empty string means the locale default.
public record UserDefaults(
        String timezone,
        DateFormat dateFormat,
        TimeFormat timeFormat
) {

    /// Empty string means the locale default.
    public enum DateFormat {
        EMPTY(""),
        DD_SLASH_MM_SLASH_YYYY("DD/MM/YYYY"),
        DD_DOT_MM_DOT_YYYY("DD.MM.YYYY"),
        MM_SLASH_DD_SLASH_YYYY("MM/DD/YYYY"),
        YYYY_DASH_MM_DASH_DD("YYYY-MM-DD"),
        YYYY_SLASH_MM_SLASH_DD("YYYY/MM/DD");

        private final String value;

        DateFormat(String value) {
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

    public enum TimeFormat {
        _12H("12h"),
        _24H("24h");

        private final String value;

        TimeFormat(String value) {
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

        private String timezone;
        private DateFormat dateFormat;
        private TimeFormat timeFormat;

        public Builder timezone(String timezone) {
            this.timezone = timezone;
            return this;
        }

        public Builder dateFormat(DateFormat dateFormat) {
            this.dateFormat = dateFormat;
            return this;
        }

        public Builder timeFormat(TimeFormat timeFormat) {
            this.timeFormat = timeFormat;
            return this;
        }

        public UserDefaults build() {
            return new UserDefaults(timezone, dateFormat, timeFormat);
        }
    }
}
