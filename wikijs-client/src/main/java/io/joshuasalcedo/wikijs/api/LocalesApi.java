// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.Locale;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;

public final class LocalesApi {

    private final WikiJsClient client;

    LocalesApi(WikiJsClient client) {
        this.client = client;
    }

    /// List all locales
    ///
    /// `GET /_api/locales`
    ///
    /// Every locale this wiki knows of, installed or merely published upstream, named and coded as this wiki refers to them.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<Locale>> getLocales(
            ResponseHandler<List<Locale>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/locales"),
                new TypeReference<>() {
                }, handler);
    }

    /// Fetch the latest locales from the Wiki.js repository
    ///
    /// `POST /_api/locales/fetch`
    ///
    /// Reads the published locale metadata and records any locale not seen before as available. An installed locale is re-downloaded only when its published hash differs from the one stored, so a run that finds nothing new costs a single request.
    ///
    /// `en` is never fetched: it is the locale the interface is written in and ships with the wiki, loaded from `locales/en.json` on every boot. It counts as unchanged.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostLocalesFetchResponse> postLocalesFetch(
            ResponseHandler<PostLocalesFetchResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/locales/fetch"),
                new TypeReference<>() {
                }, handler);
    }

    /// Download the strings of an available locale
    ///
    /// `POST /_api/locales/{code}/install`
    ///
    /// Downloads the published strings file for a locale that has a row but no strings, making it installable on a site. Fetch the locale list first: a locale nobody has heard of yet has no row to install.
    ///
    /// Refused for `en`, which ships with the wiki and is always installed.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param code The locale code, e.g. `fr-FR`.
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostLocalesInstallResponse> postLocalesInstall(
            String code,
            ResponseHandler<PostLocalesInstallResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/locales/{code}/install")
                        .path("code", code),
                new TypeReference<>() {
                }, handler);
    }

    /// Install a locale from an uploaded strings file
    ///
    /// `POST /_api/locales/upload`
    ///
    /// The body is the locale package itself — one of the `<tag>.json` files published at `requarks/wiki-locales` — sent as `application/json` rather than as a multipart form. For an installation that cannot reach the internet, where `/locales/fetch` has nothing to read and a locale has no row to be installed from; this creates the row as well as filling it.
    ///
    /// The file name is the identity, exactly as it is upstream: `fr-FR.json` installs `fr-FR`, so a renamed file installs the wrong locale and a name that is not a language tag is refused. So is a body that is not one flat object of strings, and so is `en`, which ships with the wiki.
    ///
    /// No hash is recorded, since nothing was downloaded — a later run of `/locales/fetch` on an instance that does reach upstream will therefore re-download the locale.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param fileName The name of the uploaded file, e.g. `fr-FR.json`.
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostLocalesUploadResponse> postLocalesUpload(
            String fileName,
            Upload upload,
            ResponseHandler<PostLocalesUploadResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/locales/upload")
                        .query("fileName", fileName)
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// Set what a locale is called and addressed as
    ///
    /// `PUT /_api/locales/{code}/aliases`
    ///
    /// Overrides the name and the short code derived from the language tag — `zh` for `zh-CN`. The locale is still identified everywhere by its `code`, so nothing already recorded against it moves. An empty value puts the derived form back, and so does the derived form itself.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param code The locale code, e.g. `zh-CN`.
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutLocalesAliasesResponse> putLocalesAliases(
            String code,
            PutLocalesAliasesRequest body,
            ResponseHandler<PutLocalesAliasesResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/locales/{code}/aliases")
                        .path("code", code)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete an installed locale
    ///
    /// `DELETE /_api/locales/{code}`
    ///
    /// Removes a locale's strings from the installation. Refused with 409 while anything still refers to it — a site that has it enabled, pages, folders or files filed under it, glossary terms written in it, or group page rules scoped to it — and the message lists what. A site-wide navigation menu kept for the locale, page history and users' language preferences do not count, and are left as they are.
    ///
    /// A locale published upstream goes back to being available, ready to be installed again; one that only ever came from an uploaded file is removed altogether. Its aliases are cleared either way.
    ///
    /// Refused for `en`, which ships with the wiki.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param code The locale code, e.g. `fr-FR`.
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteLocalesByCodeResponse> deleteLocalesByCode(
            String code,
            ResponseHandler<DeleteLocalesByCodeResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/locales/{code}")
                        .path("code", code),
                new TypeReference<>() {
                }, handler);
    }

    /// Get locale strings
    ///
    /// `GET /_api/locales/{code}/strings`
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<JsonNode> getLocalesStrings(
            String code,
            ResponseHandler<JsonNode> handler) {
        return client.call(ApiRequest.of("GET", "/_api/locales/{code}/strings")
                        .path("code", code),
                new TypeReference<>() {
                }, handler);
    }

    /// Locales fetched successfully
    ///
    /// @param added Locales newly available, whose strings were not downloaded.
    /// @param updated Installed locales whose strings changed upstream and were refreshed.
    public record PostLocalesFetchResponse(
            Boolean ok,
            Long added,
            Long updated,
            Long unchanged,
            Long failed
    ) {
    }

    /// Locale installed successfully
    public record PostLocalesInstallResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Locale installed successfully
    ///
    /// @param code The locale the file was installed as, read off its name.
    public record PostLocalesUploadResponse(
            Boolean ok,
            String code,
            String message
    ) {
    }

    /// @param customName The name to show, or empty to go back to the derived one.
    /// @param customCode The short code to show, or empty to go back to the derived one.
    public record PutLocalesAliasesRequest(
            String customName,
            String customCode
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String customName;
            private String customCode;

            public Builder customName(String customName) {
                this.customName = customName;
                return this;
            }

            public Builder customCode(String customCode) {
                this.customCode = customCode;
                return this;
            }

            public PutLocalesAliasesRequest build() {
                return new PutLocalesAliasesRequest(customName, customCode);
            }
        }
    }

    /// Aliases updated successfully
    public record PutLocalesAliasesResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Locale deleted successfully
    public record DeleteLocalesByCodeResponse(
            Boolean ok,
            String message
    ) {
    }
}
