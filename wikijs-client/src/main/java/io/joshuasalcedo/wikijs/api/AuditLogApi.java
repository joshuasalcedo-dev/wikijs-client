// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.AuditAction;
import io.joshuasalcedo.wikijs.api.model.AuditConfig;
import io.joshuasalcedo.wikijs.api.model.AuditEntry;
import io.joshuasalcedo.wikijs.api.model.AuditKind;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class AuditLogApi {

    private final WikiJsClient client;

    AuditLogApi(WikiJsClient client) {
        this.client = client;
    }

    /// List audit log entries
    ///
    /// `GET /_api/audit`
    ///
    /// Newest first, one page at a time. Every filter is optional and they are AND-ed together.
    ///
    /// What is recorded: every action that CHANGES something, plus successful logins. Reads are not — page views would outnumber everything else and bury the log — and neither are failed login attempts, which would otherwise let anybody outside fill this table on demand. Actions taken by the scheduler are absent by construction: an entry is only ever written from a request.
    ///
    /// **Required Permissions:** `read:audit` or `manage:system`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetAuditResponse> getAudit(
            GetAuditOptions options,
            ResponseHandler<GetAuditResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/audit")
                        .query("userId", options == null ? null : options.userId())
                        .query("kind", options == null ? null : options.kind())
                        .query("action", options == null ? null : options.action())
                        .query("from", options == null ? null : options.from())
                        .query("to", options == null ? null : options.to())
                        .query("page", options == null ? null : options.page())
                        .query("limit", options == null ? null : options.limit()),
                new TypeReference<>() {
                }, handler);
    }

    /// Download the audit log as JSONL
    ///
    /// `GET /_api/audit/export`
    ///
    /// Every entry matching the filters, newest first — not just the page on screen — as newline-delimited JSON: one entry per line, the same shape the list returns. A format that streams, so a year of history is a download rather than a request that has to be held in memory at both ends, and that `jq` and every log pipeline read without unwrapping an envelope first.
    ///
    /// The export itself is recorded in the log, which is the one read that is: taking a copy of who did what is worth knowing about.
    ///
    /// **Required Permissions:** `read:audit` or `manage:system`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<String> getAuditExport(
            GetAuditExportOptions options,
            ResponseHandler<String> handler) {
        return client.call(ApiRequest.of("GET", "/_api/audit/export")
                        .query("userId", options == null ? null : options.userId())
                        .query("kind", options == null ? null : options.kind())
                        .query("action", options == null ? null : options.action())
                        .query("from", options == null ? null : options.from())
                        .query("to", options == null ? null : options.to())
                        .longRunning(),
                new TypeReference<>() {
                }, handler);
    }

    /// List every action the wiki records, by area
    ///
    /// `GET /_api/audit/actions`
    ///
    /// What the filter offers, and the full set of translation keys: each action is shown as `admin.audit.actions.<action>`. Served from the code rather than from the table, so an action nothing has done yet is still offered.
    ///
    /// **Required Permissions:** `read:audit` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetAuditActionsResponseItem>> getAuditActions(
            ResponseHandler<List<GetAuditActionsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/audit/actions"),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the audit log retention settings
    ///
    /// `GET /_api/audit/config`
    ///
    /// Reading the log needs `read:audit`; changing how long it is kept is a system setting and needs `manage:system` — shortening the retention destroys evidence, which is not the same authority as looking at it.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<AuditConfig> getAuditConfig(
            ResponseHandler<AuditConfig> handler) {
        return client.call(ApiRequest.of("GET", "/_api/audit/config"),
                new TypeReference<>() {
                }, handler);
    }

    /// Set how long audit log entries are kept
    ///
    /// `PUT /_api/audit/config`
    ///
    /// Takes effect the next time the daily `purgeAuditLog` task runs; nothing is deleted by saving. The change is itself recorded in the log.
    ///
    /// Either zero — keep everything for ever — or at least 30 days. Nothing between the two is accepted: retention is the one setting whose effect is to destroy this table, and the person who can change it is the person it exists to record, so a value short enough to outrun discovery is refused rather than offered.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutAuditConfigResponse> putAuditConfig(
            PutAuditConfigRequest body,
            ResponseHandler<PutAuditConfigResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/audit/config")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// @param userId Only entries these accounts made — one ID, or several comma-separated, OR-ed against each other. At most 50. An account that has since been deleted can no longer be filtered for: its entries have no `userId` left. The name and email it had are still on `meta.actor`.
    /// @param from Inclusive lower bound on the timestamp, RFC 3339.
    /// @param to Inclusive upper bound on the timestamp, RFC 3339.
    public record GetAuditOptions(
            String userId,
            AuditKind kind,
            AuditAction action,
            OffsetDateTime from,
            OffsetDateTime to,
            Long page,
            Long limit
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String userId;
            private AuditKind kind;
            private AuditAction action;
            private OffsetDateTime from;
            private OffsetDateTime to;
            private Long page;
            private Long limit;

            public Builder userId(String userId) {
                this.userId = userId;
                return this;
            }

            public Builder kind(AuditKind kind) {
                this.kind = kind;
                return this;
            }

            public Builder action(AuditAction action) {
                this.action = action;
                return this;
            }

            public Builder from(OffsetDateTime from) {
                this.from = from;
                return this;
            }

            public Builder to(OffsetDateTime to) {
                this.to = to;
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

            public GetAuditOptions build() {
                return new GetAuditOptions(userId, kind, action, from, to, page, limit);
            }
        }
    }

    /// One page of audit entries
    ///
    /// @param total How many entries match the filters, across every page.
    public record GetAuditResponse(
            Long total,
            List<AuditEntry> entries
    ) {
    }

    /// @param userId Only entries these accounts made — one ID, or several comma-separated, OR-ed against each other. At most 50. An account that has since been deleted can no longer be filtered for: its entries have no `userId` left. The name and email it had are still on `meta.actor`.
    /// @param from Inclusive lower bound on the timestamp, RFC 3339.
    /// @param to Inclusive upper bound on the timestamp, RFC 3339.
    public record GetAuditExportOptions(
            String userId,
            AuditKind kind,
            AuditAction action,
            OffsetDateTime from,
            OffsetDateTime to
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String userId;
            private AuditKind kind;
            private AuditAction action;
            private OffsetDateTime from;
            private OffsetDateTime to;

            public Builder userId(String userId) {
                this.userId = userId;
                return this;
            }

            public Builder kind(AuditKind kind) {
                this.kind = kind;
                return this;
            }

            public Builder action(AuditAction action) {
                this.action = action;
                return this;
            }

            public Builder from(OffsetDateTime from) {
                this.from = from;
                return this;
            }

            public Builder to(OffsetDateTime to) {
                this.to = to;
                return this;
            }

            public GetAuditExportOptions build() {
                return new GetAuditExportOptions(userId, kind, action, from, to);
            }
        }
    }

    public record GetAuditActionsResponseItem(
            AuditKind kind,
            List<String> actions
    ) {
    }

    /// @param retentionDays Required. Days to keep. Zero keeps everything for ever; anything else is at least 30.
    public record PutAuditConfigRequest(
            Long retentionDays
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Long retentionDays;

            public Builder retentionDays(Long retentionDays) {
                this.retentionDays = retentionDays;
                return this;
            }

            public PutAuditConfigRequest build() {
                return new PutAuditConfigRequest(retentionDays);
            }
        }
    }

    /// Retention updated
    public record PutAuditConfigResponse(
            Long retentionDays
    ) {
    }
}
