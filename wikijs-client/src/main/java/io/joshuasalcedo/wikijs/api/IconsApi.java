// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.AvailableIconSet;
import io.joshuasalcedo.wikijs.api.model.IconSet;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class IconsApi {

    private final WikiJsClient client;

    IconsApi(WikiJsClient client) {
        this.client = client;
    }

    /// List the icon sets added to this wiki
    ///
    /// `GET /_api/icons/sets`
    ///
    /// Alphabetical. `iconCount` is how many icons of the set are stored in the database, which is what this instance can serve on its own — the disk cache is derived from those rows and may be empty.
    ///
    /// Open to `manage:sites` or `manage:system`, or to anybody a page rule grants `write:pages`, `review:pages`, `manage:pages`, `manage:navigation` or `write:notes` anywhere.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<IconSet>> getIconsSets(
            ResponseHandler<List<IconSet>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/icons/sets"),
                new TypeReference<>() {
                }, handler);
    }

    /// Add an icon set
    ///
    /// `POST /_api/icons/sets`
    ///
    /// The set must exist upstream, and its name and metadata are taken from there — so this call needs outbound access to the Iconify API. Nothing is downloaded beyond the metadata: icons are stored the first time something references them.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostIconsSetsResponse> postIconsSets(
            PostIconsSetsRequest body,
            ResponseHandler<PostIconsSetsResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/icons/sets")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Enable or disable an icon set
    ///
    /// `PUT /_api/icons/sets/{prefix}`
    ///
    /// A disabled set disappears from the picker and stops taking on new icons. Icons already stored for it keep being served, since content referencing them is already published.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutIconsSetsByPrefixResponse> putIconsSetsByPrefix(
            String prefix,
            PutIconsSetsByPrefixRequest body,
            ResponseHandler<PutIconsSetsByPrefixResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/icons/sets/{prefix}")
                        .path("prefix", prefix)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete an icon set
    ///
    /// `DELETE /_api/icons/sets/{prefix}`
    ///
    /// Deletes the set and every icon stored for it, and drops its disk cache. Content still referencing those icons stops rendering them — disable the set instead to keep serving what is already in use.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteIconsSetsByPrefixResponse> deleteIconsSetsByPrefix(
            String prefix,
            ResponseHandler<DeleteIconsSetsByPrefixResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/icons/sets/{prefix}")
                        .path("prefix", prefix),
                new TypeReference<>() {
                }, handler);
    }

    /// List the icon sets offered by the Iconify API
    ///
    /// `GET /_api/icons/available-sets`
    ///
    /// The catalog an administrator picks from, marking the sets already added. Fetched from upstream and memoized for an hour, so it needs outbound access.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<AvailableIconSet>> getIconsAvailableSets(
            ResponseHandler<List<AvailableIconSet>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/icons/available-sets"),
                new TypeReference<>() {
                }, handler);
    }

    /// Refresh the metadata of every added icon set
    ///
    /// `POST /_api/icons/sets/refresh`
    ///
    /// Re-reads names, totals and licenses from upstream. Stored icons are untouched.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostIconsSetsRefreshResponse> postIconsSetsRefresh(
            ResponseHandler<PostIconsSetsRefreshResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/icons/sets/refresh"),
                new TypeReference<>() {
                }, handler);
    }

    /// Search icons across the enabled icon sets
    ///
    /// `GET /_api/icons/search`
    ///
    /// Searched upstream, then narrowed to the sets enabled here — so results are always icons that can actually be used. Returns references shaped `prefix:name`, which is what content stores. The icons found are stored before answering, so that drawing them from `/_icons` reads the database rather than asking upstream.
    ///
    /// Open to `manage:sites` or `manage:system`, or to anybody a page rule grants `write:pages`, `review:pages`, `manage:pages`, `manage:navigation` or `write:notes` anywhere.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param prefixes Optional, may be null. Comma-separated set prefixes to search in. Defaults to every enabled set.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetIconsSearchResponse> getIconsSearch(
            String query,
            String prefixes,
            Long limit,
            ResponseHandler<GetIconsSearchResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/icons/search")
                        .query("query", query)
                        .query("prefixes", prefixes)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// List every icon name in an enabled set
    ///
    /// `GET /_api/icons/sets/{prefix}/icons`
    ///
    /// For browsing a set with no search term. Deprecated icons are left out. Fetched from upstream and memoized for an hour.
    ///
    /// Open to `manage:sites` or `manage:system`, or to anybody a page rule grants `write:pages`, `review:pages`, `manage:pages`, `manage:navigation` or `write:notes` anywhere.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetIconsSetsIconsResponse> getIconsSetsIcons(
            String prefix,
            ResponseHandler<GetIconsSetsIconsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/icons/sets/{prefix}/icons")
                        .path("prefix", prefix),
                new TypeReference<>() {
                }, handler);
    }

    /// Store icons so this instance can serve them
    ///
    /// `POST /_api/icons/materialize`
    ///
    /// Called when an icon is chosen, while the author is online: it fetches the icon from upstream and writes it to the database, after which the wiki serves it forever without the Iconify API. Icons already stored are a no-op.
    ///
    /// Open to `manage:sites` or `manage:system`, or to anybody a page rule grants `write:pages`, `review:pages`, `manage:pages`, `manage:navigation` or `write:notes` anywhere.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostIconsMaterializeResponse> postIconsMaterialize(
            PostIconsMaterializeRequest body,
            ResponseHandler<PostIconsMaterializeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/icons/materialize")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Report what this instance holds and has cached
    ///
    /// `GET /_api/icons/cache`
    ///
    /// `iconCount` is permanent (database), the rest is this instance’s cache and can be discarded at any time.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetIconsCacheResponse> getIconsCache(
            ResponseHandler<GetIconsCacheResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/icons/cache"),
                new TypeReference<>() {
                }, handler);
    }

    /// Purge the icon cache of this instance
    ///
    /// `DELETE /_api/icons/cache`
    ///
    /// Empties the memory and disk caches. Nothing is lost — both are rebuilt from the database as icons are requested again.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteIconsCacheResponse> deleteIconsCache(
            ResponseHandler<DeleteIconsCacheResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/icons/cache"),
                new TypeReference<>() {
                }, handler);
    }

    /// @param prefix Required. Iconify prefix of the set, e.g. `tabler`.
    public record PostIconsSetsRequest(
            String prefix
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String prefix;

            public Builder prefix(String prefix) {
                this.prefix = prefix;
                return this;
            }

            public PostIconsSetsRequest build() {
                return new PostIconsSetsRequest(prefix);
            }
        }
    }

    /// Icon set added successfully
    public record PostIconsSetsResponse(
            Boolean ok,
            String message,
            IconSet set
    ) {
    }

    /// @param isEnabled Required.
    public record PutIconsSetsByPrefixRequest(
            Boolean isEnabled
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean isEnabled;

            public Builder isEnabled(Boolean isEnabled) {
                this.isEnabled = isEnabled;
                return this;
            }

            public PutIconsSetsByPrefixRequest build() {
                return new PutIconsSetsByPrefixRequest(isEnabled);
            }
        }
    }

    /// Icon set updated successfully
    public record PutIconsSetsByPrefixResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Icon set deleted successfully
    public record DeleteIconsSetsByPrefixResponse(
            Boolean ok,
            String message,
            Long deletedIcons
    ) {
    }

    /// Icon sets refreshed successfully
    public record PostIconsSetsRefreshResponse(
            Boolean ok,
            String message,
            Long refreshed
    ) {
    }

    /// Matching icon references
    public record GetIconsSearchResponse(
            List<String> icons
    ) {
    }

    /// Icon names, without the set prefix
    public record GetIconsSetsIconsResponse(
            String prefix,
            List<String> icons
    ) {
    }

    /// @param icons Required.
    public record PostIconsMaterializeRequest(
            List<String> icons
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<String> icons;

            public Builder icons(List<String> icons) {
                this.icons = icons;
                return this;
            }

            public PostIconsMaterializeRequest build() {
                return new PostIconsMaterializeRequest(icons);
            }
        }
    }

    /// Icons materialized
    ///
    /// @param failed References that could not be stored: malformed, from a set that is not enabled, or unknown upstream.
    public record PostIconsMaterializeResponse(
            Boolean ok,
            String message,
            List<String> failed
    ) {
    }

    /// Icon storage and cache state
    ///
    /// @param diskSize Bytes held by the SVG files in the disk cache.
    public record GetIconsCacheResponse(
            Long setCount,
            Long enabledSetCount,
            Long iconCount,
            Long memoryCount,
            Long diskCount,
            Long diskSize
    ) {
    }

    /// Cache purged successfully
    public record DeleteIconsCacheResponse(
            Boolean ok,
            String message
    ) {
    }
}
