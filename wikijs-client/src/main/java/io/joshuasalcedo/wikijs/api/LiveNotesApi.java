// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class LiveNotesApi {

    private final WikiJsClient client;

    LiveNotesApi(WikiJsClient client) {
        this.client = client;
    }

    /// What the caller may do with live notes
    ///
    /// `GET /_api/sites/{siteId}/notes/_access`
    ///
    /// Whether the site has live notes, and whether the caller may read them and create and write in them. This is what decides whether the interface offers live notes at all, and is asked once per site and session.
    ///
    /// `read:notes` and `write:notes` are page permissions whose rule’s path is ignored, asked in the site’s primary locale. `write:notes` implies `read:notes`, and is never a guest’s.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotesAccessResponse> getNotesAccess(
            UUID siteId,
            ResponseHandler<GetNotesAccessResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes/_access")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Find a live note by any name it answers to
    ///
    /// `GET /_api/sites/{siteId}/notes/_resolve`
    ///
    /// The note keyed `ref`, or failing that the imported note that was called `ref` where it came from: a HedgeDoc note’s shortid (its `/s/` and `/p/` URLs), its encoded id when it had an alias, or a name that is not a valid key. Answers as `GET /sites/:siteId/notes/:key` does, so the caller learns the note’s key and can go to `/n/<key>`.
    ///
    /// An old name is a credential exactly as the key is — the old wiki opened the note from any of them — so the same rights apply: `read:notes`, and a private note answers 403 `notePrivate` to everybody but its owners. Nothing lists the old names.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotesResolveResponse> getNotesResolve(
            UUID siteId,
            String ref,
            ResponseHandler<GetNotesResolveResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes/_resolve")
                        .path("siteId", siteId)
                        .query("ref", ref),
                new TypeReference<>() {
                }, handler);
    }

    /// List my live notes
    ///
    /// `GET /_api/sites/{siteId}/notes`
    ///
    /// The live notes the caller created on this site, newest first. Only ever the caller’s own: a note’s key is its credential, and nobody else’s is listed anywhere.
    ///
    /// Needs a signed-in account holding `read:notes`, not `write:notes`: a creator who has since lost the right to write can still find their notes, and read them.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotesResponse> getNotes(
            UUID siteId,
            GetNotesOptions options,
            ResponseHandler<GetNotesResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes")
                        .path("siteId", siteId)
                        .query("filter", options == null ? null : options.filter())
                        .query("page", options == null ? null : options.page())
                        .query("limit", options == null ? null : options.limit()),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a live note
    ///
    /// `POST /_api/sites/{siteId}/notes`
    ///
    /// Creates an empty live note and answers with its key, which is what its URL, `/n/<key>`, is made of. A new note is `editable`: anybody who holds the key and `write:notes` can write in it, and anybody holding `read:notes` can read it — a guest included, where the guests group is granted it — so the key is 24 characters drawn from a cryptographic source and never listed anywhere. Its creator can lock it or make it private afterwards.
    ///
    /// A `key` in the body creates the note under that key instead — 1 to 64 letters, digits, hyphens and underscores, not starting with an underscore, case-sensitive — which is what visiting `/n/<key>` for a note that does not exist yet does. A key a note on the site already has, or that an imported note was called where it came from, answers 409 `noteExists`. A picked key is only as hard to guess as whoever picked it made it.
    ///
    /// A note nobody writes anything in is deleted a day after it was created.
    ///
    /// Needs a signed-in account holding `write:notes` (a page rule whose path is ignored, asked in the site’s primary locale; 403 `noteWriteForbidden` without it), and the site’s `features.liveNotes` switch, which in turn needs `features.collaborativeEditing`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostNotesResponse> postNotes(
            UUID siteId,
            PostNotesRequest body,
            ResponseHandler<PostNotesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/notes")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a live note
    ///
    /// `GET /_api/sites/{siteId}/notes/{key}`
    ///
    /// What the note at `/n/<key>` is: its id, its title — the first heading of its content — who created it and when, who last typed into it and when, its access, and what the caller may do with it. Its content is not here; an editor gets that from the collaboration room it joins.
    ///
    /// Needs `read:notes`, which a guest may be granted: a caller without it is answered 401 when signed out and 403 `notesForbidden` when signed in. A private note answers 403 `notePrivate` to everybody but its owners.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotesByKeyResponse> getNotesByKey(
            UUID siteId,
            String key,
            ResponseHandler<GetNotesByKeyResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes/{key}")
                        .path("siteId", siteId)
                        .path("key", key),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a live note
    ///
    /// `DELETE /_api/sites/{siteId}/notes/{key}`
    ///
    /// Deletes the note at `/n/<key>`, every revision of it and every image added to it. Anybody still editing it is disconnected, on every instance, and told the note is gone.
    ///
    /// Only the account that created the note may delete it, while it holds `write:notes`, or one holding `manage:system`. Holding the key lets somebody write in a note; it does not let them delete it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteNotesByKeyResponse> deleteNotesByKey(
            UUID siteId,
            String key,
            ResponseHandler<DeleteNotesByKeyResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/notes/{key}")
                        .path("siteId", siteId)
                        .path("key", key),
                new TypeReference<>() {
                }, handler);
    }

    /// List the revisions of a live note
    ///
    /// `GET /_api/sites/{siteId}/notes/{key}/revisions`
    ///
    /// The note as it stood over time, newest first: one revision per few minutes of writing, and one whenever the last participant leaves. Each names who wrote into the note since the revision before it, and how long the content was; the content itself is fetched one revision at a time.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetNotesRevisionsResponseItem>> getNotesRevisions(
            UUID siteId,
            String key,
            ResponseHandler<List<GetNotesRevisionsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes/{key}/revisions")
                        .path("siteId", siteId)
                        .path("key", key),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a revision of a live note
    ///
    /// `GET /_api/sites/{siteId}/notes/{key}/revisions/{revisionId}`
    ///
    /// The markdown source of the note as it stood at one revision.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotesRevisionsByRevisionIdResponse> getNotesRevisionsByRevisionId(
            UUID siteId,
            String key,
            UUID revisionId,
            ResponseHandler<GetNotesRevisionsByRevisionIdResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes/{key}/revisions/{revisionId}")
                        .path("siteId", siteId)
                        .path("key", key)
                        .path("revisionId", revisionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Add an image to a live note
    ///
    /// `POST /_api/sites/{siteId}/notes/{key}/images`
    ///
    /// The body is the image itself, not a multipart form. At most 10 MB. PNG, JPEG, GIF, WebP or SVG, decided by the bytes rather than the `Content-Type` — anything else is refused. An SVG is sanitized first when the security settings say to scan SVG uploads.
    ///
    /// The image is stored under a random name in a folder of the site that no listing shows, and wherever else the site stores images, and answers with the URL to put in the note: `/_files/n/<uuid>.<ext>`, which anybody who may read the site’s live notes can load. It is deleted with the note.
    ///
    /// Needs write access to the note, and so `write:notes`. Never a guest’s.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param upload the file to send
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostNotesImagesResponse> postNotesImages(
            UUID siteId,
            String key,
            Upload upload,
            ResponseHandler<PostNotesImagesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/notes/{key}/images")
                        .path("siteId", siteId)
                        .path("key", key)
                        .upload(upload),
                new TypeReference<>() {
                }, handler);
    }

    /// Change who may read and write a live note
    ///
    /// `PUT /_api/sites/{siteId}/notes/{key}/access`
    ///
    /// What everybody but the note’s owners may do with it: `editable` (read and write — the default), `locked` (read only) or `private` (nothing; the note answers 403 `notePrivate`). Its owners — whoever created it, while they hold `write:notes`, and `manage:system` — may always do everything; `read:notes` and `write:notes` still bound what everybody else may do.
    ///
    /// Everybody else in the note when it changes is disconnected, on every instance, and rejoins as whatever they now are. The owners’ own sessions are untouched.
    ///
    /// Only an owner may change it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutNotesAccessResponse> putNotesAccess(
            UUID siteId,
            String key,
            PutNotesAccessRequest body,
            ResponseHandler<PutNotesAccessResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/notes/{key}/access")
                        .path("siteId", siteId)
                        .path("key", key)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List live notes for spam review
    ///
    /// `GET /_api/sites/{siteId}/notes/_review`
    ///
    /// Every live note on the site that has any content, newest first, with the first lines of each and the account that created it. For reviewing notes for spam, and the one listing that carries other people’s keys — which is why it takes `manage:system`, already an owner of every note. Works whether or not the site has live notes switched on.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param page Optional, may be null.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotesReviewResponse> getNotesReview(
            UUID siteId,
            Long page,
            Long limit,
            ResponseHandler<GetNotesReviewResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes/_review")
                        .path("siteId", siteId)
                        .query("page", page)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a live note’s content for spam review
    ///
    /// `GET /_api/sites/{siteId}/notes/_review/{noteId}`
    ///
    /// The whole markdown content of one note, by its id, for a moderator to read before marking it.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotesReviewByNoteIdResponse> getNotesReviewByNoteId(
            UUID siteId,
            UUID noteId,
            ResponseHandler<GetNotesReviewByNoteIdResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notes/_review/{noteId}")
                        .path("siteId", siteId)
                        .path("noteId", noteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete live notes marked as spam
    ///
    /// `POST /_api/sites/{siteId}/notes/_review/purge`
    ///
    /// Deletes the given notes, each with its revisions and images, disconnecting anybody still in one, and with `banUsers` deactivates the accounts that created them and ends their sessions. Answers with what was done, for the report a moderator keeps or hands to other systems: each note’s path, title and creation time, and each banned account’s id, name, email and the addresses the audit log has seen it use, most recent first.
    ///
    /// Never banned, and listed in `skippedUsers` instead: system accounts, the caller, and members of any group holding an elevated permission (`elevated`) — an administrator is deactivated from the user editor, one at a time, or not at all. Ids of notes not on the site are ignored.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostNotesReviewPurgeResponse> postNotesReviewPurge(
            UUID siteId,
            PostNotesReviewPurgeRequest body,
            ResponseHandler<PostNotesReviewPurgeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/notes/_review/purge")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Live notes access of the caller
    ///
    /// @param enabled The site’s `features.liveNotes` switch, together with `features.collaborativeEditing`.
    /// @param canRead Whether the caller may open a note from its link: `read:notes`.
    /// @param canWrite Whether the caller may create notes and write in them: `write:notes`.
    public record GetNotesAccessResponse(
            Boolean enabled,
            Boolean canRead,
            Boolean canWrite
    ) {
    }

    /// @param access What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
    /// @param canManage Whether the caller may change the note’s access and delete it: its creator while they hold `write:notes`, or `manage:system`.
    /// @param canWrite Whether the caller may write in the note.
    /// @param updatedAt When somebody last typed into the note.
    /// @param creator Who created the note. Null once that account is deleted.
    /// @param lastEditor Who typed into the note last. Null for a note nobody has typed into yet, or once that account is deleted.
    public record GetNotesResolveResponse(
            UUID id,
            String key,
            String title,
            Access access,
            Boolean canManage,
            Boolean canWrite,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            Creator creator,
            LastEditor lastEditor
    ) {

        /// What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
        public enum Access {
            EDITABLE("editable"),
            LOCKED("locked"),
            PRIVATE("private");

            private final String value;

            Access(String value) {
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

        /// Who created the note. Null once that account is deleted.
        public record Creator(
                UUID id,
                String name
        ) {
        }

        /// Who typed into the note last. Null for a note nobody has typed into yet, or once that account is deleted.
        public record LastEditor(
                UUID id,
                String name
        ) {
        }
    }

    /// @param filter Matched against the title, case-insensitively.
    public record GetNotesOptions(
            String filter,
            Long page,
            Long limit
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String filter;
            private Long page;
            private Long limit;

            public Builder filter(String filter) {
                this.filter = filter;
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

            public GetNotesOptions build() {
                return new GetNotesOptions(filter, page, limit);
            }
        }
    }

    public record GetNotesResponse(
            Long page,
            Long limit,
            Long total,
            List<NotesItem> notes
    ) {

        /// @param access What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
        /// @param updatedAt When somebody last typed into the note.
        public record NotesItem(
                UUID id,
                String key,
                String title,
                Access access,
                OffsetDateTime createdAt,
                OffsetDateTime updatedAt
        ) {

            /// What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
            public enum Access {
                EDITABLE("editable"),
                LOCKED("locked"),
                PRIVATE("private");

                private final String value;

                Access(String value) {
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

    /// @param key The key to create the note under. Left out, one is generated.
    public record PostNotesRequest(
            String key
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String key;

            public Builder key(String key) {
                this.key = key;
                return this;
            }

            public PostNotesRequest build() {
                return new PostNotesRequest(key);
            }
        }
    }

    /// The note was created
    public record PostNotesResponse(
            Boolean ok,
            Note note
    ) {

        /// @param access What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
        /// @param canManage Whether the caller may change the note’s access and delete it: its creator while they hold `write:notes`, or `manage:system`.
        /// @param canWrite Whether the caller may write in the note.
        /// @param updatedAt When somebody last typed into the note.
        /// @param creator Who created the note. Null once that account is deleted.
        /// @param lastEditor Who typed into the note last. Null for a note nobody has typed into yet, or once that account is deleted.
        public record Note(
                UUID id,
                String key,
                String title,
                Access access,
                Boolean canManage,
                Boolean canWrite,
                OffsetDateTime createdAt,
                OffsetDateTime updatedAt,
                Creator creator,
                LastEditor lastEditor
        ) {

            /// What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
            public enum Access {
                EDITABLE("editable"),
                LOCKED("locked"),
                PRIVATE("private");

                private final String value;

                Access(String value) {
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

            /// Who created the note. Null once that account is deleted.
            public record Creator(
                    UUID id,
                    String name
            ) {
            }

            /// Who typed into the note last. Null for a note nobody has typed into yet, or once that account is deleted.
            public record LastEditor(
                    UUID id,
                    String name
            ) {
            }
        }
    }

    /// @param access What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
    /// @param canManage Whether the caller may change the note’s access and delete it: its creator while they hold `write:notes`, or `manage:system`.
    /// @param canWrite Whether the caller may write in the note.
    /// @param updatedAt When somebody last typed into the note.
    /// @param creator Who created the note. Null once that account is deleted.
    /// @param lastEditor Who typed into the note last. Null for a note nobody has typed into yet, or once that account is deleted.
    public record GetNotesByKeyResponse(
            UUID id,
            String key,
            String title,
            Access access,
            Boolean canManage,
            Boolean canWrite,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            Creator creator,
            LastEditor lastEditor
    ) {

        /// What everybody but the note’s owners may do: `editable` (read and write), `locked` (read), `private` (nothing).
        public enum Access {
            EDITABLE("editable"),
            LOCKED("locked"),
            PRIVATE("private");

            private final String value;

            Access(String value) {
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

        /// Who created the note. Null once that account is deleted.
        public record Creator(
                UUID id,
                String name
        ) {
        }

        /// Who typed into the note last. Null for a note nobody has typed into yet, or once that account is deleted.
        public record LastEditor(
                UUID id,
                String name
        ) {
        }
    }

    /// The note was deleted
    public record DeleteNotesByKeyResponse(
            Boolean ok
    ) {
    }

    public record GetNotesRevisionsResponseItem(
            UUID id,
            Long length,
            OffsetDateTime createdAt,
            List<AuthorsItem> authors
    ) {

        public record AuthorsItem(
                UUID id,
                String name
        ) {
        }
    }

    public record GetNotesRevisionsByRevisionIdResponse(
            UUID id,
            String content,
            OffsetDateTime createdAt
    ) {
    }

    /// The image was added
    ///
    /// @param url Where the image is served from, as a path from the site root.
    public record PostNotesImagesResponse(
            Boolean ok,
            String url
    ) {
    }

    /// @param access Required.
    public record PutNotesAccessRequest(
            Access access
    ) {

        public enum Access {
            EDITABLE("editable"),
            LOCKED("locked"),
            PRIVATE("private");

            private final String value;

            Access(String value) {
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

            private Access access;

            public Builder access(Access access) {
                this.access = access;
                return this;
            }

            public PutNotesAccessRequest build() {
                return new PutNotesAccessRequest(access);
            }
        }
    }

    /// The access was changed
    public record PutNotesAccessResponse(
            Boolean ok,
            Access access
    ) {

        public enum Access {
            EDITABLE("editable"),
            LOCKED("locked"),
            PRIVATE("private");

            private final String value;

            Access(String value) {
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

    public record GetNotesReviewResponse(
            Long page,
            Long limit,
            Long total,
            List<NotesItem> notes
    ) {

        /// @param excerpt The first few lines of the content that say anything, blank lines and the title heading left out.
        /// @param updatedAt When somebody last typed into the note.
        public record NotesItem(
                UUID id,
                String key,
                String title,
                String excerpt,
                OffsetDateTime createdAt,
                OffsetDateTime updatedAt,
                Creator creator
        ) {

            public record Creator(
                    UUID id,
                    String name,
                    String email,
                    Boolean isActive
            ) {
            }
        }
    }

    public record GetNotesReviewByNoteIdResponse(
            UUID id,
            String title,
            String content,
            OffsetDateTime createdAt
    ) {
    }

    /// @param noteIds Required.
    /// @param banUsers Deactivate the accounts that created the notes, too.
    public record PostNotesReviewPurgeRequest(
            List<UUID> noteIds,
            Boolean banUsers
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<UUID> noteIds;
            private Boolean banUsers;

            public Builder noteIds(List<UUID> noteIds) {
                this.noteIds = noteIds;
                return this;
            }

            public Builder banUsers(Boolean banUsers) {
                this.banUsers = banUsers;
                return this;
            }

            public PostNotesReviewPurgeRequest build() {
                return new PostNotesReviewPurgeRequest(noteIds, banUsers);
            }
        }
    }

    /// @param failedNotes Notes that were found but could not be deleted. Logged on the server.
    public record PostNotesReviewPurgeResponse(
            Boolean ok,
            List<DeletedNotesItem> deletedNotes,
            Long failedNotes,
            List<BannedUsersItem> bannedUsers,
            List<SkippedUsersItem> skippedUsers
    ) {

        /// @param path `/n/<key>`
        public record DeletedNotesItem(
                UUID id,
                String path,
                String title,
                OffsetDateTime createdAt
        ) {
        }

        /// @param ips Addresses the audit log has recorded for the account, most recently used first. Empty when its entries have been purged.
        public record BannedUsersItem(
                UUID id,
                String name,
                String email,
                List<String> ips
        ) {
        }

        public record SkippedUsersItem(
                UUID id,
                String name,
                String email,
                Reason reason
        ) {

            public enum Reason {
                SYSTEM("system"),
                SELF("self"),
                ELEVATED("elevated");

                private final String value;

                Reason(String value) {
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
