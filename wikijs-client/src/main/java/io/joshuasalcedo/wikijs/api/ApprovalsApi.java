// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.ApprovalRule;
import io.joshuasalcedo.wikijs.api.model.ApprovalRuleInput;
import io.joshuasalcedo.wikijs.api.model.PageEditSubmission;
import io.joshuasalcedo.wikijs.api.model.PageEditSubmissionDetail;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class ApprovalsApi {

    private final WikiJsClient client;

    ApprovalsApi(WikiJsClient client) {
        this.client = client;
    }

    /// List the approval rules of a site
    ///
    /// `GET /_api/sites/{siteId}/approvals/rules`
    ///
    /// Each rule says which pages accept edit suggestions, which groups may submit them, and which groups review them. A page matched by no rule accepts none, so a site with no rules has the feature off.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<ApprovalRule>> getApprovalsRules(
            UUID siteId,
            ResponseHandler<List<ApprovalRule>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/approvals/rules")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Create an approval rule
    ///
    /// `POST /_api/sites/{siteId}/approvals/rules`
    ///
    /// Rules are not ordered: a page is covered when any rule matches it, so a new one only ever adds coverage.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostApprovalsRulesResponse> postApprovalsRules(
            UUID siteId,
            PostApprovalsRulesRequest body,
            ResponseHandler<PostApprovalsRulesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/approvals/rules")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Update an approval rule
    ///
    /// `PUT /_api/sites/{siteId}/approvals/rules/{ruleId}`
    ///
    /// Accepts any subset of the fields; omitted ones are left unchanged.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutApprovalsRulesByRuleIdResponse> putApprovalsRulesByRuleId(
            UUID siteId,
            UUID ruleId,
            ApprovalRuleInput body,
            ResponseHandler<PutApprovalsRulesByRuleIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/approvals/rules/{ruleId}")
                        .path("siteId", siteId)
                        .path("ruleId", ruleId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete an approval rule
    ///
    /// `DELETE /_api/sites/{siteId}/approvals/rules/{ruleId}`
    ///
    /// The pages it covered stop accepting edit suggestions, unless another rule also matches them.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteApprovalsRulesByRuleId(
            UUID siteId,
            UUID ruleId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/approvals/rules/{ruleId}")
                        .path("siteId", siteId)
                        .path("ruleId", ruleId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the edit suggestions waiting for the caller to review
    ///
    /// `GET /_api/sites/{siteId}/approvals/submissions`
    ///
    /// Scoped by the approval rules: a suggestion appears here when an enabled rule covers its page and either names a group the caller is in or the caller holds `review:pages` on that page, and the caller may read that page — `read:pages` on it, and live unless they may see it while it is not. Being a reviewer never opens a page the caller could not otherwise read. Oldest first, which is the order a queue is worked through. `manage:system` sees the whole site’s queue.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `approvals:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<PageEditSubmission>> getApprovalsSubmissions(
            UUID siteId,
            ResponseHandler<List<PageEditSubmission>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/approvals/submissions")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get an edit suggestion, with both sides of the diff
    ///
    /// `GET /_api/sites/{siteId}/approvals/submissions/{submissionId}`
    ///
    /// The suggested source and the page as it currently stands, which is what the review screen compares. Answers 404 for a suggestion that is not the caller’s to review, or whose page they may not read, so that an ID cannot be probed for; and 403 while the page is password protected and this session has not unlocked it. Approving and declining answer the same way.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `approvals:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PageEditSubmissionDetail> getApprovalsSubmissionsBySubmissionId(
            UUID siteId,
            UUID submissionId,
            ResponseHandler<PageEditSubmissionDetail> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/approvals/submissions/{submissionId}")
                        .path("siteId", siteId)
                        .path("submissionId", submissionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Approve an edit suggestion and write it to the page
    ///
    /// `POST /_api/sites/{siteId}/approvals/submissions/{submissionId}/approve`
    ///
    /// Applies `content` when given — the reviewer may have adjusted the suggestion before accepting it — and what was submitted otherwise. Send `render` alongside it, as the editor does on any other save: the markdown pipeline lives in the client. Without it the server queues the page for rendering, which needs the Puppeteer extension and answers 503 without it; the page then serves its previous HTML until the queue reaches it. The page is re-indexed as it would be for any other edit, with the reviewer recorded as the author, and the suggestion is closed out.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `approvals:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostApprovalsSubmissionsApproveResponse> postApprovalsSubmissionsApprove(
            UUID siteId,
            UUID submissionId,
            PostApprovalsSubmissionsApproveRequest body,
            ResponseHandler<PostApprovalsSubmissionsApproveResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/approvals/submissions/{submissionId}/approve")
                        .path("siteId", siteId)
                        .path("submissionId", submissionId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Decline an edit suggestion
    ///
    /// `POST /_api/sites/{siteId}/approvals/submissions/{submissionId}/reject`
    ///
    /// Discards the suggestion. The page is left exactly as it is.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `approvals:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostApprovalsSubmissionsRejectResponse> postApprovalsSubmissionsReject(
            UUID siteId,
            UUID submissionId,
            ResponseHandler<PostApprovalsSubmissionsRejectResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/approvals/submissions/{submissionId}/reject")
                        .path("siteId", siteId)
                        .path("submissionId", submissionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Edit suggestions waiting on a page, for that page's reviewers
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageId}/submissions`
    ///
    /// What the review button on a page view is drawn from. `canReview` says whether this caller reviews this page at all — an enabled rule covers it and either names one of their groups or they hold `review:pages` or `manage:system` — and is what decides whether the button is shown; `submissions` is what is waiting, oldest first, and is empty for everybody else.
    ///
    /// A reviewer with an empty queue still gets `canReview: true`: the button belongs to the page, not to whatever happens to be pending on it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `approvals:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesSubmissionsResponse> getPagesSubmissions(
            UUID siteId,
            UUID pageId,
            ResponseHandler<GetPagesSubmissionsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageId}/submissions")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Whether the caller may suggest edits to a page, and what they already suggested
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageId}/suggestions/self`
    ///
    /// Answers `canSubmit: false` for a page no enabled rule opens to this reader, or one whose password this session has not satisfied, which is what hides the button. With `withContent`, also returns the source the editor should open with: the caller's own pending suggestion when they have one, so that they carry on where they left off, otherwise the page as it stands. The source is only ever included when `canSubmit` holds.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `approvals:read`
    ///
    /// @param withContent Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesSuggestionsSelfResponse> getPagesSuggestionsSelf(
            UUID siteId,
            UUID pageId,
            Boolean withContent,
            ResponseHandler<GetPagesSuggestionsSelfResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageId}/suggestions/self")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .query("withContent", withContent),
                new TypeReference<>() {
                }, handler);
    }

    /// Submit an edit suggestion for a page
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/suggestions/self`
    ///
    /// Stores the suggested source together with a patch against the page as it stands, so that suggestions to different parts of a page can each be accepted later. A logged in author has one open suggestion per page and submitting again replaces it. An anonymous submitter has no account to attribute it to and has to give a name and an email address instead.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `approvals:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesSuggestionsSelfResponse> putPagesSuggestionsSelf(
            UUID siteId,
            UUID pageId,
            PutPagesSuggestionsSelfRequest body,
            ResponseHandler<PutPagesSuggestionsSelfResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/suggestions/self")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// @param name Required.
    /// @param match Required.
    /// @param path Required.
    public record PostApprovalsRulesRequest(
            String name,
            Boolean isEnabled,
            Match match,
            String path,
            List<UUID> submitterGroups,
            List<UUID> reviewerGroups
    ) {

        public enum Match {
            START("START"),
            EXACT("EXACT"),
            SUBTREE("SUBTREE"),
            END("END"),
            REGEX("REGEX"),
            TAG("TAG"),
            TAGALL("TAGALL");

            private final String value;

            Match(String value) {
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

            private String name;
            private Boolean isEnabled;
            private Match match;
            private String path;
            private List<UUID> submitterGroups;
            private List<UUID> reviewerGroups;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder isEnabled(Boolean isEnabled) {
                this.isEnabled = isEnabled;
                return this;
            }

            public Builder match(Match match) {
                this.match = match;
                return this;
            }

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder submitterGroups(List<UUID> submitterGroups) {
                this.submitterGroups = submitterGroups;
                return this;
            }

            public Builder reviewerGroups(List<UUID> reviewerGroups) {
                this.reviewerGroups = reviewerGroups;
                return this;
            }

            public PostApprovalsRulesRequest build() {
                return new PostApprovalsRulesRequest(name, isEnabled, match, path, submitterGroups, reviewerGroups);
            }
        }
    }

    /// Rule created successfully
    public record PostApprovalsRulesResponse(
            Boolean ok,
            ApprovalRule rule
    ) {
    }

    /// Rule updated successfully
    public record PutApprovalsRulesByRuleIdResponse(
            Boolean ok,
            ApprovalRule rule
    ) {
    }

    /// @param content What to write to the page. Defaults to the suggestion as submitted.
    /// @param render The HTML for that content. Omitting it makes the server render the page, which needs the Puppeteer extension.
    public record PostApprovalsSubmissionsApproveRequest(
            String content,
            String render
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String content;
            private String render;

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public PostApprovalsSubmissionsApproveRequest build() {
                return new PostApprovalsSubmissionsApproveRequest(content, render);
            }
        }
    }

    /// Suggestion approved
    public record PostApprovalsSubmissionsApproveResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Suggestion declined
    public record PostApprovalsSubmissionsRejectResponse(
            Boolean ok,
            String message
    ) {
    }

    /// Whether the caller reviews this page, and what is waiting on it
    public record GetPagesSubmissionsResponse(
            Boolean canReview,
            List<PageEditSubmission> submissions
    ) {
    }

    /// Suggestion state for the caller
    ///
    /// @param isGuest True when nobody is logged in, in which case submitting has to carry a name and an email address.
    /// @param content Only present with `withContent`, and only when `canSubmit` holds.
    public record GetPagesSuggestionsSelfResponse(
            Boolean canSubmit,
            Boolean isGuest,
            Submission submission,
            String content
    ) {

        public record Submission(
                UUID id,
                OffsetDateTime updatedAt
        ) {
        }
    }

    /// @param content Required.
    public record PutPagesSuggestionsSelfRequest(
            String content,
            String guestName,
            String guestEmail
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String content;
            private String guestName;
            private String guestEmail;

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public Builder guestName(String guestName) {
                this.guestName = guestName;
                return this;
            }

            public Builder guestEmail(String guestEmail) {
                this.guestEmail = guestEmail;
                return this;
            }

            public PutPagesSuggestionsSelfRequest build() {
                return new PutPagesSuggestionsSelfRequest(content, guestName, guestEmail);
            }
        }
    }

    /// Suggestion submitted successfully
    public record PutPagesSuggestionsSelfResponse(
            Boolean ok,
            Submission submission
    ) {

        public record Submission(
                UUID id,
                OffsetDateTime updatedAt
        ) {
        }
    }
}
