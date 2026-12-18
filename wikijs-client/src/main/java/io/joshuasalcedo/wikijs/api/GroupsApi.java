// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.Group;
import io.joshuasalcedo.wikijs.api.model.GroupCore;
import io.joshuasalcedo.wikijs.api.model.GroupLookup;
import io.joshuasalcedo.wikijs.api.model.GroupRule;
import io.joshuasalcedo.wikijs.api.model.UserCore;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class GroupsApi {

    private final WikiJsClient client;

    GroupsApi(WikiJsClient client) {
        this.client = client;
    }

    /// List every feedback board
    ///
    /// `GET /_api/feedback/boards`
    ///
    /// Where each board on the instance is, for the group editor: everything at or under a board is ruled by the board's own page rules, so a rule written for a path underneath one is never consulted, and the editor says so beside it.
    ///
    /// **Required Permissions:** `read:groups` or `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetFeedbackBoardsResponseItem>> getFeedbackBoards(
            ResponseHandler<List<GetFeedbackBoardsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/feedback/boards"),
                new TypeReference<>() {
                }, handler);
    }

    /// List all groups
    ///
    /// `GET /_api/groups`
    ///
    /// Every group by id and name, with its member count. Nothing about what a group may do or who is in it — that is `GET /groups/{groupId}`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GroupCore>> getGroups(
            ResponseHandler<List<GroupCore>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/groups"),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a new group
    ///
    /// `POST /_api/groups`
    ///
    /// Creates a non-system group, seeded with the same starting permissions and default rule as the built-in `Users` group.
    ///
    /// **Required Permissions:** `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostGroupsResponse> postGroups(
            PostGroupsRequest body,
            ResponseHandler<PostGroupsResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/groups")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Find groups by name, for a picker
    ///
    /// `GET /_api/groups/lookup`
    ///
    /// Groups whose name contains the query, each with its id and name and nothing else — not what it may do, not who is in it, not how many.
    ///
    /// The guests group is never listed. `list:groups` is the permission for exactly this, and the group permissions above it also answer it.
    ///
    /// **Required Permissions:** `list:groups` or `read:groups` or `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param query Optional, may be null.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GroupLookup>> getGroupsLookup(
            String query,
            Long limit,
            ResponseHandler<List<GroupLookup>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/groups/lookup")
                        .query("query", query)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a single group
    ///
    /// `GET /_api/groups/{groupId}`
    ///
    /// Returns the group with its full permissions and page rules.
    ///
    /// **Required Permissions:** `read:groups` or `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Group> getGroupsByGroupId(
            UUID groupId,
            ResponseHandler<Group> handler) {
        return client.call(ApiRequest.of("GET", "/_api/groups/{groupId}")
                        .path("groupId", groupId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a group
    ///
    /// `PUT /_api/groups/{groupId}`
    ///
    /// Updates any subset of the group fields. Omitted fields are left unchanged. The permissions of the root administrators group cannot be modified. A group that administers the wiki is changed only by a caller who may change who belongs to it.
    ///
    /// **Required Permissions:** `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutGroupsByGroupIdResponse> putGroupsByGroupId(
            UUID groupId,
            PutGroupsByGroupIdRequest body,
            ResponseHandler<PutGroupsByGroupIdResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/groups/{groupId}")
                        .path("groupId", groupId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a group
    ///
    /// `DELETE /_api/groups/{groupId}`
    ///
    /// Deletes the group and removes all of its user assignments. System groups cannot be deleted.
    ///
    /// **Required Permissions:** `manage:groups` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteGroupsByGroupId(
            UUID groupId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/groups/{groupId}")
                        .path("groupId", groupId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the users assigned to a group
    ///
    /// `GET /_api/groups/{groupId}/users`
    ///
    /// Returns a page of group members, ordered by name.
    ///
    /// **Required Permissions:** `read:groups` or `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetGroupsUsersResponse> getGroupsUsers(
            UUID groupId,
            GetGroupsUsersOptions options,
            ResponseHandler<GetGroupsUsersResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/groups/{groupId}/users")
                        .path("groupId", groupId)
                        .query("filter", options == null ? null : options.filter())
                        .query("page", options == null ? null : options.page())
                        .query("limit", options == null ? null : options.limit()),
                new TypeReference<>() {
                }, handler);
    }

    /// Assign a user to a group
    ///
    /// `POST /_api/groups/{groupId}/users/{userId}`
    ///
    /// System users (the guest account) cannot be assigned: their group membership is fixed at install time. An account in a group holding manage:system is assigned only by a caller who holds it too.
    ///
    /// **Required Permissions:** `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostGroupsUsersByUserIdResponse> postGroupsUsersByUserId(
            UUID groupId,
            UUID userId,
            ResponseHandler<PostGroupsUsersByUserIdResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/groups/{groupId}/users/{userId}")
                        .path("groupId", groupId)
                        .path("userId", userId),
                new TypeReference<>() {
                }, handler);
    }

    /// Unassign a user from a group
    ///
    /// `DELETE /_api/groups/{groupId}/users/{userId}`
    ///
    /// Removes the user from the group. The last remaining user cannot be removed from the root administrators group, system users (the guest account) cannot be unassigned at all, and an account in a group holding manage:system is unassigned only by a caller who holds it too.
    ///
    /// **Required Permissions:** `write:groups` or `manage:groups` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteGroupsUsersByUserId(
            UUID groupId,
            UUID userId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/groups/{groupId}/users/{userId}")
                        .path("groupId", groupId)
                        .path("userId", userId),
                new TypeReference<>() {
                }, handler);
    }

    public record GetFeedbackBoardsResponseItem(
            UUID siteId,
            String locale,
            String path,
            String title
    ) {
    }

    /// @param name Required.
    public record PostGroupsRequest(
            String name
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String name;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public PostGroupsRequest build() {
                return new PostGroupsRequest(name);
            }
        }
    }

    /// Group created successfully
    public record PostGroupsResponse(
            Boolean ok,
            String message,
            UUID id
    ) {
    }

    /// @param tfaRequired Whether every member must sign in with two-factor authentication, in addition to the strategy enforcing it for everybody and the per-user flag. Only applies to logins that go through 2FA at all: a login through an external provider is never asked for a code. On a group that administers the wiki, changing it takes the same permission as changing who belongs to the group.
    public record PutGroupsByGroupIdRequest(
            String name,
            String redirectOnLogin,
            String redirectOnFirstLogin,
            String redirectOnLogout,
            Boolean tfaRequired,
            List<String> permissions,
            List<GroupRule> rules
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String name;
            private String redirectOnLogin;
            private String redirectOnFirstLogin;
            private String redirectOnLogout;
            private Boolean tfaRequired;
            private List<String> permissions;
            private List<GroupRule> rules;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder redirectOnLogin(String redirectOnLogin) {
                this.redirectOnLogin = redirectOnLogin;
                return this;
            }

            public Builder redirectOnFirstLogin(String redirectOnFirstLogin) {
                this.redirectOnFirstLogin = redirectOnFirstLogin;
                return this;
            }

            public Builder redirectOnLogout(String redirectOnLogout) {
                this.redirectOnLogout = redirectOnLogout;
                return this;
            }

            public Builder tfaRequired(Boolean tfaRequired) {
                this.tfaRequired = tfaRequired;
                return this;
            }

            public Builder permissions(List<String> permissions) {
                this.permissions = permissions;
                return this;
            }

            public Builder rules(List<GroupRule> rules) {
                this.rules = rules;
                return this;
            }

            public PutGroupsByGroupIdRequest build() {
                return new PutGroupsByGroupIdRequest(name, redirectOnLogin, redirectOnFirstLogin, redirectOnLogout, tfaRequired, permissions, rules);
            }
        }
    }

    /// Group updated successfully
    public record PutGroupsByGroupIdResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param filter Case-insensitive substring matched against the name and email.
    public record GetGroupsUsersOptions(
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

            public GetGroupsUsersOptions build() {
                return new GetGroupsUsersOptions(filter, page, limit);
            }
        }
    }

    /// List of group members
    public record GetGroupsUsersResponse(
            Long page,
            Long limit,
            Long total,
            List<UserCore> users
    ) {
    }

    /// User assigned successfully
    public record PostGroupsUsersByUserIdResponse(
            Boolean ok,
            String message
    ) {
    }
}
