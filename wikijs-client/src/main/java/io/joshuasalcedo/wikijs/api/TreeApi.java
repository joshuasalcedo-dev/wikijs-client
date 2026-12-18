// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.BrowseItem;
import io.joshuasalcedo.wikijs.api.model.Folder;
import io.joshuasalcedo.wikijs.api.model.ListedPage;
import io.joshuasalcedo.wikijs.api.model.TreeGraph;
import io.joshuasalcedo.wikijs.api.model.TreeItem;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class TreeApi {

    private final WikiJsClient client;

    TreeApi(WikiJsClient client) {
        this.client = client;
    }

    /// Browse the tree
    ///
    /// `GET /_api/sites/{siteId}/tree`
    ///
    /// Lists the contents of one folder. `parentId` and `parentPath` both address the folder to list, the ID winning when both are given; neither means the site root. `includeAncestors` and `includeRootFolders` add the folders above the one being listed, so that a client opening a deep folder can draw the whole branch from a single request — those entries come back with `isAncestor` set.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<TreeItem>> getTree(
            UUID siteId,
            GetTreeOptions options,
            ResponseHandler<List<TreeItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/tree")
                        .path("siteId", siteId)
                        .query("parentId", options == null ? null : options.parentId())
                        .query("parentPath", options == null ? null : options.parentPath())
                        .query("locale", options == null ? null : options.locale())
                        .query("types", options == null ? null : options.types())
                        .query("tags", options == null ? null : options.tags())
                        .query("limit", options == null ? null : options.limit())
                        .query("offset", options == null ? null : options.offset())
                        .query("orderBy", options == null ? null : options.orderBy())
                        .query("orderByDirection", options == null ? null : options.orderByDirection())
                        .query("depth", options == null ? null : options.depth())
                        .query("includeAncestors", options == null ? null : options.includeAncestors())
                        .query("includeRootFolders", options == null ? null : options.includeRootFolders()),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the page graph
    ///
    /// `GET /_api/sites/{siteId}/tree/graph`
    ///
    /// Every page of one locale the caller may read, the folders they sit in, and the links between them — what the Visualize Pages tool draws.
    ///
    /// A page that is not live — a draft, or a scheduled page outside its publishing window — is included only for a signed-in caller who may also edit it (`write:pages` or `manage:pages`), and is marked with `isPublished: false`. A link is included only when the caller may see both of its ends. Links reaching a page in another locale bring that page along, so the far end can be named. A password-protected page is drawn with no link leaving it until this session has unlocked it (`POST …/unlock`), unless the caller may edit it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param locale Optional, may be null. The site's primary locale when absent.
    /// @param handler handler for this request, may be null
    public CompletableFuture<TreeGraph> getTreeGraph(
            UUID siteId,
            String locale,
            ResponseHandler<TreeGraph> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/tree/graph")
                        .path("siteId", siteId)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Browse the tree as a reader
    ///
    /// `GET /_api/sites/{siteId}/tree/browse`
    ///
    /// Lists one folder for the sidebar's browse menu: the pages a reader may open and the folders holding some, with assets, hidden pages and dead-end folders left out.
    ///
    /// A page and a folder can share a path — `/foo/bar` alongside the folder of pages under it — and such a pair comes back as a single entry with both `isPage` and `isFolder` set, since a reader sees one name with two ways in.
    ///
    /// Readable without a session, because a wiki is browsed by people who are not logged in — an anonymous request sees only published pages with no password on them, which is exactly what the page view itself would serve them. Requires the site's `browse` or `listFolderChildren` feature to be on.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param path Optional, may be null. Slash-separated path of the folder to list. The site root when absent.
    /// @param locale Optional, may be null. The site's primary locale when absent.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetTreeBrowseResponse> getTreeBrowse(
            UUID siteId,
            String path,
            String locale,
            ResponseHandler<GetTreeBrowseResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/tree/browse")
                        .path("siteId", siteId)
                        .query("path", path)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// List pages as a reader
    ///
    /// `GET /_api/sites/{siteId}/tree/pages`
    ///
    /// Lists the pages under a path, ordered and limited, for an index block drawn inside a page. Folders are not part of the answer — this is a list of pages, at `depth` folders below the path when asked for.
    ///
    /// Readable without a session, because the page holding the block is: an anonymous request sees only published pages, the same set the page view would serve it. Unlike `/tree/browse` it is not gated on the site's `browse` feature, which governs the sidebar's browse menu rather than what a page may render.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<ListedPage>> getTreePages(
            UUID siteId,
            GetTreePagesOptions options,
            ResponseHandler<List<ListedPage>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/tree/pages")
                        .path("siteId", siteId)
                        .query("path", options == null ? null : options.path())
                        .query("locale", options == null ? null : options.locale())
                        .query("tags", options == null ? null : options.tags())
                        .query("limit", options == null ? null : options.limit())
                        .query("orderBy", options == null ? null : options.orderBy())
                        .query("orderByDirection", options == null ? null : options.orderByDirection())
                        .query("depth", options == null ? null : options.depth()),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a single folder
    ///
    /// `GET /_api/sites/{siteId}/tree/folders/{folderId}`
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Folder> getTreeFoldersByFolderId(
            UUID siteId,
            UUID folderId,
            ResponseHandler<Folder> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/tree/folders/{folderId}")
                        .path("siteId", siteId)
                        .path("folderId", folderId),
                new TypeReference<>() {
                }, handler);
    }

    /// Rename a folder
    ///
    /// `PATCH /_api/sites/{siteId}/tree/folders/{folderId}`
    ///
    /// Everything under the folder moves with it. Sending the current path name back changes only the title, and leaves every descendant untouched.
    ///
    /// A new name needs `manage:pages` on the folder under both names, and, since every entry under it moves too, what moving that entry on its own would need — `manage:pages` on each folder and page, `manage:assets` on each file, at its current path and at its new one — as well as being able to see it: `read:pages` (or `read:assets`), and for a page that is not live, `write:pages` or `manage:pages` on it. One entry the caller may not move refuses the whole rename.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PatchTreeFoldersByFolderIdResponse> patchTreeFoldersByFolderId(
            UUID siteId,
            UUID folderId,
            PatchTreeFoldersByFolderIdRequest body,
            ResponseHandler<PatchTreeFoldersByFolderIdResponse> handler) {
        return client.call(ApiRequest.of("PATCH", "/_api/sites/{siteId}/tree/folders/{folderId}")
                        .path("siteId", siteId)
                        .path("folderId", folderId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a folder
    ///
    /// `DELETE /_api/sites/{siteId}/tree/folders/{folderId}`
    ///
    /// Everything under the folder goes with it, pages and assets included. Each deleted page is recorded in its history first, so the branch can be recovered from there.
    ///
    /// Needs `manage:pages` on the folder and, since everything under it is deleted too, what deleting each entry on its own would: `manage:pages` on each folder, `delete:pages` on each page and `manage:assets` on each file. Each has to be visible to the caller as well — `read:pages` (or `read:assets`), and for a page that is not live, `write:pages` or `manage:pages` on it. One entry the caller may not delete refuses the whole deletion, regardless of what rule grants the folder itself.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteTreeFoldersByFolderId(
            UUID siteId,
            UUID folderId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/tree/folders/{folderId}")
                        .path("siteId", siteId)
                        .path("folderId", folderId),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a folder
    ///
    /// `POST /_api/sites/{siteId}/tree/folders`
    ///
    /// Any folder missing between the site root and the new one is created along with it, so a path can be filled in from the middle out.
    ///
    /// Needs `manage:pages` or `write:pages` on the new folder's path.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostTreeFoldersResponse> postTreeFolders(
            UUID siteId,
            PostTreeFoldersRequest body,
            ResponseHandler<PostTreeFoldersResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/tree/folders")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Move a folder to another parent
    ///
    /// `PUT /_api/sites/{siteId}/tree/folders/{folderId}/path`
    ///
    /// Everything under the folder moves with it — pages, files, and the folders in between — and every storage target holding a copy follows. Any folder the destination needs is created.
    ///
    /// Moving needs `manage:pages` at the destination as well as at the source, since page rules are granted per path and per locale. A folder cannot be moved into its own subtree.
    ///
    /// Every entry under it moves too, so each needs what moving it on its own would — `manage:pages` on each folder and page, `manage:assets` on each file, at its current path and at its new one — and has to be visible to the caller: `read:pages` (or `read:assets`), and for a page that is not live, `write:pages` or `manage:pages` on it. One entry the caller may not move refuses the whole move.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutTreeFoldersPathResponse> putTreeFoldersPath(
            UUID siteId,
            UUID folderId,
            PutTreeFoldersPathRequest body,
            ResponseHandler<PutTreeFoldersPathResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/tree/folders/{folderId}/path")
                        .path("siteId", siteId)
                        .path("folderId", folderId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Duplicate a folder
    ///
    /// `POST /_api/sites/{siteId}/tree/folders/{folderId}/duplicate`
    ///
    /// Copies the folder and everything under it — the folders in between, the pages and the files, each as a new entry of its own with its own copy on every storage target. Aliases, translation sets and sidebar overrides are not carried across; folder colours are.
    ///
    /// Copying needs `manage:pages` at the destination as well as at the source, since page rules are granted per path and per locale. A folder cannot be copied into its own subtree, and the name must be free where it is going.
    ///
    /// Every entry under it is copied, and each needs what copying it by hand would: to be visible to the caller (`read:pages` or `read:assets`, and for a page that is not live, `write:pages` or `manage:pages` on it), the source of a page (`read:source`, `write:pages` or `manage:pages`), and at its new path `manage:pages` for a folder, `write:pages` for a page (and `write:tags` when it carries tags) or `write:assets` for a file. One entry the caller may not copy refuses the whole copy.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostTreeFoldersDuplicateResponse> postTreeFoldersDuplicate(
            UUID siteId,
            UUID folderId,
            PostTreeFoldersDuplicateRequest body,
            ResponseHandler<PostTreeFoldersDuplicateResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/tree/folders/{folderId}/duplicate")
                        .path("siteId", siteId)
                        .path("folderId", folderId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Set a folder's colour
    ///
    /// `PUT /_api/sites/{siteId}/tree/folders/{folderId}/color`
    ///
    /// A hue rotation in degrees applied to the folder icon, rather than a colour: the icon is one image that the interface turns around the colour wheel. Zero is the colour every folder starts out, and clears the setting.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutTreeFoldersColorResponse> putTreeFoldersColor(
            UUID siteId,
            UUID folderId,
            PutTreeFoldersColorRequest body,
            ResponseHandler<PutTreeFoldersColorResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/tree/folders/{folderId}/color")
                        .path("siteId", siteId)
                        .path("folderId", folderId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// @param parentPath Slash-separated path of the folder to list.
    /// @param locale Only entries in this locale. Every locale when absent.
    /// @param types Comma-separated list of kinds to include, e.g. `folder,page`.
    /// @param tags Comma-separated list of tags an entry must carry all of.
    /// @param depth How many levels below the folder to include. 0 is the folder itself.
    public record GetTreeOptions(
            UUID parentId,
            String parentPath,
            String locale,
            String types,
            String tags,
            Long limit,
            Long offset,
            OrderBy orderBy,
            OrderByDirection orderByDirection,
            Long depth,
            Boolean includeAncestors,
            Boolean includeRootFolders
    ) {

        public enum OrderBy {
            CREATED_AT("createdAt"),
            FILE_NAME("fileName"),
            TITLE("title"),
            UPDATED_AT("updatedAt");

            private final String value;

            OrderBy(String value) {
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

        public enum OrderByDirection {
            ASC("asc"),
            DESC("desc");

            private final String value;

            OrderByDirection(String value) {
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

            private UUID parentId;
            private String parentPath;
            private String locale;
            private String types;
            private String tags;
            private Long limit;
            private Long offset;
            private OrderBy orderBy;
            private OrderByDirection orderByDirection;
            private Long depth;
            private Boolean includeAncestors;
            private Boolean includeRootFolders;

            public Builder parentId(UUID parentId) {
                this.parentId = parentId;
                return this;
            }

            public Builder parentPath(String parentPath) {
                this.parentPath = parentPath;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder types(String types) {
                this.types = types;
                return this;
            }

            public Builder tags(String tags) {
                this.tags = tags;
                return this;
            }

            public Builder limit(Long limit) {
                this.limit = limit;
                return this;
            }

            public Builder offset(Long offset) {
                this.offset = offset;
                return this;
            }

            public Builder orderBy(OrderBy orderBy) {
                this.orderBy = orderBy;
                return this;
            }

            public Builder orderByDirection(OrderByDirection orderByDirection) {
                this.orderByDirection = orderByDirection;
                return this;
            }

            public Builder depth(Long depth) {
                this.depth = depth;
                return this;
            }

            public Builder includeAncestors(Boolean includeAncestors) {
                this.includeAncestors = includeAncestors;
                return this;
            }

            public Builder includeRootFolders(Boolean includeRootFolders) {
                this.includeRootFolders = includeRootFolders;
                return this;
            }

            public GetTreeOptions build() {
                return new GetTreeOptions(parentId, parentPath, locale, types, tags, limit, offset, orderBy, orderByDirection, depth, includeAncestors, includeRootFolders);
            }
        }
    }

    /// One level of the tree
    ///
    /// @param path The folder that was listed. Empty at the site root.
    /// @param title The folder's title. Empty at the site root, which is not a folder.
    /// @param truncated Whether the folder holds more entries than were returned.
    public record GetTreeBrowseResponse(
            String path,
            String title,
            Boolean truncated,
            List<BrowseItem> items
    ) {
    }

    /// @param path Slash-separated path to list. The site root when absent.
    /// @param locale The site's primary locale when absent.
    /// @param tags Comma-separated list of tags a page must carry all of.
    /// @param depth How many folders below the path to include. 0 is the path itself.
    public record GetTreePagesOptions(
            String path,
            String locale,
            String tags,
            Long limit,
            OrderBy orderBy,
            OrderByDirection orderByDirection,
            Long depth
    ) {

        public enum OrderBy {
            CREATED_AT("createdAt"),
            FILE_NAME("fileName"),
            TITLE("title"),
            UPDATED_AT("updatedAt");

            private final String value;

            OrderBy(String value) {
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

        public enum OrderByDirection {
            ASC("asc"),
            DESC("desc");

            private final String value;

            OrderByDirection(String value) {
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

            private String path;
            private String locale;
            private String tags;
            private Long limit;
            private OrderBy orderBy;
            private OrderByDirection orderByDirection;
            private Long depth;

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder tags(String tags) {
                this.tags = tags;
                return this;
            }

            public Builder limit(Long limit) {
                this.limit = limit;
                return this;
            }

            public Builder orderBy(OrderBy orderBy) {
                this.orderBy = orderBy;
                return this;
            }

            public Builder orderByDirection(OrderByDirection orderByDirection) {
                this.orderByDirection = orderByDirection;
                return this;
            }

            public Builder depth(Long depth) {
                this.depth = depth;
                return this;
            }

            public GetTreePagesOptions build() {
                return new GetTreePagesOptions(path, locale, tags, limit, orderBy, orderByDirection, depth);
            }
        }
    }

    /// @param pathName Required. The folder's own path segment, as it appears in a URL. Lowercased when stored, with spaces and underscores turned into hyphens.
    /// @param title Required. What the folder is called when it is shown to a reader.
    public record PatchTreeFoldersByFolderIdRequest(
            String pathName,
            String title
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String pathName;
            private String title;

            public Builder pathName(String pathName) {
                this.pathName = pathName;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public PatchTreeFoldersByFolderIdRequest build() {
                return new PatchTreeFoldersByFolderIdRequest(pathName, title);
            }
        }
    }

    /// Folder renamed successfully
    public record PatchTreeFoldersByFolderIdResponse(
            Boolean ok,
            String message,
            Folder folder
    ) {
    }

    /// @param pathName Required. The folder's own path segment, as it appears in a URL. Lowercased when stored, with spaces and underscores turned into hyphens.
    /// @param title Required. What the folder is called when it is shown to a reader.
    /// @param parentId The folder to create it in. Wins over `parentPath`.
    /// @param parentPath Slash-separated path of the folder to create it in.
    /// @param locale The site's primary locale when absent.
    public record PostTreeFoldersRequest(
            String pathName,
            String title,
            UUID parentId,
            String parentPath,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String pathName;
            private String title;
            private UUID parentId;
            private String parentPath;
            private String locale;

            public Builder pathName(String pathName) {
                this.pathName = pathName;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public Builder parentId(UUID parentId) {
                this.parentId = parentId;
                return this;
            }

            public Builder parentPath(String parentPath) {
                this.parentPath = parentPath;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public PostTreeFoldersRequest build() {
                return new PostTreeFoldersRequest(pathName, title, parentId, parentPath, locale);
            }
        }
    }

    /// Folder created successfully
    public record PostTreeFoldersResponse(
            Boolean ok,
            String message,
            Folder folder
    ) {
    }

    /// @param folderPath Required. The folder to move it into, from the site root, empty for the root itself. Created if it does not exist.
    /// @param locale The locale to move it to. Stays in its own when absent.
    public record PutTreeFoldersPathRequest(
            String folderPath,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String folderPath;
            private String locale;

            public Builder folderPath(String folderPath) {
                this.folderPath = folderPath;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public PutTreeFoldersPathRequest build() {
                return new PutTreeFoldersPathRequest(folderPath, locale);
            }
        }
    }

    /// Folder moved successfully
    public record PutTreeFoldersPathResponse(
            Boolean ok,
            String message,
            Folder folder
    ) {
    }

    /// @param pathName Required. The folder's own path segment, as it appears in a URL. Lowercased when stored, with spaces and underscores turned into hyphens.
    /// @param title Required. What the folder is called when it is shown to a reader.
    /// @param folderPath Slash-separated path of the folder to copy into, empty for the site root. Created if it does not exist.
    /// @param locale The source folder's own locale when absent.
    public record PostTreeFoldersDuplicateRequest(
            String pathName,
            String title,
            String folderPath,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String pathName;
            private String title;
            private String folderPath;
            private String locale;

            public Builder pathName(String pathName) {
                this.pathName = pathName;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public Builder folderPath(String folderPath) {
                this.folderPath = folderPath;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public PostTreeFoldersDuplicateRequest build() {
                return new PostTreeFoldersDuplicateRequest(pathName, title, folderPath, locale);
            }
        }
    }

    /// Folder duplicated successfully
    public record PostTreeFoldersDuplicateResponse(
            Boolean ok,
            String message,
            Folder folder
    ) {
    }

    /// @param hue Required. Degrees around the colour wheel. Zero puts the folder back to yellow.
    public record PutTreeFoldersColorRequest(
            Long hue
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Long hue;

            public Builder hue(Long hue) {
                this.hue = hue;
                return this;
            }

            public PutTreeFoldersColorRequest build() {
                return new PutTreeFoldersColorRequest(hue);
            }
        }
    }

    /// Folder colour set successfully
    public record PutTreeFoldersColorResponse(
            Boolean ok,
            String message,
            Folder folder
    ) {
    }
}
