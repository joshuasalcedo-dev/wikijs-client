// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.Notification;
import io.joshuasalcedo.wikijs.api.model.NotificationPreference;
import io.joshuasalcedo.wikijs.api.model.NotificationSettings;
import io.joshuasalcedo.wikijs.api.model.NotificationStatus;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.asynchttpclient.Response;
import tools.jackson.core.type.TypeReference;

public final class NotificationsApi {

    private final WikiJsClient client;

    NotificationsApi(WikiJsClient client) {
        this.client = client;
    }

    /// List the caller's notifications
    ///
    /// `GET /_api/sites/{siteId}/notifications`
    ///
    /// Newest activity first: an entry that absorbs another event moves back to the top. Includes the entries of this site and those that belong to no site.
    ///
    /// Keyset-paginated: pass the `next` of one page as the `cursor` of the next.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotificationsResponse> getNotifications(
            UUID siteId,
            GetNotificationsOptions options,
            ResponseHandler<GetNotificationsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notifications")
                        .path("siteId", siteId)
                        .query("cursor", options == null ? null : options.cursor())
                        .query("unread", options == null ? null : options.unread())
                        .query("limit", options == null ? null : options.limit()),
                new TypeReference<>() {
                }, handler);
    }

    /// Count the caller's unread notifications
    ///
    /// `GET /_api/sites/{siteId}/notifications/summary`
    ///
    /// What the badge polls. `unread` stops counting at 100. Answers with an `ETag` and `304 Not Modified` when nothing has changed, so a poll that finds nothing new costs no body.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotificationsSummaryResponse> getNotificationsSummary(
            UUID siteId,
            ResponseHandler<GetNotificationsSummaryResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/notifications/summary")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Mark notifications read
    ///
    /// `PUT /_api/sites/{siteId}/notifications/read`
    ///
    /// Everything, when the body names nothing. Otherwise the entries matching every filter given: particular entries by `ids`, or everything about one page by `pageId` — narrowed by `categories`, which is how opening a page clears what was said about its content while leaving its discussion for the Talk tab.
    ///
    /// An entry read before its email has gone cancels the email.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutNotificationsReadResponse> putNotificationsRead(
            UUID siteId,
            PutNotificationsReadRequest body,
            ResponseHandler<PutNotificationsReadResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/notifications/read")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Dismiss a notification
    ///
    /// `DELETE /_api/sites/{siteId}/notifications/{notificationId}`
    ///
    /// Removes one entry from the caller’s inbox. Not audited, as marking read is not.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteNotificationsByNotificationIdResponse> deleteNotificationsByNotificationId(
            UUID siteId,
            UUID notificationId,
            ResponseHandler<DeleteNotificationsByNotificationIdResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/notifications/{notificationId}")
                        .path("siteId", siteId)
                        .path("notificationId", notificationId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the logged in user's notification preferences
    ///
    /// `GET /_api/users/profile/notifications`
    ///
    /// Every category the caller is offered, with the channel choices in effect — their own where they made one, the category default where they did not. One set for every site.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetUsersProfileNotificationsResponse> getUsersProfileNotifications(
            ResponseHandler<GetUsersProfileNotificationsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/users/profile/notifications"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the logged in user's notification preferences
    ///
    /// `PUT /_api/users/profile/notifications`
    ///
    /// Keyed by category. A category or a channel left out is left as it is, and a category the caller is not offered is ignored.
    ///
    /// `stopAllEmail` turns email off for every category there is — including those the caller is not shown, because the administrator has their section in-app only or switched off — so that none of them emails again when it is turned back on. It also cancels whatever email was waiting.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutUsersProfileNotificationsResponse> putUsersProfileNotifications(
            PutUsersProfileNotificationsRequest body,
            ResponseHandler<PutUsersProfileNotificationsResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/users/profile/notifications")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Unsubscribe from notification email
    ///
    /// `POST /_api/notifications/unsubscribe`
    ///
    /// What a mail client posts when somebody presses its own unsubscribe button: the URL in the `List-Unsubscribe` header, with `List-Unsubscribe=One-Click` as a form body (RFC 8058). Needs no session — the token in the URL says who, and all it can do is turn email off for them.
    ///
    /// Turns off EMAIL for the categories the mail was about, or for every category with `scope=all`, and cancels whatever email was waiting for them. In-app notifications carry on.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param t Optional, may be null.
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostNotificationsUnsubscribeResponse> postNotificationsUnsubscribe(
            String t,
            PostNotificationsUnsubscribeRequest body,
            ResponseHandler<PostNotificationsUnsubscribeResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/notifications/unsubscribe")
                        .query("t", t)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Open an unsubscribe link
    ///
    /// `GET /_api/notifications/unsubscribe`
    ///
    /// Changes nothing, and sends the browser to the page that asks first. Mail scanners fetch every link in a message, so a GET that acted would unsubscribe people who never asked.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param t Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<Response> getNotificationsUnsubscribe(
            String t,
            ResponseHandler<Response> handler) {
        return client.call(ApiRequest.of("GET", "/_api/notifications/unsubscribe")
                        .query("t", t),
                new TypeReference<>() {
                }, handler);
    }

    /// Describe an unsubscribe link
    ///
    /// `GET /_api/notifications/unsubscribe/info`
    ///
    /// Which categories a link would unsubscribe from, for the page that asks before it does. Says nothing about whose it is.
    ///
    /// **This API is public.** No special permissions required.
    ///
    /// @param t Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetNotificationsUnsubscribeInfoResponse> getNotificationsUnsubscribeInfo(
            String t,
            ResponseHandler<GetNotificationsUnsubscribeInfoResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/notifications/unsubscribe/info")
                        .query("t", t),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the notification settings and delivery status
    ///
    /// `GET /_api/system/notifications`
    ///
    /// The instance-wide settings — retention, the email delay, the mail batch size, what each section may deliver — and how delivery is doing: the backlog of events still to be turned into notifications, and the emails of the last day.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetSystemNotificationsResponse> getSystemNotifications(
            ResponseHandler<GetSystemNotificationsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/system/notifications"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the notification settings
    ///
    /// `PUT /_api/system/notifications`
    ///
    /// Accepts any subset of the fields, and of the sections within `sections`, and applies at once on every instance. A change to the email delay applies to notifications written from then on.
    ///
    /// A section turned off or made in-app only stops what it would deliver at once, emails already waiting included, without changing anybody's own choices: turned back up, they apply again.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutSystemNotificationsResponse> putSystemNotifications(
            NotificationSettings body,
            ResponseHandler<PutSystemNotificationsResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/system/notifications")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// @param unread Only entries not yet read.
    public record GetNotificationsOptions(
            String cursor,
            Boolean unread,
            Long limit
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String cursor;
            private Boolean unread;
            private Long limit;

            public Builder cursor(String cursor) {
                this.cursor = cursor;
                return this;
            }

            public Builder unread(Boolean unread) {
                this.unread = unread;
                return this;
            }

            public Builder limit(Long limit) {
                this.limit = limit;
                return this;
            }

            public GetNotificationsOptions build() {
                return new GetNotificationsOptions(cursor, unread, limit);
            }
        }
    }

    /// One page of the inbox
    public record GetNotificationsResponse(
            List<Notification> entries,
            String next
    ) {
    }

    /// The unread count, and when the inbox last changed
    public record GetNotificationsSummaryResponse(
            Long unread,
            OffsetDateTime latestAt
    ) {
    }

    public record PutNotificationsReadRequest(
            List<UUID> ids,
            UUID pageId,
            List<String> categories
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<UUID> ids;
            private UUID pageId;
            private List<String> categories;

            public Builder ids(List<UUID> ids) {
                this.ids = ids;
                return this;
            }

            public Builder pageId(UUID pageId) {
                this.pageId = pageId;
                return this;
            }

            public Builder categories(List<String> categories) {
                this.categories = categories;
                return this;
            }

            public PutNotificationsReadRequest build() {
                return new PutNotificationsReadRequest(ids, pageId, categories);
            }
        }
    }

    /// How many entries were marked read
    public record PutNotificationsReadResponse(
            Boolean ok,
            Long updated
    ) {
    }

    /// Dismissed
    public record DeleteNotificationsByNotificationIdResponse(
            Boolean ok
    ) {
    }

    /// @param emailAvailable Whether this instance can send email at all. Without it, every email choice is stored but has no effect.
    public record GetUsersProfileNotificationsResponse(
            List<NotificationPreference> preferences,
            Boolean emailAvailable
    ) {
    }

    /// @param preferences Required.
    public record PutUsersProfileNotificationsRequest(
            Map<String, PreferencesValue> preferences,
            Boolean stopAllEmail
    ) {

        public record PreferencesValue(
                Boolean inApp,
                Boolean email
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Boolean inApp;
                private Boolean email;

                public Builder inApp(Boolean inApp) {
                    this.inApp = inApp;
                    return this;
                }

                public Builder email(Boolean email) {
                    this.email = email;
                    return this;
                }

                public PreferencesValue build() {
                    return new PreferencesValue(inApp, email);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Map<String, PreferencesValue> preferences;
            private Boolean stopAllEmail;

            public Builder preferences(Map<String, PreferencesValue> preferences) {
                this.preferences = preferences;
                return this;
            }

            public Builder stopAllEmail(Boolean stopAllEmail) {
                this.stopAllEmail = stopAllEmail;
                return this;
            }

            public PutUsersProfileNotificationsRequest build() {
                return new PutUsersProfileNotificationsRequest(preferences, stopAllEmail);
            }
        }
    }

    /// @param emailAvailable Whether this instance can send email at all. Without it, every email choice is stored but has no effect.
    public record PutUsersProfileNotificationsResponse(
            List<NotificationPreference> preferences,
            Boolean emailAvailable
    ) {
    }

    /// @param t The token, when not in the URL.
    public record PostNotificationsUnsubscribeRequest(
            String t,
            Scope scope
    ) {

        public enum Scope {
            TOKEN("token"),
            ALL("all");

            private final String value;

            Scope(String value) {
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

            private String t;
            private Scope scope;

            public Builder t(String t) {
                this.t = t;
                return this;
            }

            public Builder scope(Scope scope) {
                this.scope = scope;
                return this;
            }

            public PostNotificationsUnsubscribeRequest build() {
                return new PostNotificationsUnsubscribeRequest(t, scope);
            }
        }
    }

    /// Unsubscribed
    public record PostNotificationsUnsubscribeResponse(
            Boolean ok
    ) {
    }

    /// What the link would do
    public record GetNotificationsUnsubscribeInfoResponse(
            Boolean valid,
            List<String> categories
    ) {
    }

    /// Settings and status
    ///
    /// @param categories Every category there is.
    public record GetSystemNotificationsResponse(
            NotificationSettings settings,
            NotificationStatus status,
            List<String> categories
    ) {
    }

    /// Saved
    public record PutSystemNotificationsResponse(
            Boolean ok,
            String message
    ) {
    }
}
