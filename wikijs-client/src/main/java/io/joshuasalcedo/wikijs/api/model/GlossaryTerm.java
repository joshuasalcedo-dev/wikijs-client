// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/// @param expansion The full form, when the term is an abbreviation.
/// @param aliases Alternate forms and inflections. Unique across every term of the locale, like the term itself.
/// @param caseSensitive Whether the term matches text only with its exact case. About matching in text, never about uniqueness: `REST` and `rest` cannot be two terms either way.
/// @param autoLink Whether the first mention of the term on a page is linked to it automatically. Has no effect while the site’s `features.glossaryAutoLink` or the page’s `allowGlossaryLinks` is off.
/// @param definition Basic markdown, never HTML. Rendered by the client with raw HTML disabled.
/// @param relatedTerms Related terms, which is two-way: a term lists every term that lists it. A–Z by name.
/// @param documentation The page in the same locale that documents the term, looked up as it is read. Null when none is named. `exists` is false when the named path has no page the caller may see — one a page rule withholds from them, or one not live that they may not edit, answers as no page at all.
/// @param author Who saved it last. Null for an API key, or once the account is gone.
/// @param updatedAt At millisecond precision. A save names the value it was opened with as `expectedUpdatedAt`.
public record GlossaryTerm(
        UUID id,
        String term,
        String expansion,
        List<String> aliases,
        String category,
        Boolean caseSensitive,
        Boolean autoLink,
        UUID siteId,
        String locale,
        String definition,
        List<ReferencesItem> references,
        List<RelatedTermsItem> relatedTerms,
        Documentation documentation,
        Author author,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    /// @param label Empty when the URL stands in for one.
    public record ReferencesItem(
            String url,
            String label
    ) {
    }

    public record RelatedTermsItem(
            UUID id,
            String term
    ) {
    }

    /// The page in the same locale that documents the term, looked up as it is read. Null when none is named. `exists` is false when the named path has no page the caller may see — one a page rule withholds from them, or one not live that they may not edit, answers as no page at all.
    ///
    /// @param label The link text. Null for the default, which the client supplies.
    public record Documentation(
            String path,
            String label,
            Boolean exists
    ) {
    }

    /// Who saved it last. Null for an API key, or once the account is gone.
    public record Author(
            UUID id,
            String name
    ) {
    }
}
