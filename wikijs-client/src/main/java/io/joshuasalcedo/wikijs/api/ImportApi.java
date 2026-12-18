// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.ImportBatch;
import io.joshuasalcedo.wikijs.api.model.ImportPreflight;
import io.joshuasalcedo.wikijs.api.model.ImportSession;
import io.joshuasalcedo.wikijs.api.model.ImportSummary;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class ImportApi {

    private final WikiJsClient client;

    ImportApi(WikiJsClient client) {
        this.client = client;
    }

    /// Check a backup package before importing it
    ///
    /// `POST /_api/import/preflight`
    ///
    /// Everything answerable from `manifest.json` alone — the container version, the source kind, that every stream it promises has a path and a schema this wiki can read, and that the target site exists. The browser has the manifest in hand within a second of opening the file, whatever the rest of it weighs, so this is what fails an unreadable eight-gigabyte package immediately rather than forty minutes in.
    ///
    /// `errors` stops the import; `warnings` are things it will carry on past and the operator should see first — including anything the exporter itself could not represent.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<ImportPreflight> postImportPreflight(
            PostImportPreflightRequest body,
            ResponseHandler<ImportPreflight> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/preflight")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Open an import session
    ///
    /// `POST /_api/import/sessions`
    ///
    /// Settles once what every later batch depends on: which target site each package site lands in, what the operator chose to bring over, and whether an existing record is replaced.
    ///
    /// The session is a row rather than server memory, so a batch may be answered by any instance of an HA set and a browser that was interrupted can ask where it got to.
    ///
    /// It also carries the UUID namespace this import derives record ids in, and that namespace is a function of the source wiki and the target site rather than of the session — so an import that fell over can simply be run again from the top without laying down a second copy of every comment and every history entry.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<ImportSession> postImportSessions(
            PostImportSessionsRequest body,
            ResponseHandler<ImportSession> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/sessions")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Read an import session
    ///
    /// `GET /_api/import/sessions/{sessionId}`
    ///
    /// What has been written so far, per stream, and everything the import could not carry. This is what a browser that was interrupted reads to find its place: records are keyed so that replaying one is an upsert, so resuming is replaying from the last counted batch.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<ImportSession> getImportSessionsBySessionId(
            UUID sessionId,
            ResponseHandler<ImportSession> handler) {
        return client.call(ApiRequest.of("GET", "/_api/import/sessions/{sessionId}")
                        .path("sessionId", sessionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Upload one of a package’s blobs
    ///
    /// `POST /_api/import/sessions/{sessionId}/blobs/{digest}`
    ///
    /// The body is the file itself, not a multipart form — send the bytes with `Content-Type: application/octet-stream`. At most 2 GB.
    ///
    /// The path segment is the file's SHA-256, which is also what names it inside the package, and it is **verified** rather than trusted: the name being the checksum is the whole of what content addressing establishes.
    ///
    /// Blobs are uploaded before the metadata that references them, and once each however many records point at the same bytes. They wait in a staging directory that `finish` removes.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostImportSessionsBlobsByDigestResponse> postImportSessionsBlobsByDigest(
            UUID sessionId,
            String digest,
            Upload upload,
            ResponseHandler<PostImportSessionsBlobsByDigestResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/sessions/{sessionId}/blobs/{digest}")
                        .path("sessionId", sessionId)
                        .path("digest", digest)
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// Upload a file the sender has not hashed
    ///
    /// `POST /_api/import/sessions/{sessionId}/uploads`
    ///
    /// For a source that names its files by something other than their contents — a Confluence backup names an attachment by its file-store id. The body is the file itself, sent with `Content-Type: application/octet-stream`, at most 2 GB.
    ///
    /// The server hashes it and stages it exactly as the blob route does, and answers with the SHA-256 a record then refers to it by. Hashing in the browser needs `crypto.subtle`, which only exists in a secure context, so a wiki served over plain HTTP could not use the other route for this.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostImportSessionsUploadsResponse> postImportSessionsUploads(
            UUID sessionId,
            Upload upload,
            ResponseHandler<PostImportSessionsUploadsResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/sessions/{sessionId}/uploads")
                        .path("sessionId", sessionId)
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// Find the accounts that match a source's authors
    ///
    /// `POST /_api/import/match-users`
    ///
    /// The accounts here whose email address is one of those given, for **Import from Confluence** and **Import from DokuWiki** to suggest as each author's match before the operator decides. A Confluence XML backup and a DokuWiki user file carry addresses; a Confluence Cloud (CSV) backup names its people by account id alone, and its authors are matched by hand. The guest account is never matched.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<PostImportMatchUsersResponseItem>> postImportMatchUsers(
            PostImportMatchUsersRequest body,
            ResponseHandler<List<PostImportMatchUsersResponseItem>> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/match-users")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Write a batch of instance-wide records
    ///
    /// `POST /_api/import/sessions/{sessionId}/streams/{stream}`
    ///
    /// Users, groups and locales belong to the wiki rather than to any one site, which is why the session is not itself under a site.
    ///
    /// At most 500 records and 16 MB per request. A stream whose content kind the session was not opened for is refused rather than ignored, and a stream name this wiki has no reader for is refused too — a batch that was quietly dropped is a migration that quietly lost something.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<ImportBatch> postImportSessionsStreamsByStream(
            UUID sessionId,
            PostImportSessionsStreamsByStreamStream stream,
            PostImportSessionsStreamsByStreamRequest body,
            ResponseHandler<ImportBatch> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/sessions/{sessionId}/streams/{stream}")
                        .path("sessionId", sessionId)
                        .path("stream", stream)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Write a batch of records belonging to one site
    ///
    /// `POST /_api/import/sessions/{sessionId}/sites/{siteId}/streams/{stream}`
    ///
    /// The site is a target site on THIS instance, one the session was opened for — a package site the operator did not map is never read.
    ///
    /// At most 500 records and 16 MB per request; a batch of pages or of page history is a batch of whole documents, so the byte ceiling is usually what a caller meets first.
    ///
    /// Order matters between these streams and is the caller's to keep: folders and the site's own settings, then blobs, then pages, then the history and comments that hang off them, then the assets those blobs belong to, then navigation. A record whose page was not imported is skipped rather than failing its batch.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<ImportBatch> postImportSessionsSitesStreamsByStream(
            UUID sessionId,
            UUID siteId,
            PostImportSessionsSitesStreamsByStreamStream stream,
            PostImportSessionsSitesStreamsByStreamRequest body,
            ResponseHandler<ImportBatch> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/sessions/{sessionId}/sites/{siteId}/streams/{stream}")
                        .path("sessionId", sessionId)
                        .path("siteId", siteId)
                        .path("stream", stream)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Close an import session
    ///
    /// `POST /_api/import/sessions/{sessionId}/finish`
    ///
    /// Drops the staged blobs and reports what happened. Nothing is rebuilt: every model the records went through did its own bookkeeping as it wrote — the tree entry, the storage-target copies, the search index, the queued render.
    ///
    /// The two counts at the end are what an operator has to know about a 2.x import. A page arrives with no HTML, because a 2.x render is 2.x’s output and would be wrong here in ways nothing could later detect, so it carries a placeholder until the render queue reaches it — one headless browser, one page at a time. `unrenderable` is the pages this wiki has no server-side renderer for at all; those keep their placeholder until somebody opens and saves them, which is a to-do list rather than a failure.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<ImportSummary> postImportSessionsFinish(
            UUID sessionId,
            ResponseHandler<ImportSummary> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/sessions/{sessionId}/finish")
                        .path("sessionId", sessionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Close an import session that failed
    ///
    /// `POST /_api/import/sessions/{sessionId}/abandon`
    ///
    /// What the browser sends when an import stops partway — a request that failed, a package that could not be read. The session is marked `failed` and its staged blobs are removed rather than left on disk until the daily sweep.
    ///
    /// Nothing already written is undone. Records are keyed so that replaying one is an upsert, and the keys belong to the package and the target site rather than to the session, so running the import again in a new session carries on over what landed. A session that already finished cannot be abandoned.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostImportSessionsAbandonResponse> postImportSessionsAbandon(
            UUID sessionId,
            ResponseHandler<PostImportSessionsAbandonResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/sessions/{sessionId}/abandon")
                        .path("sessionId", sessionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Import a HedgeDoc instance as live notes
    ///
    /// `POST /_api/import/hedgedoc`
    ///
    /// Reads a HedgeDoc 1.x database directly and brings it into a site as live notes, answering with its progress as newline-delimited JSON while it runs: `{ type: "log", level, key, params }` lines — `key` under `admin.utilities.hedgedocImport.log` — `{ type: "progress", value }` from 0 to 1, and a closing `{ type: "done", summary }`. A failure is a log line of level `error` followed by `done`, never a failed request.
    ///
    /// Every HedgeDoc account becomes an account here, matched by address (a local account’s `email`, an OAuth2 one’s first `profile.emails` or `profile.email`); one already here is used as it is, and a new one has no password. Every note becomes a live note under the key its old URL had — its alias, or its encoded id — with every other name it answered to (its shortid, its encoded id beside an alias, an alias that is not a valid key) kept as an old name `notes/_resolve` finds it by. Revisions are rebuilt from HedgeDoc’s patches into whole copies. A note empty now and in all its history is skipped.
    ///
    /// A note already on the site under the same key is skipped, or replaced with `overwrite`. Running the import again recognises the notes it brought in before, so a run that stopped is resumed by starting it again. Closing the connection stops it after the note being written.
    ///
    /// Images whose URL starts with one of `uploadPrefixes` are copied into the note they appear in, and every mention — in the note and its revisions — is pointed at the copy; one on a private address has to be in `security.privateFetchAllowList`.
    ///
    /// The connection string is used for this request only and stored nowhere.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<String> postImportHedgedoc(
            PostImportHedgedocRequest body,
            ResponseHandler<String> handler) {
        return client.call(ApiRequest.of("POST", "/_api/import/hedgedoc")
                        .json(body)
                        .longRunning(),
                new TypeReference<>() {
                }, handler);
    }

    /// @param manifest Required.
    /// @param siteId Required.
    public record PostImportPreflightRequest(
            Map<String, Object> manifest,
            UUID siteId
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Map<String, Object> manifest;
            private UUID siteId;

            public Builder manifest(Map<String, Object> manifest) {
                this.manifest = manifest;
                return this;
            }

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public PostImportPreflightRequest build() {
                return new PostImportPreflightRequest(manifest, siteId);
            }
        }
    }

    /// @param source Required. `wikijs2` for a `.wkbackup` package (`manifest.source.kind`); `confluence` for a Confluence backup read by the browser — whose site streams are `index`, `tree`, `assets`, `pages`, `page-history` and `comments`, in that order, in the record shapes documented in `models/importConfluence.ts`; `dokuwiki` for a DokuWiki data directory read by the browser — `index`, `tree`, `assets`, `pages` and `page-history`, documented in `models/importDokuwiki.ts`; `xwiki` for an XWiki XAR export read by the browser — `index`, `tree`, `assets`, `pages`, `page-history` and `comments`, documented in `models/importXwiki.ts`; or `mediawiki` for a MediaWiki XML dump read by the browser — `index`, `tree`, `assets`, `pages` and `page-history`, documented in `models/importMediawiki.ts`.
    /// @param sourceInstanceId `manifest.source.instanceId`. Part of the namespace this import derives record ids in, so that two different source wikis imported into one site cannot derive the same id for two different comments.
    /// @param sites Required.
    /// @param includes Required. Settings are not importable — which 2.x key means what in 3.x is being settled separately.
    /// @param htmlConversion What to do with a page 2.x wrote as HTML — its WYSIWYG and code editors, which 3.x has no equivalent of — or with every page of a Confluence, DokuWiki, XWiki or MediaWiki import, which arrives as HTML once converted. `markdown` converts it and files it under the visual editor, so it stays editable the way it was written. `html` keeps the HTML exactly as it stands: it renders identically, but the page is only editable as source.
    /// @param editor The editor a DokuWiki, XWiki or MediaWiki import files its pages under once they are converted to markdown. Both render the same markdown identically; `visual` edits the formatted page directly, `markdown` edits the markdown source beside a preview. Ignored when `htmlConversion` is `html`, which always lands in the markdown editor, and by every other source.
    /// @param users For a source that brings no accounts of its own (Confluence, DokuWiki, XWiki, MediaWiki): which account here each of its authors is, by the id the source knows them by — a DokuWiki login name, the profile document of an XWiki user (`XWiki.jdoe`), a MediaWiki user name. An author left out is attributed to whoever runs the import.
    public record PostImportSessionsRequest(
            Source source,
            String sourceInstanceId,
            List<SitesItem> sites,
            List<IncludesItem> includes,
            Boolean overwrite,
            HtmlConversion htmlConversion,
            Editor editor,
            List<UsersItem> users
    ) {

        /// `wikijs2` for a `.wkbackup` package (`manifest.source.kind`); `confluence` for a Confluence backup read by the browser — whose site streams are `index`, `tree`, `assets`, `pages`, `page-history` and `comments`, in that order, in the record shapes documented in `models/importConfluence.ts`; `dokuwiki` for a DokuWiki data directory read by the browser — `index`, `tree`, `assets`, `pages` and `page-history`, documented in `models/importDokuwiki.ts`; `xwiki` for an XWiki XAR export read by the browser — `index`, `tree`, `assets`, `pages`, `page-history` and `comments`, documented in `models/importXwiki.ts`; or `mediawiki` for a MediaWiki XML dump read by the browser — `index`, `tree`, `assets`, `pages` and `page-history`, documented in `models/importMediawiki.ts`.
        public enum Source {
            WIKIJS2("wikijs2"),
            CONFLUENCE("confluence"),
            DOKUWIKI("dokuwiki"),
            XWIKI("xwiki"),
            MEDIAWIKI("mediawiki");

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

        /// @param sourceId Required.
        /// @param siteId Required.
        public record SitesItem(
                String sourceId,
                UUID siteId
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String sourceId;
                private UUID siteId;

                public Builder sourceId(String sourceId) {
                    this.sourceId = sourceId;
                    return this;
                }

                public Builder siteId(UUID siteId) {
                    this.siteId = siteId;
                    return this;
                }

                public SitesItem build() {
                    return new SitesItem(sourceId, siteId);
                }
            }
        }

        public enum IncludesItem {
            ASSETS("assets"),
            PAGES("pages"),
            COMMENTS("comments"),
            HISTORY("history"),
            GROUPS("groups"),
            USERS("users"),
            NAVIGATION("navigation"),
            SETTINGS("settings");

            private final String value;

            IncludesItem(String value) {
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

        /// What to do with a page 2.x wrote as HTML — its WYSIWYG and code editors, which 3.x has no equivalent of — or with every page of a Confluence, DokuWiki, XWiki or MediaWiki import, which arrives as HTML once converted. `markdown` converts it and files it under the visual editor, so it stays editable the way it was written. `html` keeps the HTML exactly as it stands: it renders identically, but the page is only editable as source.
        public enum HtmlConversion {
            MARKDOWN("markdown"),
            HTML("html");

            private final String value;

            HtmlConversion(String value) {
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

        /// The editor a DokuWiki, XWiki or MediaWiki import files its pages under once they are converted to markdown. Both render the same markdown identically; `visual` edits the formatted page directly, `markdown` edits the markdown source beside a preview. Ignored when `htmlConversion` is `html`, which always lands in the markdown editor, and by every other source.
        public enum Editor {
            VISUAL("visual"),
            MARKDOWN("markdown");

            private final String value;

            Editor(String value) {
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

        /// @param sourceId Required.
        /// @param userId Required.
        public record UsersItem(
                String sourceId,
                UUID userId
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String sourceId;
                private UUID userId;

                public Builder sourceId(String sourceId) {
                    this.sourceId = sourceId;
                    return this;
                }

                public Builder userId(UUID userId) {
                    this.userId = userId;
                    return this;
                }

                public UsersItem build() {
                    return new UsersItem(sourceId, userId);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Source source;
            private String sourceInstanceId;
            private List<SitesItem> sites;
            private List<IncludesItem> includes;
            private Boolean overwrite;
            private HtmlConversion htmlConversion;
            private Editor editor;
            private List<UsersItem> users;

            public Builder source(Source source) {
                this.source = source;
                return this;
            }

            public Builder sourceInstanceId(String sourceInstanceId) {
                this.sourceInstanceId = sourceInstanceId;
                return this;
            }

            public Builder sites(List<SitesItem> sites) {
                this.sites = sites;
                return this;
            }

            public Builder includes(List<IncludesItem> includes) {
                this.includes = includes;
                return this;
            }

            public Builder overwrite(Boolean overwrite) {
                this.overwrite = overwrite;
                return this;
            }

            public Builder htmlConversion(HtmlConversion htmlConversion) {
                this.htmlConversion = htmlConversion;
                return this;
            }

            public Builder editor(Editor editor) {
                this.editor = editor;
                return this;
            }

            public Builder users(List<UsersItem> users) {
                this.users = users;
                return this;
            }

            public PostImportSessionsRequest build() {
                return new PostImportSessionsRequest(source, sourceInstanceId, sites, includes, overwrite, htmlConversion, editor, users);
            }
        }
    }

    /// Blob staged
    public record PostImportSessionsBlobsByDigestResponse(
            Boolean ok,
            Long bytes
    ) {
    }

    /// File staged
    public record PostImportSessionsUploadsResponse(
            String digest,
            Long bytes
    ) {
    }

    /// @param emails Required.
    public record PostImportMatchUsersRequest(
            List<String> emails
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<String> emails;

            public Builder emails(List<String> emails) {
                this.emails = emails;
                return this;
            }

            public PostImportMatchUsersRequest build() {
                return new PostImportMatchUsersRequest(emails);
            }
        }
    }

    public record PostImportMatchUsersResponseItem(
            String email,
            UUID id,
            String name
    ) {
    }

    public enum PostImportSessionsStreamsByStreamStream {
        LOCALES("locales"),
        GROUPS("groups"),
        USERS("users");

        private final String value;

        PostImportSessionsStreamsByStreamStream(String value) {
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

    /// @param records Required.
    public record PostImportSessionsStreamsByStreamRequest(
            List<Map<String, Object>> records
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<Map<String, Object>> records;

            public Builder records(List<Map<String, Object>> records) {
                this.records = records;
                return this;
            }

            public PostImportSessionsStreamsByStreamRequest build() {
                return new PostImportSessionsStreamsByStreamRequest(records);
            }
        }
    }

    public enum PostImportSessionsSitesStreamsByStreamStream {
        INDEX("index"),
        TREE("tree"),
        SITE("site"),
        PAGES("pages"),
        PAGE_HISTORY("page-history"),
        ASSETS("assets"),
        COMMENTS("comments"),
        NAVIGATION("navigation");

        private final String value;

        PostImportSessionsSitesStreamsByStreamStream(String value) {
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

    /// @param records Required.
    public record PostImportSessionsSitesStreamsByStreamRequest(
            List<Map<String, Object>> records
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<Map<String, Object>> records;

            public Builder records(List<Map<String, Object>> records) {
                this.records = records;
                return this;
            }

            public PostImportSessionsSitesStreamsByStreamRequest build() {
                return new PostImportSessionsSitesStreamsByStreamRequest(records);
            }
        }
    }

    /// Session closed as failed
    public record PostImportSessionsAbandonResponse(
            Boolean ok
    ) {
    }

    /// @param connectionString Required. e.g. `postgresql://user:password@host:5432/hedgedoc`
    /// @param siteId Required.
    /// @param uploadPrefixes Where HedgeDoc served its uploads from, e.g. `https://notes.example.org/uploads/`. Images under none of them are left where they are.
    public record PostImportHedgedocRequest(
            String connectionString,
            UUID siteId,
            Boolean overwrite,
            List<String> uploadPrefixes
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String connectionString;
            private UUID siteId;
            private Boolean overwrite;
            private List<String> uploadPrefixes;

            public Builder connectionString(String connectionString) {
                this.connectionString = connectionString;
                return this;
            }

            public Builder siteId(UUID siteId) {
                this.siteId = siteId;
                return this;
            }

            public Builder overwrite(Boolean overwrite) {
                this.overwrite = overwrite;
                return this;
            }

            public Builder uploadPrefixes(List<String> uploadPrefixes) {
                this.uploadPrefixes = uploadPrefixes;
                return this;
            }

            public PostImportHedgedocRequest build() {
                return new PostImportHedgedocRequest(connectionString, siteId, overwrite, uploadPrefixes);
            }
        }
    }
}
