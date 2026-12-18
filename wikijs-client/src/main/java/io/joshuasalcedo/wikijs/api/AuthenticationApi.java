// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.joshuasalcedo.wikijs.api.model.AuthConfig;
import io.joshuasalcedo.wikijs.api.model.AuthLoginResult;
import io.joshuasalcedo.wikijs.api.model.AuthModule;
import io.joshuasalcedo.wikijs.api.model.AuthStrategy;
import io.joshuasalcedo.wikijs.api.model.AuthStrategyInput;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.asynchttpclient.Response;
import tools.jackson.core.type.TypeReference;

public final class AuthenticationApi {

    private final WikiJsClient client;

    AuthenticationApi(WikiJsClient client) {
        this.client = client;
    }

    /// List all site authentication strategies
    ///
    /// `GET /_api/sites/{siteId}/auth/strategies`
    ///
    /// Ordered by the position configured for the site. `activeStrategy` holds the per-instance settings, nested under it `strategy` holds the module definition.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param visibleOnly Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetAuthStrategiesResponseItem>> getAuthStrategies(
            UUID siteId,
            Boolean visibleOnly,
            ResponseHandler<List<GetAuthStrategiesResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/auth/strategies")
                        .path("siteId", siteId)
                        .query("visibleOnly", visibleOnly),
                new TypeReference<>() {
                }, handler);
    }

    /// Login
    ///
    /// `PUT /_api/sites/{siteId}/auth/login`
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuthLoginResult> putAuthLogin(
            UUID siteId,
            PutAuthLoginRequest body,
            ResponseHandler<AuthLoginResult> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/auth/login")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Change Password From Login
    ///
    /// `PUT /_api/sites/{siteId}/auth/changePassword`
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuthLoginResult> putAuthChangePassword(
            UUID siteId,
            PutAuthChangePasswordRequest body,
            ResponseHandler<AuthLoginResult> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/auth/changePassword")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Register a new account
    ///
    /// `POST /_api/sites/{siteId}/auth/register`
    ///
    /// Refused unless the strategy is a local one the site offers and has registration turned on. Answers like the login route does: an account that needed no email confirmation is signed in from here, and one that did gets `verifyEmail` instead, with nothing to continue — the link in the email is what finishes it.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuthLoginResult> postAuthRegister(
            UUID siteId,
            PostAuthRegisterRequest body,
            ResponseHandler<AuthLoginResult> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/auth/register")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Confirm an email address
    ///
    /// `POST /_api/sites/{siteId}/auth/verifyEmail`
    ///
    /// Consumes the token from a registration email and marks the account verified, so it works once. Deliberately not reachable by GET — see the route comment.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAuthVerifyEmailResponse> postAuthVerifyEmail(
            UUID siteId,
            PostAuthVerifyEmailRequest body,
            ResponseHandler<PostAuthVerifyEmailResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/auth/verifyEmail")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Request a password reset link
    ///
    /// `POST /_api/sites/{siteId}/auth/forgotPassword`
    ///
    /// Succeeds for any address, registered or not: a public form that answered differently would be a way of finding out who has an account here.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAuthForgotPasswordResponse> postAuthForgotPassword(
            UUID siteId,
            PostAuthForgotPasswordRequest body,
            ResponseHandler<PostAuthForgotPasswordResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/auth/forgotPassword")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Set a new password from a reset link
    ///
    /// `POST /_api/sites/{siteId}/auth/resetPassword`
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAuthResetPasswordResponse> postAuthResetPassword(
            UUID siteId,
            PostAuthResetPasswordRequest body,
            ResponseHandler<PostAuthResetPasswordResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/auth/resetPassword")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Submit a 2FA Security Code From Login
    ///
    /// `PUT /_api/sites/{siteId}/auth/tfa`
    ///
    /// Answers like the login route does, since the same checks continue afterwards: a user who also owes a password change is asked for one next. A wrong code can be retried a few times before the continuation token is discarded and the login has to be started again.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuthLoginResult> putAuthTfa(
            UUID siteId,
            PutAuthTfaRequest body,
            ResponseHandler<AuthLoginResult> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/auth/tfa")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the options for logging in with a passkey
    ///
    /// `POST /_api/sites/{siteId}/auth/passkey/challenge`
    ///
    /// Pass the result to the browser's WebAuthn API, then send what the authenticator produces to `PUT /sites/:siteId/auth/passkey/login`. No credential list is sent and no user is named: passkeys are registered as discoverable credentials, so the authenticator offers whichever ones it holds for this hostname and the assertion identifies the account.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAuthPasskeyChallengeResponse> postAuthPasskeyChallenge(
            UUID siteId,
            ResponseHandler<PostAuthPasskeyChallengeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/auth/passkey/challenge")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Login With a Passkey
    ///
    /// `PUT /_api/sites/{siteId}/auth/passkey/login`
    ///
    /// Verifies what the authenticator signed and, if it holds up, logs the user in. A passkey establishes both identity and presence, so no password or 2FA code is asked for on top of it.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuthLoginResult> putAuthPasskeyLogin(
            UUID siteId,
            PutAuthPasskeyLoginRequest body,
            ResponseHandler<AuthLoginResult> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/auth/passkey/login")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Start a login at an identity provider
    ///
    /// `GET /_api/auth/{strategyId}/authorize`
    ///
    /// Answers with a redirect to the provider, for a strategy whose module signs users in there rather than through a form — OpenID Connect, Entra ID, Google, GitHub, SAML. The `state`, `nonce` and PKCE verifier that tie the answer back to this browser are generated here and kept on the session; the browser is never trusted with any of them.
    ///
    /// A SAML strategy set to the POST request binding has no URL to be sent to, so it answers 200 with the page carrying the form the browser submits to the provider instead.
    ///
    /// Opened by following the link, not by fetching it: what comes back is a page at the provider.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<String> getAuthAuthorize(
            UUID strategyId,
            GetAuthAuthorizeOptions options,
            ResponseHandler<String> handler) {
        return client.call(ApiRequest.of("GET", "/_api/auth/{strategyId}/authorize")
                        .path("strategyId", strategyId)
                        .query("siteId", options == null ? null : options.siteId())
                        .query("redirect", options == null ? null : options.redirect())
                        .query("from", options == null ? null : options.from()),
                new TypeReference<>() {
                }, handler);
    }

    /// Finish a login at an identity provider
    ///
    /// `GET /_api/auth/{strategyId}/callback`
    ///
    /// Where the provider sends the browser back. The answer is only accepted if it matches the flow this session started — same strategy, same `state`, and within the time a login takes — after which the module turns the code into an account and the session is established. Ends in a redirect either way: to where the login was heading, or to the login screen carrying an error code.
    ///
    /// This is the URL an administrator registers with the provider; it is shown on the strategy's own page in the admin area.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Response> getAuthCallback(
            UUID strategyId,
            ResponseHandler<Response> handler) {
        return client.call(ApiRequest.of("GET", "/_api/auth/{strategyId}/callback")
                        .path("strategyId", strategyId),
                new TypeReference<>() {
                }, handler);
    }

    /// Finish a login at an identity provider that answers with a form POST
    ///
    /// `POST /_api/auth/{strategyId}/callback`
    ///
    /// The same callback, for a provider whose answer does not fit on a query string. SAML's assertion arrives this way: as a form the identity provider has the browser submit here, with the flow echoed back in `RelayState`.
    ///
    /// Same URL as the GET binding, so an administrator registers one address whichever protocol the strategy speaks.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<Response> postAuthCallback(
            UUID strategyId,
            PostAuthCallbackRequest body,
            ResponseHandler<Response> handler) {
        return client.call(ApiRequest.of("POST", "/_api/auth/{strategyId}/callback")
                        .path("strategyId", strategyId)
                        .form(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Service provider metadata for a strategy
    ///
    /// `GET /_api/auth/{strategyId}/metadata`
    ///
    /// The XML description of this wiki as a service provider — its entity ID, where assertions are to be posted, and the certificate it signs requests with — for a protocol whose setup is an exchange of metadata documents rather than of pasted values. SAML strategies offer one; nothing else does, and asking another strategy for it answers 404.
    ///
    /// Public, because it is what is handed to an identity provider, and it contains no secret: a certificate is the public half of a key pair.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<String> getAuthMetadata(
            UUID strategyId,
            ResponseHandler<String> handler) {
        return client.call(ApiRequest.of("GET", "/_api/auth/{strategyId}/metadata")
                        .path("strategyId", strategyId),
                new TypeReference<>() {
                }, handler);
    }

    /// Logout
    ///
    /// `POST /_api/sites/{siteId}/auth/logout`
    ///
    /// Destroys the current session and answers with where to send the user next: the logout URL of the strategy they signed in with, if its module has one — which is how an identity provider's own session is ended as well — otherwise the first of the user's groups that sets a logout redirect, otherwise the site's own setting, otherwise the site root. A request that was not logged in gets the same answer rather than an error, so that a client acting on a session the server has already forgotten still ends up somewhere sensible.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAuthLogoutResponse> postAuthLogout(
            UUID siteId,
            ResponseHandler<PostAuthLogoutResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/auth/logout")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the instance-wide authentication settings
    ///
    /// `GET /_api/authentication/config`
    ///
    /// The settings that apply to every site: whether passkeys may be used and which domain they are bound to, whether a user may edit their own profile, whether users may create personal access tokens, and whether a first sign-in through an identity provider clears the other credentials of an account that already existed. The strategies a site offers are part of that site’s own configuration.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuthConfig> getAuthenticationConfig(
            ResponseHandler<AuthConfig> handler) {
        return client.call(ApiRequest.of("GET", "/_api/authentication/config"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the instance-wide authentication settings
    ///
    /// `PUT /_api/authentication/config`
    ///
    /// Accepts any subset of the fields, and applies at once on every instance — nothing here is read at boot. Turning passkeys off leaves the registered ones in place: they cannot be used while it is off, and work again as soon as it is back on.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutAuthenticationConfigResponse> putAuthenticationConfig(
            AuthConfig body,
            ResponseHandler<PutAuthenticationConfigResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/authentication/config")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List the authentication modules available on this server
    ///
    /// `GET /_api/authentication/modules`
    ///
    /// Read from `modules/authentication` at startup, so installing a module means dropping it on disk and restarting. Modules that declare themselves unavailable are not listed.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<AuthModule>> getAuthenticationModules(
            ResponseHandler<List<AuthModule>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/authentication/modules"),
                new TypeReference<>() {
                }, handler);
    }

    /// List the configured authentication strategies
    ///
    /// `GET /_api/authentication/strategies`
    ///
    /// Instance-wide, i.e. every strategy regardless of which sites offer it. Which of them a given site shows on its login screen, and in what order, is part of that site’s configuration. A configuration value belonging to a prop marked `sensitive` is write-only and comes back masked, never as the stored secret.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<AuthStrategy>> getAuthenticationStrategies(
            ResponseHandler<List<AuthStrategy>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/authentication/strategies"),
                new TypeReference<>() {
                }, handler);
    }

    /// Configure a new authentication strategy
    ///
    /// `POST /_api/authentication/strategies`
    ///
    /// A module can be configured more than once, so that two instances of the same provider can coexist. A new strategy is not offered by any site until that site adds it to its login screen.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostAuthenticationStrategiesResponse> postAuthenticationStrategies(
            PostAuthenticationStrategiesRequest body,
            ResponseHandler<PostAuthenticationStrategiesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/authentication/strategies")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a single configured authentication strategy
    ///
    /// `GET /_api/authentication/strategies/{strategyId}`
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuthStrategy> getAuthenticationStrategiesByStrategyId(
            UUID strategyId,
            ResponseHandler<AuthStrategy> handler) {
        return client.call(ApiRequest.of("GET", "/_api/authentication/strategies/{strategyId}")
                        .path("strategyId", strategyId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update an authentication strategy
    ///
    /// `PUT /_api/authentication/strategies/{strategyId}`
    ///
    /// Accepts any subset of the fields, except `module`, which is fixed once a strategy exists. The strategies are reloaded on success, so a configuration change applies to the next login rather than after a restart.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutAuthenticationStrategiesByStrategyIdResponse> putAuthenticationStrategiesByStrategyId(
            UUID strategyId,
            AuthStrategyInput body,
            ResponseHandler<PutAuthenticationStrategiesByStrategyIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/authentication/strategies/{strategyId}")
                        .path("strategyId", strategyId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete an authentication strategy
    ///
    /// `DELETE /_api/authentication/strategies/{strategyId}`
    ///
    /// Also removes it from every site’s login screen. The built-in local strategy cannot be deleted: every account stores its password under that strategy ID, so removing it would leave no way in.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteAuthenticationStrategiesByStrategyId(
            UUID strategyId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/authentication/strategies/{strategyId}")
                        .path("strategyId", strategyId),
                new TypeReference<>() {
                }, handler);
    }

    public record GetAuthStrategiesResponseItem(
            UUID id,
            Long order,
            Boolean isVisible,
            ActiveStrategy activeStrategy
    ) {

        /// @param allowForgotPassword Whether this strategy offers a password reset from the login screen. False for a strategy whose module has no such setting.
        public record ActiveStrategy(
                String displayName,
                Boolean registration,
                Boolean allowForgotPassword,
                Strategy strategy
        ) {

            public record Strategy(
                    String key,
                    String title,
                    String icon,
                    String color,
                    Boolean useForm,
                    String usernameType
            ) {
            }
        }
    }

    /// @param strategyId Required.
    public record PutAuthLoginRequest(
            UUID strategyId,
            String username,
            String password
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private String username;
            private String password;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public Builder username(String username) {
                this.username = username;
                return this;
            }

            public Builder password(String password) {
                this.password = password;
                return this;
            }

            public PutAuthLoginRequest build() {
                return new PutAuthLoginRequest(strategyId, username, password);
            }
        }
    }

    /// @param strategyId Required.
    /// @param continuationToken Required.
    /// @param newPassword Required.
    public record PutAuthChangePasswordRequest(
            UUID strategyId,
            String continuationToken,
            String newPassword
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private String continuationToken;
            private String newPassword;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public Builder continuationToken(String continuationToken) {
                this.continuationToken = continuationToken;
                return this;
            }

            public Builder newPassword(String newPassword) {
                this.newPassword = newPassword;
                return this;
            }

            public PutAuthChangePasswordRequest build() {
                return new PutAuthChangePasswordRequest(strategyId, continuationToken, newPassword);
            }
        }
    }

    /// @param strategyId Required.
    /// @param name Required.
    /// @param email Required.
    /// @param password Required.
    /// @param locale The language the wiki was being read in while this form was filled. Kept as the new account’s own language preference and used for the mail that follows. Omitted, or naming a locale this wiki has not installed, the site’s own language is used.
    public record PostAuthRegisterRequest(
            UUID strategyId,
            String name,
            String email,
            String password,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private String name;
            private String email;
            private String password;
            private String locale;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder email(String email) {
                this.email = email;
                return this;
            }

            public Builder password(String password) {
                this.password = password;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public PostAuthRegisterRequest build() {
                return new PostAuthRegisterRequest(strategyId, name, email, password, locale);
            }
        }
    }

    /// @param token Required.
    public record PostAuthVerifyEmailRequest(
            String token
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String token;

            public Builder token(String token) {
                this.token = token;
                return this;
            }

            public PostAuthVerifyEmailRequest build() {
                return new PostAuthVerifyEmailRequest(token);
            }
        }
    }

    /// The address was confirmed
    public record PostAuthVerifyEmailResponse(
            Boolean ok
    ) {
    }

    /// @param strategyId Required.
    /// @param email Required.
    /// @param locale The language the wiki was being read in while this form was filled, used for the mail when the account has no language of its own. Omitted, or naming a locale this wiki has not installed, the site’s own language is used.
    public record PostAuthForgotPasswordRequest(
            UUID strategyId,
            String email,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private String email;
            private String locale;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public Builder email(String email) {
                this.email = email;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public PostAuthForgotPasswordRequest build() {
                return new PostAuthForgotPasswordRequest(strategyId, email, locale);
            }
        }
    }

    /// The request was accepted
    public record PostAuthForgotPasswordResponse(
            Boolean ok
    ) {
    }

    /// @param token Required.
    /// @param newPassword Required.
    public record PostAuthResetPasswordRequest(
            String token,
            String newPassword
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String token;
            private String newPassword;

            public Builder token(String token) {
                this.token = token;
                return this;
            }

            public Builder newPassword(String newPassword) {
                this.newPassword = newPassword;
                return this;
            }

            public PostAuthResetPasswordRequest build() {
                return new PostAuthResetPasswordRequest(token, newPassword);
            }
        }
    }

    /// The password was changed
    public record PostAuthResetPasswordResponse(
            Boolean ok
    ) {
    }

    /// @param strategyId Required.
    /// @param continuationToken Required.
    /// @param securityCode Required. The six digits shown by the authenticator app.
    /// @param setup True when answering a `setupTfa` login, i.e. the code confirms a secret that was just generated.
    public record PutAuthTfaRequest(
            UUID strategyId,
            String continuationToken,
            String securityCode,
            Boolean setup
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private String continuationToken;
            private String securityCode;
            private Boolean setup;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public Builder continuationToken(String continuationToken) {
                this.continuationToken = continuationToken;
                return this;
            }

            public Builder securityCode(String securityCode) {
                this.securityCode = securityCode;
                return this;
            }

            public Builder setup(Boolean setup) {
                this.setup = setup;
                return this;
            }

            public PutAuthTfaRequest build() {
                return new PutAuthTfaRequest(strategyId, continuationToken, securityCode, setup);
            }
        }
    }

    /// Passkey challenge generated
    ///
    /// @param authOptions A WebAuthn `PublicKeyCredentialRequestOptions`, JSON-encoded.
    public record PostAuthPasskeyChallengeResponse(
            Boolean ok,
            Map<String, Object> authOptions
    ) {
    }

    /// @param authResponse Required. The browser's WebAuthn authentication response, JSON-encoded.
    public record PutAuthPasskeyLoginRequest(
            Map<String, Object> authResponse
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Map<String, Object> authResponse;

            public Builder authResponse(Map<String, Object> authResponse) {
                this.authResponse = authResponse;
                return this;
            }

            public PutAuthPasskeyLoginRequest build() {
                return new PutAuthPasskeyLoginRequest(authResponse);
            }
        }
    }

    /// @param redirect The page the user was on their way to, sent back to once they are logged in in place of the login redirect settings of their groups and the site. A path on this wiki; anything else is ignored.
    /// @param from The page the user chose to log in from, sent back to once they are logged in only when the login redirect settings of their groups and the site leave it at the home page. A path on this wiki; anything else is ignored.
    public record GetAuthAuthorizeOptions(
            UUID siteId,
            String redirect,
            String from
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID siteId;
            private String redirect;
            private String from;

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public Builder redirect(String redirect) {
                this.redirect = redirect;
                return this;
            }

            public Builder from(String from) {
                this.from = from;
                return this;
            }

            public GetAuthAuthorizeOptions build() {
                return new GetAuthAuthorizeOptions(siteId, redirect, from);
            }
        }
    }

    /// @param SAMLResponse The base64-encoded SAML response, as the identity provider posted it.
    /// @param RelayState The flow identifier this login was started with, echoed back.
    public record PostAuthCallbackRequest(
            @JsonProperty("SAMLResponse") String SAMLResponse,
            @JsonProperty("RelayState") String RelayState
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String SAMLResponse;
            private String RelayState;

            public Builder SAMLResponse(String SAMLResponse) {
                this.SAMLResponse = SAMLResponse;
                return this;
            }

            public Builder RelayState(String RelayState) {
                this.RelayState = RelayState;
                return this;
            }

            public PostAuthCallbackRequest build() {
                return new PostAuthCallbackRequest(SAMLResponse, RelayState);
            }
        }
    }

    /// Logged out successfully
    ///
    /// @param redirect A path within this wiki, or an absolute URL if one is configured.
    public record PostAuthLogoutResponse(
            Boolean ok,
            String redirect
    ) {
    }

    /// Authentication configuration updated successfully
    public record PutAuthenticationConfigResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param module Required. Only on create, and only a module that exists on disk. Cannot be changed after.
    /// @param displayName Defaults to the module title on create.
    /// @param registration Whether an account is created for somebody who has none yet. For the providers that sign users in elsewhere (OpenID Connect, Google, GitHub) that happens on the way through a first successful sign-in; for the local module it is what puts the registration form on the login screen.
    /// @param allowedEmailRegex Must be a valid regular expression. Limits which addresses an account may be created for, and applies where registration does — a pattern that will not compile allows nobody.
    /// @param autoEnrollGroups Groups a self-registered user joins, whether they registered on the login screen or arrived through a provider. The guests group is refused.
    /// @param config Values for the module props. Validated against what the module declares: an unknown key is dropped, a wrong type is refused, and a read-only prop keeps its stored value. A sensitive prop sent back as the mask it was read as keeps its stored value too; send a new value to replace the secret, or an empty string to remove it. On create there is nothing to keep, so the mask leaves the prop unset.
    public record PostAuthenticationStrategiesRequest(
            String module,
            String displayName,
            Boolean isEnabled,
            Boolean registration,
            String allowedEmailRegex,
            List<UUID> autoEnrollGroups,
            Map<String, Object> config
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String module;
            private String displayName;
            private Boolean isEnabled;
            private Boolean registration;
            private String allowedEmailRegex;
            private List<UUID> autoEnrollGroups;
            private Map<String, Object> config;

            public Builder module(String module) {
                this.module = module;
                return this;
            }

            public Builder displayName(String displayName) {
                this.displayName = displayName;
                return this;
            }

            public Builder isEnabled(Boolean isEnabled) {
                this.isEnabled = isEnabled;
                return this;
            }

            public Builder registration(Boolean registration) {
                this.registration = registration;
                return this;
            }

            public Builder allowedEmailRegex(String allowedEmailRegex) {
                this.allowedEmailRegex = allowedEmailRegex;
                return this;
            }

            public Builder autoEnrollGroups(List<UUID> autoEnrollGroups) {
                this.autoEnrollGroups = autoEnrollGroups;
                return this;
            }

            public Builder config(Map<String, Object> config) {
                this.config = config;
                return this;
            }

            public PostAuthenticationStrategiesRequest build() {
                return new PostAuthenticationStrategiesRequest(module, displayName, isEnabled, registration, allowedEmailRegex, autoEnrollGroups, config);
            }
        }
    }

    /// Strategy created successfully
    public record PostAuthenticationStrategiesResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }

    /// Strategy updated successfully
    public record PutAuthenticationStrategiesByStrategyIdResponse(
            Boolean ok,
            String message
    ) {
    }
}
