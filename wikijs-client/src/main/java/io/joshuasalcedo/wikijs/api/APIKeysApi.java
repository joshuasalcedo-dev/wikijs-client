// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.ApiKey;
import io.joshuasalcedo.wikijs.api.model.ApiKeyExpiration;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class APIKeysApi {

    private final WikiJsClient client;

    APIKeysApi(WikiJsClient client) {
        this.client = client;
    }

    /// List all API keys
    ///
    /// `GET /_api/api-keys`
    ///
    /// Revoked and expired keys are listed too, so that the admin area can show their state.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<ApiKey>> getApiKeys(
            ResponseHandler<List<ApiKey>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/api-keys"),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a new API key
    ///
    /// `POST /_api/api-keys`
    ///
    /// The response carries the token, which is the only time it can be read: only its last characters are stored. The key holds the combined permissions of the groups given.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostApiKeysResponse> postApiKeys(
            PostApiKeysRequest body,
            ResponseHandler<PostApiKeysResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/api-keys")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Revoke an API key
    ///
    /// `POST /_api/api-keys/{keyId}/revoke`
    ///
    /// Permanent: the key stays listed as revoked and stops authenticating on the next request. Revoking never deletes, so the record of what existed is kept — `POST /system/api-keys/purge` is what discards those rows, when an administrator asks for it.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostApiKeysRevokeResponse> postApiKeysRevoke(
            UUID keyId,
            ResponseHandler<PostApiKeysRevokeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/api-keys/{keyId}/revoke")
                        .path("keyId", keyId),
                new TypeReference<>() {
                }, handler);
    }

    /// @param name Required. What the key is for.
    /// @param expiration Required.
    /// @param groups Required. Groups whose permissions the key carries. The guests group is not accepted.
    public record PostApiKeysRequest(
            String name,
            ApiKeyExpiration expiration,
            List<UUID> groups
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String name;
            private ApiKeyExpiration expiration;
            private List<UUID> groups;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder expiration(ApiKeyExpiration expiration) {
                this.expiration = expiration;
                return this;
            }

            public Builder groups(List<UUID> groups) {
                this.groups = groups;
                return this;
            }

            public PostApiKeysRequest build() {
                return new PostApiKeysRequest(name, expiration, groups);
            }
        }
    }

    /// API key created successfully
    ///
    /// @param key The token. Shown once and never again.
    public record PostApiKeysResponse(
            Boolean ok,
            String message,
            UUID id,
            String key
    ) {
    }

    /// API key revoked successfully
    public record PostApiKeysRevokeResponse(
            Boolean ok,
            String message
    ) {
    }
}
