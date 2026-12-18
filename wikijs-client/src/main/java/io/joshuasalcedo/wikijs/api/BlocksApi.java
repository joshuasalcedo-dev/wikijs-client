// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.Block;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class BlocksApi {

    private final WikiJsClient client;

    BlocksApi(WikiJsClient client) {
        this.client = client;
    }

    /// List the blocks available to a site
    ///
    /// `GET /_api/sites/{siteId}/blocks`
    ///
    /// Built-in blocks are registered from the compiled block manifest, so the list reflects what is actually installed. Ordered by name, built-in and imported blocks together, with the child blocks last. This is what the editor builds its block picker from, so it is available to page authors and to anyone an approval rule lets suggest an edit — guests included, where a site takes public suggestions — as well as to site administrators.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<Block>> getBlocks(
            UUID siteId,
            ResponseHandler<List<Block>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/blocks")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Enable, disable and configure site blocks
    ///
    /// `PUT /_api/sites/{siteId}/blocks`
    ///
    /// Only the blocks listed are affected; any others keep their current state. A block given a `config` has its prop settings replaced whole by it; one given none keeps the settings it has. A config naming a prop the block does not offer, or a value that prop cannot take, is refused and nothing is written.
    ///
    /// A locked prop is forced onto the block's elements as each page is rendered, so a change reaches a page that already embeds the block the next time that page is rendered.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutBlocksResponse> putBlocks(
            UUID siteId,
            PutBlocksRequest body,
            ResponseHandler<PutBlocksResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/blocks")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Import a packaged block
    ///
    /// `POST /_api/sites/{siteId}/blocks/import`
    ///
    /// The body is the `.wkblock` file itself, not a multipart form — send the bytes with `Content-Type: application/octet-stream`. A package is built by cloning this repository, writing a block under `blocks/block-<key>/` and running `npm run package -- block-<key>` in `blocks/`.
    ///
    /// The key inside the package is the identity: importing a package whose key this site already has REPLACES that block, which is how one is upgraded — what the site had switched on and configured on it is kept. A key that a built-in block already uses is refused, since both would be served from the same address.
    ///
    /// The block is registered enabled and is available to authors immediately. Its compiled files are served from `/_blocks/` like a built-in one, unpacked from the stored package into the instance's cache the first time a browser asks for one.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostBlocksImportResponse> postBlocksImport(
            UUID siteId,
            Upload upload,
            ResponseHandler<PostBlocksImportResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/blocks/import")
                        .path("siteId", siteId)
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a custom block
    ///
    /// `DELETE /_api/sites/{siteId}/blocks/{blockId}`
    ///
    /// Only custom blocks can be deleted. Built-in blocks are registered from disk and would reappear on the next sync.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteBlocksByBlockId(
            UUID siteId,
            UUID blockId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/blocks/{blockId}")
                        .path("siteId", siteId)
                        .path("blockId", blockId),
                new TypeReference<>() {
                }, handler);
    }

    /// @param states Required.
    public record PutBlocksRequest(
            List<StatesItem> states
    ) {

        /// @param id Required.
        /// @param isEnabled Required.
        public record StatesItem(
                UUID id,
                Boolean isEnabled,
                Map<String, BlockConfigValueValue> config
        ) {

            /// @param value Required. A string, number or boolean, as the prop's type: what the editor starts the prop on when the block is inserted — or, when locked, the only value it may have. Empty stands for the block's own default.
            /// @param locked Required. Whether authors may change it. A locked value is written onto every element of the block when a page is rendered, replacing whatever the source gave it.
            public record BlockConfigValueValue(
                    Object value,
                    Boolean locked
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private Object value;
                    private Boolean locked;

                    public Builder value(Object value) {
                        this.value = value;
                        return this;
                    }

                    public Builder locked(Boolean locked) {
                        this.locked = locked;
                        return this;
                    }

                    public BlockConfigValueValue build() {
                        return new BlockConfigValueValue(value, locked);
                    }
                }
            }

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private UUID id;
                private Boolean isEnabled;
                private Map<String, BlockConfigValueValue> config;

                public Builder id(UUID id) {
                    this.id = id;
                    return this;
                }

                public Builder isEnabled(Boolean isEnabled) {
                    this.isEnabled = isEnabled;
                    return this;
                }

                public Builder config(Map<String, BlockConfigValueValue> config) {
                    this.config = config;
                    return this;
                }

                public StatesItem build() {
                    return new StatesItem(id, isEnabled, config);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<StatesItem> states;

            public Builder states(List<StatesItem> states) {
                this.states = states;
                return this;
            }

            public PutBlocksRequest build() {
                return new PutBlocksRequest(states);
            }
        }
    }

    /// Blocks state updated successfully
    ///
    /// @param updated How many block rows were written. A block already in the requested state still counts.
    public record PutBlocksResponse(
            Boolean ok,
            String message,
            Long updated
    ) {
    }

    /// Block imported successfully
    ///
    /// @param id The block row, which is the existing one when a block was replaced.
    /// @param block The key it registered under — it renders as `<block-{block}>`.
    /// @param isNew False when the package replaced a block this site already had.
    /// @param version The version the package declares.
    /// @param previousVersion The version of the block it replaced, or empty when the block is new.
    /// @param fileCount How many compiled files the package brought.
    /// @param packagedAt When the package was built, or empty if it did not say.
    /// @param packagedWith The version of Wiki.js that built it, or empty if it did not say.
    public record PostBlocksImportResponse(
            Boolean ok,
            String message,
            UUID id,
            String block,
            String name,
            Boolean isNew,
            String version,
            String previousVersion,
            Long fileCount,
            String packagedAt,
            String packagedWith
    ) {
    }
}
