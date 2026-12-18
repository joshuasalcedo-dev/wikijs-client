// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param hash Hash of the path, which is how a page is addressed by URL.
/// @param iconColor A Tailwind palette name, or empty for the site’s primary color.
/// @param convertibleTo The other editors this page could be opened with, which is every editor producing the same content type — Markdown and Visual are two views of one markdown source. Read-only, and not filtered by what the site has enabled: intersect it with the site's active editors. See `PUT /sites/{siteId}/pages/{pageId}/editor`.
/// @param password Only present for a requester who may edit the page — whoever can take the password off it. Absent otherwise, protected page or not.
/// @param isLocked The page is password protected and this requester has not entered it, so `content`, `render` and `toc` were withheld. Unlock it with `POST …/unlock`.
/// @param isEditLocked The page is locked against edits — unrelated to `isLocked`, which is about its password. While set, saving, converting, moving or deleting the page, and changing its owners or lifecycle rules, answers 423, as does suggesting an edit to it. Set and cleared with `PUT …/edit-lock`, which needs `manage:pages` on the page.
/// @param isTemplate The page is a template: listed by `GET …/pages/templates`, and the only kind of page the editor will start a new page from by link. Set with the page save by an author holding `manage:pages` on it. Not part of a version, so restoring one leaves it as it is.
/// @param localeRelations The same page in other locales, one entry per locale, as far as this requester may see them — a draft translation is not offered to a reader who could not open it. Empty for a page with no counterparts.
/// @param toc Nested headings, derived from the stored render. Each carries its own `level` — the heading tag it came from — as well as its place in the tree, since which headings a contents list shows is a question about the tag rather than about the nesting.
/// @param content Only present when the request asked for it — except on a page whose editor writes no body (a redirection, a blog’s front page), whose content is the settings that page is made of rather than something to read, and comes back either way.
/// @param allowGlossaryLinks Whether glossary terms are linked where they occur in this page’s text. On unless turned off; the site-wide switch is `features.glossaryAutoLink`.
/// @param commentsCount How many comments this page has, which is what the Talk tab’s badge counts. Always 0 unless the site uses the built-in comments provider. Present when a page is fetched on its own.
/// @param rating How readers have rated the page, on the site’s current scale. Null when ratings are off for the site or for the page. Present when a page is fetched on its own.
/// @param editedVia `mcp` when the version that stands was written by an AI assistant through the MCP server, on behalf of `authorName`; null otherwise. The last-edited line marks it while the site payload says `showAiBadge`.
/// @param blog The blog this page is a post of, or null for a page that is not in one — a page is a post because of where it sits, so this is worked out per request rather than stored. The NEAREST blog above it, so a blog inside a blog owns its own posts. Present when a page is fetched on its own.
/// @param feedback The feedback board this page is an idea of, and where the idea stands — or null for a page that is not one. An idea is a page directly in a board’s folder, worked out per request rather than stored. Present when a page is fetched on its own.
/// @param lifecycleBanner The banner a lifecycle rule put over the article, shown to every reader until somebody marks the page reviewed (`PUT …/reviewed`). Null when there is none.
/// @param lifecycleRules The page’s lifecycle rules. Only for a requester holding `write:pages` on it, who is whoever can change them; null for anybody else. Present when a page is fetched on its own. Not page content: changed with `PUT …/lifecycle-rules`, and no version records them.
/// @param ownership Who the page is owned by. Only for a requester holding `write:pages` on it, who is whoever can change it; null for anybody else. Present when a page is fetched on its own. Not part of the page’s content: it is changed with `PUT …/ownership`, never by a save, and no version records it.
/// @param viewer Where the requester stands on this page: what they may do to it, whether they may suggest an edit, and whether they review it. Present when a page is fetched on its own — the page view draws its controls from this, rather than asking three further endpoints about a page it already has. Absent from a page returned by a save.
public record Page(
        UUID id,
        String path,
        String hash,
        String alias,
        String title,
        String description,
        String icon,
        String iconColor,
        String locale,
        String editor,
        List<String> convertibleTo,
        String contentType,
        PublishState publishState,
        OffsetDateTime publishStartDate,
        OffsetDateTime publishEndDate,
        Boolean isBrowsable,
        Boolean isSearchable,
        String password,
        Boolean isLocked,
        Boolean isEditLocked,
        Boolean isTemplate,
        List<Map<String, Object>> relations,
        List<PageLocaleRelation> localeRelations,
        List<String> tags,
        List<Map<String, Object>> toc,
        String render,
        String content,
        Boolean allowBacklinks,
        Boolean allowComments,
        Boolean allowContributions,
        Boolean allowGlossaryLinks,
        Boolean allowRatings,
        Long commentsCount,
        Rating rating,
        Boolean showLastEditedBy,
        Boolean showSidebar,
        Boolean showTags,
        Boolean showToc,
        TocDepth tocDepth,
        String scriptJsLoad,
        String scriptJsUnload,
        String scriptCss,
        String navigationId,
        String navigationMode,
        UUID authorId,
        String authorName,
        Boolean authorHasAvatar,
        String editedVia,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        Blog blog,
        Feedback feedback,
        LifecycleBannerValue lifecycleBanner,
        List<LifecycleRule> lifecycleRules,
        Ownership ownership,
        Viewer viewer
) {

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

    /// @param mode The scale. Only ratings given on it are counted.
    /// @param count How many readers have rated the page.
    /// @param average Mean rating: 1 to 5 for stars, -1 to 1 for thumbs. 0 when nobody has rated.
    /// @param up Thumbs up. Always 0 under stars.
    /// @param down Thumbs down. Always 0 under stars.
    public record Rating(
            Mode mode,
            Long count,
            Double average,
            Long up,
            Long down
    ) {

        /// The scale. Only ratings given on it are counted.
        public enum Mode {
            THUMBS("thumbs"),
            STARS("stars");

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
    }

    public record TocDepth(
            Long min,
            Long max
    ) {
    }

    /// The blog this page is a post of, or null for a page that is not in one — a page is a post because of where it sits, so this is worked out per request rather than stored. The NEAREST blog above it, so a blog inside a blog owns its own posts. Present when a page is fetched on its own.
    ///
    /// @param path The blog front page’s path within the site.
    public record Blog(
            String path,
            String title
    ) {
    }

    /// The feedback board this page is an idea of, and where the idea stands — or null for a page that is not one. An idea is a page directly in a board’s folder, worked out per request rather than stored. Present when a page is fetched on its own.
    ///
    /// @param statusCommentId The comment posted with the latest status change, while it exists.
    /// @param submittedBy Who submitted the idea: the page’s creator. Null when there is nobody to show — the account is gone, or is a system account. The submission time is the page’s own `createdAt`.
    /// @param canSetStatus The requester holds `review:pages` or `manage:pages` on the board.
    /// @param canEditOwn The requester submitted this idea, it is still open, and they hold `write:feedback` on the board — so they may edit or withdraw it through the feedback routes.
    public record Feedback(
            Board board,
            FeedbackStatus status,
            OffsetDateTime statusUpdatedAt,
            StatusUpdatedBy statusUpdatedBy,
            UUID statusCommentId,
            SubmittedBy submittedBy,
            Boolean canSetStatus,
            Boolean canEditOwn
    ) {

        /// @param path The board front page’s path within the site.
        public record Board(
                String path,
                String title,
                Boolean voting,
                Boolean acceptsIdeas,
                Boolean submitterCategories,
                List<CategoriesItem> categories
        ) {

            public record CategoriesItem(
                    String tag,
                    String label
            ) {
            }
        }

        public record StatusUpdatedBy(
                UUID id,
                String name
        ) {
        }

        /// Who submitted the idea: the page’s creator. Null when there is nobody to show — the account is gone, or is a system account. The submission time is the page’s own `createdAt`.
        public record SubmittedBy(
                UUID id,
                String name,
                Boolean hasAvatar
        ) {
        }
    }

    public record LifecycleBannerValue(
            String message,
            String icon,
            UUID ruleId,
            OffsetDateTime setAt
    ) {
    }

    /// Who a page is owned by. `creator` means the user who created it, and is what a page with no owners is; otherwise one of the two lists names the owners and the other is empty.
    public record Ownership(
            Mode mode,
            List<UserLookup> users,
            List<GroupLookup> groups
    ) {

        public enum Mode {
            CREATOR("creator"),
            USERS("users"),
            GROUPS("groups");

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
    }

    /// Where the requester stands on this page: what they may do to it, whether they may suggest an edit, and whether they review it. Present when a page is fetched on its own — the page view draws its controls from this, rather than asking three further endpoints about a page it already has. Absent from a page returned by a save.
    ///
    /// @param canMarkReviewed There is a lifecycle banner, and this requester may take it down by marking the page reviewed: one of its owners, or somebody holding `write:pages` or `manage:pages` on it.
    /// @param permissions The page permissions held AT THIS PATH, as this reader’s groups’ rules decide. The same answer `pages/userPermissions` gives for the path.
    /// @param canWriteOnSite Some rule of the requester’s grants `write:pages` somewhere on this site, in any locale — not necessarily here. With source access to this page, that is what offering to duplicate it turns on: the copy is saved wherever the requester may write, and the save is checked there.
    /// @param canSuggestEdits An enabled approval rule covers this page and names a group the requester is in, and the page allows contributions.
    /// @param hasOpenSuggestion The requester already has a suggestion waiting on this page, which they would carry on with rather than start again. Always false for a guest, whose suggestions are attributed to nobody.
    /// @param canReview The requester reviews this page. Always false without an account.
    /// @param isWatching The requester has asked to be told about changes to this page. Always false without an account, since a watch belongs to one.
    /// @param rating The requester’s own rating of this page on the site’s current scale, or 0 for none. Always 0 without an account, since a rating belongs to one.
    /// @param unreadNotifications The notification categories the requester has unread entries in about this page, so that opening it can mark them read. Empty without an account.
    /// @param pendingSubmissions What is waiting on this page, oldest first. Empty unless `canReview`.
    public record Viewer(
            Boolean canMarkReviewed,
            List<String> permissions,
            Boolean canWriteOnSite,
            Boolean canSuggestEdits,
            Boolean hasOpenSuggestion,
            Boolean canReview,
            Boolean isWatching,
            Long rating,
            List<String> unreadNotifications,
            List<PageEditSubmission> pendingSubmissions
    ) {
    }
}
