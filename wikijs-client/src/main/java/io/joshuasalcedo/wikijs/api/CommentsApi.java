// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.AuthoredComment;
import io.joshuasalcedo.wikijs.api.model.Comment;
import io.joshuasalcedo.wikijs.api.model.CommentAnchor;
import io.joshuasalcedo.wikijs.api.model.CommentAnnotation;
import io.joshuasalcedo.wikijs.api.model.CommentsProvider;
import io.joshuasalcedo.wikijs.api.model.CommentsProviderInput;
import io.joshuasalcedo.wikijs.api.model.MentionTarget;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class CommentsApi {

    private final WikiJsClient client;

    CommentsApi(WikiJsClient client) {
        this.client = client;
    }

    /// Get the comments configuration of a site
    ///
    /// `GET /_api/sites/{siteId}/comments`
    ///
    /// The provider this site uses, plus one entry per provider that could be selected — the wiki’s own first, then every module installed in `modules/comments` — each with the values this site has configured for it.
    ///
    /// Sensitive props are masked: the built-in provider’s Akismet key comes back as a fixed placeholder, and sending that placeholder back keeps the stored key.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetCommentsResponse> getComments(
            UUID siteId,
            ResponseHandler<GetCommentsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/comments")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the comments configuration of a site
    ///
    /// `PUT /_api/sites/{siteId}/comments`
    ///
    /// Selects the provider and writes whatever configuration came with it. The providers not mentioned keep what they had, so trying another one and coming back finds a form that is still filled in.
    ///
    /// Everything is validated before any of it is written, so a rejected request changes nothing. A saved change applies to the next page view, on every instance.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutCommentsResponse> putComments(
            UUID siteId,
            PutCommentsRequest body,
            ResponseHandler<PutCommentsResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/comments")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List the comments of a page
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageId}/comments`
    ///
    /// Every comment on the page, oldest first and flat — the one level of nesting is assembled by the client from `parentId`, which keeps a reply beside the comment it answers however old that comment is.
    ///
    /// Only for a site using the built-in provider; a site whose discussions live at a third party answers 404 here. Needs `read:pages` and `read:comments` on the page, which the guests group may hold; a page the caller may not read answers 404, as a page that is not live does. A password-protected page answers 403 until the session has unlocked it (`POST …/unlock`), as every comment route does: the discussion is behind the password along with the body.
    ///
    /// `mentions` resolves the handles written in these comments, so that a mention is drawn as a link to the right person without a lookup per `@`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesCommentsResponse> getPagesComments(
            UUID siteId,
            UUID pageId,
            ResponseHandler<GetPagesCommentsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageId}/comments")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Post a comment on a page
    ///
    /// `POST /_api/sites/{siteId}/pages/{pageId}/comments`
    ///
    /// Needs `read:pages` and `write:comments` on the page; a page the caller may not read answers 404. A rule may grant it to the guests group, in which case a name and an email address are required of whoever is posting — the email is stored but never served, and is what the spam check is given.
    ///
    /// A comment that starts a thread may carry `annotations`: passages of the article, each with a note about it. That needs a signed-in account — an annotation is resolved later by its author, and a guest has no session to be recognized by. With at least one annotation the comment’s own `content` may be empty.
    ///
    /// The site’s posting cooldown applies to everybody who is not a moderator, counted per account and per address for a guest; going over it answers 429 with `Retry-After`. With an Akismet key configured, a comment Akismet calls spam is refused.
    ///
    /// On an idea of a feedback board that is Completed or Closed, only somebody holding `review:pages` or `manage:pages` on it may post.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<Comment> postPagesComments(
            UUID siteId,
            UUID pageId,
            PostPagesCommentsRequest body,
            ResponseHandler<Comment> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/pages/{pageId}/comments")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List the comments a user has written
    ///
    /// `GET /_api/sites/{siteId}/users/{userId}/comments`
    ///
    /// The comments and replies one user wrote on this site, newest first — the Comments tab of their public profile. Each comes with a short excerpt and the page it is on.
    ///
    /// Only what the caller could open on the page itself is listed: `read:pages` and `read:comments` on the page, the page live (or one the caller may see unpublished), its password satisfied where it has one (unlocked in this session, or a caller the password does not bind), and the page still taking comments. Both the batch and `total` are counted after that, so neither says anything about comments the caller may not read. Deleted comments are never listed.
    ///
    /// Only for a site using the built-in provider; any other answers 404.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:read`
    ///
    /// @param offset Optional, may be null.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetUsersCommentsResponse> getUsersComments(
            UUID siteId,
            UUID userId,
            Long offset,
            Long limit,
            ResponseHandler<GetUsersCommentsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/users/{userId}/comments")
                        .path("siteId", siteId)
                        .path("userId", userId)
                        .query("offset", offset)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// Edit a comment
    ///
    /// `PUT /_api/sites/{siteId}/comments/{commentId}`
    ///
    /// Whoever holds `manage:comments` on the page may edit any comment on it; everybody else may edit their own, and only while they still hold `write:comments` there. Either way the caller has to be able to read the page — `read:pages` on it, and it live unless they may see it unpublished — or the comment answers 404.
    ///
    /// A guest cannot edit at all: there is no session that identifies them as the author, so `their own` has nothing to mean.
    ///
    /// Only the comment’s own text changes here. Its annotations are edited one at a time, under `/annotations/:annotationId`, and while it has any the text may be empty.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<Comment> putCommentsByCommentId(
            UUID siteId,
            UUID commentId,
            PutCommentsByCommentIdRequest body,
            ResponseHandler<Comment> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/comments/{commentId}")
                        .path("siteId", siteId)
                        .path("commentId", commentId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a comment
    ///
    /// `DELETE /_api/sites/{siteId}/comments/{commentId}`
    ///
    /// Same rule as editing: `manage:comments` on the page deletes any comment, `write:comments` deletes your own.
    ///
    /// The replies underneath stay — they are other people’s words. A comment that has any is kept as a placeholder for them (`isDeleted` in the list, with its content, author and annotations cleared), and one that has none is deleted outright. A placeholder goes on its own once the last reply under it is deleted.
    ///
    /// `withReplies` deletes the whole thread instead, replies included. That is a moderator’s call and needs `manage:comments` on the page — an author may take back their own words, not the answers to them. It is also the only way to delete a placeholder directly; without it a placeholder answers 404.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:write`
    ///
    /// @param withReplies Optional, may be null. Delete the replies under the comment too, rather than keeping them under a placeholder. Needs `manage:comments` on the page.
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteCommentsByCommentIdResponse> deleteCommentsByCommentId(
            UUID siteId,
            UUID commentId,
            Boolean withReplies,
            ResponseHandler<DeleteCommentsByCommentIdResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/comments/{commentId}")
                        .path("siteId", siteId)
                        .path("commentId", commentId)
                        .query("withReplies", withReplies),
                new TypeReference<>() {
                }, handler);
    }

    /// Edit the note of an annotation
    ///
    /// `PUT /_api/sites/{siteId}/annotations/{annotationId}`
    ///
    /// The same rule as editing the comment it belongs to: `manage:comments` on the page edits any note, and the comment’s author edits their own while they still hold `write:comments` there. As with the comment, the caller has to be able to read the page, or the annotation answers 404. The passage it is about cannot change — an annotation on a different passage is a different annotation.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<CommentAnnotation> putAnnotationsByAnnotationId(
            UUID siteId,
            UUID annotationId,
            PutAnnotationsByAnnotationIdRequest body,
            ResponseHandler<CommentAnnotation> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/annotations/{annotationId}")
                        .path("siteId", siteId)
                        .path("annotationId", annotationId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete an annotation
    ///
    /// `DELETE /_api/sites/{siteId}/annotations/{annotationId}`
    ///
    /// Takes one passage out of its comment. Whoever may resolve it may delete it: the comment’s author, and whoever holds `review:pages` or `manage:comments` on the page.
    ///
    /// A comment that was posted as annotations alone, with no text of its own, has nothing left to say once its last annotation goes — so it is deleted too, the way its author would delete it: its replies stay, under a placeholder. `commentDeleted` says when that happened.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteAnnotationsByAnnotationIdResponse> deleteAnnotationsByAnnotationId(
            UUID siteId,
            UUID annotationId,
            ResponseHandler<DeleteAnnotationsByAnnotationIdResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/annotations/{annotationId}")
                        .path("siteId", siteId)
                        .path("annotationId", annotationId),
                new TypeReference<>() {
                }, handler);
    }

    /// Resolve or reopen an annotation
    ///
    /// `PUT /_api/sites/{siteId}/annotations/{annotationId}/resolved`
    ///
    /// Marks the passage as dealt with, or open again. A resolved annotation stays in its comment, drawn as done.
    ///
    /// The comment’s author may (while they hold `write:comments` on the page), and so may whoever holds `review:pages` or `manage:comments` there — reviewing a page is acting on what was said about it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<CommentAnnotation> putAnnotationsResolved(
            UUID siteId,
            UUID annotationId,
            PutAnnotationsResolvedRequest body,
            ResponseHandler<CommentAnnotation> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/annotations/{annotationId}/resolved")
                        .path("siteId", siteId)
                        .path("annotationId", annotationId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Find users to mention in a comment
    ///
    /// `GET /_api/sites/{siteId}/comments/mentions`
    ///
    /// What the `@` in a comment box completes against: users who have set a handle, matched on the handle or the display name.
    ///
    /// Needs a signed-in session, and nothing else — a handle and a display name are what every comment already shows, but answering this to anybody at all would make it a way to enumerate the wiki’s users. A guest who knows a handle can still type it; it resolves when the comment is drawn.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `comments:read`
    ///
    /// @param q Optional, may be null. What has been typed after the `@`. Empty lists the first few handles.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<MentionTarget>> getCommentsMentions(
            UUID siteId,
            String q,
            ResponseHandler<List<MentionTarget>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/comments/mentions")
                        .path("siteId", siteId)
                        .query("q", q),
                new TypeReference<>() {
                }, handler);
    }

    /// Comments configuration of the site
    ///
    /// @param provider Key of the selected provider, or an empty string when this site has picked none. This is what is stored rather than what is in force: `isAllowed` is the other half.
    /// @param isAllowed Whether the site allows comments at all — the switch under General → Features. False makes the selection below have no effect, which is worth saying on the screen that edits it.
    public record GetCommentsResponse(
            String provider,
            Boolean isAllowed,
            List<CommentsProvider> providers
    ) {
    }

    /// @param provider Key of the provider to use, or an empty string to turn comments off for this site.
    public record PutCommentsRequest(
            String provider,
            List<CommentsProviderInput> providers
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String provider;
            private List<CommentsProviderInput> providers;

            public Builder provider(String provider) {
                this.provider = provider;
                return this;
            }

            public Builder providers(List<CommentsProviderInput> providers) {
                this.providers = providers;
                return this;
            }

            public PutCommentsRequest build() {
                return new PutCommentsRequest(provider, providers);
            }
        }
    }

    /// Comments configuration updated successfully
    public record PutCommentsResponse(
            Boolean ok,
            String message
    ) {
    }

    /// The comments on this page
    ///
    /// @param total How many comments the page has. The same as the length of `comments` unless the page has more than the list caps at, which is the one case where the count beside the Talk tab must not be taken from the list.
    public record GetPagesCommentsResponse(
            List<Comment> comments,
            List<MentionTarget> mentions,
            Long total
    ) {
    }

    /// @param content Required. Markdown source. Raw HTML in it is escaped rather than rendered. At least 2 characters, unless the comment carries annotations.
    /// @param parentId The comment being answered. Replying to a reply attaches the answer to that reply’s own parent — the thread is one level deep.
    /// @param authorName Required of a guest, ignored for a signed-in author (the account has one).
    /// @param authorEmail Required of a guest. Stored, never served.
    /// @param annotations Passages of the article this comment is about, in the order they were picked. Not on a reply, and not from a guest.
    public record PostPagesCommentsRequest(
            String content,
            UUID parentId,
            String authorName,
            String authorEmail,
            List<AnnotationsItem> annotations
    ) {

        /// @param note Required.
        /// @param anchor Required.
        public record AnnotationsItem(
                String note,
                CommentAnchor anchor
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String note;
                private CommentAnchor anchor;

                public Builder note(String note) {
                    this.note = note;
                    return this;
                }

                public Builder anchor(CommentAnchor anchor) {
                    this.anchor = anchor;
                    return this;
                }

                public AnnotationsItem build() {
                    return new AnnotationsItem(note, anchor);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String content;
            private UUID parentId;
            private String authorName;
            private String authorEmail;
            private List<AnnotationsItem> annotations;

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public Builder parentId(UUID parentId) {
                this.parentId = parentId;
                return this;
            }

            public Builder authorName(String authorName) {
                this.authorName = authorName;
                return this;
            }

            public Builder authorEmail(String authorEmail) {
                this.authorEmail = authorEmail;
                return this;
            }

            public Builder annotations(List<AnnotationsItem> annotations) {
                this.annotations = annotations;
                return this;
            }

            public PostPagesCommentsRequest build() {
                return new PostPagesCommentsRequest(content, parentId, authorName, authorEmail, annotations);
            }
        }
    }

    /// One batch of the comments this caller may read
    ///
    /// @param total How many of this user’s comments the caller may read, in all.
    public record GetUsersCommentsResponse(
            List<AuthoredComment> results,
            Long total
    ) {
    }

    /// @param content Required.
    public record PutCommentsByCommentIdRequest(
            String content
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String content;

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public PutCommentsByCommentIdRequest build() {
                return new PutCommentsByCommentIdRequest(content);
            }
        }
    }

    /// Comment deleted successfully
    ///
    /// @param keptForReplies Whether the comment was kept as a placeholder, because it has replies, rather than deleted outright.
    /// @param repliesDeleted How many replies went with it. Only ever more than 0 with `withReplies`.
    public record DeleteCommentsByCommentIdResponse(
            Boolean ok,
            Boolean keptForReplies,
            Long repliesDeleted
    ) {
    }

    /// @param note Required.
    public record PutAnnotationsByAnnotationIdRequest(
            String note
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String note;

            public Builder note(String note) {
                this.note = note;
                return this;
            }

            public PutAnnotationsByAnnotationIdRequest build() {
                return new PutAnnotationsByAnnotationIdRequest(note);
            }
        }
    }

    /// Annotation deleted successfully
    ///
    /// @param commentDeleted Whether the comment went too, because this was its last annotation and it had no text of its own.
    /// @param keptForReplies Whether that comment was kept as a placeholder for its replies rather than deleted outright.
    public record DeleteAnnotationsByAnnotationIdResponse(
            Boolean ok,
            Boolean commentDeleted,
            Boolean keptForReplies
    ) {
    }

    /// @param resolved Required.
    public record PutAnnotationsResolvedRequest(
            Boolean resolved
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean resolved;

            public Builder resolved(Boolean resolved) {
                this.resolved = resolved;
                return this;
            }

            public PutAnnotationsResolvedRequest build() {
                return new PutAnnotationsResolvedRequest(resolved);
            }
        }
    }
}
