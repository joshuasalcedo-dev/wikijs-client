// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import io.joshuasalcedo.wikijs.api.model.GlossaryTerm;
import io.joshuasalcedo.wikijs.api.model.GlossaryTermSummary;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class GlossaryApi {

    private final WikiJsClient client;

    GlossaryApi(WikiJsClient client) {
        this.client = client;
    }

    /// What the caller may do with the glossary
    ///
    /// `GET /_api/sites/{siteId}/glossary/access`
    ///
    /// Whether the site has a glossary, and the active locales the caller may read it in and edit it in. This is what decides whether the interface offers the glossary at all; it is asked once per site and session rather than per page, since neither permission depends on the page.
    ///
    /// `read:glossary` and `manage:glossary` are page permissions whose rule's path is ignored: every rule naming one that is scoped to the site and the locale applies, ALLOW < DENY < FORCE ALLOW. `manage:glossary` in a locale implies `read:glossary` there.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetGlossaryAccessResponse> getGlossaryAccess(
            UUID siteId,
            ResponseHandler<GetGlossaryAccessResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/glossary/access")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the glossary terms of a locale
    ///
    /// `GET /_api/sites/{siteId}/glossary`
    ///
    /// Every term in the locale, A–Z, with what the glossary’s list shows. The definition and the rest come from the single-term route.
    ///
    /// Needs `read:glossary` in the locale. Empty while the site’s glossary is switched off.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GlossaryTermSummary>> getGlossary(
            UUID siteId,
            String locale,
            ResponseHandler<List<GlossaryTermSummary>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/glossary")
                        .path("siteId", siteId)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a glossary term
    ///
    /// `POST /_api/sites/{siteId}/glossary`
    ///
    /// Needs `manage:glossary` in the locale.
    ///
    /// The term’s name and its aliases must not be held by any other term of the locale, as a name or an alias, compared without regard to case; a clash answers 409 naming the term that holds it.
    ///
    /// The locale is fixed here for good: a term in another locale is a different term.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<GlossaryTerm> postGlossary(
            UUID siteId,
            PostGlossaryRequest body,
            ResponseHandler<GlossaryTerm> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/glossary")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List the glossary categories of a locale
    ///
    /// `GET /_api/sites/{siteId}/glossary/categories`
    ///
    /// Every category a term in the locale carries, A–Z — what the form suggests.
    ///
    /// Needs `read:glossary` in the locale. Empty while the site’s glossary is switched off.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<String>> getGlossaryCategories(
            UUID siteId,
            String locale,
            ResponseHandler<List<String>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/glossary/categories")
                        .path("siteId", siteId)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// List the glossary terms linked in page text
    ///
    /// `GET /_api/sites/{siteId}/glossary/autolink`
    ///
    /// The terms of a locale that pages link automatically — those with `autoLink` on — with what finding them in text takes: the name, the aliases and whether case matters. Fetched once per locale by a reader’s browser and revalidated with the `ETag` it answers with, which changes whenever any term of the locale does.
    ///
    /// Needs `read:glossary` in the locale. Empty while the site’s glossary, or its `features.glossaryAutoLink`, is switched off.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetGlossaryAutolinkResponseItem>> getGlossaryAutolink(
            UUID siteId,
            String locale,
            ResponseHandler<List<GetGlossaryAutolinkResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/glossary/autolink")
                        .path("siteId", siteId)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Find a glossary term by name
    ///
    /// `GET /_api/sites/{siteId}/glossary/lookup`
    ///
    /// The term a name belongs to, as its own name or as one of its aliases, compared without regard to case. What a link to a term by name resolves through.
    ///
    /// Needs `read:glossary` in the locale.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetGlossaryLookupResponse> getGlossaryLookup(
            UUID siteId,
            String locale,
            String name,
            ResponseHandler<GetGlossaryLookupResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/glossary/lookup")
                        .path("siteId", siteId)
                        .query("locale", locale)
                        .query("name", name),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a glossary term
    ///
    /// `GET /_api/sites/{siteId}/glossary/{termId}`
    ///
    /// A term in full: its definition, related terms (from both sides), documentation page (whether it exists answered as the caller may see pages), and references.
    ///
    /// Needs `read:glossary` in the term’s locale.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GlossaryTerm> getGlossaryByTermId(
            UUID siteId,
            UUID termId,
            ResponseHandler<GlossaryTerm> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/glossary/{termId}")
                        .path("siteId", siteId)
                        .path("termId", termId),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a glossary term
    ///
    /// `PUT /_api/sites/{siteId}/glossary/{termId}`
    ///
    /// Needs `manage:glossary` in the term’s locale.
    ///
    /// Replaces the term, related terms included: a term taken out of `relatedTerms` loses this one from its own list too.
    ///
    /// `expectedUpdatedAt` is the `updatedAt` the term was opened with. When somebody has saved it since, nothing is written and the answer is 409 with the term as it now stands; re-sending with that `updatedAt` saves over it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<GlossaryTerm> putGlossaryByTermId(
            UUID siteId,
            UUID termId,
            PutGlossaryByTermIdRequest body,
            ResponseHandler<GlossaryTerm> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/glossary/{termId}")
                        .path("siteId", siteId)
                        .path("termId", termId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a glossary term
    ///
    /// `DELETE /_api/sites/{siteId}/glossary/{termId}`
    ///
    /// Needs `manage:glossary` in the term’s locale. The term leaves every other term’s related list with it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `glossary:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeleteGlossaryByTermIdResponse> deleteGlossaryByTermId(
            UUID siteId,
            UUID termId,
            ResponseHandler<DeleteGlossaryByTermIdResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/glossary/{termId}")
                        .path("siteId", siteId)
                        .path("termId", termId),
                new TypeReference<>() {
                }, handler);
    }

    /// Glossary access of the caller
    ///
    /// @param enabled The site’s `features.glossary` switch.
    /// @param readableLocales The active locales the caller may read the glossary in.
    /// @param manageableLocales The active locales the caller may edit the glossary in.
    public record GetGlossaryAccessResponse(
            Boolean enabled,
            List<String> readableLocales,
            List<String> manageableLocales
    ) {
    }

    /// @param locale Required.
    /// @param term Required.
    /// @param aliases Repeats, and copies of the term itself, are dropped rather than refused. A name another term already holds, as its term or an alias, is refused with 409.
    /// @param relatedTerms IDs of terms in the same site and locale. Replaces the whole list, from both sides: a term taken out of this list loses this one from its own.
    /// @param documentationPath A page path in the term’s own locale, without a locale prefix.
    public record PostGlossaryRequest(
            String locale,
            String term,
            String expansion,
            String definition,
            List<String> aliases,
            List<UUID> relatedTerms,
            String documentationPath,
            String documentationLabel,
            List<ReferencesItem> references,
            Boolean caseSensitive,
            Boolean autoLink,
            String category
    ) {

        /// @param url Required. `http:` or `https:` only.
        public record ReferencesItem(
                String url,
                String label
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String url;
                private String label;

                public Builder url(String url) {
                    this.url = url;
                    return this;
                }

                public Builder label(String label) {
                    this.label = label;
                    return this;
                }

                public ReferencesItem build() {
                    return new ReferencesItem(url, label);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String locale;
            private String term;
            private String expansion;
            private String definition;
            private List<String> aliases;
            private List<UUID> relatedTerms;
            private String documentationPath;
            private String documentationLabel;
            private List<ReferencesItem> references;
            private Boolean caseSensitive;
            private Boolean autoLink;
            private String category;

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder term(String term) {
                this.term = term;
                return this;
            }

            public Builder expansion(String expansion) {
                this.expansion = expansion;
                return this;
            }

            public Builder definition(String definition) {
                this.definition = definition;
                return this;
            }

            public Builder aliases(List<String> aliases) {
                this.aliases = aliases;
                return this;
            }

            public Builder relatedTerms(List<UUID> relatedTerms) {
                this.relatedTerms = relatedTerms;
                return this;
            }

            public Builder documentationPath(String documentationPath) {
                this.documentationPath = documentationPath;
                return this;
            }

            public Builder documentationLabel(String documentationLabel) {
                this.documentationLabel = documentationLabel;
                return this;
            }

            public Builder references(List<ReferencesItem> references) {
                this.references = references;
                return this;
            }

            public Builder caseSensitive(Boolean caseSensitive) {
                this.caseSensitive = caseSensitive;
                return this;
            }

            public Builder autoLink(Boolean autoLink) {
                this.autoLink = autoLink;
                return this;
            }

            public Builder category(String category) {
                this.category = category;
                return this;
            }

            public PostGlossaryRequest build() {
                return new PostGlossaryRequest(locale, term, expansion, definition, aliases, relatedTerms, documentationPath, documentationLabel, references, caseSensitive, autoLink, category);
            }
        }
    }

    public record GetGlossaryAutolinkResponseItem(
            UUID id,
            String term,
            String expansion,
            List<String> aliases,
            Boolean caseSensitive
    ) {
    }

    /// The term the name belongs to
    public record GetGlossaryLookupResponse(
            UUID id
    ) {
    }

    /// @param term Required.
    /// @param aliases Repeats, and copies of the term itself, are dropped rather than refused. A name another term already holds, as its term or an alias, is refused with 409.
    /// @param relatedTerms IDs of terms in the same site and locale. Replaces the whole list, from both sides: a term taken out of this list loses this one from its own.
    /// @param documentationPath A page path in the term’s own locale, without a locale prefix.
    /// @param expectedUpdatedAt Required.
    public record PutGlossaryByTermIdRequest(
            String term,
            String expansion,
            String definition,
            List<String> aliases,
            List<UUID> relatedTerms,
            String documentationPath,
            String documentationLabel,
            List<ReferencesItem> references,
            Boolean caseSensitive,
            Boolean autoLink,
            String category,
            OffsetDateTime expectedUpdatedAt
    ) {

        /// @param url Required. `http:` or `https:` only.
        public record ReferencesItem(
                String url,
                String label
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String url;
                private String label;

                public Builder url(String url) {
                    this.url = url;
                    return this;
                }

                public Builder label(String label) {
                    this.label = label;
                    return this;
                }

                public ReferencesItem build() {
                    return new ReferencesItem(url, label);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String term;
            private String expansion;
            private String definition;
            private List<String> aliases;
            private List<UUID> relatedTerms;
            private String documentationPath;
            private String documentationLabel;
            private List<ReferencesItem> references;
            private Boolean caseSensitive;
            private Boolean autoLink;
            private String category;
            private OffsetDateTime expectedUpdatedAt;

            public Builder term(String term) {
                this.term = term;
                return this;
            }

            public Builder expansion(String expansion) {
                this.expansion = expansion;
                return this;
            }

            public Builder definition(String definition) {
                this.definition = definition;
                return this;
            }

            public Builder aliases(List<String> aliases) {
                this.aliases = aliases;
                return this;
            }

            public Builder relatedTerms(List<UUID> relatedTerms) {
                this.relatedTerms = relatedTerms;
                return this;
            }

            public Builder documentationPath(String documentationPath) {
                this.documentationPath = documentationPath;
                return this;
            }

            public Builder documentationLabel(String documentationLabel) {
                this.documentationLabel = documentationLabel;
                return this;
            }

            public Builder references(List<ReferencesItem> references) {
                this.references = references;
                return this;
            }

            public Builder caseSensitive(Boolean caseSensitive) {
                this.caseSensitive = caseSensitive;
                return this;
            }

            public Builder autoLink(Boolean autoLink) {
                this.autoLink = autoLink;
                return this;
            }

            public Builder category(String category) {
                this.category = category;
                return this;
            }

            public Builder expectedUpdatedAt(OffsetDateTime expectedUpdatedAt) {
                this.expectedUpdatedAt = expectedUpdatedAt;
                return this;
            }

            public PutGlossaryByTermIdRequest build() {
                return new PutGlossaryByTermIdRequest(term, expansion, definition, aliases, relatedTerms, documentationPath, documentationLabel, references, caseSensitive, autoLink, category, expectedUpdatedAt);
            }
        }
    }

    /// Term deleted
    public record DeleteGlossaryByTermIdResponse(
            Boolean ok
    ) {
    }
}
