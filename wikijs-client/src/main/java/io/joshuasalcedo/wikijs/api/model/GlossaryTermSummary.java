// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.util.List;
import java.util.UUID;

/// @param expansion The full form, when the term is an abbreviation.
/// @param aliases Alternate forms and inflections. Unique across every term of the locale, like the term itself.
/// @param caseSensitive Whether the term matches text only with its exact case. About matching in text, never about uniqueness: `REST` and `rest` cannot be two terms either way.
/// @param autoLink Whether the first mention of the term on a page is linked to it automatically. Has no effect while the site’s `features.glossaryAutoLink` or the page’s `allowGlossaryLinks` is off.
public record GlossaryTermSummary(
        UUID id,
        String term,
        String expansion,
        List<String> aliases,
        String category,
        Boolean caseSensitive,
        Boolean autoLink
) {
}
