// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;

/// @param code The language tag identifying this locale, e.g. `zh-CN`.
/// @param language The bare language subtag, e.g. `zh`.
/// @param name The name in English, qualified by region only where a second locale shares the language: "German", but "Chinese (China)" beside "Chinese (Taiwan)".
/// @param nativeName The same name, in the locale itself.
/// @param customName The name an administrator set instead, or null.
/// @param customCode The short code an administrator set instead, or null.
/// @param derivedCode The short code the tag gives on its own: the language subtag where nothing else shares it, the whole tag where something does. What clearing `customCode` goes back to.
/// @param displayCode The short code to show: `customCode`, or `derivedCode`.
/// @param displayName The single line to show wherever the locale is offered rather than described: `customName`, or the native name.
/// @param isRTL Whether the script runs right to left.
/// @param isInstalled Whether the strings have been downloaded. A locale that is merely published upstream has a row so it can be offered, but nothing to serve until it is installed.
/// @param completeness How much of the published translation is done, as a whole percentage from 0 to 100. Null when unknown — a locale installed from an uploaded file, before the next fetch reaches upstream.
public record Locale(
        String code,
        String language,
        String name,
        String nativeName,
        String customName,
        String customCode,
        String derivedCode,
        String displayCode,
        String displayName,
        Boolean isRTL,
        Boolean isInstalled,
        Long completeness,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
