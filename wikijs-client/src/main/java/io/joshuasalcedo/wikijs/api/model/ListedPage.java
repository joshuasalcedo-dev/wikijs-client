// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param path Slash-separated path of the page, i.e. its URL within the site.
/// @param icon The page's icon, as an Iconify reference. Empty when it has none.
/// @param iconColor The color the icon is drawn in, by Tailwind palette name. Empty for the site's primary color.
/// @param updatedAt When the page last changed.
public record ListedPage(
        UUID id,
        String path,
        String title,
        String description,
        String icon,
        String iconColor,
        List<String> tags,
        OffsetDateTime updatedAt
) {
}
