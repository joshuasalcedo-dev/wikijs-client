// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param banner A notice shown above the contents of every page of this site, styled as a caution admonition. The content is markdown, and is rendered by the app rather than stored as HTML.
/// @param maintenance The site's maintenance mode, set beside the site-wide banner. `readonly` keeps the site readable but refuses every change to it; `restricted` closes it, the app showing a maintenance page with the banner's title and contents in place of every screen but the login, and the server answering 503 for everything but signing in. Neither applies to a requester holding `manage:system` or belonging to one of `bypassGroups`. `isBypassed` is computed per request: whether the CALLER is let through. `bypassGroups` is only returned to a caller holding `manage:sites`.
/// @param cookieConsent A cookie consent banner shown to every reader of this site until they answer it. Off by default: the wiki itself sets only its session cookie, which is strictly necessary. When the site serves analytics (`hasAnalytics`), the banner offers necessary cookies only or necessary plus tracking, and the analytics tags are left out of the document for any reader who has not accepted tracking. The message is markdown, rendered by the app.
/// @param hasAnalytics Whether this site serves any analytics tag — at least one provider under Admin → Analytics is enabled with its required fields filled. Computed, never stored: what the cookie consent banner offers a choice about.
/// @param showAiBadge Whether a page version an AI assistant wrote through the MCP server is marked with an AI badge, in page history and on the page. Instance-wide (Admin → MCP), carried here because it is drawn per page. Which versions an assistant wrote is recorded either way — see `via` on a history entry.
/// @param colorizeBrokenLinks Whether links to pages that do not exist are drawn in red. Display only: every saved render marks those links with the `is-broken-link` class either way, and this decides whether the page view colours them.
/// @param comments What a browser is told about this site’s comments, and all it is told: which provider is selected, and — for a third-party one — the markup to mount under the article. Built by `models/comments.ts`; the stored configuration behind it is not serialized anywhere, because the built-in provider’s holds an Akismet key.
/// @param auth Login experience for this site. Redirects can be overridden per group.
/// @param authStrategies Which authentication strategies this site offers, in display order.
/// @param navigation How the navigation menus of this site follow changes to its content. All on for a new site; a site that predates them has them off.
/// @param assets Which images have been uploaded for this site. The images themselves are served from `/_site/<siteId>/<logo|favicon|loginBg>`, which falls back to the built-in default wherever the flag is false.
/// @param editors Per-editor state. `config` is free-form and specific to each editor implementation.
public record Site(
        UUID id,
        String hostname,
        Boolean isEnabled,
        String title,
        String description,
        String company,
        String contentLicense,
        String footerExtra,
        Banner banner,
        Maintenance maintenance,
        CookieConsent cookieConsent,
        Boolean hasAnalytics,
        List<String> pageExtensions,
        Boolean showAiBadge,
        Boolean colorizeBrokenLinks,
        Boolean discoverable,
        Defaults defaults,
        Features features,
        Comments comments,
        Uploads uploads,
        String logoUrl,
        Boolean logoText,
        Boolean sitemap,
        Robots robots,
        Auth auth,
        List<AuthStrategiesItem> authStrategies,
        Locales locales,
        Navigation navigation,
        Assets assets,
        Editors editors,
        Theme theme
) {

    /// A notice shown above the contents of every page of this site, styled as a caution admonition. The content is markdown, and is rendered by the app rather than stored as HTML.
    public record Banner(
            Boolean isEnabled,
            String title,
            String content
    ) {
    }

    /// The site's maintenance mode, set beside the site-wide banner. `readonly` keeps the site readable but refuses every change to it; `restricted` closes it, the app showing a maintenance page with the banner's title and contents in place of every screen but the login, and the server answering 503 for everything but signing in. Neither applies to a requester holding `manage:system` or belonging to one of `bypassGroups`.
    ///
    /// `isBypassed` is computed per request: whether the CALLER is let through. `bypassGroups` is only returned to a caller holding `manage:sites`.
    public record Maintenance(
            Mode mode,
            List<UUID> bypassGroups,
            Boolean isBypassed
    ) {

        public enum Mode {
            OFF("off"),
            READONLY("readonly"),
            RESTRICTED("restricted");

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

    /// A cookie consent banner shown to every reader of this site until they answer it. Off by default: the wiki itself sets only its session cookie, which is strictly necessary. When the site serves analytics (`hasAnalytics`), the banner offers necessary cookies only or necessary plus tracking, and the analytics tags are left out of the document for any reader who has not accepted tracking. The message is markdown, rendered by the app.
    public record CookieConsent(
            Boolean isEnabled,
            String message
    ) {
    }

    public record Defaults(
            TocDepth tocDepth
    ) {

        public record TocDepth(
                Double min,
                Double max
        ) {
        }
    }

    /// @param backlinks Whether a page shows what links to it. Off hides the Links tab across the site and closes the route behind it; a page can still opt out on its own with `allowBacklinks`. Nothing about how links are recorded changes either way — the table is written by every save regardless, so turning this back on shows a list rather than an empty tab.
    /// @param ratingsMode Whether readers may rate pages, and on which scale. Off by default. A page can still opt out on its own with `allowRatings`; only a logged in reader who may read the page can rate it.
    /// @param comments Whether this site has comments at all. Which provider handles them is `comments.provider`; this turns every one of them off without losing that choice, and a page can still opt out on its own with `allowComments`.
    /// @param glossary Whether this site has a glossary. On by default. Off hides it everywhere — the Library menu has no Glossary row and the glossary routes answer as though there were no terms — and keeps every term for when it is turned back on. Who may read it is the `read:glossary` page permission, and who may edit it `manage:glossary`, both granted per locale.
    /// @param glossaryAutoLink Whether terms are linked to the glossary where they occur in page text, in the reader’s browser. On by default; does nothing while `glossary` is off. A term can opt out with its own `autoLink`, and a page with `allowGlossaryLinks`. A link written by hand to `?glossary=<term>` is shown either way.
    /// @param lastEditedBy Whether a page may show who last edited it, in its sidebar. A page can still opt out on its own with `showLastEditedBy`.
    /// @param liveNotes Whether this site has live notes: markdown documents written together in real time at `/n/<key>` by whoever holds the URL, and kept with a history of revisions. On by default. Who may open one is the `read:notes` page permission and who may create and write in one `write:notes`, both granted per site, in its primary locale; a guest may be granted the first and never the second. Needs `collaborativeEditing` as well, since a note is a collaboration room that keeps its contents; with that off, notes are unreachable but kept.
    /// @param listFolderChildren Whether a path with no page of its own but pages under it lists them, under the notice that the page does not exist. On by default. Only the entries the user may read are listed — the same answer `/tree/browse` gives, which this also opens to readers while the `browse` feature is off.
    /// @param notifications Whether this site sends notifications at all — in-app or by email. Off, nothing that happens on the site is recorded for anybody, emails already waiting are dropped, and the inbox is hidden; entries already there are kept for when it is turned back on. What each person receives is theirs to choose, under Profile → Notifications.
    public record Features(
            Boolean backlinks,
            Boolean browse,
            Boolean collaborativeEditing,
            RatingsMode ratingsMode,
            Boolean comments,
            Boolean glossary,
            Boolean glossaryAutoLink,
            Boolean lastEditedBy,
            Boolean liveNotes,
            Boolean listFolderChildren,
            Boolean notifications,
            ReasonForChange reasonForChange,
            Boolean search
    ) {

        /// Whether readers may rate pages, and on which scale. Off by default. A page can still opt out on its own with `allowRatings`; only a logged in reader who may read the page can rate it.
        public enum RatingsMode {
            OFF("off"),
            STARS("stars"),
            THUMBS("thumbs");

            private final String value;

            RatingsMode(String value) {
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

        public enum ReasonForChange {
            OFF("off"),
            OPTIONAL("optional"),
            REQUIRED("required");

            private final String value;

            ReasonForChange(String value) {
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

    /// What a browser is told about this site’s comments, and all it is told: which provider is selected, and — for a third-party one — the markup to mount under the article. Built by `models/comments.ts`; the stored configuration behind it is not serialized anywhere, because the built-in provider’s holds an Akismet key.
    ///
    /// @param provider Key of the selected provider, or an empty string when this site has comments turned off — which is also the answer for a provider that is selected but not finished being configured.
    /// @param isBuiltIn Whether the provider is the wiki’s own. Only for that one is the Talk tab drawn beside the article; every other provider is mounted under it.
    /// @param code The third-party markup, with everything but the page placeholders already substituted. Empty for the built-in provider.
    /// @param cooldownSeconds How long the composer makes a reader wait between two comments. Built-in only, and 0 when there is no cooldown.
    /// @param maxLength The longest a comment may be, in characters of markdown source.
    public record Comments(
            String provider,
            Boolean isBuiltIn,
            Code code,
            Long cooldownSeconds,
            Long maxLength
    ) {

        /// The third-party markup, with everything but the page placeholders already substituted. Empty for the built-in provider.
        public record Code(
                String head,
                String main,
                String body
        ) {
        }
    }

    /// @param conflictBehavior What an upload does about a file already at the name it wants: replace it in place, refuse the upload, or store the arrival as the next free `name-1.ext`.
    /// @param pastedDestination Where a file pasted or dropped into the editor is filed when the page is saved. Empty is the page's own folder. A relative path is a folder under it — `assets` files them in `<page folder>/assets`. A path starting with `/` is from the site root, so every page's pasted files land in the one place. Missing folders are created on the first upload. Normalized on save: doubled slashes and `.`/`..` segments go, and a leading slash is kept because it is what tells the two apart.
    public record Uploads(
            ConflictBehavior conflictBehavior,
            String pastedDestination
    ) {

        /// What an upload does about a file already at the name it wants: replace it in place, refuse the upload, or store the arrival as the next free `name-1.ext`.
        public enum ConflictBehavior {
            OVERWRITE("overwrite"),
            REJECT("reject"),
            NEW("new");

            private final String value;

            ConflictBehavior(String value) {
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

    public record Robots(
            Boolean index,
            Boolean follow
    ) {
    }

    /// Login experience for this site. Redirects can be overridden per group.
    public record Auth(
            Boolean autoLogin,
            Boolean bypassUnauthorized,
            Boolean hideLocal,
            String loginRedirect,
            String welcomeRedirect,
            String logoutRedirect
    ) {
    }

    public record AuthStrategiesItem(
            UUID id,
            Long order,
            Boolean isVisible
    ) {
    }

    /// @param showMenu Whether the sidebar offers a locale selector to switch between the active locales.
    public record Locales(
            String primary,
            List<String> active,
            Boolean forcePrefix,
            Boolean showMenu
    ) {
    }

    /// How the navigation menus of this site follow changes to its content. All on for a new site; a site that predates them has them off.
    ///
    /// @param addPagesToParentMenu Add a link to a new page to the menu owned by its folder — the locale's own menu at the site root — placed as `addPagesPlacement` says. With `createFolderMenus` as well, a new folder's menu is added there as a menu item.
    /// @param addPagesPlacement Where `addPagesToParentMenu` puts what it adds. `alphabetical`: among the top-level items of the menu's last section (after its last header or separator), before the first whose label sorts after the new one's — the order the navigation editor's Smart Sort gives. `end`: after every other item.
    /// @param removePagesFromParentMenu Remove the links to a deleted page from the menu owned by its folder, and the menu items opening a deleted folder from the menu owned by the folder above it.
    /// @param migrateLinksOnMove Move a moved page's link from the menu of the folder it left to the menu of the folder it arrived in (not put back where that folder owns none), placed as `migrateLinksPlacement` says, and point every other link to it — or, for a moved or renamed folder, to anything under it — at where it now is.
    /// @param migrateLinksPlacement Where `migrateLinksOnMove` puts what it carries into the menu of the folder arrived in: a moved page's link, or the menu items opening a moved folder's menu. Same choices as `addPagesPlacement`.
    /// @param updateLabelsOnRename Rename the links to a page, and the menu items opening a page's or folder's menu, when its title changes — those whose label was the old title exactly, and no others.
    /// @param createFolderMenus Give a folder an empty menu of its own (override, for it and everything under it) when it comes into existence, created on its own or along the way of something written under it.
    /// @param deleteOrphanedMenus Delete, on a schedule, every menu that is not a locale's own, is the sidebar of no page or folder, and is opened by no menu item.
    /// @param showParentLink Show a "Go up" link at the top of every menu that is not a locale's root menu, to the page or folder above the one owning it — unless the menu was opened from a menu item, where "Go back" takes its place.
    /// @param showFolderPages Show an "In this folder" section at the top of the sidebar of a page that has a folder of pages at its own path, listing the pages in that folder the reader may open.
    /// @param truncateItems Draw every item of a sidebar menu on a single line, cutting a label too long for it short with an ellipsis. Off, a long label wraps onto as many lines as it needs.
    /// @param includeStorageOperations Also run the automations for what an import or a storage sync does. Off, they run for what a person does and nothing else.
    public record Navigation(
            Boolean addPagesToParentMenu,
            AddPagesPlacement addPagesPlacement,
            Boolean removePagesFromParentMenu,
            Boolean migrateLinksOnMove,
            MigrateLinksPlacement migrateLinksPlacement,
            Boolean updateLabelsOnRename,
            Boolean createFolderMenus,
            Boolean deleteOrphanedMenus,
            Boolean showParentLink,
            Boolean showFolderPages,
            Boolean truncateItems,
            Boolean includeStorageOperations
    ) {

        /// Where `addPagesToParentMenu` puts what it adds. `alphabetical`: among the top-level items of the menu's last section (after its last header or separator), before the first whose label sorts after the new one's — the order the navigation editor's Smart Sort gives. `end`: after every other item.
        public enum AddPagesPlacement {
            ALPHABETICAL("alphabetical"),
            END("end");

            private final String value;

            AddPagesPlacement(String value) {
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

        /// Where `migrateLinksOnMove` puts what it carries into the menu of the folder arrived in: a moved page's link, or the menu items opening a moved folder's menu. Same choices as `addPagesPlacement`.
        public enum MigrateLinksPlacement {
            ALPHABETICAL("alphabetical"),
            END("end");

            private final String value;

            MigrateLinksPlacement(String value) {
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

    /// Which images have been uploaded for this site. The images themselves are served from `/_site/<siteId>/<logo|favicon|loginBg>`, which falls back to the built-in default wherever the flag is false.
    ///
    /// @param logoMail Whether the logo has a PNG copy for the site's emails, which is made when it is uploaded and needs the Sharp extension.
    public record Assets(
            Boolean logo,
            Boolean logoMail,
            Boolean favicon,
            Boolean loginBg
    ) {
    }

    /// Per-editor state. `config` is free-form and specific to each editor implementation.
    public record Editors(
            Asciidoc asciidoc,
            Blog blog,
            Feedback feedback,
            Excalidraw excalidraw,
            Markdown markdown,
            Redirect redirect,
            Visual visual
    ) {

        public record Asciidoc(
                Boolean isActive,
                Map<String, Object> config
        ) {
        }

        public record Blog(
                Boolean isActive,
                Map<String, Object> config
        ) {
        }

        public record Feedback(
                Boolean isActive,
                Map<String, Object> config
        ) {
        }

        public record Excalidraw(
                Boolean isActive,
                Map<String, Object> config
        ) {
        }

        public record Markdown(
                Boolean isActive,
                Map<String, Object> config
        ) {
        }

        public record Redirect(
                Boolean isActive,
                Map<String, Object> config
        ) {
        }

        public record Visual(
                Boolean isActive,
                Map<String, Object> config
        ) {
        }
    }

    /// @param codeBlocksTheme Name of a highlight.js stylesheet, e.g. `github-dark`.
    /// @param invertPositionsForRtl Swap the sides of the sidebar and of the table of contents on a right-to-left locale: one set to the left is drawn on the right, and the other way round.
    /// @param showPageProgress Draw a thin progress bar along the top of the viewport while a page loads.
    /// @param pageTransitions Cross-fade between pages, and between the views of a page, where the browser supports view transitions.
    /// @param underlineLinks Underline every link in page content for every reader of the site, regardless of what each reader's own Underline Links setting says.
    /// @param collapseHeaderOnScroll Collapse the breadcrumbs and shrink the page header while scrolling down a page on a desktop, for every reader of the site, regardless of what each reader's own Collapse Header on Scroll setting says. On a phone or a tablet the header always collapses.
    public record Theme(
            Boolean dark,
            String codeBlocksTheme,
            String colorPrimary,
            String colorSecondary,
            String colorAccent,
            String colorHeader,
            String colorSidebar,
            String injectCSS,
            String injectHead,
            String injectBody,
            ContentWidth contentWidth,
            SidebarPosition sidebarPosition,
            TocPosition tocPosition,
            Boolean invertPositionsForRtl,
            Boolean showPrintBtn,
            Boolean showPageProgress,
            Boolean pageTransitions,
            Boolean underlineLinks,
            Boolean collapseHeaderOnScroll,
            String baseFont,
            String contentFont
    ) {

        public enum ContentWidth {
            CENTERED("centered"),
            FULL("full");

            private final String value;

            ContentWidth(String value) {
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

        public enum SidebarPosition {
            OFF("off"),
            LEFT("left"),
            RIGHT("right");

            private final String value;

            SidebarPosition(String value) {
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

        public enum TocPosition {
            OFF("off"),
            LEFT("left"),
            RIGHT("right");

            private final String value;

            TocPosition(String value) {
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
}
