// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

/// `banner` shows `message` (with `icon`) over the article until the page is marked reviewed. `notify` tells the page’s owners. `move` moves the page to `path`, in which `{pagePathName}` stands for the last segment of its path at the time and `{pagePath}` for the whole of it, rewriting the links to it; a path already taken is skipped. `tags` adds `tags` to the ones it has. `remove` deletes the rule itself once it has fired `after` times (counting the firing that does it), after its other actions; a rule needs at least one action besides it.
///
/// @param kind Required.
public record LifecycleAction(
        Kind kind,
        String message,
        String icon,
        String path,
        List<String> tags,
        Long after
) {

    public enum Kind {
        BANNER("banner"),
        NOTIFY("notify"),
        MOVE("move"),
        TAGS("tags"),
        REMOVE("remove");

        private final String value;

        Kind(String value) {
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

        private Kind kind;
        private String message;
        private String icon;
        private String path;
        private List<String> tags;
        private Long after;

        public Builder kind(Kind kind) {
            this.kind = kind;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder icon(String icon) {
            this.icon = icon;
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

        public Builder after(Long after) {
            this.after = after;
            return this;
        }

        public LifecycleAction build() {
            return new LifecycleAction(kind, message, icon, path, tags, after);
        }
    }
}
