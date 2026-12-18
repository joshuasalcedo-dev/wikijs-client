// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param action What happened to the page. `moved` is a change of path or title.
/// @param changedFields Which page fields the change touched, named as the page stores them. Empty for a creation or a deletion, where the whole page is the change.
/// @param reason Why the change was made, in the author's words. Empty when the site does not ask for a reason — see the `reasonForChange` site feature — or asked and was not answered.
/// @param via `mcp` for a version an AI assistant wrote through the MCP server, on behalf of its `author`; null for a change made any other way. Always recorded; whether the interface marks it is the `showAiBadge` flag on the site payload.
/// @param versionDate RFC 3339 Date Time
/// @param path Where the page was at the time, which is not necessarily where it is now.
/// @param author Who made the change. Null id and empty name once that account is deleted.
/// @param content The page source as of this version.
/// @param meta The rest of the page as it stood: description, icon, tags, publish state and dates, relations, scripts, config, editor, content type and the contents list (`toc`).
/// @param pageId The page this is a version of. Present because a version URL names only the version, so this is how the reader is told what they are looking at a snapshot OF.
/// @param pageIsDeleted The page is in the recycle bin. `pagePath` and `pageLocale` are then where it was when it was deleted, and there is no live page to link to.
/// @param pagePath Where that page is NOW — which is what a link to the live page has to be built from. Not to be confused with `path`, which is where it was when this version was written.
/// @param pageLocale The locale that page is in now, needed to prefix the link on a site that brackets its URLs by locale. Its historical counterpart is not recorded on the version's own fields.
public record PageVersionById(
        UUID id,
        Action action,
        List<String> changedFields,
        String reason,
        String via,
        OffsetDateTime versionDate,
        String path,
        String title,
        Author author,
        String content,
        Map<String, Object> meta,
        UUID pageId,
        Boolean pageIsDeleted,
        String pagePath,
        String pageLocale
) {

    /// What happened to the page. `moved` is a change of path or title.
    public enum Action {
        CREATED("created"),
        UPDATED("updated"),
        MOVED("moved"),
        DELETED("deleted"),
        RESTORED("restored");

        private final String value;

        Action(String value) {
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

    /// Who made the change. Null id and empty name once that account is deleted.
    public record Author(
            UUID id,
            String name,
            String email
    ) {
    }
}
