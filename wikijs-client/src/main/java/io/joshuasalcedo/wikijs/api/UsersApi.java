// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.Passkey;
import io.joshuasalcedo.wikijs.api.model.PublicUserProfile;
import io.joshuasalcedo.wikijs.api.model.User;
import io.joshuasalcedo.wikijs.api.model.UserCore;
import io.joshuasalcedo.wikijs.api.model.UserDefaults;
import io.joshuasalcedo.wikijs.api.model.UserLookup;
import io.joshuasalcedo.wikijs.api.model.UserProfile;
import io.joshuasalcedo.wikijs.api.model.UserProfileUpdate;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;

public final class UsersApi {

    private final WikiJsClient client;

    UsersApi(WikiJsClient client) {
        this.client = client;
    }

    /// List all users
    ///
    /// `GET /_api/users`
    ///
    /// **Required Permissions:** `read:users` or `manage:users` or `manage:system`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetUsersResponse> getUsers(
            GetUsersOptions options,
            ResponseHandler<GetUsersResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users")
                        .query("filter", options == null ? null : options.filter())
                        .query("assignableToGroupId", options == null ? null : options.assignableToGroupId())
                        .query("excludeSystem", options == null ? null : options.excludeSystem())
                        .query("page", options == null ? null : options.page())
                        .query("limit", options == null ? null : options.limit()),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a new user
    ///
    /// `POST /_api/users`
    ///
    /// Creates a user authenticated against the local strategy. With `sendWelcomeEmail` the new address is told the account exists and where to sign in — the account is created either way, so a mail that could not be sent is reported in the reply rather than failing the request.
    ///
    /// **Required Permissions:** `write:users` or `manage:users` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostUsersResponse> postUsers(
            PostUsersRequest body,
            ResponseHandler<PostUsersResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/users")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Find users by name, for a picker
    ///
    /// `GET /_api/users/lookup`
    ///
    /// Users whose display name contains the query, or whose handle starts with it — each with its id, name, handle and whether it has an avatar, and nothing else about the account. Never matched on the email, which this does not reveal.
    ///
    /// Disabled accounts and the guest account are never listed. `list:users` is the permission for exactly this, and the user permissions above it also answer it.
    ///
    /// **Required Permissions:** `list:users` or `read:users` or `write:users` or `manage:users` or `manage:system`
    ///
    /// @param query Optional, may be null.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<UserLookup>> getUsersLookup(
            String query,
            Long limit,
            ResponseHandler<List<UserLookup>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/lookup")
                        .query("query", query)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// List the most recent logins
    ///
    /// `GET /_api/users/recent-logins`
    ///
    /// Who signed in last, most recent first. Accounts that have never logged in are left out rather than trailing the list, as are system accounts — nothing signs in as the guest.
    ///
    /// **Required Permissions:** `access:admin` or `manage:system`
    ///
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetUsersRecentLoginsResponseItem>> getUsersRecentLogins(
            Long limit,
            ResponseHandler<List<GetUsersRecentLoginsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/recent-logins")
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// List the newest users
    ///
    /// `GET /_api/users/newest`
    ///
    /// The most recently created accounts, newest first. System accounts are left out — they come with the installation.
    ///
    /// **Required Permissions:** `access:admin` or `manage:system`
    ///
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetUsersNewestResponseItem>> getUsersNewest(
            Long limit,
            ResponseHandler<List<GetUsersNewestResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/newest")
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// Get currently logged in user info
    ///
    /// `GET /_api/users/whoami`
    ///
    /// Includes the group-wide permissions of the session, which is what the interface hides its own controls by. Permissions ON A PAGE are a different question, answered by `pages/userPermissions`.
    ///
    /// The app itself gets this from `bootstrap` on load, together with the site and the flags; this endpoint is what asks again once a login or a logout has changed the answer.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<JsonNode> getUsersWhoami(
            ResponseHandler<JsonNode> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/whoami"),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the logged in user's own profile
    ///
    /// `GET /_api/users/profile`
    ///
    /// Returns the profile of the user the session belongs to, with the `meta` / `prefs` blobs flattened into plain fields.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<UserProfile> getUsersProfile(
            ResponseHandler<UserProfile> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/profile"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the logged in user's own profile
    ///
    /// `PUT /_api/users/profile`
    ///
    /// Updates any subset of the profile fields; omitted ones are left unchanged. The name, handle, location, job title and pronouns require profile editing to be enabled on this wiki (Administration → Authentication) and are refused otherwise; the language, time zone, date and time formats, appearance and accessibility settings are the user’s own and are always accepted. The email cannot be changed here, and neither can any field an administrator owns.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersProfileResponse> putUsersProfile(
            UserProfileUpdate body,
            ResponseHandler<PutUsersProfileResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/profile")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Replace the logged in user's own avatar
    ///
    /// `PUT /_api/users/profile/avatar`
    ///
    /// The body is the raw image, not a multipart form — send the file itself with its `Content-Type`. At most 2 MB, and it must really be one of the accepted formats: the bytes are checked, not the declared type. Resized to a 180x180 JPEG when the Sharp extension is installed, otherwise stored as uploaded. Requires profile editing to be enabled on this wiki (Administration → Authentication).
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersProfileAvatarResponse> putUsersProfileAvatar(
            Upload upload,
            ResponseHandler<PutUsersProfileAvatarResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/profile/avatar")
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// Remove the logged in user's own avatar
    ///
    /// `DELETE /_api/users/profile/avatar`
    ///
    /// Leaves the user to be rendered as a placeholder again. Succeeds even if there was no avatar to remove. Requires profile editing to be enabled on this wiki (Administration → Authentication).
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteUsersProfileAvatarResponse> deleteUsersProfileAvatar(
            ResponseHandler<DeleteUsersProfileAvatarResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/users/profile/avatar"),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the groups the logged in user belongs to
    ///
    /// `GET /_api/users/profile/groups`
    ///
    /// Only the identity of each group. Reading what a group grants requires `read:groups`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetUsersProfileGroupsResponseItem>> getUsersProfileGroups(
            ResponseHandler<List<GetUsersProfileGroupsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/profile/groups"),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the logged in user's settings for one editor
    ///
    /// `GET /_api/users/profile/editor-settings/{editor}`
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param editor Editor key, e.g. `markdown`
    /// @param handler handler for this request, may be null
    public CompletableFuture<Map<String, Object>> getUsersProfileEditorSettingsByEditor(
            String editor,
            ResponseHandler<Map<String, Object>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/profile/editor-settings/{editor}")
                        .path("editor", editor),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the logged in user's settings for one editor
    ///
    /// `PUT /_api/users/profile/editor-settings/{editor}`
    ///
    /// Replaces the settings for this editor. Other editors' settings, and every other preference, are left alone.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param editor Editor key, e.g. `markdown`
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersProfileEditorSettingsByEditorResponse> putUsersProfileEditorSettingsByEditor(
            String editor,
            Map<String, Object> body,
            ResponseHandler<PutUsersProfileEditorSettingsByEditorResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/profile/editor-settings/{editor}")
                        .path("editor", editor)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the logged in user's authentication methods
    ///
    /// `GET /_api/users/profile/auth`
    ///
    /// The providers the account can be signed in with, plus its registered passkeys. Secrets are never included: each provider reports only whether a password is set, whether 2FA is active, and whether the user is allowed to turn it off.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetUsersProfileAuthResponse> getUsersProfileAuth(
            ResponseHandler<GetUsersProfileAuthResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/profile/auth"),
                new TypeReference<>() {
                }, handler);
    }

    /// Change the logged in user's own password
    ///
    /// `PUT /_api/users/profile/password`
    ///
    /// The current password has to be given, and is what authorizes the change. Only a provider that stores the password on this instance can be changed here, and only while its `allowPasswordChange` setting is on. Also clears any pending forced password change.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersProfilePasswordResponse> putUsersProfilePassword(
            PutUsersProfilePasswordRequest body,
            ResponseHandler<PutUsersProfilePasswordResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/profile/password")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Turn password login on or off for the logged in user's own account
    ///
    /// `PUT /_api/users/profile/password-login`
    ///
    /// The same restriction an administrator can apply from the admin area. Turning it off is refused unless the account has another way in — a registered passkey or another linked provider — so that a user cannot lock themselves out. The password itself is kept, so turning it back on restores it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersProfilePasswordLoginResponse> putUsersProfilePasswordLogin(
            PutUsersProfilePasswordLoginRequest body,
            ResponseHandler<PutUsersProfilePasswordLoginResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/profile/password-login")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Start setting up 2FA on the logged in user's account
    ///
    /// `POST /_api/users/profile/tfa`
    ///
    /// Generates a secret and returns the QR code to scan. The secret does nothing until a code produced by it is submitted to `PUT /users/profile/tfa` with the continuation token returned here. Starting again replaces a secret that was never activated.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostUsersProfileTfaResponse> postUsersProfileTfa(
            PostUsersProfileTfaRequest body,
            ResponseHandler<PostUsersProfileTfaResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/users/profile/tfa")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Activate the 2FA secret the logged in user just set up
    ///
    /// `PUT /_api/users/profile/tfa`
    ///
    /// Checks a code from the user’s authenticator against the secret generated by `POST /users/profile/tfa`, and activates it. A wrong code can be retried a handful of times before the continuation token is discarded and the setup has to be started again.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersProfileTfaResponse> putUsersProfileTfa(
            PutUsersProfileTfaRequest body,
            ResponseHandler<PutUsersProfileTfaResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/profile/tfa")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Turn 2FA off on the logged in user's account
    ///
    /// `DELETE /_api/users/profile/tfa/{strategyId}`
    ///
    /// Forgets the secret, so setting 2FA up again starts from a new one. Refused when the account is flagged for 2FA or the strategy enforces it — the next login would only ask for it again.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteUsersProfileTfaByStrategyId(
            UUID strategyId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/users/profile/tfa/{strategyId}")
                        .path("strategyId", strategyId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the options for registering a new passkey
    ///
    /// `POST /_api/users/profile/passkeys/challenge`
    ///
    /// Pass the result to the browser's WebAuthn API, then send what the authenticator produces to `POST /users/profile/passkeys`. The credential is bound to the hostname of this request, so a passkey registered on one site of a multi-site instance does not work on another.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostUsersProfilePasskeysChallengeResponse> postUsersProfilePasskeysChallenge(
            ResponseHandler<PostUsersProfilePasskeysChallengeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/users/profile/passkeys/challenge"),
                new TypeReference<>() {
                }, handler);
    }

    /// Register the passkey an authenticator just created
    ///
    /// `POST /_api/users/profile/passkeys`
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostUsersProfilePasskeysResponse> postUsersProfilePasskeys(
            PostUsersProfilePasskeysRequest body,
            ResponseHandler<PostUsersProfilePasskeysResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/users/profile/passkeys")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Remove one of the logged in user’s passkeys
    ///
    /// `DELETE /_api/users/profile/passkeys/{passkeyId}`
    ///
    /// Only this instance forgets it — the credential itself lives on the user’s device and has to be deleted there too.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param passkeyId The credential ID, as listed by `GET /users/profile/auth`.
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteUsersProfilePasskeysByPasskeyId(
            String passkeyId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/users/profile/passkeys/{passkeyId}")
                        .path("passkeyId", passkeyId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the defaults applied to new users
    ///
    /// `GET /_api/users/defaults`
    ///
    /// **Required Permissions:** `read:users` or `manage:users` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<UserDefaults> getUsersDefaults(
            ResponseHandler<UserDefaults> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/defaults"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the defaults applied to new users
    ///
    /// `PUT /_api/users/defaults`
    ///
    /// These are instance-wide, not per-site. Existing users keep their own preferences.
    ///
    /// **Required Permissions:** `manage:users` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersDefaultsResponse> putUsersDefaults(
            UserDefaults body,
            ResponseHandler<PutUsersDefaultsResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/defaults")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a user public profile
    ///
    /// `GET /_api/users/{userId}/profile`
    ///
    /// What a user chose to say about themselves, plus when they were last here. Answers 404 for a system account — the guest an anonymous reader is, and the account content nobody authored is attributed to, are not people and have no profile.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PublicUserProfile> getUsersByUserIdProfile(
            UUID userId,
            ResponseHandler<PublicUserProfile> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/{userId}/profile")
                        .path("userId", userId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get user info
    ///
    /// `GET /_api/users/{userId}`
    ///
    /// Returns the user with its group membership and linked authentication providers.
    ///
    /// **Required Permissions:** `read:users` or `manage:users` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<User> getUsersByUserId(
            UUID userId,
            ResponseHandler<User> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/{userId}")
                        .path("userId", userId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a user
    ///
    /// `PUT /_api/users/{userId}`
    ///
    /// Updates any subset of the user fields. Omitted fields are left unchanged. Passing `groups` replaces the group membership entirely — except for system users (the guest account), whose membership is fixed.
    ///
    /// **Required Permissions:** `manage:users` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersByUserIdResponse> putUsersByUserId(
            UUID userId,
            PutUsersByUserIdRequest body,
            ResponseHandler<PutUsersByUserIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/{userId}")
                        .path("userId", userId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a user
    ///
    /// `DELETE /_api/users/{userId}`
    ///
    /// System users cannot be deleted, nor the account the caller is signed in as, nor the last user of the root administrators group. A user who has authored pages or assets cannot be deleted either — deactivate them, or reassign what they own.
    ///
    /// **Required Permissions:** `manage:users` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteUsersByUserId(
            UUID userId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/users/{userId}")
                        .path("userId", userId),
                new TypeReference<>() {
                }, handler);
    }

    /// Set a user's password
    ///
    /// `PUT /_api/users/{userId}/password`
    ///
    /// Replaces the local-strategy password. Other linked providers are untouched.
    ///
    /// **Required Permissions:** `manage:users` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersPasswordResponse> putUsersPassword(
            UUID userId,
            PutUsersPasswordRequest body,
            ResponseHandler<PutUsersPasswordResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/{userId}/password")
                        .path("userId", userId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Reset a user's 2FA
    ///
    /// `DELETE /_api/users/{userId}/tfa`
    ///
    /// Forgets the 2FA secret under every authentication strategy, so the enrolled authenticator no longer works. Where 2FA is required — by the account, a group or the strategy — the next login asks the user to set it up again; otherwise they sign in without it. Sessions are not ended.
    ///
    /// **Required Permissions:** `manage:users` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteUsersTfaResponse> deleteUsersTfa(
            UUID userId,
            ResponseHandler<DeleteUsersTfaResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/users/{userId}/tfa")
                        .path("userId", userId),
                new TypeReference<>() {
                }, handler);
    }

    /// Send a welcome email to a user
    ///
    /// `POST /_api/users/{userId}/send-welcome-email`
    ///
    /// Tells the account's address that it exists and where to sign in. Carries no password and no confirmation link: an account an administrator created is verified already.
    ///
    /// **Required Permissions:** `manage:users` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostUsersSendWelcomeEmailResponse> postUsersSendWelcomeEmail(
            UUID userId,
            PostUsersSendWelcomeEmailRequest body,
            ResponseHandler<PostUsersSendWelcomeEmailResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/users/{userId}/send-welcome-email")
                        .path("userId", userId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// @param filter Matched against the user name and email, case-insensitively.
    /// @param assignableToGroupId Keep only the users that may be assigned to this group, i.e. omit its current members and any system user. Intended for pickers offering users to assign.
    /// @param excludeSystem Omit system users (the guest account). Intended for pickers choosing an account to act as, which a system user cannot be.
    public record GetUsersOptions(
            String filter,
            UUID assignableToGroupId,
            Boolean excludeSystem,
            Long page,
            Long limit
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String filter;
            private UUID assignableToGroupId;
            private Boolean excludeSystem;
            private Long page;
            private Long limit;

            public Builder filter(String filter) {
                this.filter = filter;
                return this;
            }

            public Builder assignableToGroupId(UUID assignableToGroupId) {
                this.assignableToGroupId = assignableToGroupId;
                return this;
            }

            public Builder excludeSystem(Boolean excludeSystem) {
                this.excludeSystem = excludeSystem;
                return this;
            }

            public Builder page(Long page) {
                this.page = page;
                return this;
            }

            public Builder limit(Long limit) {
                this.limit = limit;
                return this;
            }

            public GetUsersOptions build() {
                return new GetUsersOptions(filter, assignableToGroupId, excludeSystem, page, limit);
            }
        }
    }

    /// List of Users
    public record GetUsersResponse(
            Long page,
            Long limit,
            Long total,
            List<UserCore> users
    ) {
    }

    /// @param name Required.
    /// @param email Required.
    /// @param password Required.
    public record PostUsersRequest(
            String name,
            String email,
            String password,
            List<UUID> groups,
            Boolean mustChangePassword,
            Boolean sendWelcomeEmail,
            UUID sendWelcomeEmailFromSiteId
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String name;
            private String email;
            private String password;
            private List<UUID> groups;
            private Boolean mustChangePassword;
            private Boolean sendWelcomeEmail;
            private UUID sendWelcomeEmailFromSiteId;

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

            public Builder groups(List<UUID> groups) {
                this.groups = groups;
                return this;
            }

            public Builder mustChangePassword(Boolean mustChangePassword) {
                this.mustChangePassword = mustChangePassword;
                return this;
            }

            public Builder sendWelcomeEmail(Boolean sendWelcomeEmail) {
                this.sendWelcomeEmail = sendWelcomeEmail;
                return this;
            }

            public Builder sendWelcomeEmailFromSiteId(UUID sendWelcomeEmailFromSiteId) {
                this.sendWelcomeEmailFromSiteId = sendWelcomeEmailFromSiteId;
                return this;
            }

            public PostUsersRequest build() {
                return new PostUsersRequest(name, email, password, groups, mustChangePassword, sendWelcomeEmail, sendWelcomeEmailFromSiteId);
            }
        }
    }

    /// User created successfully
    ///
    /// @param welcomeEmailError Only when `sendWelcomeEmail` was asked for and the mail server refused it — what it said. The account was still created.
    public record PostUsersResponse(
            Boolean ok,
            String message,
            UUID id,
            String welcomeEmailError
    ) {
    }

    /// @param lastLoginAt RFC 3339 Date Time
    public record GetUsersRecentLoginsResponseItem(
            UUID id,
            String name,
            String email,
            OffsetDateTime lastLoginAt
    ) {
    }

    /// @param createdAt RFC 3339 Date Time
    public record GetUsersNewestResponseItem(
            UUID id,
            String name,
            String email,
            OffsetDateTime createdAt
    ) {
    }

    /// Profile updated successfully
    public record PutUsersProfileResponse(
            Boolean ok,
            String message,
            UserProfile profile
    ) {
    }

    /// Avatar uploaded successfully
    public record PutUsersProfileAvatarResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Avatar cleared successfully
    public record DeleteUsersProfileAvatarResponse(
            Boolean ok,
            String message
    ) {
    }

    public record GetUsersProfileGroupsResponseItem(
            UUID id,
            String name
    ) {
    }

    /// Editor settings updated successfully
    public record PutUsersProfileEditorSettingsByEditorResponse(
            Boolean ok,
            Map<String, Object> config
    ) {
    }

    /// Authentication methods
    public record GetUsersProfileAuthResponse(
            List<AuthMethodsItem> authMethods,
            List<Passkey> passkeys
    ) {

        public record AuthMethodsItem(
                UUID authId,
                String authName,
                String strategyKey,
                String strategyIcon,
                Config config
        ) {

            /// @param isTfaRequired Either this user is flagged for 2FA or the strategy enforces it. Turning 2FA off is refused while this holds.
            /// @param isPasswordLoginEnabled False once password login has been turned off, by the user or by an administrator.
            /// @param canDisablePasswordLogin Whether the account has another way in — a passkey or another linked provider — and may therefore turn password login off.
            /// @param canChangePassword Whether this strategy lets a user change their own password here. False where an administrator has turned `allowPasswordChange` off, which does not stop a password change the wiki itself demands at sign-in.
            public record Config(
                    Boolean isPasswordSet,
                    Boolean isTfaSetup,
                    Boolean isTfaRequired,
                    Boolean isPasswordLoginEnabled,
                    Boolean canDisablePasswordLogin,
                    Boolean canChangePassword
            ) {
            }
        }
    }

    /// @param strategyId Required. The provider whose password is being changed.
    /// @param currentPassword Required.
    /// @param newPassword Required.
    public record PutUsersProfilePasswordRequest(
            UUID strategyId,
            String currentPassword,
            String newPassword
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private String currentPassword;
            private String newPassword;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public Builder currentPassword(String currentPassword) {
                this.currentPassword = currentPassword;
                return this;
            }

            public Builder newPassword(String newPassword) {
                this.newPassword = newPassword;
                return this;
            }

            public PutUsersProfilePasswordRequest build() {
                return new PutUsersProfilePasswordRequest(strategyId, currentPassword, newPassword);
            }
        }
    }

    /// Password changed successfully
    public record PutUsersProfilePasswordResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param strategyId Required. The provider to change, which has to be one that stores a password here.
    /// @param isEnabled Required.
    public record PutUsersProfilePasswordLoginRequest(
            UUID strategyId,
            Boolean isEnabled
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private Boolean isEnabled;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public Builder isEnabled(Boolean isEnabled) {
                this.isEnabled = isEnabled;
                return this;
            }

            public PutUsersProfilePasswordLoginRequest build() {
                return new PutUsersProfilePasswordLoginRequest(strategyId, isEnabled);
            }
        }
    }

    /// Password login setting updated successfully
    public record PutUsersProfilePasswordLoginResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param strategyId Required.
    public record PostUsersProfileTfaRequest(
            UUID strategyId
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;

            public Builder strategyId(UUID strategyId) {
                this.strategyId = strategyId;
                return this;
            }

            public PostUsersProfileTfaRequest build() {
                return new PostUsersProfileTfaRequest(strategyId);
            }
        }
    }

    /// 2FA setup started
    ///
    /// @param tfaQRImage The `otpauth://` URI as an SVG QR code, to be rendered as-is.
    /// @param tfaSecret The base32 secret the QR code encodes, for a user who would rather type it into an authenticator app than scan it. Returned only to the user setting 2FA up on their own account — here, and from the login flow that enforces it.
    public record PostUsersProfileTfaResponse(
            Boolean ok,
            String continuationToken,
            String tfaQRImage,
            String tfaSecret
    ) {
    }

    /// @param strategyId Required.
    /// @param continuationToken Required.
    /// @param securityCode Required. The six digits shown by the authenticator app.
    public record PutUsersProfileTfaRequest(
            UUID strategyId,
            String continuationToken,
            String securityCode
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID strategyId;
            private String continuationToken;
            private String securityCode;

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

            public PutUsersProfileTfaRequest build() {
                return new PutUsersProfileTfaRequest(strategyId, continuationToken, securityCode);
            }
        }
    }

    /// 2FA activated successfully
    public record PutUsersProfileTfaResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Registration options
    ///
    /// @param registrationOptions A WebAuthn `PublicKeyCredentialCreationOptions`, JSON-encoded.
    public record PostUsersProfilePasskeysChallengeResponse(
            Boolean ok,
            Map<String, Object> registrationOptions
    ) {
    }

    /// @param name Required. What to call it in the list, e.g. the device it lives on.
    /// @param registrationResponse Required. The browser's WebAuthn registration response, JSON-encoded.
    public record PostUsersProfilePasskeysRequest(
            String name,
            Map<String, Object> registrationResponse
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String name;
            private Map<String, Object> registrationResponse;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder registrationResponse(Map<String, Object> registrationResponse) {
                this.registrationResponse = registrationResponse;
                return this;
            }

            public PostUsersProfilePasskeysRequest build() {
                return new PostUsersProfilePasskeysRequest(name, registrationResponse);
            }
        }
    }

    /// Passkey registered successfully
    public record PostUsersProfilePasskeysResponse(
            Boolean ok,
            Passkey passkey
    ) {
    }

    /// User defaults updated successfully
    public record PutUsersDefaultsResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param handle The name the user is mentioned by in comments, without the `@`. Unique across the wiki, case-insensitively; an empty string takes it off. 409 if somebody else already has it.
    /// @param auth Local-strategy flags: `mustChangePwd`, `restrictLogin`, `tfaRequired`. Secrets cannot be set here — use the password endpoint.
    public record PutUsersByUserIdRequest(
            String name,
            String email,
            String handle,
            Boolean isActive,
            Boolean isVerified,
            Map<String, Object> meta,
            Map<String, Object> prefs,
            List<UUID> groups,
            Auth auth
    ) {

        /// Local-strategy flags: `mustChangePwd`, `restrictLogin`, `tfaRequired`. Secrets cannot be set here — use the password endpoint.
        public record Auth(
                Boolean mustChangePwd,
                Boolean restrictLogin,
                Boolean tfaRequired
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean mustChangePwd;
                private Boolean restrictLogin;
                private Boolean tfaRequired;

                public Builder mustChangePwd(Boolean mustChangePwd) {
                    this.mustChangePwd = mustChangePwd;
                    return this;
                }

                public Builder restrictLogin(Boolean restrictLogin) {
                    this.restrictLogin = restrictLogin;
                    return this;
                }

                public Builder tfaRequired(Boolean tfaRequired) {
                    this.tfaRequired = tfaRequired;
                    return this;
                }

                public Auth build() {
                    return new Auth(mustChangePwd, restrictLogin, tfaRequired);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String name;
            private String email;
            private String handle;
            private Boolean isActive;
            private Boolean isVerified;
            private Map<String, Object> meta;
            private Map<String, Object> prefs;
            private List<UUID> groups;
            private Auth auth;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder email(String email) {
                this.email = email;
                return this;
            }

            public Builder handle(String handle) {
                this.handle = handle;
                return this;
            }

            public Builder isActive(Boolean isActive) {
                this.isActive = isActive;
                return this;
            }

            public Builder isVerified(Boolean isVerified) {
                this.isVerified = isVerified;
                return this;
            }

            public Builder meta(Map<String, Object> meta) {
                this.meta = meta;
                return this;
            }

            public Builder prefs(Map<String, Object> prefs) {
                this.prefs = prefs;
                return this;
            }

            public Builder groups(List<UUID> groups) {
                this.groups = groups;
                return this;
            }

            public Builder auth(Auth auth) {
                this.auth = auth;
                return this;
            }

            public PutUsersByUserIdRequest build() {
                return new PutUsersByUserIdRequest(name, email, handle, isActive, isVerified, meta, prefs, groups, auth);
            }
        }
    }

    /// User updated successfully
    public record PutUsersByUserIdResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param newPassword Required.
    public record PutUsersPasswordRequest(
            String newPassword,
            Boolean mustChangePassword
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String newPassword;
            private Boolean mustChangePassword;

            public Builder newPassword(String newPassword) {
                this.newPassword = newPassword;
                return this;
            }

            public Builder mustChangePassword(Boolean mustChangePassword) {
                this.mustChangePassword = mustChangePassword;
                return this;
            }

            public PutUsersPasswordRequest build() {
                return new PutUsersPasswordRequest(newPassword, mustChangePassword);
            }
        }
    }

    /// Password updated successfully
    public record PutUsersPasswordResponse(
            Boolean ok,
            String message
    ) {
    }

    /// 2FA reset successfully
    public record DeleteUsersTfaResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param siteId Which site to welcome them to, i.e. whose name and address the mail carries. Defaults to the one this request was addressed to.
    public record PostUsersSendWelcomeEmailRequest(
            UUID siteId
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID siteId;

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public PostUsersSendWelcomeEmailRequest build() {
                return new PostUsersSendWelcomeEmailRequest(siteId);
            }
        }
    }

    /// The welcome email was accepted by the mail server
    public record PostUsersSendWelcomeEmailResponse(
            Boolean ok,
            String message
    ) {
    }
}
