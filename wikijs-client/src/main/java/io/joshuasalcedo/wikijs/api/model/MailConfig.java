// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;

/// @param authType How to sign in to the SMTP server: `basic` with `user` and `pass` (or neither, for a relay that trusts the address), `microsoft` as a Microsoft 365 app registration (`msTenantId`, `msClientId`, `msClientSecret`), or `google` as a Google Workspace service account with domain-wide delegation (`googleServiceAccount`, `googlePrivateKey`).
/// @param user The SMTP username with `basic`. With `microsoft` or `google`, the mailbox to sign in as, defaulting to `senderEmail` when empty.
/// @param pass Returned masked as `********` when a password is stored. Send the masked value back unchanged to keep the stored password.
/// @param msTenantId Microsoft 365: the Entra ID tenant, as its ID or a verified domain.
/// @param msClientId Microsoft 365: the app registration’s Application (client) ID.
/// @param msClientSecret Microsoft 365: a client secret of the app registration. Returned masked as `********` when one is stored; send the mask back unchanged to keep it.
/// @param googleServiceAccount Google Workspace: the service account’s email address (`client_email`).
/// @param googlePrivateKey Google Workspace: the service account’s private key in PEM format (`private_key`). Returned masked as `********` when one is stored; send the mask back unchanged to keep it.
/// @param dkimPrivateKey The DKIM signing key in PEM format. Returned masked as `********` when one is stored; send the mask back unchanged to keep it.
public record MailConfig(
        String senderName,
        String senderEmail,
        String defaultBaseURL,
        String host,
        Long port,
        String name,
        Boolean secure,
        Boolean verifySSL,
        AuthType authType,
        String user,
        String pass,
        String msTenantId,
        String msClientId,
        String msClientSecret,
        String googleServiceAccount,
        String googlePrivateKey,
        Boolean useDKIM,
        String dkimDomainName,
        String dkimKeySelector,
        String dkimPrivateKey
) {

    /// How to sign in to the SMTP server: `basic` with `user` and `pass` (or neither, for a relay that trusts the address), `microsoft` as a Microsoft 365 app registration (`msTenantId`, `msClientId`, `msClientSecret`), or `google` as a Google Workspace service account with domain-wide delegation (`googleServiceAccount`, `googlePrivateKey`).
    public enum AuthType {
        BASIC("basic"),
        MICROSOFT("microsoft"),
        GOOGLE("google");

        private final String value;

        AuthType(String value) {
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

        private String senderName;
        private String senderEmail;
        private String defaultBaseURL;
        private String host;
        private Long port;
        private String name;
        private Boolean secure;
        private Boolean verifySSL;
        private AuthType authType;
        private String user;
        private String pass;
        private String msTenantId;
        private String msClientId;
        private String msClientSecret;
        private String googleServiceAccount;
        private String googlePrivateKey;
        private Boolean useDKIM;
        private String dkimDomainName;
        private String dkimKeySelector;
        private String dkimPrivateKey;

        public Builder senderName(String senderName) {
            this.senderName = senderName;
            return this;
        }

        public Builder senderEmail(String senderEmail) {
            this.senderEmail = senderEmail;
            return this;
        }

        public Builder defaultBaseURL(String defaultBaseURL) {
            this.defaultBaseURL = defaultBaseURL;
            return this;
        }

        public Builder host(String host) {
            this.host = host;
            return this;
        }

        public Builder port(Long port) {
            this.port = port;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder secure(Boolean secure) {
            this.secure = secure;
            return this;
        }

        public Builder verifySSL(Boolean verifySSL) {
            this.verifySSL = verifySSL;
            return this;
        }

        public Builder authType(AuthType authType) {
            this.authType = authType;
            return this;
        }

        public Builder user(String user) {
            this.user = user;
            return this;
        }

        public Builder pass(String pass) {
            this.pass = pass;
            return this;
        }

        public Builder msTenantId(String msTenantId) {
            this.msTenantId = msTenantId;
            return this;
        }

        public Builder msClientId(String msClientId) {
            this.msClientId = msClientId;
            return this;
        }

        public Builder msClientSecret(String msClientSecret) {
            this.msClientSecret = msClientSecret;
            return this;
        }

        public Builder googleServiceAccount(String googleServiceAccount) {
            this.googleServiceAccount = googleServiceAccount;
            return this;
        }

        public Builder googlePrivateKey(String googlePrivateKey) {
            this.googlePrivateKey = googlePrivateKey;
            return this;
        }

        public Builder useDKIM(Boolean useDKIM) {
            this.useDKIM = useDKIM;
            return this;
        }

        public Builder dkimDomainName(String dkimDomainName) {
            this.dkimDomainName = dkimDomainName;
            return this;
        }

        public Builder dkimKeySelector(String dkimKeySelector) {
            this.dkimKeySelector = dkimKeySelector;
            return this;
        }

        public Builder dkimPrivateKey(String dkimPrivateKey) {
            this.dkimPrivateKey = dkimPrivateKey;
            return this;
        }

        public MailConfig build() {
            return new MailConfig(senderName, senderEmail, defaultBaseURL, host, port, name, secure, verifySSL, authType, user, pass, msTenantId, msClientId, msClientSecret, googleServiceAccount, googlePrivateKey, useDKIM, dkimDomainName, dkimKeySelector, dkimPrivateKey);
        }
    }
}
