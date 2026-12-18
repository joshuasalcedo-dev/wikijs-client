// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.Asset;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class AssetsApi {

    private final WikiJsClient client;

    AssetsApi(WikiJsClient client) {
        this.client = client;
    }

    /// Get a single asset
    ///
    /// `GET /_api/sites/{siteId}/assets/{assetId}`
    ///
    /// Metadata only. `/content` serves the file itself.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Asset> getAssetsByAssetId(
            UUID siteId,
            UUID assetId,
            ResponseHandler<Asset> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/assets/{assetId}")
                        .path("siteId", siteId)
                        .path("assetId", assetId),
                new TypeReference<>() {
                }, handler);
    }

    /// Rename an asset or move it to another folder
    ///
    /// `PATCH /_api/sites/{siteId}/assets/{assetId}`
    ///
    /// Any of the three may be sent on its own, and they are the same operation to a storage target: a file is addressed by its locale, its folder and its name together, so the copy on every target follows. The extension is part of the name, and changing it changes the type the file is served as.
    ///
    /// Renaming or moving needs `manage:assets` at the destination as well as at the source, since page rules are granted per path and per locale, and the file name is part of the path.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PatchAssetsByAssetIdResponse> patchAssetsByAssetId(
            UUID siteId,
            UUID assetId,
            PatchAssetsByAssetIdRequest body,
            ResponseHandler<PatchAssetsByAssetIdResponse> handler) {
        return client.call(ApiRequest.of("PATCH", "/_api/sites/{siteId}/assets/{assetId}")
                        .path("siteId", siteId)
                        .path("assetId", assetId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete an asset
    ///
    /// `DELETE /_api/sites/{siteId}/assets/{assetId}`
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteAssetsByAssetId(
            UUID siteId,
            UUID assetId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/assets/{assetId}")
                        .path("siteId", siteId)
                        .path("assetId", assetId),
                new TypeReference<>() {
                }, handler);
    }

    /// Download an asset
    ///
    /// `GET /_api/sites/{siteId}/assets/{assetId}/content`
    ///
    /// The file itself. Every file but an image is sent as an attachment when the security settings' `forceAssetDownload` is on; every file but a PDF is served under a sandboxing Content-Security-Policy, so that one opened in place runs nothing in the wiki's origin. The type is always the one derived from the stored file name.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<byte[]> getAssetsContent(
            UUID siteId,
            UUID assetId,
            ResponseHandler<byte[]> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/assets/{assetId}/content")
                        .path("siteId", siteId)
                        .path("assetId", assetId),
                new TypeReference<>() {
                }, handler);
    }

    /// Check whether an image can be edited
    ///
    /// `GET /_api/sites/{siteId}/assets/{assetId}/editing`
    ///
    /// What the image editor asks when it opens, so that nobody edits for five minutes to be refused on save.
    ///
    /// `imageEditing` is false when the Sharp extension is missing, and `frames` is then null; otherwise `frames` is more than one for an animation, of which only the first frame can be edited. `mayReplace` is whether the caller holds `write:assets` on the file itself, `maySaveAs` whether they hold it on the name a copy is offered under by default (`<name>-edited.<ext>` beside it) — the name actually chosen is checked again on save. `updatedAt` is what to send back as `unchangedSince`.
    ///
    /// Needs `read:assets` on the file.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetAssetsEditingResponse> getAssetsEditing(
            UUID siteId,
            UUID assetId,
            ResponseHandler<GetAssetsEditingResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/assets/{assetId}/editing")
                        .path("siteId", siteId)
                        .path("assetId", assetId),
                new TypeReference<>() {
                }, handler);
    }

    /// Edit an image
    ///
    /// `POST /_api/sites/{siteId}/assets/{assetId}/edit`
    ///
    /// Applies `operations` to a PNG, JPEG, WebP or GIF image in order, each to the image as the ones before it left it, then the colour settings in `adjust`. Positions and sizes are in pixels of the image as a viewer sees it, after its EXIF orientation. Only the first frame of an animated GIF or WebP is read, and the result is a still image whatever it is saved as. SVG is refused.
    ///
    /// - `rotate` turns by `angle` degrees clockwise. Any angle but a multiple of 90 grows the canvas to hold the rotated picture, each side rounded to the nearest pixel, and fills the corners with `background` (transparent by default).
    /// - `flip` turns it upside down, `flop` mirrors it.
    /// - `crop` keeps a region; `redact` hides one, with a solid `color`, pixel blocks `size` wide, or a blur of sigma `size`. Either region has to lie inside the image.
    /// - `resize` scales to exactly `width` × `height`, and may not enlarge.
    /// - `extend` adds a border of `background`.
    ///
    /// `replace` writes the result over the file, which keeps its ID and its name, so every page showing it shows the new one. `saveAs` stores it as a new file named `fileName` in the same folder and locale, settled by the site's upload conflict behavior like any other upload, and encoded as whatever format that name's extension says.
    ///
    /// `unchangedSince` is the file's `updatedAt` when the caller read it: the edit is refused with 409 if the file has been written since, since its positions were worked out on another version.
    ///
    /// Needs `write:assets` where the result is written, and `read:assets` on the original. Needs the Sharp extension, and answers 503 without it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAssetsEditResponse> postAssetsEdit(
            UUID siteId,
            UUID assetId,
            PostAssetsEditRequest body,
            ResponseHandler<PostAssetsEditResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/assets/{assetId}/edit")
                        .path("siteId", siteId)
                        .path("assetId", assetId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Resize an image
    ///
    /// `POST /_api/sites/{siteId}/assets/{assetId}/resize`
    ///
    /// Resizes a PNG, JPEG, WebP or GIF image to exactly `width` × `height` — sending a pair that does not keep the original ratio stretches it. Neither may exceed the original: an image can be made smaller, not larger. Only the first frame of an animated GIF or WebP is read, and the result is a still image whatever it is saved as. SVG is refused, having no pixel size to change.
    ///
    /// `replace` writes the result over the file, which keeps its ID and its name, so every page showing it shows the new one. `saveAs` stores it as a new file named `fileName` in the same folder and locale, settled by the site's upload conflict behavior like any other upload, and encoded as whatever format that name's extension says.
    ///
    /// The same as `/edit` with a single `resize` operation.
    ///
    /// Needs `write:assets` where the result is written, and `read:assets` on the original. Needs the Sharp extension, and answers 503 without it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAssetsResizeResponse> postAssetsResize(
            UUID siteId,
            UUID assetId,
            PostAssetsResizeRequest body,
            ResponseHandler<PostAssetsResizeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/assets/{assetId}/resize")
                        .path("siteId", siteId)
                        .path("assetId", assetId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Upload an asset
    ///
    /// `POST /_api/sites/{siteId}/assets`
    ///
    /// The body is the file itself, not a multipart form — send the bytes with their `Content-Type`. At most 10 MB. The file name is sanitized, so the stored name in the response may differ from the one sent; the type served back later comes from that name's extension rather than from the request. Images get a thumbnail when the Sharp extension is installed.
    ///
    /// A file already at that name in that folder is settled by the site's upload conflict behavior: `overwrite` (the default) replaces it in place and answers with its existing ID, `reject` answers 409, and `new` stores the arrival as the next free `name-1.ext`. So the name and ID in the response are what to link to — never the ones that were sent. A page or a folder holding the name is answered 409 whichever behavior is set.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `assets:write`
    ///
    /// @param options optional query parameters, may be null
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAssetsResponse> postAssets(
            UUID siteId,
            String fileName,
            PostAssetsOptions options,
            Upload upload,
            ResponseHandler<PostAssetsResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/assets")
                        .path("siteId", siteId)
                        .query("fileName", fileName)
                        .query("folderId", options == null ? null : options.folderId())
                        .query("folderPath", options == null ? null : options.folderPath())
                        .query("locale", options == null ? null : options.locale())
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// @param fileName Sanitized, so the stored name may differ from the one sent. Keeps its current name when absent.
    /// @param folderPath The folder to move it to, from the site root, empty for the root itself. Created if it does not exist. Stays where it is when absent.
    /// @param locale The locale to move it to. Stays in its own when absent.
    public record PatchAssetsByAssetIdRequest(
            String fileName,
            String folderPath,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String fileName;
            private String folderPath;
            private String locale;

            public Builder fileName(String fileName) {
                this.fileName = fileName;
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

            public PatchAssetsByAssetIdRequest build() {
                return new PatchAssetsByAssetIdRequest(fileName, folderPath, locale);
            }
        }
    }

    /// Asset renamed or moved successfully
    public record PatchAssetsByAssetIdResponse(
            Boolean ok,
            String message,
            Asset asset
    ) {
    }

    public record GetAssetsEditingResponse(
            Boolean imageEditing,
            Long frames,
            Boolean mayReplace,
            Boolean maySaveAs,
            OffsetDateTime updatedAt
    ) {
    }

    /// @param operations Required.
    /// @param adjust Each matches the CSS filter function of the same name. 1 changes nothing.
    /// @param mode Required.
    /// @param fileName Required for `saveAs`, including the extension. Sanitized, so the stored name may differ from the one sent.
    /// @param quality Only applies to JPEG and WebP. PNG and GIF are lossless and ignore it.
    public record PostAssetsEditRequest(
            List<OperationsItem> operations,
            Adjust adjust,
            Mode mode,
            String fileName,
            Long quality,
            OffsetDateTime unchangedSince
    ) {

        /// @param op Required.
        public record OperationsItem(
                Op op,
                Double angle,
                String background,
                Long left,
                Long top,
                Long width,
                Long height,
                Long right,
                Long bottom,
                Style style,
                String color,
                Long size
        ) {

            public enum Op {
                ROTATE("rotate"),
                FLIP("flip"),
                FLOP("flop"),
                CROP("crop"),
                RESIZE("resize"),
                EXTEND("extend"),
                REDACT("redact");

                private final String value;

                Op(String value) {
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

            public enum Style {
                FILL("fill"),
                PIXELATE("pixelate"),
                BLUR("blur");

                private final String value;

                Style(String value) {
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

                private Op op;
                private Double angle;
                private String background;
                private Long left;
                private Long top;
                private Long width;
                private Long height;
                private Long right;
                private Long bottom;
                private Style style;
                private String color;
                private Long size;

                public Builder op(Op op) {
                    this.op = op;
                    return this;
                }

                public Builder angle(Double angle) {
                    this.angle = angle;
                    return this;
                }

                public Builder background(String background) {
                    this.background = background;
                    return this;
                }

                public Builder left(Long left) {
                    this.left = left;
                    return this;
                }

                public Builder top(Long top) {
                    this.top = top;
                    return this;
                }

                public Builder width(Long width) {
                    this.width = width;
                    return this;
                }

                public Builder height(Long height) {
                    this.height = height;
                    return this;
                }

                public Builder right(Long right) {
                    this.right = right;
                    return this;
                }

                public Builder bottom(Long bottom) {
                    this.bottom = bottom;
                    return this;
                }

                public Builder style(Style style) {
                    this.style = style;
                    return this;
                }

                public Builder color(String color) {
                    this.color = color;
                    return this;
                }

                public Builder size(Long size) {
                    this.size = size;
                    return this;
                }

                public OperationsItem build() {
                    return new OperationsItem(op, angle, background, left, top, width, height, right, bottom, style, color, size);
                }
            }
        }

        /// Each matches the CSS filter function of the same name. 1 changes nothing.
        public record Adjust(
                Double brightness,
                Double contrast,
                Double saturation,
                Boolean grayscale,
                Boolean sharpen
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Double brightness;
                private Double contrast;
                private Double saturation;
                private Boolean grayscale;
                private Boolean sharpen;

                public Builder brightness(Double brightness) {
                    this.brightness = brightness;
                    return this;
                }

                public Builder contrast(Double contrast) {
                    this.contrast = contrast;
                    return this;
                }

                public Builder saturation(Double saturation) {
                    this.saturation = saturation;
                    return this;
                }

                public Builder grayscale(Boolean grayscale) {
                    this.grayscale = grayscale;
                    return this;
                }

                public Builder sharpen(Boolean sharpen) {
                    this.sharpen = sharpen;
                    return this;
                }

                public Adjust build() {
                    return new Adjust(brightness, contrast, saturation, grayscale, sharpen);
                }
            }
        }

        public enum Mode {
            REPLACE("replace"),
            SAVE_AS("saveAs");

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

            private List<OperationsItem> operations;
            private Adjust adjust;
            private Mode mode;
            private String fileName;
            private Long quality;
            private OffsetDateTime unchangedSince;

            public Builder operations(List<OperationsItem> operations) {
                this.operations = operations;
                return this;
            }

            public Builder adjust(Adjust adjust) {
                this.adjust = adjust;
                return this;
            }

            public Builder mode(Mode mode) {
                this.mode = mode;
                return this;
            }

            public Builder fileName(String fileName) {
                this.fileName = fileName;
                return this;
            }

            public Builder quality(Long quality) {
                this.quality = quality;
                return this;
            }

            public Builder unchangedSince(OffsetDateTime unchangedSince) {
                this.unchangedSince = unchangedSince;
                return this;
            }

            public PostAssetsEditRequest build() {
                return new PostAssetsEditRequest(operations, adjust, mode, fileName, quality, unchangedSince);
            }
        }
    }

    /// Image edited successfully
    public record PostAssetsEditResponse(
            Boolean ok,
            String message,
            Asset asset
    ) {
    }

    /// @param width Required.
    /// @param height Required.
    /// @param quality Only applies to JPEG and WebP. PNG and GIF are lossless and ignore it.
    /// @param mode Required.
    /// @param fileName Required for `saveAs`, including the extension. Sanitized, so the stored name may differ from the one sent.
    public record PostAssetsResizeRequest(
            Long width,
            Long height,
            Long quality,
            Mode mode,
            String fileName
    ) {

        public enum Mode {
            REPLACE("replace"),
            SAVE_AS("saveAs");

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

            private Long width;
            private Long height;
            private Long quality;
            private Mode mode;
            private String fileName;

            public Builder width(Long width) {
                this.width = width;
                return this;
            }

            public Builder height(Long height) {
                this.height = height;
                return this;
            }

            public Builder quality(Long quality) {
                this.quality = quality;
                return this;
            }

            public Builder mode(Mode mode) {
                this.mode = mode;
                return this;
            }

            public Builder fileName(String fileName) {
                this.fileName = fileName;
                return this;
            }

            public PostAssetsResizeRequest build() {
                return new PostAssetsResizeRequest(width, height, quality, mode, fileName);
            }
        }
    }

    /// Image resized successfully
    public record PostAssetsResizeResponse(
            Boolean ok,
            String message,
            Asset asset
    ) {
    }

    /// @param folderId The folder to upload into. Wins over `folderPath`.
    /// @param folderPath Slash-separated path of the folder to upload into, created if it does not exist. The site root when both this and `folderId` are absent.
    /// @param locale The site's primary locale when absent.
    public record PostAssetsOptions(
            UUID folderId,
            String folderPath,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID folderId;
            private String folderPath;
            private String locale;

            public Builder folderId(UUID folderId) {
                this.folderId = folderId;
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

            public PostAssetsOptions build() {
                return new PostAssetsOptions(folderId, folderPath, locale);
            }
        }
    }

    /// Asset uploaded successfully
    public record PostAssetsResponse(
            Boolean ok,
            String message,
            Asset asset
    ) {
    }
}
