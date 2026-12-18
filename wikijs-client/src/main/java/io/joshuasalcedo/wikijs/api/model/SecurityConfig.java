// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

/// @param corsMode `OFF` sends no CORS headers at all, i.e. same-origin only. `REFLECT` echoes the request origin back.
/// @param corsConfig Hostnames, one per line or comma-separated, for `HOSTNAMES` mode; a regular expression for `REGEX` mode. Ignored otherwise.
/// @param hstsDuration Seconds. Must be greater than zero when HSTS is enforced.
/// @param enforceSameOriginReferrerPolicy `Referrer-Policy: same-origin` when on, `no-referrer` when off.
/// @param disallowOpenRedirect Stored, but nothing redirects on user input yet.
/// @param forceAssetDownload Whether every asset but an image is sent as a download (`Content-Disposition: attachment`) rather than opened in the browser. Either way every asset is served under a sandboxing Content-Security-Policy, PDFs excepted, so that one opened in place runs nothing in the wiki's origin.
/// @param trustProxy Whether to trust `X-Forwarded-*` headers.
/// @param privateFetchAllowList Non-public addresses the wiki may still reach when it downloads a URL it was handed — an identity provider’s picture, an image the HedgeDoc import copies — as single addresses or CIDR subnets (`10.0.0.5`, `10.0.0.0/24`, `fd00::/8`). EMPTY — the default — allows none: only the public internet is reached, since such a URL comes from a claim or content somebody else controls. Applies at once.
/// @param storageAllowLocalCredentials Whether a storage target left without credentials may connect as this server: an IAM role, a workload or managed identity, the AWS / Google / Azure SDK environment variables and credential files, and for a git target the server’s own SSH keys, SSH agent, ssh config and git credential helpers, plus a private key read from a file path. Such a target still connects only to its provider’s own endpoint, never to a custom one. Off — the default — every credential has to be entered in the target’s configuration. Applies at once.
/// @param storageAllowPrivateNetworks Whether a storage target may connect to a private address — `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `100.64.0.0/10`, `fc00::/7` and the other ranges that are not on the public internet — such as a MinIO, Git or SFTP server inside the wiki’s own network. Loopback is `storageAllowLoopback`. A cloud metadata service (`169.254.0.0/16`, `fe80::/10`, `fd00:ec2::254`, `100.100.100.200`, …) is never reachable. Off by default. Applies at once.
/// @param storageAllowLoopback Whether a storage target may connect to this machine itself: `127.0.0.0/8`, `::1` and `0.0.0.0`. Off by default. Applies at once.
/// @param storageAllowExternalPaths Whether a folder a storage target writes into — a Local Disk target’s path, a git target’s working copy — may be anywhere on this server rather than a folder of its own inside the data directory. Even on, it may not be the wiki’s installation folder or anything inside it but the data directory, nor contain the data directory, and two targets may not share a folder. Off by default. Applies at once.
/// @param webhookAllowPrivateNetworks Whether a webhook may be delivered to a private address — `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `100.64.0.0/10`, `fc00::/7` and the other ranges that are not on the public internet — such as an automation or chat server inside the wiki’s own network. Loopback is `webhookAllowLoopback`. A cloud metadata service (`169.254.0.0/16`, `fe80::/10`, `fd00:ec2::254`, `100.100.100.200`, …) is never reachable. Off by default. Applies at once.
/// @param webhookAllowLoopback Whether a webhook may be delivered to this machine itself: `127.0.0.0/8`, `::1` and `0.0.0.0`. Off by default. Applies at once.
/// @param uploadMaxFileSize Bytes. Stored, but there is no upload endpoint yet.
/// @param uploadMaxFiles Stored, but there is no upload endpoint yet.
/// @param uploadScanSVG Whether an uploaded SVG is sanitized before it is stored: scripts, event handlers, embedded HTML and script links are taken out, and only elements and attributes that draw are kept. Applies to every asset upload, the images added to live notes and the logo, favicon and login background of a site included — and to a file renamed to `.svg`, and to one imported from a storage target or a backup.
/// @param authRateLimitEnabled Whether the authentication endpoints — signing in, second factors, password changes from the login screen, passkey ceremonies and page unlocks — refuse a client that has attempted too often. Counted per client address, in the database, so the limit holds across instances.
/// @param authRateLimitMax Attempts allowed within the window. The one that exceeds it earns the ban.
/// @param authRateLimitWindow How long attempts are counted over, as a duration — e.g. `5m`, `2h`, `1d`.
/// @param authRateLimitBan How long a client is refused for once it goes over, as a duration — e.g. `15m`, `1h`. Attempts made while banned do not extend it.
public record SecurityConfig(
        CorsMode corsMode,
        String corsConfig,
        CspSettings csp,
        FramingSettings framing,
        Boolean enforceHsts,
        Long hstsDuration,
        Boolean enforceSameOriginReferrerPolicy,
        Boolean disallowOpenRedirect,
        Boolean forceAssetDownload,
        Boolean trustProxy,
        List<String> privateFetchAllowList,
        Boolean storageAllowLocalCredentials,
        Boolean storageAllowPrivateNetworks,
        Boolean storageAllowLoopback,
        Boolean storageAllowExternalPaths,
        Boolean webhookAllowPrivateNetworks,
        Boolean webhookAllowLoopback,
        Long uploadMaxFileSize,
        Long uploadMaxFiles,
        Boolean uploadScanSVG,
        Boolean authRateLimitEnabled,
        Long authRateLimitMax,
        String authRateLimitWindow,
        String authRateLimitBan
) {

    /// `OFF` sends no CORS headers at all, i.e. same-origin only. `REFLECT` echoes the request origin back.
    public enum CorsMode {
        OFF("OFF"),
        REFLECT("REFLECT"),
        HOSTNAMES("HOSTNAMES"),
        REGEX("REGEX");

        private final String value;

        CorsMode(String value) {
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

        private CorsMode corsMode;
        private String corsConfig;
        private CspSettings csp;
        private FramingSettings framing;
        private Boolean enforceHsts;
        private Long hstsDuration;
        private Boolean enforceSameOriginReferrerPolicy;
        private Boolean disallowOpenRedirect;
        private Boolean forceAssetDownload;
        private Boolean trustProxy;
        private List<String> privateFetchAllowList;
        private Boolean storageAllowLocalCredentials;
        private Boolean storageAllowPrivateNetworks;
        private Boolean storageAllowLoopback;
        private Boolean storageAllowExternalPaths;
        private Boolean webhookAllowPrivateNetworks;
        private Boolean webhookAllowLoopback;
        private Long uploadMaxFileSize;
        private Long uploadMaxFiles;
        private Boolean uploadScanSVG;
        private Boolean authRateLimitEnabled;
        private Long authRateLimitMax;
        private String authRateLimitWindow;
        private String authRateLimitBan;

        public Builder corsMode(CorsMode corsMode) {
            this.corsMode = corsMode;
            return this;
        }

        public Builder corsConfig(String corsConfig) {
            this.corsConfig = corsConfig;
            return this;
        }

        public Builder csp(CspSettings csp) {
            this.csp = csp;
            return this;
        }

        public Builder framing(FramingSettings framing) {
            this.framing = framing;
            return this;
        }

        public Builder enforceHsts(Boolean enforceHsts) {
            this.enforceHsts = enforceHsts;
            return this;
        }

        public Builder hstsDuration(Long hstsDuration) {
            this.hstsDuration = hstsDuration;
            return this;
        }

        public Builder enforceSameOriginReferrerPolicy(Boolean enforceSameOriginReferrerPolicy) {
            this.enforceSameOriginReferrerPolicy = enforceSameOriginReferrerPolicy;
            return this;
        }

        public Builder disallowOpenRedirect(Boolean disallowOpenRedirect) {
            this.disallowOpenRedirect = disallowOpenRedirect;
            return this;
        }

        public Builder forceAssetDownload(Boolean forceAssetDownload) {
            this.forceAssetDownload = forceAssetDownload;
            return this;
        }

        public Builder trustProxy(Boolean trustProxy) {
            this.trustProxy = trustProxy;
            return this;
        }

        public Builder privateFetchAllowList(List<String> privateFetchAllowList) {
            this.privateFetchAllowList = privateFetchAllowList;
            return this;
        }

        public Builder storageAllowLocalCredentials(Boolean storageAllowLocalCredentials) {
            this.storageAllowLocalCredentials = storageAllowLocalCredentials;
            return this;
        }

        public Builder storageAllowPrivateNetworks(Boolean storageAllowPrivateNetworks) {
            this.storageAllowPrivateNetworks = storageAllowPrivateNetworks;
            return this;
        }

        public Builder storageAllowLoopback(Boolean storageAllowLoopback) {
            this.storageAllowLoopback = storageAllowLoopback;
            return this;
        }

        public Builder storageAllowExternalPaths(Boolean storageAllowExternalPaths) {
            this.storageAllowExternalPaths = storageAllowExternalPaths;
            return this;
        }

        public Builder webhookAllowPrivateNetworks(Boolean webhookAllowPrivateNetworks) {
            this.webhookAllowPrivateNetworks = webhookAllowPrivateNetworks;
            return this;
        }

        public Builder webhookAllowLoopback(Boolean webhookAllowLoopback) {
            this.webhookAllowLoopback = webhookAllowLoopback;
            return this;
        }

        public Builder uploadMaxFileSize(Long uploadMaxFileSize) {
            this.uploadMaxFileSize = uploadMaxFileSize;
            return this;
        }

        public Builder uploadMaxFiles(Long uploadMaxFiles) {
            this.uploadMaxFiles = uploadMaxFiles;
            return this;
        }

        public Builder uploadScanSVG(Boolean uploadScanSVG) {
            this.uploadScanSVG = uploadScanSVG;
            return this;
        }

        public Builder authRateLimitEnabled(Boolean authRateLimitEnabled) {
            this.authRateLimitEnabled = authRateLimitEnabled;
            return this;
        }

        public Builder authRateLimitMax(Long authRateLimitMax) {
            this.authRateLimitMax = authRateLimitMax;
            return this;
        }

        public Builder authRateLimitWindow(String authRateLimitWindow) {
            this.authRateLimitWindow = authRateLimitWindow;
            return this;
        }

        public Builder authRateLimitBan(String authRateLimitBan) {
            this.authRateLimitBan = authRateLimitBan;
            return this;
        }

        public SecurityConfig build() {
            return new SecurityConfig(corsMode, corsConfig, csp, framing, enforceHsts, hstsDuration, enforceSameOriginReferrerPolicy, disallowOpenRedirect, forceAssetDownload, trustProxy, privateFetchAllowList, storageAllowLocalCredentials, storageAllowPrivateNetworks, storageAllowLoopback, storageAllowExternalPaths, webhookAllowPrivateNetworks, webhookAllowLoopback, uploadMaxFileSize, uploadMaxFiles, uploadScanSVG, authRateLimitEnabled, authRateLimitMax, authRateLimitWindow, authRateLimitBan);
        }
    }
}
