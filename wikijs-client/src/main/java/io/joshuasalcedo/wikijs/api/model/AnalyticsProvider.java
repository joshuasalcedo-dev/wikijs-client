// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;
import java.util.Map;

/// @param key Directory name under `modules/analytics`.
/// @param website The provider's own site.
/// @param isEnabled Whether this provider contributes markup to the documents the site serves. Several providers may be on at once; each contributes its own tag.
/// @param requires The config keys that must hold a value before the provider renders anything. An enabled provider missing one of these is skipped rather than served with an empty tracking ID in it.
/// @param props The configuration fields the module declares, as the admin area renders them. Read-only: what a module needs configured is a property of the module, not of the site.
/// @param config The stored value of each prop, completed from the module's defaults. Never masked - every value here is rendered into a document served to the public, so a secret could not be one of them.
public record AnalyticsProvider(
        String key,
        String title,
        String description,
        String website,
        String icon,
        Boolean isEnabled,
        List<String> requires,
        Map<String, Object> props,
        Map<String, Object> config
) {
}
