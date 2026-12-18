// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

/// @param url Where to POST the event. Must be an http or https address.
/// @param includeMetadata Include the event metadata, such as a page title and author.
/// @param includeContent Include the full content, e.g. a page body. Payloads can get large.
/// @param acceptUntrusted Skip TLS certificate validation for this endpoint.
/// @param authHeader Sent verbatim as the Authorization header.
public record HookInput(
        String name,
        List<EventsItem> events,
        String url,
        Boolean includeMetadata,
        Boolean includeContent,
        Boolean acceptUntrusted,
        String authHeader
) {

    public enum EventsItem {
        PAGE_CREATE("page:create"),
        PAGE_EDIT("page:edit"),
        PAGE_RENAME("page:rename"),
        PAGE_DELETE("page:delete"),
        FOLDER_CREATE("folder:create"),
        FOLDER_RENAME("folder:rename"),
        FOLDER_DELETE("folder:delete"),
        ASSET_UPLOAD("asset:upload"),
        ASSET_EDIT("asset:edit"),
        ASSET_RENAME("asset:rename"),
        ASSET_DELETE("asset:delete"),
        COMMENT_NEW("comment:new"),
        COMMENT_EDIT("comment:edit"),
        COMMENT_DELETE("comment:delete"),
        SUBMISSION_NEW("submission:new"),
        SUBMISSION_EDIT("submission:edit"),
        SUBMISSION_APPROVE("submission:approve"),
        SUBMISSION_REJECT("submission:reject"),
        USER_JOIN("user:join"),
        USER_LOGIN("user:login"),
        USER_LOGOUT("user:logout");

        private final String value;

        EventsItem(String value) {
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
        private List<EventsItem> events;
        private String url;
        private Boolean includeMetadata;
        private Boolean includeContent;
        private Boolean acceptUntrusted;
        private String authHeader;

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder events(List<EventsItem> events) {
            this.events = events;
            return this;
        }

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder includeMetadata(Boolean includeMetadata) {
            this.includeMetadata = includeMetadata;
            return this;
        }

        public Builder includeContent(Boolean includeContent) {
            this.includeContent = includeContent;
            return this;
        }

        public Builder acceptUntrusted(Boolean acceptUntrusted) {
            this.acceptUntrusted = acceptUntrusted;
            return this;
        }

        public Builder authHeader(String authHeader) {
            this.authHeader = authHeader;
            return this;
        }

        public HookInput build() {
            return new HookInput(name, events, url, includeMetadata, includeContent, acceptUntrusted, authHeader);
        }
    }
}
