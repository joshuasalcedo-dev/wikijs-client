// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param locale The locale this counterpart is written in.
/// @param path Slash-separated path of the page in that locale, without a leading slash and without the locale's URL prefix.
/// @param title Its title, for a surface that lists the set rather than navigating to it.
public record PageLocaleRelation(
        String locale,
        String path,
        String title
) {
}
