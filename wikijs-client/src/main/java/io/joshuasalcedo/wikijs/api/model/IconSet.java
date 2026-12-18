// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.Map;

/// @param prefix Iconify prefix, i.e. the part before the colon in `mdi:account-edit`.
/// @param isEnabled A disabled set is not searchable and takes on no new icons, but the icons already stored for it keep being served so that published content does not break.
/// @param info Iconify collection metadata (author, license, total, palette, samples, …) as published upstream. Empty until the first metadata refresh, which needs outbound access.
/// @param iconCount Icons of this set stored in the database, i.e. what this instance can serve without the upstream API.
public record IconSet(
        String prefix,
        String name,
        Boolean isEnabled,
        Map<String, Object> info,
        Long iconCount,
        String refreshedAt,
        String createdAt
) {
}
