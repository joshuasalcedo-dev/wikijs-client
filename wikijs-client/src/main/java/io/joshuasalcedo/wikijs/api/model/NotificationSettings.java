// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param retentionDays How many days a notification is kept, read or not.
/// @param emailDelay How long a notification waits before it is emailed, e.g. `3m`. Whatever else happens to the same thing in the meantime goes into the same email; once emailed, an entry is not emailed about again until it has been read. At most an hour.
/// @param mailBatchSize How many people one run of the mail task sends to.
/// @param sections What each section of Profile → Notifications may deliver: `off` (not offered, nothing sent), `inApp` (no email regardless of what anybody chose) or `email` (both). A master switch over the users' own choices, which it never changes.
public record NotificationSettings(
        Long retentionDays,
        String emailDelay,
        Long mailBatchSize,
        Sections sections
) {

    /// What each section of Profile → Notifications may deliver: `off` (not offered, nothing sent), `inApp` (no email regardless of what anybody chose) or `email` (both). A master switch over the users' own choices, which it never changes.
    public record Sections(
            Watching watching,
            Discussions discussions,
            Reviews reviews,
            Everything everything
    ) {

        public enum Watching {
            OFF("off"),
            IN_APP("inApp"),
            EMAIL("email");

            private final String value;

            Watching(String value) {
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

        public enum Discussions {
            OFF("off"),
            IN_APP("inApp"),
            EMAIL("email");

            private final String value;

            Discussions(String value) {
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

        public enum Reviews {
            OFF("off"),
            IN_APP("inApp"),
            EMAIL("email");

            private final String value;

            Reviews(String value) {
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

        public enum Everything {
            OFF("off"),
            IN_APP("inApp"),
            EMAIL("email");

            private final String value;

            Everything(String value) {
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

            private Watching watching;
            private Discussions discussions;
            private Reviews reviews;
            private Everything everything;

            public Builder watching(Watching watching) {
                this.watching = watching;
                return this;
            }

            public Builder discussions(Discussions discussions) {
                this.discussions = discussions;
                return this;
            }

            public Builder reviews(Reviews reviews) {
                this.reviews = reviews;
                return this;
            }

            public Builder everything(Everything everything) {
                this.everything = everything;
                return this;
            }

            public Sections build() {
                return new Sections(watching, discussions, reviews, everything);
            }
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private Long retentionDays;
        private String emailDelay;
        private Long mailBatchSize;
        private Sections sections;

        public Builder retentionDays(Long retentionDays) {
            this.retentionDays = retentionDays;
            return this;
        }

        public Builder emailDelay(String emailDelay) {
            this.emailDelay = emailDelay;
            return this;
        }

        public Builder mailBatchSize(Long mailBatchSize) {
            this.mailBatchSize = mailBatchSize;
            return this;
        }

        public Builder sections(Sections sections) {
            this.sections = sections;
            return this;
        }

        public NotificationSettings build() {
            return new NotificationSettings(retentionDays, emailDelay, mailBatchSize, sections);
        }
    }
}
