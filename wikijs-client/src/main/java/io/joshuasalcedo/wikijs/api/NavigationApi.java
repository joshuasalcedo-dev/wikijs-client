// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class NavigationApi {

    private final WikiJsClient client;

    NavigationApi(WikiJsClient client) {
        this.client = client;
    }

    /// List the navigation menus of a site
    ///
    /// `GET /_api/sites/{siteId}/navigation`
    ///
    /// Every menu the site holds: one per locale, which every page in it falls back to, plus one per tree entry that overrides its sidebar. Each comes with the path of the entry owning it — empty for a locale's root menu — and how many items it has, children included.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNavigationResponse> getNavigation(
            UUID siteId,
            GetNavigationOptions options,
            ResponseHandler<GetNavigationResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/navigation")
                        .path("siteId", siteId)
                        .query("filter", options == null ? null : options.filter())
                        .query("page", options == null ? null : options.page())
                        .query("limit", options == null ? null : options.limit()),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a navigation menu
    ///
    /// `DELETE /_api/sites/{siteId}/navigation/{navId}`
    ///
    /// Deletes a menu belonging to a tree entry. An entry still overriding with it is set back to inherit first, so that it and every page below it that showed the menu fall back to the nearest ancestor's. A locale's root menu cannot be deleted.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteNavigationByNavIdResponse> deleteNavigationByNavId(
            UUID siteId,
            UUID navId,
            ResponseHandler<DeleteNavigationByNavIdResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/navigation/{navId}")
                        .path("siteId", siteId)
                        .path("navId", navId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a navigation menu
    ///
    /// `GET /_api/sites/{siteId}/navigation/{navId}`
    ///
    /// The items of one menu, addressed by the id a page's `navigationId` points at.
    ///
    /// Readable without a session, because the sidebar is drawn for anonymous readers too. Items limited to a group are dropped for anyone outside it, at both levels of the menu — so what comes back is what the requester may see, not the whole menu. `full` asks for the whole of it instead, and needs `manage:navigation` on the page the menu belongs to, or `manage:sites`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `navigation:read`
    ///
    /// @param full Optional, may be null. Include items limited to groups the requester is not in.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetNavigationByNavIdResponseItem>> getNavigationByNavId(
            UUID siteId,
            UUID navId,
            Boolean full,
            ResponseHandler<List<GetNavigationByNavIdResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/navigation/{navId}")
                        .path("siteId", siteId)
                        .path("navId", navId)
                        .query("full", full),
                new TypeReference<>() {
                }, handler);
    }

    /// Replace the items of a navigation menu
    ///
    /// `PUT /_api/sites/{siteId}/navigation/{navId}`
    ///
    /// Stores `items` as the whole of an existing menu, addressed by its own id — what the admin area's Navigation screen saves through. Unlike `navigation/pages/{pageId}`, no page's mode changes and nothing is repointed: it is the same menu, with different items.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutNavigationByNavIdResponse> putNavigationByNavId(
            UUID siteId,
            UUID navId,
            PutNavigationByNavIdRequest body,
            ResponseHandler<PutNavigationByNavIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/navigation/{navId}")
                        .path("siteId", siteId)
                        .path("navId", navId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the parent of a navigation menu
    ///
    /// `GET /_api/sites/{siteId}/navigation/{navId}/parent`
    ///
    /// Where the sidebar's "Go up" link leads from a menu: the page or folder above the one owning it — the locale's root, as an empty path, for a menu owned at the top level. Above the owner rather than above the page being read, since every folder between the two shows the same menu. Null for a locale's root menu, which has nothing above it, for a menu whose owner is gone, and where the requester may not read what is above it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `navigation:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNavigationParentResponse> getNavigationParent(
            UUID siteId,
            UUID navId,
            ResponseHandler<GetNavigationParentResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/navigation/{navId}/parent")
                        .path("siteId", siteId)
                        .path("navId", navId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the navigation at a path with no page
    ///
    /// `GET /_api/sites/{siteId}/navigation/path`
    ///
    /// What the missing-page screen draws its sidebar from and sets the navigation mode of: the folder at the path with how it resolves its menu, or — with no folder there, or none the requester may read — the menu a page written there would inherit, with `folderId` null.
    ///
    /// The locale must be one of the site's active locales.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `navigation:read`
    ///
    /// @param path Slash-separated path.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNavigationPathResponse> getNavigationPath(
            UUID siteId,
            String path,
            String locale,
            ResponseHandler<GetNavigationPathResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/navigation/path")
                        .path("siteId", siteId)
                        .query("path", path)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// List the menus a menu item may open
    ///
    /// `GET /_api/sites/{siteId}/navigation/targets`
    ///
    /// The menus of a locale that the requester may point a `menu` item at: those whose owning page they hold `manage:navigation` on, or every one of them with `manage:sites`. A locale's root menu is asked about at the home page's path. What the navigation editor's menu picker lists.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `navigation:read`
    ///
    /// @param locale The locale of the menu being edited, which a target has to share.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNavigationTargetsResponse> getNavigationTargets(
            UUID siteId,
            String locale,
            ResponseHandler<GetNavigationTargetsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/navigation/targets")
                        .path("siteId", siteId)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the menu a page inherits
    ///
    /// `GET /_api/sites/{siteId}/navigation/pages/{pageId}/inherited`
    ///
    /// The id of the menu this page falls back to while it inherits: the nearest ancestor that overrides one, or the site-wide menu when no ancestor does.
    ///
    /// What the navigation editor asks so that a page which inherits can edit the sidebar it shows without being opened on the ancestor that owns it. Null when the nearest ancestor hides the sidebar, which leaves nothing to inherit — and nothing to edit. Not the same question as the page's own `navigationId`, which is what the CURRENT mode resolved to.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `navigation:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNavigationPagesInheritedResponse> getNavigationPagesInherited(
            UUID siteId,
            UUID pageId,
            ResponseHandler<GetNavigationPagesInheritedResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/navigation/pages/{pageId}/inherited")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Set how a page resolves its navigation
    ///
    /// `PUT /_api/sites/{siteId}/navigation/pages/{pageId}`
    ///
    /// Records the mode on the tree entry and repoints every descendant that still inherits, stopping at any that overrides or hides in between.
    ///
    /// Sending `items` stores them as the menu the mode resolves to, and leaving them out changes only the mode. With `inherit` that menu belongs to an ancestor — the same one `navigation/pages/{pageId}/inherited` names — so editing a menu from a page that inherits it edits it where it lives, for every page using it; for the home page that is the site-wide menu, which is what every other page inherits by default. Refused when the mode is `inherit` and the sidebar above the page is hidden, since then there is no menu to store items in.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `navigation:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutNavigationPagesByPageIdResponse> putNavigationPagesByPageId(
            UUID siteId,
            UUID pageId,
            PutNavigationPagesByPageIdRequest body,
            ResponseHandler<PutNavigationPagesByPageIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/navigation/pages/{pageId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// @param filter Matched against the path of the entry owning the menu, case-insensitively.
    public record GetNavigationOptions(
            String filter,
            Long page,
            Long limit
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String filter;
            private Long page;
            private Long limit;

            public Builder filter(String filter) {
                this.filter = filter;
                return this;
            }

            public Builder page(Long page) {
                this.page = page;
                return this;
            }

            public Builder limit(Long limit) {
                this.limit = limit;
                return this;
            }

            public GetNavigationOptions build() {
                return new GetNavigationOptions(filter, page, limit);
            }
        }
    }

    /// A page of navigation menus
    public record GetNavigationResponse(
            Long page,
            Long limit,
            Long total,
            List<MenusItem> menus
    ) {

        /// @param locale Null only for a menu whose owning entry no longer exists.
        /// @param path Where the owning entry sits. Empty for a locale's root menu, null when the owning entry no longer exists.
        /// @param isRoot Whether this is a locale's root menu, which cannot be deleted.
        /// @param pageCount How many pages show this menu, the one owning it and those inheriting it alike.
        public record MenusItem(
                UUID id,
                String locale,
                String path,
                Boolean isRoot,
                Long itemCount,
                Long pageCount
        ) {
        }
    }

    /// Navigation menu deleted successfully
    public record DeleteNavigationByNavIdResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param targetNavId A `menu` item only: the menu it opens in the sidebar, which must be of the same site and locale. `menu` items are top level only.
    /// @param showLink A `menu` item only: whether it also links to the page at the target menu's location — the page owning it, the page sharing its folder's path, or the home page for a locale's root menu. No effect where there is no such page.
    /// @param expandByDefault Whether a link holding children is shown expanded on load. Meaningless on any other item.
    /// @param visibilityGroups Groups the item is limited to. Visible to everyone when empty.
    /// @param targetPath With `full`, on a `menu` item: where the entry owning the menu it opens sits — empty for a locale's root menu, null when the target is gone.
    /// @param targetMissing With `full`, on a `menu` item: whether the menu it opens is gone. Without `full` such items are left out.
    /// @param targetHasPage With `full`, on a `menu` item: whether there is a page at the target menu's location for `showLink` to link to.
    /// @param targetPage Without `full`, on a `showLink` menu item: the path of the page it links to, when this reader may open it. `home` for a locale's home page. Absent otherwise, and the item then only opens the menu.
    public record GetNavigationByNavIdResponseItem(
            String id,
            Type type,
            String label,
            String icon,
            String target,
            UUID targetNavId,
            Boolean showLink,
            Boolean openInNewWindow,
            Boolean expandByDefault,
            List<String> visibilityGroups,
            List<ChildrenItem> children,
            String targetPath,
            Boolean targetMissing,
            Boolean targetHasPage,
            String targetPage
    ) {

        public enum Type {
            LINK("link"),
            HEADER("header"),
            SEPARATOR("separator"),
            MENU("menu");

            private final String value;

            Type(String value) {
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

        /// @param targetNavId A `menu` item only: the menu it opens in the sidebar, which must be of the same site and locale. `menu` items are top level only.
        /// @param showLink A `menu` item only: whether it also links to the page at the target menu's location — the page owning it, the page sharing its folder's path, or the home page for a locale's root menu. No effect where there is no such page.
        /// @param expandByDefault Whether a link holding children is shown expanded on load. Meaningless on any other item.
        /// @param visibilityGroups Groups the item is limited to. Visible to everyone when empty.
        public record ChildrenItem(
                String id,
                TypeValue type,
                String label,
                String icon,
                String target,
                UUID targetNavId,
                Boolean showLink,
                Boolean openInNewWindow,
                Boolean expandByDefault,
                List<String> visibilityGroups
        ) {

            public enum TypeValue {
                LINK("link"),
                HEADER("header"),
                SEPARATOR("separator"),
                MENU("menu");

                private final String value;

                TypeValue(String value) {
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

    /// @param items Required.
    public record PutNavigationByNavIdRequest(
            List<ItemsItem> items
    ) {

        /// @param targetNavId A `menu` item only: the menu it opens in the sidebar, which must be of the same site and locale. `menu` items are top level only.
        /// @param showLink A `menu` item only: whether it also links to the page at the target menu's location — the page owning it, the page sharing its folder's path, or the home page for a locale's root menu. No effect where there is no such page.
        /// @param expandByDefault Whether a link holding children is shown expanded on load. Meaningless on any other item.
        /// @param visibilityGroups Groups the item is limited to. Visible to everyone when empty.
        public record ItemsItem(
                String id,
                Type type,
                String label,
                String icon,
                String target,
                UUID targetNavId,
                Boolean showLink,
                Boolean openInNewWindow,
                Boolean expandByDefault,
                List<String> visibilityGroups,
                List<ChildrenItem> children
        ) {

            public enum Type {
                LINK("link"),
                HEADER("header"),
                SEPARATOR("separator"),
                MENU("menu");

                private final String value;

                Type(String value) {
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

            /// @param targetNavId A `menu` item only: the menu it opens in the sidebar, which must be of the same site and locale. `menu` items are top level only.
            /// @param showLink A `menu` item only: whether it also links to the page at the target menu's location — the page owning it, the page sharing its folder's path, or the home page for a locale's root menu. No effect where there is no such page.
            /// @param expandByDefault Whether a link holding children is shown expanded on load. Meaningless on any other item.
            /// @param visibilityGroups Groups the item is limited to. Visible to everyone when empty.
            public record ChildrenItem(
                    String id,
                    TypeValue type,
                    String label,
                    String icon,
                    String target,
                    UUID targetNavId,
                    Boolean showLink,
                    Boolean openInNewWindow,
                    Boolean expandByDefault,
                    List<String> visibilityGroups
            ) {

                public enum TypeValue {
                    LINK("link"),
                    HEADER("header"),
                    SEPARATOR("separator"),
                    MENU("menu");

                    private final String value;

                    TypeValue(String value) {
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
                    private TypeValue type;
                    private String label;
                    private String icon;
                    private String target;
                    private UUID targetNavId;
                    private Boolean showLink;
                    private Boolean openInNewWindow;
                    private Boolean expandByDefault;
                    private List<String> visibilityGroups;

                    public Builder id(String id) {
                        this.id = id;
                        return this;
                    }

                    public Builder type(TypeValue type) {
                        this.type = type;
                        return this;
                    }

                    public Builder label(String label) {
                        this.label = label;
                        return this;
                    }

                    public Builder icon(String icon) {
                        this.icon = icon;
                        return this;
                    }

                    public Builder target(String target) {
                        this.target = target;
                        return this;
                    }

                    public Builder targetNavId(UUID targetNavId) {
                        this.targetNavId = targetNavId;
                        return this;
                    }

                    public Builder showLink(Boolean showLink) {
                        this.showLink = showLink;
                        return this;
                    }

                    public Builder openInNewWindow(Boolean openInNewWindow) {
                        this.openInNewWindow = openInNewWindow;
                        return this;
                    }

                    public Builder expandByDefault(Boolean expandByDefault) {
                        this.expandByDefault = expandByDefault;
                        return this;
                    }

                    public Builder visibilityGroups(List<String> visibilityGroups) {
                        this.visibilityGroups = visibilityGroups;
                        return this;
                    }

                    public ChildrenItem build() {
                        return new ChildrenItem(id, type, label, icon, target, targetNavId, showLink, openInNewWindow, expandByDefault, visibilityGroups);
                    }
                }
            }

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String id;
                private Type type;
                private String label;
                private String icon;
                private String target;
                private UUID targetNavId;
                private Boolean showLink;
                private Boolean openInNewWindow;
                private Boolean expandByDefault;
                private List<String> visibilityGroups;
                private List<ChildrenItem> children;

                public Builder id(String id) {
                    this.id = id;
                    return this;
                }

                public Builder type(Type type) {
                    this.type = type;
                    return this;
                }

                public Builder label(String label) {
                    this.label = label;
                    return this;
                }

                public Builder icon(String icon) {
                    this.icon = icon;
                    return this;
                }

                public Builder target(String target) {
                    this.target = target;
                    return this;
                }

                public Builder targetNavId(UUID targetNavId) {
                    this.targetNavId = targetNavId;
                    return this;
                }

                public Builder showLink(Boolean showLink) {
                    this.showLink = showLink;
                    return this;
                }

                public Builder openInNewWindow(Boolean openInNewWindow) {
                    this.openInNewWindow = openInNewWindow;
                    return this;
                }

                public Builder expandByDefault(Boolean expandByDefault) {
                    this.expandByDefault = expandByDefault;
                    return this;
                }

                public Builder visibilityGroups(List<String> visibilityGroups) {
                    this.visibilityGroups = visibilityGroups;
                    return this;
                }

                public Builder children(List<ChildrenItem> children) {
                    this.children = children;
                    return this;
                }

                public ItemsItem build() {
                    return new ItemsItem(id, type, label, icon, target, targetNavId, showLink, openInNewWindow, expandByDefault, visibilityGroups, children);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<ItemsItem> items;

            public Builder items(List<ItemsItem> items) {
                this.items = items;
                return this;
            }

            public PutNavigationByNavIdRequest build() {
                return new PutNavigationByNavIdRequest(items);
            }
        }
    }

    /// Navigation menu updated successfully
    public record PutNavigationByNavIdResponse(
            Boolean ok,
            String message
    ) {
    }

    /// The parent, or null
    public record GetNavigationParentResponse(
            Parent parent
    ) {

        /// @param path Slash path of the parent. Empty for the locale's root.
        public record Parent(
                String locale,
                String path
        ) {
        }
    }

    /// The navigation at that path
    ///
    /// @param folderId The folder at the path, whose navigation mode Edit Nav sets. Null when there is none.
    /// @param navigationId The menu the sidebar shows there. Null when it is hidden.
    public record GetNavigationPathResponse(
            String folderId,
            NavigationMode navigationMode,
            String navigationId
    ) {

        public enum NavigationMode {
            INHERIT("inherit"),
            OVERRIDE("override"),
            OVERRIDE_EXACT("overrideExact"),
            HIDE("hide"),
            HIDE_EXACT("hideExact");

            private final String value;

            NavigationMode(String value) {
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

    /// The menus that may be picked, root menu first and then by path
    public record GetNavigationTargetsResponse(
            List<MenusItem> menus
    ) {

        /// @param path Where the owning entry sits. Empty for the locale's root menu.
        /// @param hasPage Whether there is a page at the menu's location for a `showLink` item to link to.
        public record MenusItem(
                UUID id,
                String path,
                Boolean isRoot,
                Boolean hasPage
        ) {
        }
    }

    /// The inherited menu
    ///
    /// @param navigationId The menu this page inherits. Null when the sidebar above it is hidden.
    /// @param canEditItems Whether this requester may edit the items of that menu, as opposed to only setting this page's navigation mode. False when `manage:navigation` does not also reach the entry the menu belongs to — the items are shown to every page under that entry, so changing them is a change there rather than here.
    public record GetNavigationPagesInheritedResponse(
            String navigationId,
            Boolean canEditItems
    ) {
    }

    /// @param mode Required.
    public record PutNavigationPagesByPageIdRequest(
            Mode mode,
            List<ItemsItem> items
    ) {

        public enum Mode {
            INHERIT("inherit"),
            OVERRIDE("override"),
            OVERRIDE_EXACT("overrideExact"),
            HIDE("hide"),
            HIDE_EXACT("hideExact");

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

        /// @param targetNavId A `menu` item only: the menu it opens in the sidebar, which must be of the same site and locale. `menu` items are top level only.
        /// @param showLink A `menu` item only: whether it also links to the page at the target menu's location — the page owning it, the page sharing its folder's path, or the home page for a locale's root menu. No effect where there is no such page.
        /// @param expandByDefault Whether a link holding children is shown expanded on load. Meaningless on any other item.
        /// @param visibilityGroups Groups the item is limited to. Visible to everyone when empty.
        public record ItemsItem(
                String id,
                Type type,
                String label,
                String icon,
                String target,
                UUID targetNavId,
                Boolean showLink,
                Boolean openInNewWindow,
                Boolean expandByDefault,
                List<String> visibilityGroups,
                List<ChildrenItem> children
        ) {

            public enum Type {
                LINK("link"),
                HEADER("header"),
                SEPARATOR("separator"),
                MENU("menu");

                private final String value;

                Type(String value) {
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

            /// @param targetNavId A `menu` item only: the menu it opens in the sidebar, which must be of the same site and locale. `menu` items are top level only.
            /// @param showLink A `menu` item only: whether it also links to the page at the target menu's location — the page owning it, the page sharing its folder's path, or the home page for a locale's root menu. No effect where there is no such page.
            /// @param expandByDefault Whether a link holding children is shown expanded on load. Meaningless on any other item.
            /// @param visibilityGroups Groups the item is limited to. Visible to everyone when empty.
            public record ChildrenItem(
                    String id,
                    TypeValue type,
                    String label,
                    String icon,
                    String target,
                    UUID targetNavId,
                    Boolean showLink,
                    Boolean openInNewWindow,
                    Boolean expandByDefault,
                    List<String> visibilityGroups
            ) {

                public enum TypeValue {
                    LINK("link"),
                    HEADER("header"),
                    SEPARATOR("separator"),
                    MENU("menu");

                    private final String value;

                    TypeValue(String value) {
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
                    private TypeValue type;
                    private String label;
                    private String icon;
                    private String target;
                    private UUID targetNavId;
                    private Boolean showLink;
                    private Boolean openInNewWindow;
                    private Boolean expandByDefault;
                    private List<String> visibilityGroups;

                    public Builder id(String id) {
                        this.id = id;
                        return this;
                    }

                    public Builder type(TypeValue type) {
                        this.type = type;
                        return this;
                    }

                    public Builder label(String label) {
                        this.label = label;
                        return this;
                    }

                    public Builder icon(String icon) {
                        this.icon = icon;
                        return this;
                    }

                    public Builder target(String target) {
                        this.target = target;
                        return this;
                    }

                    public Builder targetNavId(UUID targetNavId) {
                        this.targetNavId = targetNavId;
                        return this;
                    }

                    public Builder showLink(Boolean showLink) {
                        this.showLink = showLink;
                        return this;
                    }

                    public Builder openInNewWindow(Boolean openInNewWindow) {
                        this.openInNewWindow = openInNewWindow;
                        return this;
                    }

                    public Builder expandByDefault(Boolean expandByDefault) {
                        this.expandByDefault = expandByDefault;
                        return this;
                    }

                    public Builder visibilityGroups(List<String> visibilityGroups) {
                        this.visibilityGroups = visibilityGroups;
                        return this;
                    }

                    public ChildrenItem build() {
                        return new ChildrenItem(id, type, label, icon, target, targetNavId, showLink, openInNewWindow, expandByDefault, visibilityGroups);
                    }
                }
            }

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String id;
                private Type type;
                private String label;
                private String icon;
                private String target;
                private UUID targetNavId;
                private Boolean showLink;
                private Boolean openInNewWindow;
                private Boolean expandByDefault;
                private List<String> visibilityGroups;
                private List<ChildrenItem> children;

                public Builder id(String id) {
                    this.id = id;
                    return this;
                }

                public Builder type(Type type) {
                    this.type = type;
                    return this;
                }

                public Builder label(String label) {
                    this.label = label;
                    return this;
                }

                public Builder icon(String icon) {
                    this.icon = icon;
                    return this;
                }

                public Builder target(String target) {
                    this.target = target;
                    return this;
                }

                public Builder targetNavId(UUID targetNavId) {
                    this.targetNavId = targetNavId;
                    return this;
                }

                public Builder showLink(Boolean showLink) {
                    this.showLink = showLink;
                    return this;
                }

                public Builder openInNewWindow(Boolean openInNewWindow) {
                    this.openInNewWindow = openInNewWindow;
                    return this;
                }

                public Builder expandByDefault(Boolean expandByDefault) {
                    this.expandByDefault = expandByDefault;
                    return this;
                }

                public Builder visibilityGroups(List<String> visibilityGroups) {
                    this.visibilityGroups = visibilityGroups;
                    return this;
                }

                public Builder children(List<ChildrenItem> children) {
                    this.children = children;
                    return this;
                }

                public ItemsItem build() {
                    return new ItemsItem(id, type, label, icon, target, targetNavId, showLink, openInNewWindow, expandByDefault, visibilityGroups, children);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Mode mode;
            private List<ItemsItem> items;

            public Builder mode(Mode mode) {
                this.mode = mode;
                return this;
            }

            public Builder items(List<ItemsItem> items) {
                this.items = items;
                return this;
            }

            public PutNavigationPagesByPageIdRequest build() {
                return new PutNavigationPagesByPageIdRequest(mode, items);
            }
        }
    }

    /// Navigation updated successfully
    ///
    /// @param navigationId The menu this page now resolves to. Null when the sidebar is hidden.
    public record PutNavigationPagesByPageIdResponse(
            Boolean ok,
            String message,
            String navigationMode,
            String navigationId
    ) {
    }
}
