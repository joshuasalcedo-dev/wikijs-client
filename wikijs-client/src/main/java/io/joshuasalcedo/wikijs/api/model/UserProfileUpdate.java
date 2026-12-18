// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param handle The name to be mentioned by in comments, without the `@`. Unique across the wiki, case-insensitively; an empty string takes it off. 409 if somebody else already has it.
/// @param locale The language to be written to in, as a locale code the wiki has installed. An empty string follows the site instead. A code naming no installed locale is ignored when the mail is rendered.
/// @param timezone IANA time zone name, e.g. `America/New_York`.
/// @param dateFormat Empty string means the locale default.
public record UserProfileUpdate(
        String name,
        String handle,
        String location,
        String jobTitle,
        String pronouns,
        String locale,
        String timezone,
        DateFormat dateFormat,
        TimeFormat timeFormat,
        Appearance appearance,
        Cvd cvd,
        Boolean reduceMotion,
        Boolean underlineLinks,
        Boolean collapseHeaderOnScroll,
        ContentTextSize contentTextSize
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

    public enum Appearance {
        SITE("site"),
        LIGHT("light"),
        DARK("dark");

        private final String value;

        Appearance(String value) {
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

    public enum Cvd {
        NONE("none"),
        PROTANOPIA("protanopia"),
        DEUTERANOPIA("deuteranopia"),
        TRITANOPIA("tritanopia");

        private final String value;

        Cvd(String value) {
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

    public enum ContentTextSize {
        DEFAULT("default"),
        LARGE("large"),
        LARGER("larger");

        private final String value;

        ContentTextSize(String value) {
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

        private String name;
        private String handle;
        private String location;
        private String jobTitle;
        private String pronouns;
        private String locale;
        private String timezone;
        private DateFormat dateFormat;
        private TimeFormat timeFormat;
        private Appearance appearance;
        private Cvd cvd;
        private Boolean reduceMotion;
        private Boolean underlineLinks;
        private Boolean collapseHeaderOnScroll;
        private ContentTextSize contentTextSize;

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder handle(String handle) {
            this.handle = handle;
            return this;
        }

        public Builder location(String location) {
            this.location = location;
            return this;
        }

        public Builder jobTitle(String jobTitle) {
            this.jobTitle = jobTitle;
            return this;
        }

        public Builder pronouns(String pronouns) {
            this.pronouns = pronouns;
            return this;
        }

        public Builder locale(String locale) {
            this.locale = locale;
            return this;
        }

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

        public Builder appearance(Appearance appearance) {
            this.appearance = appearance;
            return this;
        }

        public Builder cvd(Cvd cvd) {
            this.cvd = cvd;
            return this;
        }

        public Builder reduceMotion(Boolean reduceMotion) {
            this.reduceMotion = reduceMotion;
            return this;
        }

        public Builder underlineLinks(Boolean underlineLinks) {
            this.underlineLinks = underlineLinks;
            return this;
        }

        public Builder collapseHeaderOnScroll(Boolean collapseHeaderOnScroll) {
            this.collapseHeaderOnScroll = collapseHeaderOnScroll;
            return this;
        }

        public Builder contentTextSize(ContentTextSize contentTextSize) {
            this.contentTextSize = contentTextSize;
            return this;
        }

        public UserProfileUpdate build() {
            return new UserProfileUpdate(name, handle, location, jobTitle, pronouns, locale, timezone, dateFormat, timeFormat, appearance, cvd, reduceMotion, underlineLinks, collapseHeaderOnScroll, contentTextSize);
        }
    }
}
