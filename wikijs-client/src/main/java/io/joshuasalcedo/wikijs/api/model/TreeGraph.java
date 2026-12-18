// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.UUID;

/// @param pages Every page of the locale the requester may see, then the pages in OTHER locales that one of those links to. Links address pages by their index in this array.
/// @param folders The folders holding at least one of the pages, in the locale asked for. A path segment with no folder of its own is absent, and is named after the segment.
/// @param links One entry per pair of pages, however many ways the source reaches the target.
/// @param truncated True when the locale holds more pages or links than one graph carries.
public record TreeGraph(
        String locale,
        List<PagesItem> pages,
        List<FoldersItem> folders,
        List<LinksItem> links,
        Boolean truncated
) {

    /// @param path Slash-separated, without a leading or trailing slash.
    /// @param isPublished False for a page only its editors may see, which is only ever sent to somebody who may edit it.
    public record PagesItem(
            UUID id,
            String locale,
            String path,
            String title,
            Boolean isPublished,
            Boolean isRedirect
    ) {
    }

    /// @param hue The folder colour, in degrees. Absent on a folder nobody has coloured.
    public record FoldersItem(
            String path,
            String title,
            Long hue
    ) {
    }

    /// @param source Index into `pages`.
    /// @param target Index into `pages`.
    /// @param weight How many distinct hrefs on the source resolve to the target.
    public record LinksItem(
            Long source,
            Long target,
            Kind kind,
            Long weight
    ) {

        public enum Kind {
            LINK("link"),
            RELATION("relation"),
            REDIRECT("redirect");

            private final String value;

            Kind(String value) {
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
