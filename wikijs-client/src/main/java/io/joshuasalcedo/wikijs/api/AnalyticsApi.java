// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.AnalyticsProvider;
import io.joshuasalcedo.wikijs.api.model.AnalyticsProviderInput;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class AnalyticsApi {

    private final WikiJsClient client;

    AnalyticsApi(WikiJsClient client) {
        this.client = client;
    }

    /// Get the analytics configuration of a site
    ///
    /// `GET /_api/sites/{siteId}/analytics`
    ///
    /// One entry per analytics module installed in `modules/analytics`, whether or not it has ever been enabled, each with the values this site has configured for it. Nothing is masked: every value here ends up in the HTML the site serves, so none of it can be a secret.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetAnalyticsResponse> getAnalytics(
            UUID siteId,
            ResponseHandler<GetAnalyticsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/analytics")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update the analytics configuration of a site
    ///
    /// `PUT /_api/sites/{siteId}/analytics`
    ///
    /// Only the providers listed are affected, and within each of them only the props the module declares. Everything is validated before any of it is written, so a rejected request changes nothing. A saved change applies to the next document the site serves, on every instance.
    ///
    /// **Required Permissions:** `manage:sites` or `manage:system`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutAnalyticsResponse> putAnalytics(
            UUID siteId,
            PutAnalyticsRequest body,
            ResponseHandler<PutAnalyticsResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/analytics")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Analytics configuration of the site
    public record GetAnalyticsResponse(
            List<AnalyticsProvider> providers
    ) {
    }

    public record PutAnalyticsRequest(
            List<AnalyticsProviderInput> providers
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<AnalyticsProviderInput> providers;

            public Builder providers(List<AnalyticsProviderInput> providers) {
                this.providers = providers;
                return this;
            }

            public PutAnalyticsRequest build() {
                return new PutAnalyticsRequest(providers);
            }
        }
    }

    /// Analytics configuration updated successfully
    ///
    /// @param updated How many providers were written. One already in the requested state still counts.
    public record PutAnalyticsResponse(
            Boolean ok,
            String message,
            Long updated
    ) {
    }
}
