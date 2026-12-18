// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.ApiKeyExpiration;
import io.joshuasalcedo.wikijs.api.model.PersonalTokenScope;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;

public final class OAuthApi {

    private final WikiJsClient client;

    OAuthApi(WikiJsClient client) {
        this.client = client;
    }

    /// Describe an OAuth sign-in request
    ///
    /// `GET /_api/oauth/authorize`
    ///
    /// What the consent screen shows: which client is asking, where it will send the browser back to, and the scopes it asked for (or the read-only default when it asked for none). Checked here exactly as `/_oauth/authorize` checks it. Needs a signed-in session; `mayUse` says whether this account holds `use:mcp`, without which it cannot grant anything.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param query the query parameters
    /// @param handler handler for this request, may be null
    public CompletableFuture<JsonNode> getOauthAuthorize(
            Map<String, String> query,
            ResponseHandler<JsonNode> handler) {
        return client.call(ApiRequest.of("GET", "/_api/oauth/authorize")
                        .query(query),
                new TypeReference<>() {
                }, handler);
    }

    /// Approve or deny an OAuth sign-in request
    ///
    /// `POST /_api/oauth/authorize`
    ///
    /// Answers with where to send the browser: back to the client with a code, or with `access_denied`. An approval grants the scopes given — at least `mcp:read`, since the grant is for the MCP server alone — for the lifetime given, and is listed with the account's personal access tokens once the client has exchanged the code. Needs a signed-in session holding `use:mcp`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<JsonNode> postOauthAuthorize(
            PostOauthAuthorizeRequest body,
            ResponseHandler<JsonNode> handler) {
        return client.call(ApiRequest.of("POST", "/_api/oauth/authorize")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// @param request Required. The authorization request, as `/_oauth/authorize` received it.
    /// @param approve Required.
    public record PostOauthAuthorizeRequest(
            Map<String, String> request,
            Boolean approve,
            List<PersonalTokenScope> scopes,
            ApiKeyExpiration expiration
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Map<String, String> request;
            private Boolean approve;
            private List<PersonalTokenScope> scopes;
            private ApiKeyExpiration expiration;

            public Builder request(Map<String, String> request) {
                this.request = request;
                return this;
            }

            public Builder approve(Boolean approve) {
                this.approve = approve;
                return this;
            }

            public Builder scopes(List<PersonalTokenScope> scopes) {
                this.scopes = scopes;
                return this;
            }

            public Builder expiration(ApiKeyExpiration expiration) {
                this.expiration = expiration;
                return this;
            }

            public PostOauthAuthorizeRequest build() {
                return new PostOauthAuthorizeRequest(request, approve, scopes, expiration);
            }
        }
    }
}
