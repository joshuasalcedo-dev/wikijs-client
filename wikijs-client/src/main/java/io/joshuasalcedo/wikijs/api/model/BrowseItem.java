// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

/// @param path Slash-separated path of the entry: the page's own URL, and the folder to list on the way down.
/// @param title The page's title when there is a page here, otherwise the folder's.
/// @param icon The page's icon, as an Iconify reference. Null for a folder with no page at its path.
/// @param isPage Whether there is a page at this path to open.
/// @param isFolder Whether there is a folder at this path to descend into.
public record BrowseItem(
        String path,
        String fileName,
        String title,
        String icon,
        Boolean isPage,
        Boolean isFolder
) {
}
