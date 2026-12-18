// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param allowPasskeys Whether a passkey may be registered or signed in with. Turned off, the passkeys already registered are kept and start working again the moment it is turned back on.
/// @param allowProfileEditing Whether a user may edit their own profile. Off for an instance whose user records are owned by an identity provider.
/// @param allowPersonalTokens Whether users may create personal access tokens. Turned off, the tokens already created stop working too; they are kept, and work again the moment it is turned back on.
/// @param clearCredentialsOnProviderLink Whether the first sign-in through an identity provider into an account that already existed removes every other way into it: the local password, 2FA, passkeys, personal access tokens and sessions. Off by default. On, an account created or registered under a directory user’s address before that person first signed in cannot be kept by whoever chose its password.
/// @param passkeyRpId A shared domain to bind passkeys to (the WebAuthn RP ID), such as `example.com`, so that one passkey signs in on every site whose hostname is that domain or a subdomain of it. Empty, the default, binds each passkey to the hostname of the site it was registered on. A site whose hostname is outside the domain keeps using its own hostname. Passkeys already registered stay bound to the RP ID they were created with, so changing this means users register their passkeys again on the affected sites.
public record AuthConfig(
        Boolean allowPasskeys,
        Boolean allowProfileEditing,
        Boolean allowPersonalTokens,
        Boolean clearCredentialsOnProviderLink,
        String passkeyRpId
) {

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private Boolean allowPasskeys;
        private Boolean allowProfileEditing;
        private Boolean allowPersonalTokens;
        private Boolean clearCredentialsOnProviderLink;
        private String passkeyRpId;

        public Builder allowPasskeys(Boolean allowPasskeys) {
            this.allowPasskeys = allowPasskeys;
            return this;
        }

        public Builder allowProfileEditing(Boolean allowProfileEditing) {
            this.allowProfileEditing = allowProfileEditing;
            return this;
        }

        public Builder allowPersonalTokens(Boolean allowPersonalTokens) {
            this.allowPersonalTokens = allowPersonalTokens;
            return this;
        }

        public Builder clearCredentialsOnProviderLink(Boolean clearCredentialsOnProviderLink) {
            this.clearCredentialsOnProviderLink = clearCredentialsOnProviderLink;
            return this;
        }

        public Builder passkeyRpId(String passkeyRpId) {
            this.passkeyRpId = passkeyRpId;
            return this;
        }

        public AuthConfig build() {
            return new AuthConfig(allowPasskeys, allowProfileEditing, allowPersonalTokens, clearCredentialsOnProviderLink, passkeyRpId);
        }
    }
}
