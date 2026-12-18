// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param path Slash-separated path of the page that was included.
/// @param isLocked The page is password protected and this reader has not entered it, so `render` is empty. An include does not offer the unlock prompt: the reader unlocks the page by opening it.
/// @param render The stored HTML, already sanitised when the page was saved.
public record IncludedPage(
        String path,
        String locale,
        String title,
        Boolean isLocked,
        String render
) {
}
