// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// @param module Directory name under `modules/storage`.
/// @param contentTypes Which kinds of content are written to this target. Not a choice between targets: a site may store the same kind in several places at once, and every one of them receives a copy.
/// @param assetDelivery How assets reach the user. `isDirectAccessSupported` comes from the module and is read-only.
/// @param props The module configuration, declared in its `definition.yml`: each entry carries a `type`, `title`, `hint`, `default` and the display hints the admin area renders a control from. A `readOnly` prop is shown but cannot be changed, and is silently kept at its stored value when written to. `localPath` says that a prop holds a path on this server: `data` is a folder the target writes into, `credential` a file it reads a key from. See `config` on the update for what each may be set to. `git` says that git reads a prop: `remote` is a repository address, `branch` a branch name. `credentialScope` says that a prop decides what the target's credentials are presented to — a host, or the repository on it. See `config` on the update for what changing one does to a stored secret. `pattern` is a regular expression a string value has to match in full.
/// @param config Values for the module props, completed with the module defaults for any prop that has none stored yet. A prop declared `sensitive` is write-only: where one holds a value it reads as a fixed mask instead, and sending that mask back leaves the stored secret alone.
/// @param actions Operations that can be run on demand. Empty for a module without an implementation, since there would be nothing to run.
/// @param state How the target is behaving, as opposed to how it is configured. Read-only and absent from `StorageTargetInput`: it records the outcome of the last operation the wiki asked of this target, not anything an administrator sets. `warning` is an operation that failed without being refused - a page copy that could not be written - and `error` is one that was reported to whoever asked, such as a failed upload. A subsequent success clears either.
public record StorageTarget(
        UUID id,
        String module,
        Boolean isEnabled,
        String title,
        String description,
        String icon,
        String banner,
        ContentTypes contentTypes,
        AssetDelivery assetDelivery,
        Map<String, Object> props,
        Map<String, Object> config,
        List<ActionsItem> actions,
        State state
) {

    /// Which kinds of content are written to this target. Not a choice between targets: a site may store the same kind in several places at once, and every one of them receives a copy.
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
    }

    /// How assets reach the user. `isDirectAccessSupported` comes from the module and is read-only.
    ///
    /// @param isDirectAccessSupported Whether this module can sign a URL a reader fetches the file from directly. True for the object stores and nothing else.
    /// @param isDeliverySupported Whether a site may nominate this target to answer readers' requests. False for SFTP, which is a place to keep a copy of the content rather than one to serve it from - it is still written to, exported to and imported from. A nomination on such a target is refused, and it answers a read only as a last resort, once every target that may serve has been asked and had nothing.
    /// @param mode `streaming` sends the bytes through the wiki; `direct` answers with a redirect to a URL the store signed. Only consulted on the target nominated for the content type being asked for. Stored as `streaming` on a module that cannot do the other.
    /// @param baseUrl The origin a direct link is built on, in place of the store's own - a CDN or custom domain in front of the bucket. The signature is made for that host rather than moved onto it afterwards, so it must be a domain that actually fronts the bucket.
    /// @param linkExpiration How long a direct link stays valid, e.g. `5m` or `1h`. Capped at 7 days, which is as far as any of these providers will sign. Short by default: the link carries none of the wiki's page rules, so its lifetime is how long it can be passed on.
    /// @param servedTypes The content types a request for a file is answered from this target. A subset of `contentTypes.activeTypes`, since a target can only serve back what it was asked to store, and across a site each type names at most one target.
    public record AssetDelivery(
            Boolean isDirectAccessSupported,
            Boolean isDeliverySupported,
            Mode mode,
            String baseUrl,
            String linkExpiration,
            List<ServedTypesItem> servedTypes
    ) {

        /// `streaming` sends the bytes through the wiki; `direct` answers with a redirect to a URL the store signed. Only consulted on the target nominated for the content type being asked for. Stored as `streaming` on a module that cannot do the other.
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
    }

    /// @param warn Present when the action destroys data.
    public record ActionsItem(
            String handler,
            String label,
            String hint,
            String warn,
            String icon
    ) {
    }

    /// How the target is behaving, as opposed to how it is configured. Read-only and absent from `StorageTargetInput`: it records the outcome of the last operation the wiki asked of this target, not anything an administrator sets. `warning` is an operation that failed without being refused - a page copy that could not be written - and `error` is one that was reported to whoever asked, such as a failed upload. A subsequent success clears either.
    ///
    /// @param message What went wrong. Empty when healthy.
    /// @param updatedAt When the status was last written, or null for a target that has not been asked to do anything yet.
    public record State(
            Status status,
            String message,
            String updatedAt
    ) {

        public enum Status {
            HEALTHY("healthy"),
            WARNING("warning"),
            ERROR("error");

            private final String value;

            Status(String value) {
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
