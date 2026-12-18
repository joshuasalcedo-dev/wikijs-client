// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record LifecycleBanner(
        String message,
        String icon,
        UUID ruleId,
        OffsetDateTime setAt
) {
}
