// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.MailConfig;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class MailApi {

    private final WikiJsClient client;

    MailApi(WikiJsClient client) {
        this.client = client;
    }

    /// Get mail configuration
    ///
    /// `GET /_api/mail/config`
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<MailConfig> getMailConfig(
            ResponseHandler<MailConfig> handler) {
        return client.call(ApiRequest.of("GET", "/_api/mail/config"),
                new TypeReference<>() {
                }, handler);
    }

    /// Update mail configuration
    ///
    /// `PUT /_api/mail/config`
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutMailConfigResponse> putMailConfig(
            MailConfig body,
            ResponseHandler<PutMailConfigResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/mail/config")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Send a test email
    ///
    /// `POST /_api/mail/test`
    ///
    /// Uses the stored configuration as it currently stands, so save any changes first. The reply waits for the SMTP server to accept the message, and carries its complaint verbatim when it does not.
    ///
    /// **Required Permissions:** `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostMailTestResponse> postMailTest(
            PostMailTestRequest body,
            ResponseHandler<PostMailTestResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/mail/test")
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Mail configuration updated successfully
    public record PutMailConfigResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param recipient Required.
    /// @param locale Which language to write the test in, which is how the localized templates are checked. Defaults to the site’s own language, as a mail nobody has a preference on does.
    public record PostMailTestRequest(
            String recipient,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String recipient;
            private String locale;

            public Builder recipient(String recipient) {
                this.recipient = recipient;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public PostMailTestRequest build() {
                return new PostMailTestRequest(recipient, locale);
            }
        }
    }

    /// The test email was accepted by the mail server
    public record PostMailTestResponse(
            Boolean ok,
            String message
    ) {
    }
}
