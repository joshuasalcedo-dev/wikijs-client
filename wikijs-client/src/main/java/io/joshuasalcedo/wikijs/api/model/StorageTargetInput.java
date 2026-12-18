// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param id Required.
/// @param isEnabled The database target cannot be disabled, and a module without an implementation cannot be enabled.
/// @param assetDelivery Direct access asked of a module that cannot do it is stored as streaming.
/// @param config Values for the module props. Validated against what the module declares: an unknown key is dropped, a wrong type is refused, and a read-only prop keeps its stored value. A sensitive prop sent back as the mask it was read as keeps its stored value too; send a new value to replace the secret, or an empty string to remove it. A stored secret is only kept for the destination it was entered for. When a prop declaring `credentialScope` changes, a sensitive prop that is in use under the new configuration has to be sent again or emptied — sent as the mask or left out, the update is refused — and one the configuration no longer uses is removed. The same rules hold for every caller, `manage:system` included; what a target may reach beyond its own configuration is decided by the `storageAllow*` security settings (`PUT /system/security`). A prop declaring `localPath: data` is refused when it is not a folder of its own inside the wiki data directory — not the directory itself, not inside the `cache` or `secure` folders the wiki keeps for itself, not under a folder whose name starts with a dot, and not the same as, inside or around a folder another storage target uses on any site. With `storageAllowExternalPaths` on it may be outside the data directory too, but never the installation folder, inside it or around it, nor around the data directory. A prop declaring `localPath: credential` can be set only while `storageAllowLocalCredentials` is on. Sending back the path that is already stored is always accepted, so a target can still be saved after a setting was turned off; the module refuses to use a path the settings no longer allow. A prop declaring `git: remote` is refused when it is not a repository on another server — an `https://`, `http://`, `ssh://` or `git://` URL, or `user@host:path`, never a path or a `file://` URL. A prop declaring `git: branch` is refused when git would not accept it as a branch name, and one declaring `pattern` when it does not match.
public record StorageTargetInput(
        UUID id,
        Boolean isEnabled,
        ContentTypes contentTypes,
        AssetDelivery assetDelivery,
        Map<String, Object> config
) {

    public record ContentTypes(
            List<ActiveTypesItem> activeTypes
    ) {

        public enum ActiveTypesItem {
            PAGES("pages"),
            IMAGES("images"),
            DOCUMENTS("documents"),
            OTHERS("others"),
            LARGE("large");

            private final String value;

            ActiveTypesItem(String value) {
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

            private List<ActiveTypesItem> activeTypes;

            public Builder activeTypes(List<ActiveTypesItem> activeTypes) {
                this.activeTypes = activeTypes;
                return this;
            }

            public ContentTypes build() {
                return new ContentTypes(activeTypes);
            }
        }
    }

    /// Direct access asked of a module that cannot do it is stored as streaming.
    ///
    /// @param baseUrl A full http or https origin, or empty for the store's own address.
    /// @param linkExpiration A whole number of minutes or hours, at most 7 days.
    /// @param servedTypes Refused for a content type this target is not also configured to store.
    public record AssetDelivery(
            Mode mode,
            String baseUrl,
            String linkExpiration,
            List<ServedTypesItem> servedTypes
    ) {

        public enum Mode {
            STREAMING("streaming"),
            DIRECT("direct");

            private final String value;

            Mode(String value) {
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

        public enum ServedTypesItem {
            PAGES("pages"),
            IMAGES("images"),
            DOCUMENTS("documents"),
            OTHERS("others"),
            LARGE("large");

            private final String value;

            ServedTypesItem(String value) {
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

            private Mode mode;
            private String baseUrl;
            private String linkExpiration;
            private List<ServedTypesItem> servedTypes;

            public Builder mode(Mode mode) {
                this.mode = mode;
                return this;
            }

            public Builder baseUrl(String baseUrl) {
                this.baseUrl = baseUrl;
                return this;
            }

            public Builder linkExpiration(String linkExpiration) {
                this.linkExpiration = linkExpiration;
                return this;
            }

            public Builder servedTypes(List<ServedTypesItem> servedTypes) {
                this.servedTypes = servedTypes;
                return this;
            }

            public AssetDelivery build() {
                return new AssetDelivery(mode, baseUrl, linkExpiration, servedTypes);
            }
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private UUID id;
        private Boolean isEnabled;
        private ContentTypes contentTypes;
        private AssetDelivery assetDelivery;
        private Map<String, Object> config;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder isEnabled(Boolean isEnabled) {
            this.isEnabled = isEnabled;
            return this;
        }

        public Builder contentTypes(ContentTypes contentTypes) {
            this.contentTypes = contentTypes;
            return this;
        }

        public Builder assetDelivery(AssetDelivery assetDelivery) {
            this.assetDelivery = assetDelivery;
            return this;
        }

        public Builder config(Map<String, Object> config) {
            this.config = config;
            return this;
        }

        public StorageTargetInput build() {
            return new StorageTargetInput(id, isEnabled, contentTypes, assetDelivery, config);
        }
    }
}
