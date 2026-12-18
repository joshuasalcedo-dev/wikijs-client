// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param isEnabled Whether the endpoint is served at all. While it is off nothing is registered at the path, so a wiki page there is served normally; turning it on is what makes the endpoint take that path over.
/// @param path The URL path the exposition is served at, e.g. `/metrics`. Normalized to a single leading slash and no trailing one. Cannot be a segment starting with `_` (the wiki's own namespace) or a reserved root file such as `robots.txt`.
/// @param allowAnonymousLocal Allow scraping without credentials from this machine — `127.0.0.0/8`, `::1`.
/// @param allowAnonymousPrivate Allow scraping without credentials from a private network — the RFC 1918 ranges, IPv6 unique local addresses, and link-local addresses.
/// @param allowAnonymousExternal Allow scraping without credentials from any other address, i.e. serve the metrics publicly.
/// @param includeRuntime The Node.js process this scrape reached: CPU, memory, garbage collection, event loop lag, handles. Per instance, not cluster-wide.
/// @param includeWiki The wiki itself: page, user, group, site, tag and asset totals, the job queue, pending suggested edits and scheduler health. Read from the database, so cluster-wide — and off by default, since each scrape of it runs about a dozen queries.
public record MetricsConfig(
        Boolean isEnabled,
        String path,
        Boolean allowAnonymousLocal,
        Boolean allowAnonymousPrivate,
        Boolean allowAnonymousExternal,
        Boolean includeRuntime,
        Boolean includeWiki
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private Boolean isEnabled;
        private String path;
        private Boolean allowAnonymousLocal;
        private Boolean allowAnonymousPrivate;
        private Boolean allowAnonymousExternal;
        private Boolean includeRuntime;
        private Boolean includeWiki;

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder allowAnonymousLocal(Boolean allowAnonymousLocal) {
            this.allowAnonymousLocal = allowAnonymousLocal;
            return this;
        }

        public Builder allowAnonymousPrivate(Boolean allowAnonymousPrivate) {
            this.allowAnonymousPrivate = allowAnonymousPrivate;
            return this;
        }

        public Builder allowAnonymousExternal(Boolean allowAnonymousExternal) {
            this.allowAnonymousExternal = allowAnonymousExternal;
            return this;
        }

        public Builder includeRuntime(Boolean includeRuntime) {
            this.includeRuntime = includeRuntime;
            return this;
        }

        public Builder includeWiki(Boolean includeWiki) {
            this.includeWiki = includeWiki;
            return this;
        }

        public MetricsConfig build() {
            return new MetricsConfig(isEnabled, path, allowAnonymousLocal, allowAnonymousPrivate, allowAnonymousExternal, includeRuntime, includeWiki);
        }
    }
}
