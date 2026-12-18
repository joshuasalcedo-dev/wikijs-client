// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import java.util.List;

/// @param pendingEvents Events not yet turned into notifications. Anything beyond a handful for long means the fan-out is falling behind.
/// @param emailsPending Emails waiting to be sent.
/// @param emailsFailed24h Emails given up on after repeated failures to hand them to the relay.
/// @param warnings `plainHttp`: the base URL links are built with is not HTTPS, which one-click unsubscribe needs to be honoured by Gmail. `wildcardHostname`: a site answers to any hostname and no base URL is set, so its emails have no address to link to and are not sent.
public record NotificationStatus(
        Long pendingEvents,
        OffsetDateTime oldestPendingEventAt,
        Long emailsPending,
        Long emailsSent24h,
        Long emailsFailed24h,
        Boolean isMailConfigured,
        List<WarningsItem> warnings
) {

    public enum WarningsItem {
        PLAIN_HTTP("plainHttp"),
        WILDCARD_HOSTNAME("wildcardHostname");

        private final String value;

        WarningsItem(String value) {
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
