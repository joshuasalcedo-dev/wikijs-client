// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param authenticated Present, and true, only once the session is actually logged in.
/// @param nextAction What the client has to do to finish. Anything other than `redirect` means the attempt is not a login yet. `changePassword`, `provideTfa` and `setupTfa` are continued with `continuationToken`; `verifyEmail` — only ever from registration — is not continued here at all, since the link in the email is what finishes it.
/// @param continuationToken Stands for this half-finished login. Sent back with whatever it asked for.
/// @param tfaQRImage For `setupTfa` only: the `otpauth://` URI as an SVG QR code, to be rendered as-is.
/// @param tfaSecret For `setupTfa` only: the base32 secret that QR code encodes, for a user typing it into an authenticator app rather than scanning it.
/// @param redirect Where to send the user once logged in, when they were not on their way to a page: the first-login or login redirect of the first of their groups that sets one, otherwise the site's. A path within this wiki, or a URL.
public record AuthLoginResult(
        Boolean ok,
        Boolean authenticated,
        NextAction nextAction,
        String continuationToken,
        String tfaQRImage,
        String tfaSecret,
        String redirect
) {

    /// What the client has to do to finish. Anything other than `redirect` means the attempt is not a login yet. `changePassword`, `provideTfa` and `setupTfa` are continued with `continuationToken`; `verifyEmail` — only ever from registration — is not continued here at all, since the link in the email is what finishes it.
    public enum NextAction {
        REDIRECT("redirect"),
        CHANGE_PASSWORD("changePassword"),
        PROVIDE_TFA("provideTfa"),
        SETUP_TFA("setupTfa"),
        VERIFY_EMAIL("verifyEmail");

        private final String value;

        NextAction(String value) {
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
