// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// The passage, described rather than pointed at, so that it can be found again after the page has been edited. Text is the article as drawn, with every run of whitespace folded into one space. A passage is found while its `exact` text is still in the page; `prefix`, `suffix`, `heading` and `offset` decide between the places it occurs.
///
/// @param exact Required. The passage itself.
/// @param prefix Required. The text just before it.
/// @param suffix Required. The text just after it.
/// @param heading Required. The id of the heading it sat under, or null above the first one.
/// @param offset Required. How far into that heading’s section it started, in characters.
public record CommentAnchor(
        String exact,
        String prefix,
        String suffix,
        String heading,
        Long offset
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String exact;
        private String prefix;
        private String suffix;
        private String heading;
        private Long offset;

        public Builder exact(String exact) {
            this.exact = exact;
            return this;
        }

        public Builder prefix(String prefix) {
            this.prefix = prefix;
            return this;
        }

        public Builder suffix(String suffix) {
            this.suffix = suffix;
            return this;
        }

        public Builder heading(String heading) {
            this.heading = heading;
            return this;
        }

        public Builder offset(Long offset) {
            this.offset = offset;
            return this;
        }

        public CommentAnchor build() {
            return new CommentAnchor(exact, prefix, suffix, heading, offset);
        }
    }
}
