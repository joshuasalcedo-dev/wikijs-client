// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.Hook;
import io.joshuasalcedo.wikijs.api.model.HookInput;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class WebhooksApi {

    private final WikiJsClient client;

    WebhooksApi(WikiJsClient client) {
        this.client = client;
    }

    /// List all webhooks
    ///
    /// `GET /_api/hooks`
    ///
    /// Every webhook and its settings. `authHeader` reads as a fixed mask for a caller who may not change webhooks -- it is a credential for the service at the other end, not a setting to be read.
    ///
    /// **Required Permissions:** `read:webhooks` or `manage:webhooks` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<Hook>> getHooks(
            ResponseHandler<List<Hook>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/hooks"),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a new webhook
    ///
    /// `POST /_api/hooks`
    ///
    /// **Required Permissions:** `manage:webhooks` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostHooksResponse> postHooks(
            PostHooksRequest body,
            ResponseHandler<PostHooksResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/hooks")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List the events a webhook can subscribe to
    ///
    /// `GET /_api/hooks/events`
    ///
    /// **Required Permissions:** `read:webhooks` or `manage:webhooks` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<String>> getHooksEvents(
            ResponseHandler<List<String>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/hooks/events"),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a single webhook
    ///
    /// `GET /_api/hooks/{hookId}`
    ///
    /// See the listing for how `authHeader` reads.
    ///
    /// **Required Permissions:** `read:webhooks` or `manage:webhooks` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Hook> getHooksByHookId(
            UUID hookId,
            ResponseHandler<Hook> handler) {
        return client.call(ApiRequest.of("GET", "/_api/hooks/{hookId}")
                        .path("hookId", hookId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a webhook
    ///
    /// `PUT /_api/hooks/{hookId}`
    ///
    /// Accepts any subset of the fields. Changing the URL, the events or the authentication header resets the webhook to pending, since the last outcome no longer describes the new configuration.
    ///
    /// **Required Permissions:** `manage:webhooks` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutHooksByHookIdResponse> putHooksByHookId(
            UUID hookId,
            HookInput body,
            ResponseHandler<PutHooksByHookIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/hooks/{hookId}")
                        .path("hookId", hookId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a webhook
    ///
    /// `DELETE /_api/hooks/{hookId}`
    ///
    /// **Required Permissions:** `manage:webhooks` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteHooksByHookId(
            UUID hookId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/hooks/{hookId}")
                        .path("hookId", hookId),
                new TypeReference<>() {
                }, handler);
    }

    /// @param name Required.
    /// @param events Required.
    /// @param url Required. Where to POST the event. Must be an http or https address.
    /// @param includeMetadata Include the event metadata, such as a page title and author.
    /// @param includeContent Include the full content, e.g. a page body. Payloads can get large.
    /// @param acceptUntrusted Skip TLS certificate validation for this endpoint.
    /// @param authHeader Sent verbatim as the Authorization header.
    public record PostHooksRequest(
            String name,
            List<EventsItem> events,
            String url,
            Boolean includeMetadata,
            Boolean includeContent,
            Boolean acceptUntrusted,
            String authHeader
    ) {

        public enum EventsItem {
            PAGE_CREATE("page:create"),
            PAGE_EDIT("page:edit"),
            PAGE_RENAME("page:rename"),
            PAGE_DELETE("page:delete"),
            FOLDER_CREATE("folder:create"),
            FOLDER_RENAME("folder:rename"),
            FOLDER_DELETE("folder:delete"),
            ASSET_UPLOAD("asset:upload"),
            ASSET_EDIT("asset:edit"),
            ASSET_RENAME("asset:rename"),
            ASSET_DELETE("asset:delete"),
            COMMENT_NEW("comment:new"),
            COMMENT_EDIT("comment:edit"),
            COMMENT_DELETE("comment:delete"),
            SUBMISSION_NEW("submission:new"),
            SUBMISSION_EDIT("submission:edit"),
            SUBMISSION_APPROVE("submission:approve"),
            SUBMISSION_REJECT("submission:reject"),
            USER_JOIN("user:join"),
            USER_LOGIN("user:login"),
            USER_LOGOUT("user:logout");

            private final String value;

            EventsItem(String value) {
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

            private String name;
            private List<EventsItem> events;
            private String url;
            private Boolean includeMetadata;
            private Boolean includeContent;
            private Boolean acceptUntrusted;
            private String authHeader;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder events(List<EventsItem> events) {
                this.events = events;
                return this;
            }

            public Builder url(String url) {
                this.url = url;
                return this;
            }

            public Builder includeMetadata(Boolean includeMetadata) {
                this.includeMetadata = includeMetadata;
                return this;
            }

            public Builder includeContent(Boolean includeContent) {
                this.includeContent = includeContent;
                return this;
            }

            public Builder acceptUntrusted(Boolean acceptUntrusted) {
                this.acceptUntrusted = acceptUntrusted;
                return this;
            }

            public Builder authHeader(String authHeader) {
                this.authHeader = authHeader;
                return this;
            }

            public PostHooksRequest build() {
                return new PostHooksRequest(name, events, url, includeMetadata, includeContent, acceptUntrusted, authHeader);
            }
        }
    }

    /// Webhook created successfully
    public record PostHooksResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }

    /// Webhook updated successfully
    public record PutHooksByHookIdResponse(
            Boolean ok,
            String message
    ) {
    }
}
