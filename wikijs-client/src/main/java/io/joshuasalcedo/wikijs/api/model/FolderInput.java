// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param pathName The folder's own path segment, as it appears in a URL. Lowercased when stored, with spaces and underscores turned into hyphens.
/// @param title What the folder is called when it is shown to a reader.
public record FolderInput(
        String pathName,
        String title
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String pathName;
        private String title;

        public Builder pathName(String pathName) {
            this.pathName = pathName;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public FolderInput build() {
            return new FolderInput(pathName, title);
        }
    }
}
