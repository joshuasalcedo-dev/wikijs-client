// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param isEnabled Whether the Model Context Protocol server is served at `/_mcp`. Off, it answers 404 whatever credential is presented.
/// @param allowAnonymous Whether `/_mcp` answers a request carrying no token at all, as the guests group: read-only tools, under the guests group's page rules. Rate limited per address.
/// @param tools Which groups of tools exist. A group that is off is listed to nobody, whatever a token's scopes say. `destructive` (moving and deleting pages) is reached by `pages:write` as soon as it is on.
/// @param newPagePublishState The publish state of a page an agent creates. `published` by default: a draft is visible only to those who may edit it, so no other reader — nor their agent — would find it.
/// @param maxResultChars The most characters one tool result may carry. A longer one is cut and says how to ask for the rest.
/// @param rateLimitBurst How many calls one owner (one address, for anonymous callers) may make at once. Counted in memory per instance.
/// @param rateLimitPerMinute How fast that budget refills, in calls per minute.
/// @param showAiBadge Whether a version written through MCP carries an AI badge in page history and on the page. Which versions an agent wrote is recorded either way.
public record McpConfig(
        Boolean isEnabled,
        Boolean allowAnonymous,
        Tools tools,
        NewPagePublishState newPagePublishState,
        Long maxResultChars,
        Long rateLimitBurst,
        Long rateLimitPerMinute,
        Boolean showAiBadge
) {

    /// Which groups of tools exist. A group that is off is listed to nobody, whatever a token's scopes say. `destructive` (moving and deleting pages) is reached by `pages:write` as soon as it is on.
    public record Tools(
            Boolean discover,
            Boolean pages,
            Boolean history,
            Boolean glossary,
            Boolean navigation,
            Boolean comments,
            Boolean suggest,
            Boolean edit,
            Boolean assets,
            Boolean destructive
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean discover;
            private Boolean pages;
            private Boolean history;
            private Boolean glossary;
            private Boolean navigation;
            private Boolean comments;
            private Boolean suggest;
            private Boolean edit;
            private Boolean assets;
            private Boolean destructive;

            public Builder discover(Boolean discover) {
                this.discover = discover;
                return this;
            }

            public Builder pages(Boolean pages) {
                this.pages = pages;
                return this;
            }

            public Builder history(Boolean history) {
                this.history = history;
                return this;
            }

            public Builder glossary(Boolean glossary) {
                this.glossary = glossary;
                return this;
            }

            public Builder navigation(Boolean navigation) {
                this.navigation = navigation;
                return this;
            }

            public Builder comments(Boolean comments) {
                this.comments = comments;
                return this;
            }

            public Builder suggest(Boolean suggest) {
                this.suggest = suggest;
                return this;
            }

            public Builder edit(Boolean edit) {
                this.edit = edit;
                return this;
            }

            public Builder assets(Boolean assets) {
                this.assets = assets;
                return this;
            }

            public Builder destructive(Boolean destructive) {
                this.destructive = destructive;
                return this;
            }

            public Tools build() {
                return new Tools(discover, pages, history, glossary, navigation, comments, suggest, edit, assets, destructive);
            }
        }
    }

    /// The publish state of a page an agent creates. `published` by default: a draft is visible only to those who may edit it, so no other reader — nor their agent — would find it.
    public enum NewPagePublishState {
        PUBLISHED("published"),
        DRAFT("draft");

        private final String value;

        NewPagePublishState(String value) {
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
        private Boolean allowAnonymous;
        private Tools tools;
        private NewPagePublishState newPagePublishState;
        private Long maxResultChars;
        private Long rateLimitBurst;
        private Long rateLimitPerMinute;
        private Boolean showAiBadge;

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder allowAnonymous(Boolean allowAnonymous) {
            this.allowAnonymous = allowAnonymous;
            return this;
        }

        public Builder tools(Tools tools) {
            this.tools = tools;
            return this;
        }

        public Builder newPagePublishState(NewPagePublishState newPagePublishState) {
            this.newPagePublishState = newPagePublishState;
            return this;
        }

        public Builder maxResultChars(Long maxResultChars) {
            this.maxResultChars = maxResultChars;
            return this;
        }

        public Builder rateLimitBurst(Long rateLimitBurst) {
            this.rateLimitBurst = rateLimitBurst;
            return this;
        }

        public Builder rateLimitPerMinute(Long rateLimitPerMinute) {
            this.rateLimitPerMinute = rateLimitPerMinute;
            return this;
        }

        public Builder showAiBadge(Boolean showAiBadge) {
            this.showAiBadge = showAiBadge;
            return this;
        }

        public McpConfig build() {
            return new McpConfig(isEnabled, allowAnonymous, tools, newPagePublishState, maxResultChars, rateLimitBurst, rateLimitPerMinute, showAiBadge);
        }
    }
}
