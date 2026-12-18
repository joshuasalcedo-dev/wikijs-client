// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class SitesApi {

    private final WikiJsClient client;

    SitesApi(WikiJsClient client) {
        this.client = client;
    }

    /// Get a site's MCP settings
    ///
    /// `GET /_api/sites/{siteId}/mcp`
    ///
    /// The MCP setting that belongs to a site rather than to the instance: the path of its agent guidelines page, whose text an AI assistant is handed when it connects to this site's hostname. `exists` says whether a page is there yet, in the site's primary locale.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetMcpResponse> getMcp(
            UUID siteId,
            ResponseHandler<GetMcpResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/mcp")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a site's MCP settings
    ///
    /// `PUT /_api/sites/{siteId}/mcp`
    ///
    /// Name the agent guidelines page — where new pages go, how they are named, the house style — or clear it with an empty string. A path, not a page: the page need not exist yet. It is read as the assistant may read it, so a page the assistant's owner may not read is simply not handed over.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutMcpResponse> putMcp(
            UUID siteId,
            PutMcpRequest body,
            ResponseHandler<PutMcpResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/mcp")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List all sites
    ///
    /// `GET /_api/sites`
    ///
    /// **Required Permissions:** `manage:sites` or `access:admin` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<Site>> getSites(
            ResponseHandler<List<Site>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites"),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a new site
    ///
    /// `POST /_api/sites`
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSitesResponse> postSites(
            PostSitesRequest body,
            ResponseHandler<PostSitesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get site info
    ///
    /// `GET /_api/sites/{siteIdorHostname}`
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param siteIdorHostname Either a site ID, hostname or "current" to use the request hostname.
    /// @param strict Optional, may be null. Whether to only return a site that exactly matches the hostname. Wildcard sites will not be matched.
    /// @param handler handler for this request, may be null
    public CompletableFuture<Site> getSitesBySiteIdorHostname(
            String siteIdorHostname,
            Boolean strict,
            ResponseHandler<Site> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteIdorHostname}")
                        .path("siteIdorHostname", siteIdorHostname)
                        .query("strict", strict),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a site
    ///
    /// `PUT /_api/sites/{siteId}`
    ///
    /// Every site setting except its theme and its storage, which have routes and permissions of their own — see `PUT /sites/{siteId}/theme` (`manage:theme`) and `PUT /sites/{siteId}/storage` (`manage:storage`). The three do not overlap, so changing all of a site's settings takes all three.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSitesBySiteIdResponse> putSitesBySiteId(
            UUID siteId,
            PutSitesBySiteIdRequest body,
            ResponseHandler<PutSitesBySiteIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a site
    ///
    /// `DELETE /_api/sites/{siteId}`
    ///
    /// A site still holding pages or assets is refused with 409, unless `force` is set — which takes `manage:system`, and deletes all of its content with it.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param force Optional, may be null. Delete the site along with all of its content: pages, their history and comments, assets and the page tree. Requires `manage:system`.
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteSitesBySiteId(
            UUID siteId,
            Boolean force,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}")
                        .path("siteId", siteId)
                        .query("force", force),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a site's theme
    ///
    /// `PUT /_api/sites/{siteId}/theme`
    ///
    /// The site's appearance: its colors, fonts, layout choices and the raw CSS, head and body it injects into every page. Merged onto what is stored, so a partial body leaves the rest alone.
    ///
    /// The three `inject*` fields are served into the document as written — that is what they are for — so this route is a trust boundary, and `manage:theme` is a permission to hand out on that understanding.
    ///
    /// **Required Permissions:** `manage:theme` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutThemeResponse> putTheme(
            UUID siteId,
            PutThemeRequest body,
            ResponseHandler<PutThemeResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/theme")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Apply a ToC depth to every page of a site
    ///
    /// `POST /_api/sites/{siteId}/defaults/toc-depth/apply`
    ///
    /// Sets the table of contents depth of every page in the site, overriding what each page had. Not a save: no version is recorded and no page's last-updated date moves. Edit-locked pages are left unchanged and counted in `skippedLocked`.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostDefaultsTocDepthApplyResponse> postDefaultsTocDepthApply(
            UUID siteId,
            PostDefaultsTocDepthApplyRequest body,
            ResponseHandler<PostDefaultsTocDepthApplyResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/defaults/toc-depth/apply")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Replace one of a site's images
    ///
    /// `PUT /_api/sites/{siteId}/images/{kind}`
    ///
    /// The body is the raw image, not a multipart form — send the file itself with its `Content-Type`. At most 10 MB, and it must really be one of the accepted formats: the bytes are checked, not the declared type.
    ///
    /// A raster upload is re-encoded to the size and format the image is served at — 512x512 WebP for a logo, 180x180 PNG for a favicon, 1920x1080 WebP for a login background — when the Sharp extension is installed, and stored as uploaded when it is not. An SVG is never re-encoded, and neither is an animated GIF or WebP uploaded as a logo or a login background, which re-encoding would reduce to its first frame. It is sanitized — scripts, event handlers and anything else that does not draw are removed — when the security settings' `uploadScanSVG` is on, which also refuses one that has no `svg` root element, and is stored as uploaded when it is off.
    ///
    /// A logo also gets a PNG copy at most 256x64, SVG included, which is what the site's emails show; it needs the Sharp extension, and without it the emails show the site's name alone. It is served from `/_site/<siteId>/logoMail`.
    ///
    /// Served afterwards from `/_site/<siteId>/<kind>`, which falls back to the built-in default until something is uploaded.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param kind Which of the site images to replace.
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutImagesByKindResponse> putImagesByKind(
            UUID siteId,
            PutImagesByKindKind kind,
            Upload upload,
            ResponseHandler<PutImagesByKindResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/images/{kind}")
                        .path("siteId", siteId)
                        .path("kind", kind)
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// Remove one of a site's images
    ///
    /// `DELETE /_api/sites/{siteId}/images/{kind}`
    ///
    /// Leaves the built-in default to be served in its place again. Succeeds even if there was no image to remove.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param kind Which of the site images to remove.
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteImagesByKindResponse> deleteImagesByKind(
            UUID siteId,
            DeleteImagesByKindKind kind,
            ResponseHandler<DeleteImagesByKindResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/images/{kind}")
                        .path("siteId", siteId)
                        .path("kind", kind),
                new TypeReference<>() {
                }, handler);
    }

    public record GetMcpResponse(
            String guidelinesPath,
            Boolean exists
    ) {
    }

    /// @param guidelinesPath Required.
    public record PutMcpRequest(
            String guidelinesPath
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String guidelinesPath;

            public Builder guidelinesPath(String guidelinesPath) {
                this.guidelinesPath = guidelinesPath;
                return this;
            }

            public PutMcpRequest build() {
                return new PutMcpRequest(guidelinesPath);
            }
        }
    }

    public record PutMcpResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param hostname Required.
    /// @param title Required.
    public record PostSitesRequest(
            String hostname,
            String title
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String hostname;
            private String title;

            public Builder hostname(String hostname) {
                this.hostname = hostname;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public PostSitesRequest build() {
                return new PostSitesRequest(hostname, title);
            }
        }
    }

    /// Site created successfully
    public record PostSitesResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }

    public record PutSitesBySiteIdRequest(
            Boolean isEnabled,
            String hostname,
            String title,
            String description,
            String company,
            String contentLicense,
            String footerExtra,
            Banner banner,
            Maintenance maintenance,
            CookieConsent cookieConsent,
            List<String> pageExtensions,
            Boolean colorizeBrokenLinks,
            Boolean logoText,
            Boolean sitemap,
            Boolean discoverable,
            Auth auth,
            List<AuthStrategiesItem> authStrategies,
            Defaults defaults,
            Editors editors,
            Features features,
            Locales locales,
            Navigation navigation,
            Robots robots,
            Uploads uploads
    ) {

        /// A notice shown above the contents of every page of this site, styled as a caution admonition. The content is markdown, and is rendered by the app rather than stored as HTML.
        public record Banner(
                Boolean isEnabled,
                String title,
                String content
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean isEnabled;
                private String title;
                private String content;

                public Builder isEnabled(Boolean isEnabled) {
                    this.isEnabled = isEnabled;
                    return this;
                }

                public Builder title(String title) {
                    this.title = title;
                    return this;
                }

                public Builder content(String content) {
                    this.content = content;
                    return this;
                }

                public Banner build() {
                    return new Banner(isEnabled, title, content);
                }
            }
        }

        public record Maintenance(
                Mode mode,
                List<UUID> bypassGroups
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

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Mode mode;
                private List<UUID> bypassGroups;

                public Builder mode(Mode mode) {
                    this.mode = mode;
                    return this;
                }

                public Builder bypassGroups(List<UUID> bypassGroups) {
                    this.bypassGroups = bypassGroups;
                    return this;
                }

                public Maintenance build() {
                    return new Maintenance(mode, bypassGroups);
                }
            }
        }

        /// A cookie consent banner shown to every reader of this site until they answer it. Off by default: the wiki itself sets only its session cookie, which is strictly necessary. When the site serves analytics (`hasAnalytics`), the banner offers necessary cookies only or necessary plus tracking, and the analytics tags are left out of the document for any reader who has not accepted tracking. The message is markdown, rendered by the app.
        public record CookieConsent(
                Boolean isEnabled,
                String message
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean isEnabled;
                private String message;

                public Builder isEnabled(Boolean isEnabled) {
                    this.isEnabled = isEnabled;
                    return this;
                }

                public Builder message(String message) {
                    this.message = message;
                    return this;
                }

                public CookieConsent build() {
                    return new CookieConsent(isEnabled, message);
                }
            }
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

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean autoLogin;
                private Boolean bypassUnauthorized;
                private Boolean hideLocal;
                private String loginRedirect;
                private String welcomeRedirect;
                private String logoutRedirect;

                public Builder autoLogin(Boolean autoLogin) {
                    this.autoLogin = autoLogin;
                    return this;
                }

                public Builder bypassUnauthorized(Boolean bypassUnauthorized) {
                    this.bypassUnauthorized = bypassUnauthorized;
                    return this;
                }

                public Builder hideLocal(Boolean hideLocal) {
                    this.hideLocal = hideLocal;
                    return this;
                }

                public Builder loginRedirect(String loginRedirect) {
                    this.loginRedirect = loginRedirect;
                    return this;
                }

                public Builder welcomeRedirect(String welcomeRedirect) {
                    this.welcomeRedirect = welcomeRedirect;
                    return this;
                }

                public Builder logoutRedirect(String logoutRedirect) {
                    this.logoutRedirect = logoutRedirect;
                    return this;
                }

                public Auth build() {
                    return new Auth(autoLogin, bypassUnauthorized, hideLocal, loginRedirect, welcomeRedirect, logoutRedirect);
                }
            }
        }

        public record AuthStrategiesItem(
                UUID id,
                Long order,
                Boolean isVisible
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private UUID id;
                private Long order;
                private Boolean isVisible;

                public Builder id(UUID id) {
                    this.id = id;
                    return this;
                }

                public Builder order(Long order) {
                    this.order = order;
                    return this;
                }

                public Builder isVisible(Boolean isVisible) {
                    this.isVisible = isVisible;
                    return this;
                }

                public AuthStrategiesItem build() {
                    return new AuthStrategiesItem(id, order, isVisible);
                }
            }
        }

        public record Defaults(
                TocDepth tocDepth
        ) {

            public record TocDepth(
                    Double min,
                    Double max
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Double min;
                    private Double max;

                    public Builder min(Double min) {
                        this.min = min;
                        return this;
                    }

                    public Builder max(Double max) {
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

                private TocDepth tocDepth;

                public Builder tocDepth(TocDepth tocDepth) {
                    this.tocDepth = tocDepth;
                    return this;
                }

                public Defaults build() {
                    return new Defaults(tocDepth);
                }
            }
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

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Boolean isActive;
                    private Map<String, Object> config;

                    public Builder isActive(Boolean isActive) {
                        this.isActive = isActive;
                        return this;
                    }

                    public Builder config(Map<String, Object> config) {
                        this.config = config;
                        return this;
                    }

                    public Asciidoc build() {
                        return new Asciidoc(isActive, config);
                    }
                }
            }

            public record Blog(
                    Boolean isActive,
                    Map<String, Object> config
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Boolean isActive;
                    private Map<String, Object> config;

                    public Builder isActive(Boolean isActive) {
                        this.isActive = isActive;
                        return this;
                    }

                    public Builder config(Map<String, Object> config) {
                        this.config = config;
                        return this;
                    }

                    public Blog build() {
                        return new Blog(isActive, config);
                    }
                }
            }

            public record Feedback(
                    Boolean isActive,
                    Map<String, Object> config
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Boolean isActive;
                    private Map<String, Object> config;

                    public Builder isActive(Boolean isActive) {
                        this.isActive = isActive;
                        return this;
                    }

                    public Builder config(Map<String, Object> config) {
                        this.config = config;
                        return this;
                    }

                    public Feedback build() {
                        return new Feedback(isActive, config);
                    }
                }
            }

            public record Excalidraw(
                    Boolean isActive,
                    Map<String, Object> config
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Boolean isActive;
                    private Map<String, Object> config;

                    public Builder isActive(Boolean isActive) {
                        this.isActive = isActive;
                        return this;
                    }

                    public Builder config(Map<String, Object> config) {
                        this.config = config;
                        return this;
                    }

                    public Excalidraw build() {
                        return new Excalidraw(isActive, config);
                    }
                }
            }

            public record Markdown(
                    Boolean isActive,
                    Map<String, Object> config
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Boolean isActive;
                    private Map<String, Object> config;

                    public Builder isActive(Boolean isActive) {
                        this.isActive = isActive;
                        return this;
                    }

                    public Builder config(Map<String, Object> config) {
                        this.config = config;
                        return this;
                    }

                    public Markdown build() {
                        return new Markdown(isActive, config);
                    }
                }
            }

            public record Redirect(
                    Boolean isActive,
                    Map<String, Object> config
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Boolean isActive;
                    private Map<String, Object> config;

                    public Builder isActive(Boolean isActive) {
                        this.isActive = isActive;
                        return this;
                    }

                    public Builder config(Map<String, Object> config) {
                        this.config = config;
                        return this;
                    }

                    public Redirect build() {
                        return new Redirect(isActive, config);
                    }
                }
            }

            public record Visual(
                    Boolean isActive,
                    Map<String, Object> config
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Boolean isActive;
                    private Map<String, Object> config;

                    public Builder isActive(Boolean isActive) {
                        this.isActive = isActive;
                        return this;
                    }

                    public Builder config(Map<String, Object> config) {
                        this.config = config;
                        return this;
                    }

                    public Visual build() {
                        return new Visual(isActive, config);
                    }
                }
            }

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Asciidoc asciidoc;
                private Blog blog;
                private Feedback feedback;
                private Excalidraw excalidraw;
                private Markdown markdown;
                private Redirect redirect;
                private Visual visual;

                public Builder asciidoc(Asciidoc asciidoc) {
                    this.asciidoc = asciidoc;
                    return this;
                }

                public Builder blog(Blog blog) {
                    this.blog = blog;
                    return this;
                }

                public Builder feedback(Feedback feedback) {
                    this.feedback = feedback;
                    return this;
                }

                public Builder excalidraw(Excalidraw excalidraw) {
                    this.excalidraw = excalidraw;
                    return this;
                }

                public Builder markdown(Markdown markdown) {
                    this.markdown = markdown;
                    return this;
                }

                public Builder redirect(Redirect redirect) {
                    this.redirect = redirect;
                    return this;
                }

                public Builder visual(Visual visual) {
                    this.visual = visual;
                    return this;
                }

                public Editors build() {
                    return new Editors(asciidoc, blog, feedback, excalidraw, markdown, redirect, visual);
                }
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

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean backlinks;
                private Boolean browse;
                private Boolean collaborativeEditing;
                private RatingsMode ratingsMode;
                private Boolean comments;
                private Boolean glossary;
                private Boolean glossaryAutoLink;
                private Boolean lastEditedBy;
                private Boolean liveNotes;
                private Boolean listFolderChildren;
                private Boolean notifications;
                private ReasonForChange reasonForChange;
                private Boolean search;

                public Builder backlinks(Boolean backlinks) {
                    this.backlinks = backlinks;
                    return this;
                }

                public Builder browse(Boolean browse) {
                    this.browse = browse;
                    return this;
                }

                public Builder collaborativeEditing(Boolean collaborativeEditing) {
                    this.collaborativeEditing = collaborativeEditing;
                    return this;
                }

                public Builder ratingsMode(RatingsMode ratingsMode) {
                    this.ratingsMode = ratingsMode;
                    return this;
                }

                public Builder comments(Boolean comments) {
                    this.comments = comments;
                    return this;
                }

                public Builder glossary(Boolean glossary) {
                    this.glossary = glossary;
                    return this;
                }

                public Builder glossaryAutoLink(Boolean glossaryAutoLink) {
                    this.glossaryAutoLink = glossaryAutoLink;
                    return this;
                }

                public Builder lastEditedBy(Boolean lastEditedBy) {
                    this.lastEditedBy = lastEditedBy;
                    return this;
                }

                public Builder liveNotes(Boolean liveNotes) {
                    this.liveNotes = liveNotes;
                    return this;
                }

                public Builder listFolderChildren(Boolean listFolderChildren) {
                    this.listFolderChildren = listFolderChildren;
                    return this;
                }

                public Builder notifications(Boolean notifications) {
                    this.notifications = notifications;
                    return this;
                }

                public Builder reasonForChange(ReasonForChange reasonForChange) {
                    this.reasonForChange = reasonForChange;
                    return this;
                }

                public Builder search(Boolean search) {
                    this.search = search;
                    return this;
                }

                public Features build() {
                    return new Features(backlinks, browse, collaborativeEditing, ratingsMode, comments, glossary, glossaryAutoLink, lastEditedBy, liveNotes, listFolderChildren, notifications, reasonForChange, search);
                }
            }
        }

        /// @param showMenu Whether the sidebar offers a locale selector to switch between the active locales.
        public record Locales(
                String primary,
                List<String> active,
                Boolean forcePrefix,
                Boolean showMenu
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String primary;
                private List<String> active;
                private Boolean forcePrefix;
                private Boolean showMenu;

                public Builder primary(String primary) {
                    this.primary = primary;
                    return this;
                }

                public Builder active(List<String> active) {
                    this.active = active;
                    return this;
                }

                public Builder forcePrefix(Boolean forcePrefix) {
                    this.forcePrefix = forcePrefix;
                    return this;
                }

                public Builder showMenu(Boolean showMenu) {
                    this.showMenu = showMenu;
                    return this;
                }

                public Locales build() {
                    return new Locales(primary, active, forcePrefix, showMenu);
                }
            }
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

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean addPagesToParentMenu;
                private AddPagesPlacement addPagesPlacement;
                private Boolean removePagesFromParentMenu;
                private Boolean migrateLinksOnMove;
                private MigrateLinksPlacement migrateLinksPlacement;
                private Boolean updateLabelsOnRename;
                private Boolean createFolderMenus;
                private Boolean deleteOrphanedMenus;
                private Boolean showParentLink;
                private Boolean showFolderPages;
                private Boolean truncateItems;
                private Boolean includeStorageOperations;

                public Builder addPagesToParentMenu(Boolean addPagesToParentMenu) {
                    this.addPagesToParentMenu = addPagesToParentMenu;
                    return this;
                }

                public Builder addPagesPlacement(AddPagesPlacement addPagesPlacement) {
                    this.addPagesPlacement = addPagesPlacement;
                    return this;
                }

                public Builder removePagesFromParentMenu(Boolean removePagesFromParentMenu) {
                    this.removePagesFromParentMenu = removePagesFromParentMenu;
                    return this;
                }

                public Builder migrateLinksOnMove(Boolean migrateLinksOnMove) {
                    this.migrateLinksOnMove = migrateLinksOnMove;
                    return this;
                }

                public Builder migrateLinksPlacement(MigrateLinksPlacement migrateLinksPlacement) {
                    this.migrateLinksPlacement = migrateLinksPlacement;
                    return this;
                }

                public Builder updateLabelsOnRename(Boolean updateLabelsOnRename) {
                    this.updateLabelsOnRename = updateLabelsOnRename;
                    return this;
                }

                public Builder createFolderMenus(Boolean createFolderMenus) {
                    this.createFolderMenus = createFolderMenus;
                    return this;
                }

                public Builder deleteOrphanedMenus(Boolean deleteOrphanedMenus) {
                    this.deleteOrphanedMenus = deleteOrphanedMenus;
                    return this;
                }

                public Builder showParentLink(Boolean showParentLink) {
                    this.showParentLink = showParentLink;
                    return this;
                }

                public Builder showFolderPages(Boolean showFolderPages) {
                    this.showFolderPages = showFolderPages;
                    return this;
                }

                public Builder truncateItems(Boolean truncateItems) {
                    this.truncateItems = truncateItems;
                    return this;
                }

                public Builder includeStorageOperations(Boolean includeStorageOperations) {
                    this.includeStorageOperations = includeStorageOperations;
                    return this;
                }

                public Navigation build() {
                    return new Navigation(addPagesToParentMenu, addPagesPlacement, removePagesFromParentMenu, migrateLinksOnMove, migrateLinksPlacement, updateLabelsOnRename, createFolderMenus, deleteOrphanedMenus, showParentLink, showFolderPages, truncateItems, includeStorageOperations);
                }
            }
        }

        public record Robots(
                Boolean index,
                Boolean follow
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean index;
                private Boolean follow;

                public Builder index(Boolean index) {
                    this.index = index;
                    return this;
                }

                public Builder follow(Boolean follow) {
                    this.follow = follow;
                    return this;
                }

                public Robots build() {
                    return new Robots(index, follow);
                }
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

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private ConflictBehavior conflictBehavior;
                private String pastedDestination;

                public Builder conflictBehavior(ConflictBehavior conflictBehavior) {
                    this.conflictBehavior = conflictBehavior;
                    return this;
                }

                public Builder pastedDestination(String pastedDestination) {
                    this.pastedDestination = pastedDestination;
                    return this;
                }

                public Uploads build() {
                    return new Uploads(conflictBehavior, pastedDestination);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean isEnabled;
            private String hostname;
            private String title;
            private String description;
            private String company;
            private String contentLicense;
            private String footerExtra;
            private Banner banner;
            private Maintenance maintenance;
            private CookieConsent cookieConsent;
            private List<String> pageExtensions;
            private Boolean colorizeBrokenLinks;
            private Boolean logoText;
            private Boolean sitemap;
            private Boolean discoverable;
            private Auth auth;
            private List<AuthStrategiesItem> authStrategies;
            private Defaults defaults;
            private Editors editors;
            private Features features;
            private Locales locales;
            private Navigation navigation;
            private Robots robots;
            private Uploads uploads;

            public Builder isEnabled(Boolean isEnabled) {
                this.isEnabled = isEnabled;
                return this;
            }

            public Builder hostname(String hostname) {
                this.hostname = hostname;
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

            public Builder company(String company) {
                this.company = company;
                return this;
            }

            public Builder contentLicense(String contentLicense) {
                this.contentLicense = contentLicense;
                return this;
            }

            public Builder footerExtra(String footerExtra) {
                this.footerExtra = footerExtra;
                return this;
            }

            public Builder banner(Banner banner) {
                this.banner = banner;
                return this;
            }

            public Builder maintenance(Maintenance maintenance) {
                this.maintenance = maintenance;
                return this;
            }

            public Builder cookieConsent(CookieConsent cookieConsent) {
                this.cookieConsent = cookieConsent;
                return this;
            }

            public Builder pageExtensions(List<String> pageExtensions) {
                this.pageExtensions = pageExtensions;
                return this;
            }

            public Builder colorizeBrokenLinks(Boolean colorizeBrokenLinks) {
                this.colorizeBrokenLinks = colorizeBrokenLinks;
                return this;
            }

            public Builder logoText(Boolean logoText) {
                this.logoText = logoText;
                return this;
            }

            public Builder sitemap(Boolean sitemap) {
                this.sitemap = sitemap;
                return this;
            }

            public Builder discoverable(Boolean discoverable) {
                this.discoverable = discoverable;
                return this;
            }

            public Builder auth(Auth auth) {
                this.auth = auth;
                return this;
            }

            public Builder authStrategies(List<AuthStrategiesItem> authStrategies) {
                this.authStrategies = authStrategies;
                return this;
            }

            public Builder defaults(Defaults defaults) {
                this.defaults = defaults;
                return this;
            }

            public Builder editors(Editors editors) {
                this.editors = editors;
                return this;
            }

            public Builder features(Features features) {
                this.features = features;
                return this;
            }

            public Builder locales(Locales locales) {
                this.locales = locales;
                return this;
            }

            public Builder navigation(Navigation navigation) {
                this.navigation = navigation;
                return this;
            }

            public Builder robots(Robots robots) {
                this.robots = robots;
                return this;
            }

            public Builder uploads(Uploads uploads) {
                this.uploads = uploads;
                return this;
            }

            public PutSitesBySiteIdRequest build() {
                return new PutSitesBySiteIdRequest(isEnabled, hostname, title, description, company, contentLicense, footerExtra, banner, maintenance, cookieConsent, pageExtensions, colorizeBrokenLinks, logoText, sitemap, discoverable, auth, authStrategies, defaults, editors, features, locales, navigation, robots, uploads);
            }
        }
    }

    /// Site updated successfully
    public record PutSitesBySiteIdResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param codeBlocksTheme Name of a highlight.js stylesheet, e.g. `github-dark`.
    /// @param invertPositionsForRtl Swap the sides of the sidebar and of the table of contents on a right-to-left locale: one set to the left is drawn on the right, and the other way round.
    /// @param showPageProgress Draw a thin progress bar along the top of the viewport while a page loads.
    /// @param pageTransitions Cross-fade between pages, and between the views of a page, where the browser supports view transitions.
    /// @param underlineLinks Underline every link in page content for every reader of the site, regardless of what each reader's own Underline Links setting says.
    /// @param collapseHeaderOnScroll Collapse the breadcrumbs and shrink the page header while scrolling down a page on a desktop, for every reader of the site, regardless of what each reader's own Collapse Header on Scroll setting says. On a phone or a tablet the header always collapses.
    public record PutThemeRequest(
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

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean dark;
            private String codeBlocksTheme;
            private String colorPrimary;
            private String colorSecondary;
            private String colorAccent;
            private String colorHeader;
            private String colorSidebar;
            private String injectCSS;
            private String injectHead;
            private String injectBody;
            private ContentWidth contentWidth;
            private SidebarPosition sidebarPosition;
            private TocPosition tocPosition;
            private Boolean invertPositionsForRtl;
            private Boolean showPrintBtn;
            private Boolean showPageProgress;
            private Boolean pageTransitions;
            private Boolean underlineLinks;
            private Boolean collapseHeaderOnScroll;
            private String baseFont;
            private String contentFont;

            public Builder dark(Boolean dark) {
                this.dark = dark;
                return this;
            }

            public Builder codeBlocksTheme(String codeBlocksTheme) {
                this.codeBlocksTheme = codeBlocksTheme;
                return this;
            }

            public Builder colorPrimary(String colorPrimary) {
                this.colorPrimary = colorPrimary;
                return this;
            }

            public Builder colorSecondary(String colorSecondary) {
                this.colorSecondary = colorSecondary;
                return this;
            }

            public Builder colorAccent(String colorAccent) {
                this.colorAccent = colorAccent;
                return this;
            }

            public Builder colorHeader(String colorHeader) {
                this.colorHeader = colorHeader;
                return this;
            }

            public Builder colorSidebar(String colorSidebar) {
                this.colorSidebar = colorSidebar;
                return this;
            }

            public Builder injectCSS(String injectCSS) {
                this.injectCSS = injectCSS;
                return this;
            }

            public Builder injectHead(String injectHead) {
                this.injectHead = injectHead;
                return this;
            }

            public Builder injectBody(String injectBody) {
                this.injectBody = injectBody;
                return this;
            }

            public Builder contentWidth(ContentWidth contentWidth) {
                this.contentWidth = contentWidth;
                return this;
            }

            public Builder sidebarPosition(SidebarPosition sidebarPosition) {
                this.sidebarPosition = sidebarPosition;
                return this;
            }

            public Builder tocPosition(TocPosition tocPosition) {
                this.tocPosition = tocPosition;
                return this;
            }

            public Builder invertPositionsForRtl(Boolean invertPositionsForRtl) {
                this.invertPositionsForRtl = invertPositionsForRtl;
                return this;
            }

            public Builder showPrintBtn(Boolean showPrintBtn) {
                this.showPrintBtn = showPrintBtn;
                return this;
            }

            public Builder showPageProgress(Boolean showPageProgress) {
                this.showPageProgress = showPageProgress;
                return this;
            }

            public Builder pageTransitions(Boolean pageTransitions) {
                this.pageTransitions = pageTransitions;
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

            public Builder baseFont(String baseFont) {
                this.baseFont = baseFont;
                return this;
            }

            public Builder contentFont(String contentFont) {
                this.contentFont = contentFont;
                return this;
            }

            public PutThemeRequest build() {
                return new PutThemeRequest(dark, codeBlocksTheme, colorPrimary, colorSecondary, colorAccent, colorHeader, colorSidebar, injectCSS, injectHead, injectBody, contentWidth, sidebarPosition, tocPosition, invertPositionsForRtl, showPrintBtn, showPageProgress, pageTransitions, underlineLinks, collapseHeaderOnScroll, baseFont, contentFont);
            }
        }
    }

    /// Site theme updated successfully
    public record PutThemeResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param min Required.
    /// @param max Required.
    public record PostDefaultsTocDepthApplyRequest(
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

            public PostDefaultsTocDepthApplyRequest build() {
                return new PostDefaultsTocDepthApplyRequest(min, max);
            }
        }
    }

    /// ToC depth applied
    public record PostDefaultsTocDepthApplyResponse(
            Boolean ok,
            Long updated,
            Long skippedLocked
    ) {
    }

    public enum PutImagesByKindKind {
        LOGO("logo"),
        FAVICON("favicon"),
        LOGIN_BG("loginBg");

        private final String value;

        PutImagesByKindKind(String value) {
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

    /// Image uploaded successfully
    public record PutImagesByKindResponse(
            Boolean ok,
            String message
    ) {
    }

    public enum DeleteImagesByKindKind {
        LOGO("logo"),
        FAVICON("favicon"),
        LOGIN_BG("loginBg");

        private final String value;

        DeleteImagesByKindKind(String value) {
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

    /// Image cleared successfully
    public record DeleteImagesByKindResponse(
            Boolean ok,
            String message
    ) {
    }
}
