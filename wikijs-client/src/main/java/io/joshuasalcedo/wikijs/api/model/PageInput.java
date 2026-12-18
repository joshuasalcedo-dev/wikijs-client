// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Map;

/// @param path Where the page lives, without a leading slash. Lowercased when stored, with spaces and underscores turned into hyphens.
/// @param iconColor The color the icon is drawn in, by Tailwind palette name. Empty draws it in the site’s primary color.
/// @param locale The site's primary locale when absent.
/// @param editor Which editor authored the content, e.g. `markdown`. `redirect` is a page with no body at all: it sends its reader elsewhere, is never searchable, and its content is the JSON below rather than a document.
/// @param content The source, in whatever the editor writes. For a `redirect` page, `{ "kind": "page" | "url", "target": string, "showInterstitial": boolean }` — a page target is a rooted path within this wiki, a URL target a complete http(s) address.
/// @param render The HTML the editor produced. Sanitized against the author's permissions before it is stored, and the table of contents and search text are derived from the result — so what comes back may differ from what was sent.
/// @param publishStartDate Empty or null when there is no date.
/// @param publishEndDate Empty or null when there is no date.
/// @param isTemplate Offer the page as a template. Ignored unless the author holds `manage:pages` on the page: the page is saved, and the flag stays as it was (a new page is not a template).
/// @param localeRelations This page's counterparts in other locales — the same page in another language, which is what the locale selector sends a reader to. The list states the WHOLE set rather than adding to it: a locale left out has no counterpart, and a page that was in the set and is not listed leaves it. Leave the field out to keep the set as it is. Naming a page that already belongs to a set joins that set, bringing its other members along. It is refused with a 409 when that set already holds a page for a locale this list speaks for — including this page's own locale, which is the case of a page that is already another page's translation. A page the caller may not see — outside `read:pages` for them, or not live and not theirs to edit — is answered as no page when named, and when it is already a member of the set and left out of the list, it stays in the set: nobody can mean to remove a page they were never shown.
/// @param tags Changing these requires the `write:tags` permission, on the page as it stands and as the tags leave it. Sending the tags the page already carries asks nothing, which is what lets somebody without it save a tagged page. A tag may only contain letters and numbers (in any script), spaces, hyphens, underscores and dots, with no surrounding whitespace. A tag the page already carries is not checked, so a page tagged before this rule existed can still be saved.
/// @param allowGlossaryLinks Whether glossary terms are linked where they occur in this page’s text. On unless turned off; the site-wide switch is `features.glossaryAutoLink`.
/// @param scriptJsLoad Requires the `write:scripts` permission. Ignored without it.
/// @param scriptJsUnload Requires the `write:scripts` permission. Ignored without it.
/// @param scriptCss Requires the `write:styles` permission. Ignored without it.
/// @param reasonForChange Why this save is being made, as the editor's reason-for-change prompt collected it. Not stored on the page: it is recorded on the history version this save produces.
public record PageInput(
        String path,
        String title,
        String description,
        String icon,
        IconColor iconColor,
        String alias,
        String locale,
        String editor,
        String content,
        String render,
        PublishState publishState,
        String publishStartDate,
        String publishEndDate,
        Boolean isBrowsable,
        Boolean isSearchable,
        Boolean isTemplate,
        String password,
        List<Map<String, Object>> relations,
        List<LocaleRelationsItem> localeRelations,
        List<String> tags,
        Boolean allowBacklinks,
        Boolean allowComments,
        Boolean allowContributions,
        Boolean allowGlossaryLinks,
        Boolean allowRatings,
        Boolean showLastEditedBy,
        Boolean showSidebar,
        Boolean showTags,
        Boolean showToc,
        TocDepth tocDepth,
        String scriptJsLoad,
        String scriptJsUnload,
        String scriptCss,
        String reasonForChange
) {

    /// The color the icon is drawn in, by Tailwind palette name. Empty draws it in the site’s primary color.
    public enum IconColor {
        EMPTY(""),
        RED("red"),
        ORANGE("orange"),
        AMBER("amber"),
        YELLOW("yellow"),
        LIME("lime"),
        GREEN("green"),
        EMERALD("emerald"),
        TEAL("teal"),
        CYAN("cyan"),
        SKY("sky"),
        BLUE("blue"),
        INDIGO("indigo"),
        VIOLET("violet"),
        PURPLE("purple"),
        FUCHSIA("fuchsia"),
        PINK("pink"),
        ROSE("rose"),
        SLATE("slate"),
        GRAY("gray");

        private final String value;

        IconColor(String value) {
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

    public enum PublishState {
        DRAFT("draft"),
        PUBLISHED("published"),
        SCHEDULED("scheduled");

        private final String value;

        PublishState(String value) {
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

    /// @param locale Required. The locale this counterpart is written in.
    /// @param path Required. Path of the page in that locale, without a leading slash.
    public record LocaleRelationsItem(
            String locale,
            String path
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String locale;
            private String path;

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public LocaleRelationsItem build() {
                return new LocaleRelationsItem(locale, path);
            }
        }
    }

    public record TocDepth(
            Long min,
            Long max
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Long min;
            private Long max;

            public Builder min(Long min) {
                this.min = min;
                return this;
            }

            public Builder max(Long max) {
                this.max = max;
                return this;
            }

            public TocDepth build() {
                return new TocDepth(min, max);
            }
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String path;
        private String title;
        private String description;
        private String icon;
        private IconColor iconColor;
        private String alias;
        private String locale;
        private String editor;
        private String content;
        private String render;
        private PublishState publishState;
        private String publishStartDate;
        private String publishEndDate;
        private Boolean isBrowsable;
        private Boolean isSearchable;
        private Boolean isTemplate;
        private String password;
        private List<Map<String, Object>> relations;
        private List<LocaleRelationsItem> localeRelations;
        private List<String> tags;
        private Boolean allowBacklinks;
        private Boolean allowComments;
        private Boolean allowContributions;
        private Boolean allowGlossaryLinks;
        private Boolean allowRatings;
        private Boolean showLastEditedBy;
        private Boolean showSidebar;
        private Boolean showTags;
        private Boolean showToc;
        private TocDepth tocDepth;
        private String scriptJsLoad;
        private String scriptJsUnload;
        private String scriptCss;
        private String reasonForChange;

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder icon(String icon) {
            this.icon = icon;
            return this;
        }

        public Builder iconColor(IconColor iconColor) {
            this.iconColor = iconColor;
            return this;
        }

        public Builder alias(String alias) {
            this.alias = alias;
            return this;
        }

        public Builder locale(String locale) {
            this.locale = locale;
            return this;
        }

        public Builder editor(String editor) {
            this.editor = editor;
            return this;
        }

        public Builder content(String content) {
            this.content = content;
            return this;
        }

        public Builder render(String render) {
            this.render = render;
            return this;
        }

        public Builder publishState(PublishState publishState) {
            this.publishState = publishState;
            return this;
        }

        public Builder publishStartDate(String publishStartDate) {
            this.publishStartDate = publishStartDate;
            return this;
        }

        public Builder publishEndDate(String publishEndDate) {
            this.publishEndDate = publishEndDate;
            return this;
        }

        public Builder isBrowsable(Boolean isBrowsable) {
            this.isBrowsable = isBrowsable;
            return this;
        }

        public Builder isSearchable(Boolean isSearchable) {
            this.isSearchable = isSearchable;
            return this;
        }

        public Builder isTemplate(Boolean isTemplate) {
            this.isTemplate = isTemplate;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder relations(List<Map<String, Object>> relations) {
            this.relations = relations;
            return this;
        }

        public Builder localeRelations(List<LocaleRelationsItem> localeRelations) {
            this.localeRelations = localeRelations;
            return this;
        }

        public Builder tags(List<String> tags) {
            this.tags = tags;
            return this;
        }

        public Builder allowBacklinks(Boolean allowBacklinks) {
            this.allowBacklinks = allowBacklinks;
            return this;
        }

        public Builder allowComments(Boolean allowComments) {
            this.allowComments = allowComments;
            return this;
        }

        public Builder allowContributions(Boolean allowContributions) {
            this.allowContributions = allowContributions;
            return this;
        }

        public Builder allowGlossaryLinks(Boolean allowGlossaryLinks) {
            this.allowGlossaryLinks = allowGlossaryLinks;
            return this;
        }

        public Builder allowRatings(Boolean allowRatings) {
            this.allowRatings = allowRatings;
            return this;
        }

        public Builder showLastEditedBy(Boolean showLastEditedBy) {
            this.showLastEditedBy = showLastEditedBy;
            return this;
        }

        public Builder showSidebar(Boolean showSidebar) {
            this.showSidebar = showSidebar;
            return this;
        }

        public Builder showTags(Boolean showTags) {
            this.showTags = showTags;
            return this;
        }

        public Builder showToc(Boolean showToc) {
            this.showToc = showToc;
            return this;
        }

        public Builder tocDepth(TocDepth tocDepth) {
            this.tocDepth = tocDepth;
            return this;
        }

        public Builder scriptJsLoad(String scriptJsLoad) {
            this.scriptJsLoad = scriptJsLoad;
            return this;
        }

        public Builder scriptJsUnload(String scriptJsUnload) {
            this.scriptJsUnload = scriptJsUnload;
            return this;
        }

        public Builder scriptCss(String scriptCss) {
            this.scriptCss = scriptCss;
            return this;
        }

        public Builder reasonForChange(String reasonForChange) {
            this.reasonForChange = reasonForChange;
            return this;
        }

        public PageInput build() {
            return new PageInput(path, title, description, icon, iconColor, alias, locale, editor, content, render, publishState, publishStartDate, publishEndDate, isBrowsable, isSearchable, isTemplate, password, relations, localeRelations, tags, allowBacklinks, allowComments, allowContributions, allowGlossaryLinks, allowRatings, showLastEditedBy, showSidebar, showTags, showToc, tocDepth, scriptJsLoad, scriptJsUnload, scriptCss, reasonForChange);
        }
    }
}
