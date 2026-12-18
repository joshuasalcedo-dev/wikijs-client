// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param depth How many folders deep the entry sits, 0 being the site root.
/// @param folderPath Slash-separated, without a leading or trailing slash. Empty at the site root.
/// @param childrenCount Folders only — how many entries the folder holds.
/// @param hue Folders only — how far the folder icon is rotated around the colour wheel, in degrees. Absent on a folder left the colour every folder starts out.
/// @param isAncestor Folders only — true when the folder sits above the one being listed, i.e. it came from `includeAncestors` or `includeRootFolders` rather than from the listing itself.
/// @param fileSize Assets only — in bytes.
/// @param fileExt Assets only — lowercase, without the dot.
/// @param mimeType Assets only.
/// @param width Image assets only — in pixels, as displayed. Absent when the dimensions were never read.
/// @param height Image assets only — in pixels, as displayed.
/// @param editor Pages only.
/// @param description Pages only.
/// @param isFeedbackIdea Pages only — true for an idea on a feedback board, i.e. a page directly in its folder.
public record TreeItem(
        UUID id,
        Type type,
        Long depth,
        String folderPath,
        String fileName,
        String title,
        List<String> tags,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        Long childrenCount,
        Long hue,
        Boolean isAncestor,
        Long fileSize,
        String fileExt,
        String mimeType,
        Long width,
        Long height,
        String editor,
        String description,
        Boolean isFeedbackIdea
) {

    public enum Type {
        FOLDER("folder"),
        PAGE("page"),
        ASSET("asset");

        private final String value;

        Type(String value) {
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
