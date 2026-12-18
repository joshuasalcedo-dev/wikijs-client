// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.UUID;

/// @param id Required. Client-generated identifier, unique within the group.
/// @param name Required.
/// @param roles Required. Permissions granted or denied by this rule.
/// @param match Required. How the rule addresses pages. `TAG` (any of them) and `TAGALL` (all of them) match on `tags` and ignore `path`; every other kind compares `path` against the page path and ignores `tags`. `SUBTREE` is `path` and everything filed under it, which is `EXACT` and `START` in one rule without the pages that merely begin with it.
/// @param mode Required. ALLOW grants the roles, DENY revokes them, FORCEALLOW grants them and cannot be overridden by a later DENY.
/// @param path Required.
/// @param tags Tags a `TAG` / `TAGALL` rule matches on, lowercased and de-duplicated when stored. A tag no page carries is accepted: a rule may be written before the content it is about.
/// @param locales Locale codes this rule is limited to. Empty means all locales.
/// @param sites Site IDs this rule is limited to. Empty means all sites.
public record GroupRule(
        String id,
        String name,
        List<String> roles,
        Match match,
        Mode mode,
        String path,
        List<String> tags,
        List<String> locales,
        List<UUID> sites
) {

    /// How the rule addresses pages. `TAG` (any of them) and `TAGALL` (all of them) match on `tags` and ignore `path`; every other kind compares `path` against the page path and ignores `tags`. `SUBTREE` is `path` and everything filed under it, which is `EXACT` and `START` in one rule without the pages that merely begin with it.
    public enum Match {
        START("START"),
        END("END"),
        SUBTREE("SUBTREE"),
        REGEX("REGEX"),
        TAG("TAG"),
        TAGALL("TAGALL"),
        EXACT("EXACT");

        private final String value;

        Match(String value) {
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

    /// ALLOW grants the roles, DENY revokes them, FORCEALLOW grants them and cannot be overridden by a later DENY.
    public enum Mode {
        ALLOW("ALLOW"),
        DENY("DENY"),
        FORCEALLOW("FORCEALLOW");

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

        private String id;
        private String name;
        private List<String> roles;
        private Match match;
        private Mode mode;
        private String path;
        private List<String> tags;
        private List<String> locales;
        private List<UUID> sites;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder roles(List<String> roles) {
            this.roles = roles;
            return this;
        }

        public Builder match(Match match) {
            this.match = match;
            return this;
        }

        public Builder mode(Mode mode) {
            this.mode = mode;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder tags(List<String> tags) {
            this.tags = tags;
            return this;
        }

        public Builder locales(List<String> locales) {
            this.locales = locales;
            return this;
        }

        public Builder sites(List<UUID> sites) {
            this.sites = sites;
            return this;
        }

        public GroupRule build() {
            return new GroupRule(id, name, roles, match, mode, path, tags, locales, sites);
        }
    }
}
