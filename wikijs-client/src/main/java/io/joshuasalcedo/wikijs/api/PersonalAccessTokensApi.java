// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.ApiKeyExpiration;
import io.joshuasalcedo.wikijs.api.model.PersonalToken;
import io.joshuasalcedo.wikijs.api.model.PersonalTokenScope;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class PersonalAccessTokensApi {

    private final WikiJsClient client;

    PersonalAccessTokensApi(WikiJsClient client) {
        this.client = client;
    }

    /// List the logged in user's personal access tokens
    ///
    /// `GET /_api/users/profile/tokens`
    ///
    /// Newest first, expired ones included so that their owner can see why one stopped working. Listed even while personal access tokens are turned off on this wiki, so that they can still be deleted.
    ///
    /// `isApiEnabled` says whether the API is on at all: off, every token is refused along with everything else that authenticates with a bearer token, and the profile says so rather than leave a user wondering why a token they just made does not work.
    ///
    /// Needs a signed-in session: no personal access token can manage tokens.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetUsersProfileTokensResponse> getUsersProfileTokens(
            ResponseHandler<GetUsersProfileTokensResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/profile/tokens"),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a personal access token
    ///
    /// `POST /_api/users/profile/tokens`
    ///
    /// The response carries the token, which is the only time it can be read: only its last characters are stored. Sent as a bearer token, it acts as the user who created it — their groups, their page rules, their name on whatever it writes — on the routes its scopes reach, and on no others.
    ///
    /// Refused while personal access tokens are turned off on this wiki (Administration → Authentication). Needs a signed-in session: no personal access token can create another.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostUsersProfileTokensResponse> postUsersProfileTokens(
            PostUsersProfileTokensRequest body,
            ResponseHandler<PostUsersProfileTokensResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/users/profile/tokens")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a personal access token
    ///
    /// `DELETE /_api/users/profile/tokens/{tokenId}`
    ///
    /// The token stops working on its next request. Allowed while personal access tokens are turned off, so that a user can clean up.
    ///
    /// Needs a signed-in session: no personal access token can delete one.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteUsersProfileTokensByTokenIdResponse> deleteUsersProfileTokensByTokenId(
            UUID tokenId,
            ResponseHandler<DeleteUsersProfileTokensByTokenIdResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/users/profile/tokens/{tokenId}")
                        .path("tokenId", tokenId),
                new TypeReference<>() {
                }, handler);
    }

    /// List a user's personal access tokens
    ///
    /// `GET /_api/users/{userId}/tokens`
    ///
    /// What the user sees under their own profile: names, scopes, expiry and when each was last used. Never the tokens themselves, which are not stored.
    ///
    /// **Required Permissions:** `read:users` or `manage:users` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<PersonalToken>> getUsersTokens(
            UUID userId,
            ResponseHandler<List<PersonalToken>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/{userId}/tokens")
                        .path("userId", userId),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a user's personal access token
    ///
    /// `DELETE /_api/users/{userId}/tokens/{tokenId}`
    ///
    /// For a token that has leaked, or that belongs to somebody who has left. It stops working on its next request. Deactivating the account stops every token of it at once, without deleting them.
    ///
    /// A user who belongs to a group holding `manage:system` is protected: only a caller who holds `manage:system` may delete one of their tokens.
    ///
    /// **Required Permissions:** `manage:users` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteUsersTokensByTokenIdResponse> deleteUsersTokensByTokenId(
            UUID userId,
            UUID tokenId,
            ResponseHandler<DeleteUsersTokensByTokenIdResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/users/{userId}/tokens/{tokenId}")
                        .path("userId", userId)
                        .path("tokenId", tokenId),
                new TypeReference<>() {
                }, handler);
    }

    /// @param mcp What the profile's Connect an AI Assistant card needs: whether the MCP server is on, whether this user may use it (`use:mcp`), and whether their tokens would carry `manage:system` — above every page rule — into an assistant.
    public record GetUsersProfileTokensResponse(
            Boolean isApiEnabled,
            Mcp mcp,
            List<PersonalToken> tokens
    ) {

        /// What the profile's Connect an AI Assistant card needs: whether the MCP server is on, whether this user may use it (`use:mcp`), and whether their tokens would carry `manage:system` — above every page rule — into an assistant.
        public record Mcp(
                Boolean isEnabled,
                Boolean mayUse,
                Boolean isAdministrator
        ) {
        }
    }

    /// @param name Required. What the token is for.
    /// @param expiration Required.
    /// @param scopes Required.
    public record PostUsersProfileTokensRequest(
            String name,
            ApiKeyExpiration expiration,
            List<PersonalTokenScope> scopes
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String name;
            private ApiKeyExpiration expiration;
            private List<PersonalTokenScope> scopes;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder expiration(ApiKeyExpiration expiration) {
                this.expiration = expiration;
                return this;
            }

            public Builder scopes(List<PersonalTokenScope> scopes) {
                this.scopes = scopes;
                return this;
            }

            public PostUsersProfileTokensRequest build() {
                return new PostUsersProfileTokensRequest(name, expiration, scopes);
            }
        }
    }

    /// @param token The token. Shown once and never again.
    public record PostUsersProfileTokensResponse(
            Boolean ok,
            String message,
            UUID id,
            String token
    ) {
    }

    public record DeleteUsersProfileTokensByTokenIdResponse(
            Boolean ok,
            String message
    ) {
    }

    public record DeleteUsersTokensByTokenIdResponse(
            Boolean ok,
            String message
    ) {
    }
}
