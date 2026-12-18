// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.AuthConfig;
import io.joshuasalcedo.wikijs.api.model.CspSettings;
import io.joshuasalcedo.wikijs.api.model.Extension;
import io.joshuasalcedo.wikijs.api.model.FramingSettings;
import io.joshuasalcedo.wikijs.api.model.Locale;
import io.joshuasalcedo.wikijs.api.model.McpConfig;
import io.joshuasalcedo.wikijs.api.model.MetricsConfig;
import io.joshuasalcedo.wikijs.api.model.ScimConfig;
import io.joshuasalcedo.wikijs.api.model.ScimStatus;
import io.joshuasalcedo.wikijs.api.model.SecurityConfig;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.api.model.SystemFlags;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;

public final class SystemApi {

    private final WikiJsClient client;

    SystemApi(WikiJsClient client) {
        this.client = client;
    }

    /// Everything the app needs to start
    ///
    /// `GET /_api/bootstrap`
    ///
    /// The site for the hostname, the system flags, the instance-wide authentication settings and the current session — the same answers `sites/{hostname}`, `system/flags`, `authentication/config` and `users/whoami` give, in one request.
    ///
    /// The authentication settings are here rather than read from their own endpoint because that one is behind `manage:system`, while what they decide — whether a passkey may be signed in with, whether a profile may be edited — has to be known to whoever is looking, logged in or not.
    ///
    /// Carries the session, so it is never cached.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param hostname Optional, may be null. The host the browser is on. The request's own hostname when absent.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetBootstrapResponse> getBootstrap(
            String hostname,
            ResponseHandler<GetBootstrapResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/bootstrap")
                        .query("hostname", hostname),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the MCP server configuration
    ///
    /// `GET /_api/system/mcp`
    ///
    /// Whether the Model Context Protocol server at `/_mcp` is turned on, which groups of tools it offers, and its limits. Instance-wide: a token belongs to a user, and users are not per site.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<McpConfig> getSystemMcp(
            ResponseHandler<McpConfig> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/mcp"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the MCP server configuration
    ///
    /// `PUT /_api/system/mcp`
    ///
    /// Accepts any subset of the fields — `tools` too, any subset of its groups — and applies at once on every instance. Turning the endpoint on does not by itself let anybody in: a client also needs a personal access token holding the `mcp` scope, belonging to somebody who holds `use:mcp`.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemMcpResponse> putSystemMcp(
            McpConfig body,
            ResponseHandler<PutSystemMcpResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/mcp")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get what the MCP server depends on
    ///
    /// `GET /_api/system/mcp/status`
    ///
    /// The settings elsewhere that decide whether a token can be answered at all: the API switch (every bearer token is refused while it is off) and the personal access token switch. And whether the page renderer extension is installed, without which the tools that write a page answer that they are unavailable.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemMcpStatusResponse> getSystemMcpStatus(
            ResponseHandler<GetSystemMcpStatusResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/mcp/status"),
                new TypeReference<>() {
                }, handler);
    }

    /// List what AI assistants have written lately
    ///
    /// `GET /_api/system/mcp/contributions`
    ///
    /// The page versions made through the MCP server on every site in the last seven days, newest first, at most 50: which site, who the assistant acted for, what it did and why. `url` is the page's address on its site and `hostname` the host to reach it on (null for a site bound to the catch-all, which is whatever host the caller is already on). Read off page history, so it is the same on every instance. `manage:system`, as the rest of the MCP screen is: it names pages without asking each one's page rules.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetSystemMcpContributionsResponseItem>> getSystemMcpContributions(
            ResponseHandler<List<GetSystemMcpContributionsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/mcp/contributions"),
                new TypeReference<>() {
                }, handler);
    }

    /// List the OAuth clients that have registered
    ///
    /// `GET /_api/system/mcp/clients`
    ///
    /// The MCP clients that registered themselves to sign in through OAuth, with how many grants each holds: those holding a grant first, then newest first, at most 50. One no grant ever named is purged a day after it registered.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetSystemMcpClientsResponseItem>> getSystemMcpClients(
            ResponseHandler<List<GetSystemMcpClientsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/mcp/clients"),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete an OAuth client
    ///
    /// `DELETE /_api/system/mcp/clients/{clientId}`
    ///
    /// Removes the client, every grant made to it — whoever made them — and every code waiting to be exchanged. Its access tokens stop working on their next request.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<JsonNode> deleteSystemMcpClientsByClientId(
            UUID clientId,
            ResponseHandler<JsonNode> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/system/mcp/clients/{clientId}")
                        .path("clientId", clientId),
                new TypeReference<>() {
                }, handler);
    }

    /// System Info
    ///
    /// `GET /_api/system/info`
    ///
    /// **Required Permissions:** `access:admin` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemInfoResponse> getSystemInfo(
            ResponseHandler<GetSystemInfoResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/info"),
                new TypeReference<>() {
                }, handler);
    }

    /// System Flags
    ///
    /// `GET /_api/system/flags`
    ///
    /// Readable without authentication: the frontend needs `experimental` before anyone has logged in, to know which unfinished features to reveal. A flag must therefore never carry anything sensitive.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<SystemFlags> getSystemFlags(
            ResponseHandler<SystemFlags> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/flags"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the system flags
    ///
    /// `PUT /_api/system/flags`
    ///
    /// Accepts any subset of the flags. All of them take effect immediately, without a restart: `authDebug` and `sqlLog` write to the server log at info level, and `experimental` is picked up by the frontend on its next load.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemFlagsResponse> putSystemFlags(
            SystemFlags body,
            ResponseHandler<PutSystemFlagsResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/flags")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the security configuration
    ///
    /// `GET /_api/system/security`
    ///
    /// The referrer policy, HSTS, CORS and `uploadMaxFileSize` are applied when the HTTP server starts, so changing those takes effect on the next restart. The rest — the Content-Security-Policy and framing settings included — is read per request.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<SecurityConfig> getSystemSecurity(
            ResponseHandler<SecurityConfig> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/security"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the security configuration
    ///
    /// `PUT /_api/system/security`
    ///
    /// Accepts any subset of the fields. The referrer policy, HSTS, CORS and `uploadMaxFileSize` are read when the HTTP server starts and therefore apply after a restart; `csp`, `framing`, `trustProxy`, `forceAssetDownload`, the rate limit, `privateFetchAllowList`, the `storageAllow*` settings and the `webhookAllow*` settings are read per request and apply at once. `csp` and `framing` are each replaced whole.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemSecurityResponse> putSystemSecurity(
            SecurityConfig body,
            ResponseHandler<PutSystemSecurityResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/security")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Preview the Content-Security-Policy each site would send
    ///
    /// `POST /_api/system/security/csp-preview`
    ///
    /// Takes a policy and a framing setting that need not be saved, and answers with the headers each site's documents would carry, and what each of the site's features adds to the policy. Nothing is stored. The per-response nonce is shown as `'nonce-…'`.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemSecurityCspPreviewResponse> postSystemSecurityCspPreview(
            PostSystemSecurityCspPreviewRequest body,
            ResponseHandler<PostSystemSecurityCspPreviewResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/security/csp-preview")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List what browsers reported the Content-Security-Policy blocking
    ///
    /// `GET /_api/system/security/csp-reports`
    ///
    /// One entry per kind of violation — directive, what was blocked, and whether it was blocked or only reported — the most recently seen first. Posted by browsers to an endpoint anybody can reach, so an entry is what a browser said rather than proof of anything.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetSystemSecurityCspReportsResponseItem>> getSystemSecurityCspReports(
            ResponseHandler<List<GetSystemSecurityCspReportsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/security/csp-reports"),
                new TypeReference<>() {
                }, handler);
    }

    /// Forget every Content-Security-Policy violation report
    ///
    /// `DELETE /_api/system/security/csp-reports`
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteSystemSecurityCspReportsResponse> deleteSystemSecurityCspReports(
            ResponseHandler<DeleteSystemSecurityCspReportsResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/system/security/csp-reports"),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the search configuration
    ///
    /// `GET /_api/system/search`
    ///
    /// Search is postgres full-text. `availableDictionaries` lists the text search configurations this database has, which is what a locale may be mapped to.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemSearchResponse> getSystemSearch(
            ResponseHandler<GetSystemSearchResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/search"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the search configuration
    ///
    /// `PUT /_api/system/search`
    ///
    /// Every dictionary named in `dictOverrides` must exist in this database, otherwise indexing would fail later, long after the setting was accepted. Changing a mapping affects pages the next time they are indexed — rebuild the index to apply it to existing content.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemSearchResponse> putSystemSearch(
            PutSystemSearchRequest body,
            ResponseHandler<PutSystemSearchResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/search")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Rebuild the search index
    ///
    /// `POST /_api/system/search/rebuild`
    ///
    /// Queues a job that recomputes the search vector of every page from its stored content, using the dictionary mapping in force. Runs in the background: the response only says the job was queued.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemSearchRebuildResponse> postSystemSearchRebuild(
            ResponseHandler<PostSystemSearchRebuildResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/search/rebuild"),
                new TypeReference<>() {
                }, handler);
    }

    /// List optional extensions
    ///
    /// `GET /_api/system/extensions`
    ///
    /// Third-party tooling that unlocks extra functionality, with whether each one is present on this system. Detection runs per request, so installing a tool shows up without a restart.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<Extension>> getSystemExtensions(
            ResponseHandler<List<Extension>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/extensions"),
                new TypeReference<>() {
                }, handler);
    }

    /// Install or reinstall an extension
    ///
    /// `POST /_api/system/extensions/{extensionKey}/install`
    ///
    /// Only extensions flagged `isInstallable` can be installed from here — the npm packages, which are Sharp and Puppeteer. For Sharp this is mostly a repair: it already ships as an optional dependency, and refetching it replaces a prebuilt binary that is missing or does not match this OS and architecture. Puppeteer is not shipped at all, so this is a first install, and it fetches a Chromium build of a few hundred megabytes unless the server points at one it already has through `PUPPETEER_EXECUTABLE_PATH`. Git and Pandoc come from the operating system and answer 409 pointing at the documentation. Runs npm and can take minutes — allow the request a correspondingly long timeout.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemExtensionsInstallResponse> postSystemExtensionsInstall(
            String extensionKey,
            ResponseHandler<PostSystemExtensionsInstallResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/extensions/{extensionKey}/install")
                        .path("extensionKey", extensionKey),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the API state
    ///
    /// `GET /_api/system/api`
    ///
    /// Whether API keys are accepted. While this is off, every request presenting a key is rejected, no matter how valid the key is.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemApiResponse> getSystemApi(
            ResponseHandler<GetSystemApiResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/api"),
                new TypeReference<>() {
                }, handler);
    }

    /// Turn the API on or off
    ///
    /// `PUT /_api/system/api`
    ///
    /// Turning it off stops every API key from authenticating, without revoking any of them. Session-authenticated requests, i.e. the admin area itself, are unaffected.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemApiResponse> putSystemApi(
            PutSystemApiRequest body,
            ResponseHandler<PutSystemApiResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/api")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the metrics endpoint configuration
    ///
    /// `GET /_api/system/metrics`
    ///
    /// Whether the Prometheus metrics endpoint is turned on, the path it answers at, and who may scrape it without credentials.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<MetricsConfig> getSystemMetrics(
            ResponseHandler<MetricsConfig> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/metrics"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the metrics endpoint configuration
    ///
    /// `PUT /_api/system/metrics`
    ///
    /// Accepts any subset of the fields, and applies at once on every instance — nothing here is read at boot. While the endpoint is enabled it takes its path over from the page tree, so a wiki page at that path becomes unreachable until it is turned off again.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemMetricsResponse> putSystemMetrics(
            MetricsConfig body,
            ResponseHandler<PutSystemMetricsResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/metrics")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the SCIM provisioning configuration
    ///
    /// `GET /_api/system/scim`
    ///
    /// Whether the SCIM 2.0 endpoint at `/_scim/v2` is turned on, and how it behaves. Instance-wide: users and groups are not per site, so neither is provisioning.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<ScimConfig> getSystemScim(
            ResponseHandler<ScimConfig> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/scim"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the SCIM provisioning configuration
    ///
    /// `PUT /_api/system/scim`
    ///
    /// Accepts any subset of the fields, and applies at once on every instance — nothing here is read at boot. Turning the endpoint on does not by itself let anything in: a connector also needs an API key belonging to a group that holds `manage:scim`.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemScimResponse> putSystemScim(
            ScimConfig body,
            ResponseHandler<PutSystemScimResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/scim")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the SCIM provisioning status
    ///
    /// `GET /_api/system/scim/status`
    ///
    /// How many users and groups a directory currently owns, and the last SCIM request this instance answered.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<ScimStatus> getSystemScimStatus(
            ResponseHandler<ScimStatus> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/scim/status"),
                new TypeReference<>() {
                }, handler);
    }

    /// Preview the metrics exposition
    ///
    /// `GET /_api/system/metrics/preview`
    ///
    /// The Prometheus text a scrape would be answered with, for the admin area to show. Works whether or not the endpoint is enabled, and ignores the path and the anonymous-access settings entirely — this is the API talking, not the endpoint. `includeRuntime` and `includeWiki` override the stored settings so an unsaved selection can be previewed; either one left out falls back to what is stored.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param includeRuntime Optional, may be null.
    /// @param includeWiki Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemMetricsPreviewResponse> getSystemMetricsPreview(
            Boolean includeRuntime,
            Boolean includeWiki,
            ResponseHandler<GetSystemMetricsPreviewResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/metrics/preview")
                        .query("includeRuntime", includeRuntime)
                        .query("includeWiki", includeWiki),
                new TypeReference<>() {
                }, handler);
    }

    /// List System Instances
    ///
    /// `GET /_api/system/instances`
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetSystemInstancesResponseItem>> getSystemInstances(
            ResponseHandler<List<GetSystemInstancesResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/instances"),
                new TypeReference<>() {
                }, handler);
    }

    /// Close every websocket connection, on every instance
    ///
    /// `POST /_api/system/websockets/disconnect`
    ///
    /// The sockets are the editors of live collaborative editing (`/_collab`) and the admin terminal’s log stream (`/_terminal`). Closing one is not a refusal: the code sent is a plain "come back", so an editor reconnects on its own and picks up the room it was in, and its unsaved text survives as long as somebody else is still in that room. Every other instance is told to do the same over the event bus, and does it as it hears it — `count` is this instance’s own, since a socket is held by the instance the browser reached and nothing reports back.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemWebsocketsDisconnectResponse> postSystemWebsocketsDisconnect(
            ResponseHandler<PostSystemWebsocketsDisconnectResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/websockets/disconnect"),
                new TypeReference<>() {
                }, handler);
    }

    /// Flush the caches, on every instance
    ///
    /// `POST /_api/system/cache/flush`
    ///
    /// Throws away everything an instance holds that the database is the real copy of: the file and icon caches, in memory and on disk, and the site, group, page-rule and locale state that answers every request. Nothing is lost and nothing is disabled — what is read on every request is refilled before this answers, and the rest as it is asked for again. Every other instance is told to do the same over the event bus, and does it as it hears it.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemCacheFlushResponse> postSystemCacheFlush(
            ResponseHandler<PostSystemCacheFlushResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/cache/flush"),
                new TypeReference<>() {
                }, handler);
    }

    /// When the API key signing certificates were generated
    ///
    /// `GET /_api/system/certificates`
    ///
    /// The moment the current keypair came into being — at install, or the last time an administrator regenerated it. Every key issued before it was signed by a keypair that no longer exists and cannot authenticate, which is what `isInvalidated` on a key reports.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemCertificatesResponse> getSystemCertificates(
            ResponseHandler<GetSystemCertificatesResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/certificates"),
                new TypeReference<>() {
                }, handler);
    }

    /// Replace the API key signing certificates
    ///
    /// `POST /_api/system/certificates`
    ///
    /// Generates a new keypair and a new passphrase for it. An API key is a token signed with that keypair, so every key ever issued stops authenticating at once, on every instance — this is what takes back a key that has escaped and cannot be revoked one at a time. The key rows are left as they are, still listed and still not revoked: what has to happen next is that each one is reissued. Logins are unaffected — session cookies are signed with a secret of their own.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemCertificatesResponse> postSystemCertificates(
            ResponseHandler<PostSystemCertificatesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/certificates"),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete every revoked API key
    ///
    /// `POST /_api/system/api-keys/purge`
    ///
    /// Clears revoked keys out of the list for good. Nothing about access changes — a revoked key already authenticates nothing — so this trades the record that the key ever existed for a shorter list. Keys that are merely invalidated are kept: one of those is a key nobody has made a decision about, and its row is what tells its owner to reissue it.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemApiKeysPurgeResponse> postSystemApiKeysPurge(
            ResponseHandler<PostSystemApiKeysPurgeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/api-keys/purge"),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete every user nothing is bound to
    ///
    /// `POST /_api/system/unbound-users/purge`
    ///
    /// Deletes, in one go, every account that `DELETE /users/:userId` would delete without refusing: one that authored no page, no asset and no pending edit submission. Accounts that wrote a comment are kept too. Never deleted: system users, members of a group holding manage:system, and the account making the request.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemUnboundUsersPurgeResponse> postSystemUnboundUsersPurge(
            ResponseHandler<PostSystemUnboundUsersPurgeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/unbound-users/purge"),
                new TypeReference<>() {
                }, handler);
    }

    /// Rotate the session secret and end every session
    ///
    /// `POST /_api/system/sessions/invalidate`
    ///
    /// Logs everybody out, this caller included, and gives @fastify/session a new secret to sign cookies with. The two happen together on purpose: ending the sessions takes effect immediately and everywhere, since they are rows every instance shares, while the new secret is only picked up when an instance restarts — the plugins are handed it at startup. API keys are unaffected; their keypair carries its own passphrase.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemSessionsInvalidateResponse> postSystemSessionsInvalidate(
            ResponseHandler<PostSystemSessionsInvalidateResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/sessions/invalidate"),
                new TypeReference<>() {
                }, handler);
    }

    /// Purge page history older than a timeframe
    ///
    /// `POST /_api/system/history/purge`
    ///
    /// Deletes every version older than the cutoff, on every site. Pages themselves are untouched — a page row holds what it says now — so this shortens timelines and takes away what a page can be rolled back to, nothing more. With one exception: the versions of a page that was DELETED are all that is left of it, so purging past the day it went is what finally discards it. Nothing here can be undone.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemHistoryPurgeResponse> postSystemHistoryPurge(
            PostSystemHistoryPurgeRequest body,
            ResponseHandler<PostSystemHistoryPurgeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/history/purge")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete every page tagged `test` on a site
    ///
    /// `POST /_api/system/sample-content/purge`
    ///
    /// The counterpart to the admin area's Generate Sample Content, which tags everything it writes `test`. Membership of that tag is the only thing consulted, so a page tagged by hand is deleted too. A folder the purged pages sat in is deleted too once nothing at all is left in it, so that generating the content again creates its folders afresh — and so does whatever answers to a folder being created, such as its navigation menu; one still holding anything else stays standing, as does every folder no purged page was in. Each page is deleted the way the file manager deletes one — its history records the deletion, and its copy on every storage target goes with it. Its comments go with it, and then so does every sample account (see `POST /system/sample-content/comments`) that no remaining comment is credited to.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemSampleContentPurgeResponse> postSystemSampleContentPurge(
            PostSystemSampleContentPurgeRequest body,
            ResponseHandler<PostSystemSampleContentPurgeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/sample-content/purge")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Store the icons the sample content uses
    ///
    /// `POST /_api/system/sample-content/icons`
    ///
    /// Used by the admin area's Generate Sample Content, before it writes the pages. Fetches each icon from upstream and writes it to the database, as `POST /icons/materialize` does; icons already stored are a no-op. Unlike that route, a call is recorded in the audit log.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemSampleContentIconsResponse> postSystemSampleContentIcons(
            PostSystemSampleContentIconsRequest body,
            ResponseHandler<PostSystemSampleContentIconsResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/sample-content/icons")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Write the sample discussion onto a page
    ///
    /// `POST /_api/system/sample-content/comments`
    ///
    /// Used by the admin area's Generate Sample Content. Creates each author as an account that cannot sign in (no password, unverified), under the reserved `sample.invalid` address domain (an existing one is reused), then stores the threads with the dates given. Replies are one level deep, as everywhere else. Nothing is notified. Purge Sample Content deletes these accounts once no comment is credited to them.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemSampleContentCommentsResponse> postSystemSampleContentComments(
            PostSystemSampleContentCommentsRequest body,
            ResponseHandler<PostSystemSampleContentCommentsResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/sample-content/comments")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete every folder with no page or asset in it
    ///
    /// `POST /_api/system/empty-folders/purge`
    ///
    /// On every site and in every locale. A folder counts as empty when nothing sits below it at any depth, so a folder holding only empty folders goes as well, and with it the branch above it once its last folder is gone. Nothing that is not a folder is ever deleted — the emptiness check is part of the statement that does the deleting, so a page or an asset written while this runs keeps the folder it was put in.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemEmptyFoldersPurgeResponse> postSystemEmptyFoldersPurge(
            ResponseHandler<PostSystemEmptyFoldersPurgeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/empty-folders/purge"),
                new TypeReference<>() {
                }, handler);
    }

    /// Recount the ratings cached on every page
    ///
    /// `POST /_api/system/page-ratings/rebuild`
    ///
    /// On every site. Rewrites the rating totals each page carries from the individual ratings recorded for it, and clears them on a page nobody has rated. Every page is locked for the length of the recount, so a rating given meanwhile waits for it rather than being left out.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemPageRatingsRebuildResponse> postSystemPageRatingsRebuild(
            ResponseHandler<PostSystemPageRatingsRebuildResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/page-ratings/rebuild"),
                new TypeReference<>() {
                }, handler);
    }

    /// Scan pages for problems, one batch at a time
    ///
    /// `GET /_api/system/page-problems`
    ///
    /// Checks every page on every site for broken or out-of-step data: empty content or render, unreadable settings documents, unknown or disabled editors, broken redirections, tree entries that are missing, misplaced, stale or orphaned, path hashes and aliases, inactive locales, orphaned translation groups, publishing dates, the search index and sidebar menus. Nothing is changed.
    ///
    /// Call without a cursor to start; the first reply also says how many pages there are and how many rows the whole scan will read. Call again with the `cursor` each reply returns until it is null. `GET /system/page-problems/checks` lists what is checked.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param cursor Optional, may be null. Where the previous batch stopped. Omit to start a scan.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemPageProblemsResponse> getSystemPageProblems(
            String cursor,
            ResponseHandler<GetSystemPageProblemsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/page-problems")
                        .query("cursor", cursor),
                new TypeReference<>() {
                }, handler);
    }

    /// List the checks the page problem scan runs
    ///
    /// `GET /_api/system/page-problems/checks`
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemPageProblemsChecksResponse> getSystemPageProblemsChecks(
            ResponseHandler<GetSystemPageProblemsChecksResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/page-problems/checks"),
                new TypeReference<>() {
                }, handler);
    }

    /// Start re-rendering every page from its source
    ///
    /// `POST /_api/system/page-renders`
    ///
    /// Lists every page on every site whose editor the frontend can render — markdown, visual and AsciiDoc — for the admin area to render one by one in the browser, which is what lets this work without the Puppeteer extension. Fetch the sources with `POST /system/page-renders/sources` and store each render with `PUT /system/page-renders/{pageId}`. Pages of other editors have no source to render and are only counted.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemPageRendersResponse> postSystemPageRenders(
            ResponseHandler<PostSystemPageRendersResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/page-renders"),
                new TypeReference<>() {
                }, handler);
    }

    /// Fetch the sources of a batch of pages to re-render
    ///
    /// `POST /_api/system/page-renders/sources`
    ///
    /// Each page comes with the site’s config for its editor and its page extensions, which are what to render it with, and a hash of its content to send back with the render. A page that has gone, or whose editor cannot be rendered, is left out of the reply.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemPageRendersSourcesResponse> postSystemPageRendersSources(
            PostSystemPageRendersSourcesRequest body,
            ResponseHandler<PostSystemPageRendersSourcesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/page-renders/sources")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Store a page render produced by the browser
    ///
    /// `PUT /_api/system/page-renders/{pageId}`
    ///
    /// Sanitized like any render, against what the page’s current render shows it was allowed to carry — not against the caller’s permissions, so a re-render never brings back a script or a style that was stripped from the page when it was saved. Answers 409 when the page’s content has changed since its source was fetched, since the render would describe the content before that change.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemPageRendersByPageIdResponse> putSystemPageRendersByPageId(
            UUID pageId,
            PutSystemPageRendersByPageIdRequest body,
            ResponseHandler<PutSystemPageRendersByPageIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/page-renders/{pageId}")
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Start checking and fixing the content of a site
    ///
    /// `POST /_api/system/content-fixes`
    ///
    /// Lists every page on the site that one of the selected fixes could apply to — every page for `tags`, the markdown and visual pages for the rest — and hands out the id of the run, which every save of it sends back so that a git storage target publishes the run as one commit. With `tags` selected, also lists the page rules naming a tag that normalizing would rename, which would stop matching the pages they were written for.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemContentFixesResponse> postSystemContentFixes(
            PostSystemContentFixesRequest body,
            ResponseHandler<PostSystemContentFixesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/content-fixes")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Work out what the fixes would change in a batch of pages
    ///
    /// `POST /_api/system/content-fixes/preview`
    ///
    /// Answers only for the pages a fix would change. Each comes with the fixes that apply to it, its tags as they would be, and — when a fix changes the source — the new source with the site’s config for its editor and its page extensions, for the browser to render. `contentHash` is to be sent back with the save.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemContentFixesPreviewResponse> postSystemContentFixesPreview(
            PostSystemContentFixesPreviewRequest body,
            ResponseHandler<PostSystemContentFixesPreviewResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/content-fixes/preview")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Apply the fixes to a page and save it
    ///
    /// `PUT /_api/system/content-fixes/{pageId}`
    ///
    /// The fixes are applied again to the page as it stands, and the page saved like any edit: a version in its history, attributed to the caller, with the fixes it got as the reason for change. `render` is the browser’s render of the source `preview` gave, required when a fix changes the source, and sanitized against what the page’s current render shows it was allowed to carry — not against the caller’s permissions. Answers 409 when the source has changed since the preview, and 423 for a page locked against edits. Every save of one run must send the same `runId`.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemContentFixesByPageIdResponse> putSystemContentFixesByPageId(
            UUID pageId,
            PutSystemContentFixesByPageIdRequest body,
            ResponseHandler<PutSystemContentFixesByPageIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/content-fixes/{pageId}")
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Rebuild the page link index
    ///
    /// `POST /_api/system/page-links/rebuild`
    ///
    /// Queues a job that re-reads the stored render of every page on every site and records what each one links to. Runs in a worker thread because it touches all the content in the instance, so the response only says the job was queued.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemPageLinksRebuildResponse> postSystemPageLinksRebuild(
            ResponseHandler<PostSystemPageLinksRebuildResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/page-links/rebuild"),
                new TypeReference<>() {
                }, handler);
    }

    /// Check for Updates
    ///
    /// `POST /_api/system/checkForUpdate`
    ///
    /// **Required Permissions:** `access:admin` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostSystemCheckForUpdateResponse> postSystemCheckForUpdate(
            ResponseHandler<PostSystemCheckForUpdateResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/system/checkForUpdate"),
                new TypeReference<>() {
                }, handler);
    }

    /// Site, flags, authentication settings and session
    ///
    /// @param user As `users/whoami` answers it: `authenticated: false` alone for a guest, otherwise the account and its group-wide permissions.
    /// @param locales Every installed locale, named and coded as this wiki refers to it. None of it can be worked out from a code alone: the short forms depend on which other locales exist, and an administrator can override either. Sent here because the locale selector needs it to label itself on the first paint.
    public record GetBootstrapResponse(
            Site site,
            SystemFlags flags,
            AuthConfig auth,
            Map<String, Object> user,
            List<Locale> locales
    ) {
    }

    public record PutSystemMcpResponse(
            Boolean ok,
            String message
    ) {
    }

    public record GetSystemMcpStatusResponse(
            Boolean isApiEnabled,
            Boolean arePersonalTokensAllowed,
            Boolean isRendererAvailable
    ) {
    }

    public record GetSystemMcpContributionsResponseItem(
            UUID id,
            UUID siteId,
            UUID pageId,
            String action,
            String locale,
            String path,
            String url,
            String hostname,
            String title,
            String reason,
            OffsetDateTime versionDate,
            String authorName
    ) {
    }

    public record GetSystemMcpClientsResponseItem(
            UUID id,
            String name,
            List<String> redirectUris,
            OffsetDateTime createdAt,
            Long grants
    ) {
    }

    /// System Info
    ///
    /// @param assetsSize Combined size of every asset across all sites, in bytes.
    /// @param assetsTotal Assets across all sites.
    /// @param commentsTotal Comments across all sites, not counting the placeholders deleted comments leave behind.
    /// @param instancesTotal Instances currently connected to this database.
    /// @param isApiEnabled Whether API keys are accepted.
    /// @param isMetricsEnabled Whether the Prometheus metrics endpoint is turned on.
    /// @param isMCPEnabled Whether the Model Context Protocol server at `/_mcp` is turned on. A token is answered there only if `isApiEnabled` is also true, since an AI client arrives holding a personal access token.
    /// @param isScimEnabled Whether the SCIM provisioning endpoint is turned on. Note that it cannot authenticate anybody unless `isApiEnabled` is also true, since a connector arrives holding an API key.
    /// @param isSchedulerHealthy False when no instance has refreshed the scheduler cron lock recently, i.e. scheduled jobs are no longer being queued.
    /// @param liveNotesTotal Live notes across all sites.
    public record GetSystemInfoResponse(
            Double assetsSize,
            Double assetsTotal,
            Double commentsTotal,
            String configFile,
            Double cpuCores,
            String currentVersion,
            String dbHost,
            String dbVersion,
            Double groupsTotal,
            String hostname,
            Double httpPort,
            Double instancesTotal,
            Boolean isMailConfigured,
            Boolean isApiEnabled,
            Boolean isMetricsEnabled,
            Boolean isMCPEnabled,
            Boolean isScimEnabled,
            Boolean isSchedulerHealthy,
            String latestVersion,
            OffsetDateTime latestVersionReleaseDate,
            Double liveNotesTotal,
            Double loginsPastDay,
            String nodeVersion,
            String operatingSystem,
            Double pagesTotal,
            String platform,
            String ramTotal,
            Double tagsTotal,
            Boolean upgradeCapable,
            Double usersTotal,
            Double webhooksTotal,
            String workingDirectory
    ) {
    }

    /// System flags updated successfully
    public record PutSystemFlagsResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Security configuration updated successfully
    public record PutSystemSecurityResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param csp Required.
    /// @param framing Required.
    public record PostSystemSecurityCspPreviewRequest(
            CspSettings csp,
            FramingSettings framing
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private CspSettings csp;
            private FramingSettings framing;

            public Builder csp(CspSettings csp) {
                this.csp = csp;
                return this;
            }

            public Builder framing(FramingSettings framing) {
                this.framing = framing;
                return this;
            }

            public PostSystemSecurityCspPreviewRequest build() {
                return new PostSystemSecurityCspPreviewRequest(csp, framing);
            }
        }
    }

    /// @param message Why the draft could not be saved as it is, or empty when it could.
    public record PostSystemSecurityCspPreviewResponse(
            Boolean ok,
            String message,
            List<SitesItem> sites
    ) {

        /// @param xFrameOptions The `X-Frame-Options` header, or empty when none is sent.
        /// @param header The enforced `Content-Security-Policy` header, or empty when none is sent.
        /// @param reportOnlyHeader The `Content-Security-Policy-Report-Only` header, or empty when none is sent.
        public record SitesItem(
                UUID id,
                String title,
                String hostname,
                String xFrameOptions,
                String header,
                String reportOnlyHeader,
                List<RequirementsItem> requirements
        ) {

            public record RequirementsItem(
                    Kind kind,
                    String key,
                    String title,
                    Map<String, List<String>> sources
            ) {

                public enum Kind {
                    WIKI("wiki"),
                    ANALYTICS("analytics"),
                    COMMENTS("comments"),
                    BLOCK("block");

                    private final String value;

                    Kind(String value) {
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

    public record GetSystemSecurityCspReportsResponseItem(
            UUID id,
            String directive,
            String blocked,
            Disposition disposition,
            String documentUrl,
            String sourceFile,
            Long lineNumber,
            Long count,
            OffsetDateTime firstSeenAt,
            OffsetDateTime lastSeenAt
    ) {

        public enum Disposition {
            ENFORCE("enforce"),
            REPORT("report");

            private final String value;

            Disposition(String value) {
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

    public record DeleteSystemSecurityCspReportsResponse(
            Boolean ok,
            Long deleted
    ) {
    }

    /// Search configuration
    ///
    /// @param dictOverrides Locale code to postgres dictionary, e.g. `{ "en": "english" }`. Overrides the built-in mapping.
    /// @param availableDictionaries Text search configurations this database has, schema-qualified where the wiki search path does not reach them (`public.chinese`).
    /// @param mappings The mapping in force: the built-in defaults with `dictOverrides` laid over them, one entry per language or locale code. A regional locale (`pt-BR`) uses its own entry when it has one, otherwise its language entry; a locale with neither, or whose dictionary is not installed, is indexed with `fallbackDictionary`.
    public record GetSystemSearchResponse(
            Boolean termHighlighting,
            Map<String, String> dictOverrides,
            List<String> availableDictionaries,
            List<MappingsItem> mappings,
            String fallbackDictionary
    ) {

        /// @param builtin The built-in dictionary an override replaces, if any.
        public record MappingsItem(
                String locale,
                String dictionary,
                Source source,
                String builtin,
                Boolean installed
        ) {

            public enum Source {
                BUILTIN("builtin"),
                OVERRIDE("override");

                private final String value;

                Source(String value) {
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

    /// @param dictOverrides Locale code to postgres dictionary. Replaces the stored mapping.
    public record PutSystemSearchRequest(
            Boolean termHighlighting,
            Map<String, String> dictOverrides
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean termHighlighting;
            private Map<String, String> dictOverrides;

            public Builder termHighlighting(Boolean termHighlighting) {
                this.termHighlighting = termHighlighting;
                return this;
            }

            public Builder dictOverrides(Map<String, String> dictOverrides) {
                this.dictOverrides = dictOverrides;
                return this;
            }

            public PutSystemSearchRequest build() {
                return new PutSystemSearchRequest(termHighlighting, dictOverrides);
            }
        }
    }

    /// Search configuration updated successfully
    public record PutSystemSearchResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Rebuild queued successfully
    ///
    /// @param id ID of the queued job, which the scheduler view lists.
    public record PostSystemSearchRebuildResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }

    /// Extension installed successfully
    ///
    /// @param restartRequired True when this server already tried and failed to load the module. Node replays a failed module load for the life of the process, so the repaired files cannot be used until the server restarts.
    public record PostSystemExtensionsInstallResponse(
            Boolean ok,
            String message,
            Boolean restartRequired
    ) {
    }

    /// API state
    public record GetSystemApiResponse(
            Boolean isEnabled
    ) {
    }

    /// @param isEnabled Required.
    public record PutSystemApiRequest(
            Boolean isEnabled
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean isEnabled;

            public Builder isEnabled(Boolean isEnabled) {
                this.isEnabled = isEnabled;
                return this;
            }

            public PutSystemApiRequest build() {
                return new PutSystemApiRequest(isEnabled);
            }
        }
    }

    /// API state updated successfully
    public record PutSystemApiResponse(
            Boolean ok,
            String message,
            Boolean isEnabled
    ) {
    }

    /// Metrics endpoint configuration updated successfully
    public record PutSystemMetricsResponse(
            Boolean ok,
            String message
    ) {
    }

    /// SCIM configuration updated successfully
    public record PutSystemScimResponse(
            Boolean ok,
            String message
    ) {
    }

    /// The exposition
    ///
    /// @param contentType The `Content-Type` the endpoint answers with.
    /// @param body The exposition itself. Empty when neither group is included.
    public record GetSystemMetricsPreviewResponse(
            String contentType,
            String body
    ) {
    }

    public record GetSystemInstancesResponseItem(
            String id,
            Double activeConnections,
            Double activeListeners,
            String dbUser,
            OffsetDateTime dbFirstSeen,
            OffsetDateTime dbLastSeen,
            String ip
    ) {
    }

    /// Websocket connections closed successfully
    ///
    /// @param count Connections that were open on this instance and have been closed.
    public record PostSystemWebsocketsDisconnectResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// Cache flushed successfully
    public record PostSystemCacheFlushResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Certificate state
    ///
    /// @param generatedAt RFC 3339 Date Time
    public record GetSystemCertificatesResponse(
            OffsetDateTime generatedAt
    ) {
    }

    /// Certificates regenerated successfully
    ///
    /// @param invalidatedKeys Keys that were neither revoked nor expired, and have just stopped working.
    public record PostSystemCertificatesResponse(
            Boolean ok,
            String message,
            Double invalidatedKeys
    ) {
    }

    /// Revoked keys purged successfully
    ///
    /// @param count Keys deleted.
    public record PostSystemApiKeysPurgeResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// Unbound users deleted successfully
    ///
    /// @param count Users deleted.
    public record PostSystemUnboundUsersPurgeResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// Sessions invalidated successfully
    ///
    /// @param count Sessions that were open and have been ended.
    public record PostSystemSessionsInvalidateResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// @param olderThan Required. How far back to keep. Everything older than this is deleted.
    public record PostSystemHistoryPurgeRequest(
            OlderThan olderThan
    ) {

        /// How far back to keep. Everything older than this is deleted.
        public enum OlderThan {
            _24H("24h"),
            _1M("1m"),
            _3M("3m"),
            _6M("6m"),
            _1Y("1y"),
            _2Y("2y");

            private final String value;

            OlderThan(String value) {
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

            private OlderThan olderThan;

            public Builder olderThan(OlderThan olderThan) {
                this.olderThan = olderThan;
                return this;
            }

            public PostSystemHistoryPurgeRequest build() {
                return new PostSystemHistoryPurgeRequest(olderThan);
            }
        }
    }

    /// Page history purged successfully
    ///
    /// @param count Versions deleted.
    public record PostSystemHistoryPurgeResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// @param siteId Required.
    public record PostSystemSampleContentPurgeRequest(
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

            public PostSystemSampleContentPurgeRequest build() {
                return new PostSystemSampleContentPurgeRequest(siteId);
            }
        }
    }

    /// Sample content purged successfully
    ///
    /// @param count Pages deleted.
    /// @param folders Folders deleted for being left empty by the purge.
    public record PostSystemSampleContentPurgeResponse(
            Boolean ok,
            String message,
            Double count,
            Double folders
    ) {
    }

    /// @param icons Required.
    public record PostSystemSampleContentIconsRequest(
            List<String> icons
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<String> icons;

            public Builder icons(List<String> icons) {
                this.icons = icons;
                return this;
            }

            public PostSystemSampleContentIconsRequest build() {
                return new PostSystemSampleContentIconsRequest(icons);
            }
        }
    }

    /// Icons stored, or the ones that could not be
    ///
    /// @param failed References that could not be stored.
    public record PostSystemSampleContentIconsResponse(
            Boolean ok,
            String message,
            List<String> failed
    ) {
    }

    /// @param siteId Required.
    /// @param pageId Required.
    /// @param authors Required.
    /// @param threads Required.
    public record PostSystemSampleContentCommentsRequest(
            UUID siteId,
            UUID pageId,
            List<AuthorsItem> authors,
            List<ThreadsItem> threads
    ) {

        /// @param handle Required.
        /// @param name Required.
        public record AuthorsItem(
                String handle,
                String name
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String handle;
                private String name;

                public Builder handle(String handle) {
                    this.handle = handle;
                    return this;
                }

                public Builder name(String name) {
                    this.name = name;
                    return this;
                }

                public AuthorsItem build() {
                    return new AuthorsItem(handle, name);
                }
            }
        }

        /// @param author The handle of one of `authors`. Leave out, and give `guestName`, for a guest.
        /// @param guestName The name a guest comment is posted under.
        /// @param content Required.
        /// @param createdAt Required.
        /// @param editedAt When it was last changed, for a comment that is to read as edited.
        public record ThreadsItem(
                String author,
                String guestName,
                String content,
                OffsetDateTime createdAt,
                OffsetDateTime editedAt,
                List<RepliesItem> replies
        ) {

            /// @param author The handle of one of `authors`. Leave out, and give `guestName`, for a guest.
            /// @param guestName The name a guest comment is posted under.
            /// @param content Required.
            /// @param createdAt Required.
            /// @param editedAt When it was last changed, for a comment that is to read as edited.
            public record RepliesItem(
                    String author,
                    String guestName,
                    String content,
                    OffsetDateTime createdAt,
                    OffsetDateTime editedAt
            ) {

                public static Builder builder() {
                    return new Builder();
                }

                public static final class Builder {

                    private String author;
                    private String guestName;
                    private String content;
                    private OffsetDateTime createdAt;
                    private OffsetDateTime editedAt;

                    public Builder author(String author) {
                        this.author = author;
                        return this;
                    }

                    public Builder guestName(String guestName) {
                        this.guestName = guestName;
                        return this;
                    }

                    public Builder content(String content) {
                        this.content = content;
                        return this;
                    }

                    public Builder createdAt(OffsetDateTime createdAt) {
                        this.createdAt = createdAt;
                        return this;
                    }

                    public Builder editedAt(OffsetDateTime editedAt) {
                        this.editedAt = editedAt;
                        return this;
                    }

                    public RepliesItem build() {
                        return new RepliesItem(author, guestName, content, createdAt, editedAt);
                    }
                }
            }

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String author;
                private String guestName;
                private String content;
                private OffsetDateTime createdAt;
                private OffsetDateTime editedAt;
                private List<RepliesItem> replies;

                public Builder author(String author) {
                    this.author = author;
                    return this;
                }

                public Builder guestName(String guestName) {
                    this.guestName = guestName;
                    return this;
                }

                public Builder content(String content) {
                    this.content = content;
                    return this;
                }

                public Builder createdAt(OffsetDateTime createdAt) {
                    this.createdAt = createdAt;
                    return this;
                }

                public Builder editedAt(OffsetDateTime editedAt) {
                    this.editedAt = editedAt;
                    return this;
                }

                public Builder replies(List<RepliesItem> replies) {
                    this.replies = replies;
                    return this;
                }

                public ThreadsItem build() {
                    return new ThreadsItem(author, guestName, content, createdAt, editedAt, replies);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID siteId;
            private UUID pageId;
            private List<AuthorsItem> authors;
            private List<ThreadsItem> threads;

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public Builder pageId(UUID pageId) {
                this.pageId = pageId;
                return this;
            }

            public Builder authors(List<AuthorsItem> authors) {
                this.authors = authors;
                return this;
            }

            public Builder threads(List<ThreadsItem> threads) {
                this.threads = threads;
                return this;
            }

            public PostSystemSampleContentCommentsRequest build() {
                return new PostSystemSampleContentCommentsRequest(siteId, pageId, authors, threads);
            }
        }
    }

    /// Sample comments written successfully
    ///
    /// @param count Comments written, replies included.
    public record PostSystemSampleContentCommentsResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// Empty folders purged successfully
    ///
    /// @param count Folders deleted.
    public record PostSystemEmptyFoldersPurgeResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// Page ratings rebuilt successfully
    ///
    /// @param count Pages whose cached totals were wrong and have been corrected.
    public record PostSystemPageRatingsRebuildResponse(
            Boolean ok,
            String message,
            Double count
    ) {
    }

    /// One batch of the scan
    ///
    /// @param pages Pages the scan checks, on every site. First batch only.
    /// @param total Rows the whole scan reads — the pages, then every page entry in the file tree — which is what progress is measured against. First batch only.
    /// @param scanned Rows this batch read.
    /// @param cursor What to send for the next batch; null once the scan is complete.
    public record GetSystemPageProblemsResponse(
            Boolean ok,
            Double pages,
            Double total,
            Double scanned,
            String cursor,
            List<ProblemsItem> problems
    ) {

        /// @param url Where to open the page; null for a tree entry with no page.
        /// @param params Details filled into the problem’s message.
        public record ProblemsItem(
                String check,
                Severity severity,
                UUID pageId,
                UUID siteId,
                String locale,
                String path,
                String title,
                String url,
                Map<String, Object> params
        ) {

            public enum Severity {
                ERROR("error"),
                WARNING("warning");

                private final String value;

                Severity(String value) {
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

    public record GetSystemPageProblemsChecksResponse(
            Boolean ok,
            List<ChecksItem> checks
    ) {

        public record ChecksItem(
                String key,
                String group,
                Severity severity
        ) {

            public enum Severity {
                ERROR("error"),
                WARNING("warning");

                private final String value;

                Severity(String value) {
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

    /// The pages to render
    ///
    /// @param skipped Pages left out because their editor cannot be rendered.
    public record PostSystemPageRendersResponse(
            Boolean ok,
            Double skipped,
            List<PagesItem> pages
    ) {

        public record PagesItem(
                UUID id,
                UUID siteId,
                String locale,
                String path,
                String title,
                String editor
        ) {
        }
    }

    /// @param ids Required.
    public record PostSystemPageRendersSourcesRequest(
            List<UUID> ids
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<UUID> ids;

            public Builder ids(List<UUID> ids) {
                this.ids = ids;
                return this;
            }

            public PostSystemPageRendersSourcesRequest build() {
                return new PostSystemPageRendersSourcesRequest(ids);
            }
        }
    }

    public record PostSystemPageRendersSourcesResponse(
            Boolean ok,
            List<PagesItem> pages
    ) {

        public record PagesItem(
                UUID id,
                UUID siteId,
                String path,
                String editor,
                String content,
                String contentHash,
                Map<String, Object> config,
                List<String> pageExtensions
        ) {
        }
    }

    /// @param render Required.
    /// @param contentHash Required.
    public record PutSystemPageRendersByPageIdRequest(
            String render,
            String contentHash
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String render;
            private String contentHash;

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public Builder contentHash(String contentHash) {
                this.contentHash = contentHash;
                return this;
            }

            public PutSystemPageRendersByPageIdRequest build() {
                return new PutSystemPageRendersByPageIdRequest(render, contentHash);
            }
        }
    }

    /// Render stored
    public record PutSystemPageRendersByPageIdResponse(
            Boolean ok
    ) {
    }

    /// @param siteId Required.
    /// @param fixes Required.
    public record PostSystemContentFixesRequest(
            UUID siteId,
            List<FixesItem> fixes
    ) {

        public enum FixesItem {
            TAGS("tags"),
            DRAWIO("drawio"),
            KATEX("katex"),
            KROKI("kroki"),
            MERMAID("mermaid"),
            PLANTUML("plantuml"),
            ADMONITIONS("admonitions"),
            TABSETS("tabsets");

            private final String value;

            FixesItem(String value) {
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

            private UUID siteId;
            private List<FixesItem> fixes;

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public Builder fixes(List<FixesItem> fixes) {
                this.fixes = fixes;
                return this;
            }

            public PostSystemContentFixesRequest build() {
                return new PostSystemContentFixesRequest(siteId, fixes);
            }
        }
    }

    public record PostSystemContentFixesResponse(
            Boolean ok,
            UUID runId,
            List<PagesItem> pages,
            List<TagRuleConflictsItem> tagRuleConflicts
    ) {

        public record PagesItem(
                UUID id,
                String locale,
                String path,
                String title,
                String editor
        ) {
        }

        public record TagRuleConflictsItem(
                String group,
                String rule,
                String tag,
                String normalized
        ) {
        }
    }

    /// @param siteId Required.
    /// @param ids Required.
    /// @param fixes Required.
    public record PostSystemContentFixesPreviewRequest(
            UUID siteId,
            List<UUID> ids,
            List<FixesItem> fixes
    ) {

        public enum FixesItem {
            TAGS("tags"),
            DRAWIO("drawio"),
            KATEX("katex"),
            KROKI("kroki"),
            MERMAID("mermaid"),
            PLANTUML("plantuml"),
            ADMONITIONS("admonitions"),
            TABSETS("tabsets");

            private final String value;

            FixesItem(String value) {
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

            private UUID siteId;
            private List<UUID> ids;
            private List<FixesItem> fixes;

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public Builder ids(List<UUID> ids) {
                this.ids = ids;
                return this;
            }

            public Builder fixes(List<FixesItem> fixes) {
                this.fixes = fixes;
                return this;
            }

            public PostSystemContentFixesPreviewRequest build() {
                return new PostSystemContentFixesPreviewRequest(siteId, ids, fixes);
            }
        }
    }

    public record PostSystemContentFixesPreviewResponse(
            Boolean ok,
            List<PagesItem> pages
    ) {

        public record PagesItem(
                UUID id,
                String locale,
                String path,
                String title,
                String editor,
                String url,
                List<String> applied,
                Boolean isEditLocked,
                String content,
                String contentHash,
                List<String> tags,
                Map<String, Object> config,
                List<String> pageExtensions
        ) {
        }
    }

    /// @param siteId Required.
    /// @param runId Required.
    /// @param fixes Required.
    /// @param contentHash Required.
    public record PutSystemContentFixesByPageIdRequest(
            UUID siteId,
            UUID runId,
            List<FixesItem> fixes,
            String contentHash,
            String render
    ) {

        public enum FixesItem {
            TAGS("tags"),
            DRAWIO("drawio"),
            KATEX("katex"),
            KROKI("kroki"),
            MERMAID("mermaid"),
            PLANTUML("plantuml"),
            ADMONITIONS("admonitions"),
            TABSETS("tabsets");

            private final String value;

            FixesItem(String value) {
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

            private UUID siteId;
            private UUID runId;
            private List<FixesItem> fixes;
            private String contentHash;
            private String render;

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public Builder runId(UUID runId) {
                this.runId = runId;
                return this;
            }

            public Builder fixes(List<FixesItem> fixes) {
                this.fixes = fixes;
                return this;
            }

            public Builder contentHash(String contentHash) {
                this.contentHash = contentHash;
                return this;
            }

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public PutSystemContentFixesByPageIdRequest build() {
                return new PutSystemContentFixesByPageIdRequest(siteId, runId, fixes, contentHash, render);
            }
        }
    }

    /// @param changed False when the page no longer needed any of the fixes.
    public record PutSystemContentFixesByPageIdResponse(
            Boolean ok,
            Boolean changed,
            List<String> applied,
            UUID versionId
    ) {
    }

    /// Rebuild queued successfully
    ///
    /// @param id ID of the queued job, which the scheduler view lists.
    public record PostSystemPageLinksRebuildResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }

    /// Update Info
    public record PostSystemCheckForUpdateResponse(
            String current,
            String latest,
            OffsetDateTime latestDate
    ) {
    }
}
