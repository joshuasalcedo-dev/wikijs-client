// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.StorageTarget;
import io.joshuasalcedo.wikijs.api.model.StorageTargetInput;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class StorageApi {

    private final WikiJsClient client;

    StorageApi(WikiJsClient client) {
        this.client = client;
    }

    /// Get the storage configuration of a site
    ///
    /// `GET /_api/sites/{siteId}/storage`
    ///
    /// The site-wide settings, plus one target per storage module installed in `modules/storage`, whether or not it has ever been enabled. A configuration value belonging to a prop marked `sensitive` is write-only and comes back masked, never as the stored secret. Where a given file is written and where it is read from are both derived from this configuration rather than recorded per file, so changing it changes where content is looked for, not where it already sits.
    ///
    /// **Required Permissions:** `manage:storage` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetStorageResponse> getStorage(
            UUID siteId,
            ResponseHandler<GetStorageResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/storage")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the storage configuration of a site
    ///
    /// `PUT /_api/sites/{siteId}/storage`
    ///
    /// Only the targets listed are affected, and within each of them only the fields provided. Everything is validated before any of it is written, so a rejected request changes nothing. Changing the path layout moves nothing: content already stored stays where the previous layout put it, and a target holding it has export and import actions for putting that right.
    ///
    /// **Required Permissions:** `manage:storage` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutStorageResponse> putStorage(
            UUID siteId,
            PutStorageRequest body,
            ResponseHandler<PutStorageResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/storage")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the health of a site's storage targets
    ///
    /// `GET /_api/sites/{siteId}/storage/status`
    ///
    /// How each enabled target is behaving, and nothing else - no configuration and no credentials. A target that is disabled is absent rather than reported: it is not being asked to do anything, so what it last recorded is history. Answered from the same cache the upload path resolves through, so it is current without costing a query.
    ///
    /// **Required Permissions:** `manage:storage` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetStorageStatusResponse> getStorageStatus(
            UUID siteId,
            ResponseHandler<GetStorageStatusResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/storage/status")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Run an action on a storage target
    ///
    /// `POST /_api/sites/{siteId}/storage/targets/{targetId}/actions/{action}`
    ///
    /// The actions a target offers are listed with it, and only an enabled target can run one. An action runs to completion before the request is answered, so moving a large amount of content can take a while.
    ///
    /// **Required Permissions:** `manage:storage` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostStorageTargetsActionsByActionResponse> postStorageTargetsActionsByAction(
            UUID siteId,
            UUID targetId,
            String action,
            ResponseHandler<PostStorageTargetsActionsByActionResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/storage/targets/{targetId}/actions/{action}")
                        .path("siteId", siteId)
                        .path("targetId", targetId)
                        .path("action", action),
                new TypeReference<>() {
                }, handler);
    }

    /// Storage configuration of the site
    ///
    /// @param largeThreshold Size at or above which an asset counts as a large file, e.g. `5MB`. One answer for the whole site: a file has to be the same kind of thing to every target.
    /// @param sitePrefix Whether the paths a target stores content under are filed inside a folder named after the site. Off by default, since a target belongs to one site and its configured root is therefore already the folder of that site; turn it on for two sites sharing a location.
    /// @param localePrefix Whether the paths a target stores content under are bracketed by locale. On by default. Off, the site stores its primary locale only, directly under the root - content in any other locale has no path and is not written to a path-based target at all.
    /// @param stripLeadingH1 Whether a markdown or AsciiDoc page is stored with its title as a leading H1 (`# Title` or `= Title`). Off by default. On, an import takes the H1 a file opens with off the body and uses it as the page title, and every such page written to a path-based target gets its title put back as that H1.
    /// @param mapReadmeToHome Whether the home page is filed as the README at the root of the tree rather than as `home`. Off by default. On, a root `README`, `README.md`, `README.MD` or `README.adoc` is imported as the home page, and a markdown or AsciiDoc home page is written back under whichever README of its format is already there - `README.md` or `README.adoc` when none is.
    /// @param syncInterval How often a target with a remote is synchronized, e.g. `5m` or `1h`. Applies to every target of the site that has a remote at all; the others have nothing to synchronize with and ignore it.
    /// @param directAccessFallback What happens when a target set to hand out direct links cannot sign one. `stream` serves the bytes through the wiki instead, so a signing misconfiguration costs performance rather than breaking every image; `error` fails the request, so it cannot go unnoticed. Either way the target records a warning.
    public record GetStorageResponse(
            String largeThreshold,
            Boolean sitePrefix,
            Boolean localePrefix,
            Boolean stripLeadingH1,
            Boolean mapReadmeToHome,
            String syncInterval,
            DirectAccessFallback directAccessFallback,
            List<StorageTarget> targets
    ) {

        /// What happens when a target set to hand out direct links cannot sign one. `stream` serves the bytes through the wiki instead, so a signing misconfiguration costs performance rather than breaking every image; `error` fails the request, so it cannot go unnoticed. Either way the target records a warning.
        public enum DirectAccessFallback {
            STREAM("stream"),
            ERROR("error");

            private final String value;

            DirectAccessFallback(String value) {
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

    /// @param largeThreshold A size such as `5MB`. Applies to every target of the site.
    /// @param sitePrefix Prepend the site id to every path. Applies to every target of the site.
    /// @param localePrefix Prepend the locale to every path. Applies to every target of the site. Turning it off leaves every locale but the primary one without a path to be stored under.
    /// @param stripLeadingH1 Take the H1 a markdown or AsciiDoc file opens with as the page title on import, and write the title back as that H1. Applies to every target of the site.
    /// @param mapReadmeToHome File the home page as the README at the root of the tree. Applies to every target of the site. Nothing already stored is renamed.
    /// @param syncInterval A whole number of minutes or hours, such as `5m` or `1h`. The scheduler ticks once a minute, so this is honoured to the minute and cannot be shorter than one.
    /// @param directAccessFallback What to do when a direct link cannot be signed.
    public record PutStorageRequest(
            String largeThreshold,
            Boolean sitePrefix,
            Boolean localePrefix,
            Boolean stripLeadingH1,
            Boolean mapReadmeToHome,
            String syncInterval,
            DirectAccessFallback directAccessFallback,
            List<StorageTargetInput> targets
    ) {

        /// What to do when a direct link cannot be signed.
        public enum DirectAccessFallback {
            STREAM("stream"),
            ERROR("error");

            private final String value;

            DirectAccessFallback(String value) {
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

            private String largeThreshold;
            private Boolean sitePrefix;
            private Boolean localePrefix;
            private Boolean stripLeadingH1;
            private Boolean mapReadmeToHome;
            private String syncInterval;
            private DirectAccessFallback directAccessFallback;
            private List<StorageTargetInput> targets;

            public Builder largeThreshold(String largeThreshold) {
                this.largeThreshold = largeThreshold;
                return this;
            }

            public Builder sitePrefix(Boolean sitePrefix) {
                this.sitePrefix = sitePrefix;
                return this;
            }

            public Builder localePrefix(Boolean localePrefix) {
                this.localePrefix = localePrefix;
                return this;
            }

            public Builder stripLeadingH1(Boolean stripLeadingH1) {
                this.stripLeadingH1 = stripLeadingH1;
                return this;
            }

            public Builder mapReadmeToHome(Boolean mapReadmeToHome) {
                this.mapReadmeToHome = mapReadmeToHome;
                return this;
            }

            public Builder syncInterval(String syncInterval) {
                this.syncInterval = syncInterval;
                return this;
            }

            public Builder directAccessFallback(DirectAccessFallback directAccessFallback) {
                this.directAccessFallback = directAccessFallback;
                return this;
            }

            public Builder targets(List<StorageTargetInput> targets) {
                this.targets = targets;
                return this;
            }

            public PutStorageRequest build() {
                return new PutStorageRequest(largeThreshold, sitePrefix, localePrefix, stripLeadingH1, mapReadmeToHome, syncInterval, directAccessFallback, targets);
            }
        }
    }

    /// Storage configuration updated successfully
    ///
    /// @param updated How many target rows were written. A target already in the requested state still counts.
    public record PutStorageResponse(
            Boolean ok,
            String message,
            Long updated
    ) {
    }

    /// Health of the site storage targets
    public record GetStorageStatusResponse(
            List<TargetsItem> targets
    ) {

        public record TargetsItem(
                UUID id,
                String title,
                Boolean isEnabled,
                State state
        ) {

            public record State(
                    Status status
            ) {

                public enum Status {
                    HEALTHY("healthy"),
                    WARNING("warning"),
                    ERROR("error");

                    private final String value;

                    Status(String value) {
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
    }

    /// Action completed successfully
    public record PostStorageTargetsActionsByActionResponse(
            Boolean ok,
            String message
    ) {
    }
}
