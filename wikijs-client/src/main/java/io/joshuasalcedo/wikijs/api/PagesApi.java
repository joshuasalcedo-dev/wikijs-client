// Generated from openapi.json by scripts/GenerateApi.java. Do not edit.
package io.joshuasalcedo.wikijs.api;

import com.fasterxml.jackson.annotation.JsonValue;
import io.joshuasalcedo.wikijs.api.model.CommentAnnotation;
import io.joshuasalcedo.wikijs.api.model.FeedbackIdea;
import io.joshuasalcedo.wikijs.api.model.FeedbackIdeaStatus;
import io.joshuasalcedo.wikijs.api.model.FeedbackSort;
import io.joshuasalcedo.wikijs.api.model.FeedbackStatus;
import io.joshuasalcedo.wikijs.api.model.IncludedPage;
import io.joshuasalcedo.wikijs.api.model.LifecycleRule;
import io.joshuasalcedo.wikijs.api.model.LifecycleRuleInput;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.PageHistoryEntry;
import io.joshuasalcedo.wikijs.api.model.PageHistoryVersion;
import io.joshuasalcedo.wikijs.api.model.PageInput;
import io.joshuasalcedo.wikijs.api.model.PageLocaleRelation;
import io.joshuasalcedo.wikijs.api.model.PageOwnership;
import io.joshuasalcedo.wikijs.api.model.PageRatingSummary;
import io.joshuasalcedo.wikijs.api.model.PageVersionById;
import io.joshuasalcedo.wikijs.api.model.WatchedPage;
import io.joshuasalcedo.wikijs.client.ApiRequest;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import tools.jackson.core.type.TypeReference;

public final class PagesApi {

    private final WikiJsClient client;

    PagesApi(WikiJsClient client) {
        this.client = client;
    }

    /// List a blog's posts
    ///
    /// `GET /_api/sites/{siteId}/blogs/posts`
    ///
    /// One page of a blog's listing, with the tag and archive facets beside it.
    ///
    /// `path` is the blog's own path — the page written with the `blog` editor — and the posts are the pages under it, as deep as that blog is configured to collect them. A page with no body of its own is never a post (a redirection is a doorway, and a nested blog is its own blog), and neither is anything under a nested blog: that blog lists its own posts, so no post is ever listed twice.
    ///
    /// Readable without a session, because the blog's front page is: an anonymous request sees only published posts, the same set the page view would serve it. Every post is additionally held to `read:pages` at its own path, and the facets are counted over what survives that — a tag cloud that counted pages the reader may not open would be telling them those pages exist.
    ///
    /// The facets describe the whole blog rather than the filtered set, so that picking a tag never removes the control that would undo it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param path The blog's own path, without a leading slash.
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetBlogsPostsResponse> getBlogsPosts(
            UUID siteId,
            String path,
            GetBlogsPostsOptions options,
            ResponseHandler<GetBlogsPostsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/blogs/posts")
                        .path("siteId", siteId)
                        .query("path", path)
                        .query("locale", options == null ? null : options.locale())
                        .query("tag", options == null ? null : options.tag())
                        .query("year", options == null ? null : options.year())
                        .query("month", options == null ? null : options.month())
                        .query("page", options == null ? null : options.page()),
                new TypeReference<>() {
                }, handler);
    }

    /// List a feedback board's ideas
    ///
    /// `GET /_api/sites/{siteId}/feedback/ideas`
    ///
    /// One page of a board's listing, with the status and category facets beside it.
    ///
    /// An idea is a page directly in the board's folder with a body of its own. Everything on a board is ruled by the board's own page rules, so a reader who may read the board may read every idea in it, and the listing is filtered, counted and paged by the database: `total` and every facet count are exact.
    ///
    /// The facets are counted over every idea matching `q`, before the status and category filters, so that picking a filter never removes the control that undoes it. Without a `status` the listing shows the default for its sort: never Closed, and not Completed either under `top`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param path The board's own path, without a leading slash.
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetFeedbackIdeasResponse> getFeedbackIdeas(
            UUID siteId,
            String path,
            GetFeedbackIdeasOptions options,
            ResponseHandler<GetFeedbackIdeasResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/feedback/ideas")
                        .path("siteId", siteId)
                        .query("path", path)
                        .query("locale", options == null ? null : options.locale())
                        .query("q", options == null ? null : options.q())
                        .query("sort", options == null ? null : options.sort())
                        .query("status", options == null ? null : options.status())
                        .query("category", options == null ? null : options.category())
                        .query("page", options == null ? null : options.page()),
                new TypeReference<>() {
                }, handler);
    }

    /// Submit an idea to a feedback board
    ///
    /// `POST /_api/sites/{siteId}/feedback/ideas`
    ///
    /// Creates a page in the board's folder, named after the title (with `-2`, `-3`… on a collision), as the caller — so it has history, is indexed, copied to storage targets and announced like any page — and upvotes it on the caller's behalf, unless the board has voting off.
    ///
    /// Needs an account and `write:feedback` on the board, on a board that accepts ideas. The render keeps only what the prose markdown produces, regardless of what the caller holds. Limited to one submission per account per the site's submission interval (Admin → Editors → Feedback Board Editor, a minute by default), answering 429 with `Retry-After` past that.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostFeedbackIdeasResponse> postFeedbackIdeas(
            UUID siteId,
            PostFeedbackIdeasRequest body,
            ResponseHandler<PostFeedbackIdeasResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/feedback/ideas")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Find ideas like the one about to be submitted
    ///
    /// `GET /_api/sites/{siteId}/feedback/similar`
    ///
    /// Up to five ideas on the board whose title or description shares words with `title`, best match first — the duplicate check the submission form runs as a title is typed. Every status is included, since an idea that was already completed or declined is as worth knowing about as an open one.
    ///
    /// Needs `write:feedback` on the board: only somebody about to submit has a reason to ask.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param path The board's own path.
    /// @param locale Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetFeedbackSimilarResponse> getFeedbackSimilar(
            UUID siteId,
            String path,
            String title,
            String locale,
            ResponseHandler<GetFeedbackSimilarResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/feedback/similar")
                        .path("siteId", siteId)
                        .query("path", path)
                        .query("title", title)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Get an idea to edit it
    ///
    /// `GET /_api/sites/{siteId}/feedback/ideas/{pageId}`
    ///
    /// Its title, its markdown source and its categories, for the submission form opened on it. The page route gives the source only to whoever holds `read:source` or may write the page, which the author of an idea usually does not — this is the same text, for whoever the form edits it for.
    ///
    /// For the idea's author while it is still open, with `write:feedback` on the board; and for whoever holds `review:pages` or `manage:pages` on the board, at any status.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetFeedbackIdeasByPageIdResponse> getFeedbackIdeasByPageId(
            UUID siteId,
            UUID pageId,
            ResponseHandler<GetFeedbackIdeasByPageIdResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/feedback/ideas/{pageId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Edit an idea through the submission form
    ///
    /// `PATCH /_api/sites/{siteId}/feedback/ideas/{pageId}`
    ///
    /// Its title, description and categories, through the submission form. A change of title does not move the page — its URL is what was shared. Categories are replaced among the board's own tags only; any other tag on the page is kept.
    ///
    /// For the idea's creator while it is still open, with `write:feedback` on the board; and for whoever holds `review:pages` or `manage:pages` on the board, at any status — who may also set categories on a board whose submitters do not pick them. Anybody who may write the page can also edit it in the editor.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PatchFeedbackIdeasByPageIdResponse> patchFeedbackIdeasByPageId(
            UUID siteId,
            UUID pageId,
            PatchFeedbackIdeasByPageIdRequest body,
            ResponseHandler<PatchFeedbackIdeasByPageIdResponse> handler) {
        return client.call(ApiRequest.of("PATCH", "/_api/sites/{siteId}/feedback/ideas/{pageId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Withdraw an idea you submitted
    ///
    /// `DELETE /_api/sites/{siteId}/feedback/ideas/{pageId}`
    ///
    /// Deletes the idea's page, the way the file manager deletes one: its history records the deletion and it can be recovered from the recycle bin by whoever may delete pages there. For the idea's author while it is still open; needs `write:feedback` on the board. Anybody who may delete pages there deletes it like any other page.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deleteFeedbackIdeasByPageId(
            UUID siteId,
            UUID pageId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/feedback/ideas/{pageId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Change an idea's status
    ///
    /// `PUT /_api/sites/{siteId}/feedback/ideas/{pageId}/status`
    ///
    /// Moves the idea to another status, optionally posting `comment` to its discussion as the explanation — in the same transaction, so neither happens without the other. The comment is a real comment by the caller, marked with the change it was posted with, and is offered only where the discussion is shown: the site uses the built-in comments provider with comments on, and the idea takes comments. Without a comment nothing appears in the discussion. Every change is recorded in the audit log either way.
    ///
    /// Needs `review:pages` or `manage:pages` on the board. Answers 409 when the idea already has that status: to say something without changing it, post a comment.
    ///
    /// Tells the idea's author and everybody who voted for it, and — when there is a comment — whoever watches the idea or is mentioned in it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutFeedbackIdeasStatusResponse> putFeedbackIdeasStatus(
            UUID siteId,
            UUID pageId,
            PutFeedbackIdeasStatusRequest body,
            ResponseHandler<PutFeedbackIdeasStatusResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/feedback/ideas/{pageId}/status")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List the most recently edited pages
    ///
    /// `GET /_api/pages/recent`
    ///
    /// What has been written lately, newest first, across every site. Ordered by the last write, which covers a creation as well as an edit — `isNew` says which of the two this row is.
    ///
    /// **Required Permissions:** `access:admin` or `manage:system`
    ///
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetPagesRecentResponseItem>> getPagesRecent(
            Long limit,
            ResponseHandler<List<GetPagesRecentResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/pages/recent")
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// List the newest pages
    ///
    /// `GET /_api/pages/newest`
    ///
    /// The pages created most recently, newest first, across every site. Ordered by creation, which no later edit moves.
    ///
    /// **Required Permissions:** `access:admin` or `manage:system`
    ///
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetPagesNewestResponseItem>> getPagesNewest(
            Long limit,
            ResponseHandler<List<GetPagesNewestResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/pages/newest")
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// List all pages
    ///
    /// `GET /_api/sites/{siteId}/pages`
    ///
    /// Not implemented yet — always answers with an empty list. Browse the tree instead, which is what the file manager and the navigation use, and which filters what it lists by the page rules.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<Page>> getPages(
            UUID siteId,
            ResponseHandler<List<Page>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Create a page
    ///
    /// `POST /_api/sites/{siteId}/pages`
    ///
    /// The content is the source and `render` is the HTML the editor produced from it. The render is sanitized against what the author may embed, stripped of editor scaffolding, given heading anchors, and reduced to a table of contents and search text — so read the response rather than assuming what was sent is what was stored.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostPagesResponse> postPages(
            UUID siteId,
            PostPagesRequest body,
            ResponseHandler<PostPagesResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/pages")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Search pages
    ///
    /// `GET /_api/sites/{siteId}/pages/search`
    ///
    /// Postgres full-text search over the pages of a site, ranked by relevance. `query` may be left out, in which case the filters alone decide the results — which is what a search for nothing but tags is.
    ///
    /// Readable without a session, for the same reason reading a page is: an anonymous request only matches published pages. Drafts are included only for someone who may write pages. A page marked as not searchable never appears, whoever is asking.
    ///
    /// A password-protected page is listed like any other — its title and description are not what the password covers — but it can only be matched on those two, never on the text behind the lock, and it comes back with no `highlight` — for every searcher, including one who could open the page without the password.
    ///
    /// `creatorId` and `authorId` narrow the results to the pages of one person — who wrote a page and who touched it last are two different questions, and a public user profile asks both. They are a filter like any other, so a page marked as not searchable stays out of them too.
    ///
    /// `highlight` is an excerpt with the matched terms wrapped in `<b>`, and is the only field carrying markup — the excerpt is escaped before those are added. It is absent unless term highlighting is enabled in the search settings.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesSearchResponse> getPagesSearch(
            UUID siteId,
            GetPagesSearchOptions options,
            ResponseHandler<GetPagesSearchResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/search")
                        .path("siteId", siteId)
                        .query("query", options == null ? null : options.query())
                        .query("path", options == null ? null : options.path())
                        .query("locales", options == null ? null : options.locales())
                        .query("tags", options == null ? null : options.tags())
                        .query("tagsMatch", options == null ? null : options.tagsMatch())
                        .query("editor", options == null ? null : options.editor())
                        .query("publishState", options == null ? null : options.publishState())
                        .query("creatorId", options == null ? null : options.creatorId())
                        .query("authorId", options == null ? null : options.authorId())
                        .query("orderBy", options == null ? null : options.orderBy())
                        .query("orderByDirection", options == null ? null : options.orderByDirection())
                        .query("offset", options == null ? null : options.offset())
                        .query("limit", options == null ? null : options.limit()),
                new TypeReference<>() {
                }, handler);
    }

    /// Suggest pages while a query is typed
    ///
    /// `GET /_api/sites/{siteId}/pages/suggest`
    ///
    /// Pages in `locale` whose title or path contains every word of `query`, best match first: the whole phrase as the title, then the title starting with it, a word of the title starting with it, the title containing it, and containing each of its words, then a match on the path. Meant to be asked on every keystroke, so it reads titles and paths only — never the body, which is what `pages/search` is for.
    ///
    /// The answer is exact for whoever asks, under the same rules as the search: only pages the caller could open, pages that are not live only for a session that may edit them, and never a page marked as not searchable. A caller who may open very little of a large wiki can get fewer suggestions than `limit` even where more of their pages match, since only a bounded number of candidates is checked.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param query What has been typed so far. Words are matched in any order.
    /// @param locale The reader's locale. Only pages in it are suggested; the full search covers the others.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesSuggestResponse> getPagesSuggest(
            UUID siteId,
            String query,
            String locale,
            Long limit,
            ResponseHandler<GetPagesSuggestResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/suggest")
                        .path("siteId", siteId)
                        .query("query", query)
                        .query("locale", locale)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// List the templates a new page can be started from
    ///
    /// `GET /_api/sites/{siteId}/pages/templates`
    ///
    /// The pages marked as templates in one locale, title order — what the New Page menu's From Template dialog lists.
    ///
    /// Only the templates this requester could start a page from, which is the templates whose source they could open themselves: `read:pages` and `read:source` (or `write:pages` / `manage:pages`) on the template, a template that is not live only for a signed-in session that may edit it, and a password-protected one only once this session has unlocked it or for a requester who may edit it. The source itself is not in the answer; the editor reads it from `GET …/pages/{id}` once a template is picked.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param locale Optional, may be null. The site's primary locale when absent.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesTemplatesResponse> getPagesTemplates(
            UUID siteId,
            String locale,
            ResponseHandler<GetPagesTemplatesResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/templates")
                        .path("siteId", siteId)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Suggest pages by the start of their path
    ///
    /// `GET /_api/sites/{siteId}/pages/suggest-path`
    ///
    /// Pages in `locale` whose path starts with `prefix`, shallowest first — what the markdown editor offers while a link is typed. Unlike `pages/suggest`, only the path is matched, and a page marked as not searchable is included: it can still be linked to.
    ///
    /// The answer is exact for whoever asks, under the same rules as the suggestions: only pages the caller could open, and pages that are not live only for a session that may edit them.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param prefix Optional, may be null. The start of the path, without a leading slash or a locale prefix. Empty lists the shallowest pages.
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesSuggestPathResponse> getPagesSuggestPath(
            UUID siteId,
            String locale,
            String prefix,
            Long limit,
            ResponseHandler<GetPagesSuggestPathResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/suggest-path")
                        .path("siteId", siteId)
                        .query("locale", locale)
                        .query("prefix", prefix)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a page for inclusion
    ///
    /// `GET /_api/sites/{siteId}/pages/include`
    ///
    /// What an include block needs to draw another page inside the one being read: its title and its stored render, addressed by path rather than by ID, since a path is what an author writes into the page.
    ///
    /// The reader's own access decides the answer, exactly as it would if they opened the page themselves — a draft, or a scheduled page outside its publishing window, is only there for a signed-in requester holding `write:pages` or `manage:pages` on it, and a password-protected page comes back with `isLocked: true` and no body unless this session has already unlocked it. So an include can never show content its reader could not have reached on their own.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param path Slash-separated path of the page to include. The home page when empty.
    /// @param locale Optional, may be null. The site's primary locale when absent.
    /// @param handler handler for this request, may be null
    public CompletableFuture<IncludedPage> getPagesInclude(
            UUID siteId,
            String path,
            String locale,
            ResponseHandler<IncludedPage> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/include")
                        .path("siteId", siteId)
                        .query("path", path)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Get the translation set a page belongs to
    ///
    /// `GET /_api/sites/{siteId}/pages/locale-relations`
    ///
    /// The pages that are the same page as this one, in other locales, addressed by path rather than by ID — which is what a page picker has in hand.
    ///
    /// What the page properties panel asks before it accepts a chosen page. A page that is already part of a set answers with the rest of it, so the panel can fill its other rows in and say what set is being joined; a page with no counterparts answers with an empty list. Saving is what actually joins them — see `localeRelations` on `PageInput`.
    ///
    /// Answers only with what the caller may read, as the page itself does: the page asked about and each member of its set need `read:pages`, and one that is not live is there only for a caller who may edit it. Saving keeps the members left out here where they are, rather than reading their absence as a removal.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param path Slash-separated path of the page to ask about. The home page when empty.
    /// @param locale Optional, may be null. The site's primary locale when absent.
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesLocaleRelationsResponse> getPagesLocaleRelations(
            UUID siteId,
            String path,
            String locale,
            ResponseHandler<GetPagesLocaleRelationsResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/locale-relations")
                        .path("siteId", siteId)
                        .query("path", path)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a single page
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageIdOrHash}`
    ///
    /// Addressed either by ID or by the hash of its path, which is how a page view asks for one. A hash only identifies a page within a locale, so `locale` picks between translations — the site's primary one when absent.
    ///
    /// Readable without a session, because a wiki is read by people who are not logged in. A page that is not live — a draft, or a scheduled page outside its publishing window — answers 404 to everybody but a signed-in requester holding `write:pages` or `manage:pages` on it, its source included. `withContent` is answered against `read:source` on the page — or `write:pages`, since the editor loads the source to edit it — which a group's rules grant to whoever they name, guests included.
    ///
    /// A password-protected page answers with its metadata and `isLocked: true`, its body withheld, until the session satisfies `POST …/unlock` — or unless the requester may edit the page, for whom the password is not a barrier.
    ///
    /// A page the requester may not read answers 404, the same as one that is not there. Give `path` — the path the hash was computed from — to have 403 instead wherever `read:pages` is refused at that path itself, regardless of whether a page is there: what a page view needs to tell a reader that signing in might help.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param options optional query parameters, may be null
    /// @param handler handler for this request, may be null
    public CompletableFuture<Page> getPagesByPageIdOrHash(
            UUID siteId,
            String pageIdOrHash,
            GetPagesByPageIdOrHashOptions options,
            ResponseHandler<Page> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageIdOrHash}")
                        .path("siteId", siteId)
                        .path("pageIdOrHash", pageIdOrHash)
                        .query("withContent", options == null ? null : options.withContent())
                        .query("locale", options == null ? null : options.locale())
                        .query("path", options == null ? null : options.path()),
                new TypeReference<>() {
                }, handler);
    }

    /// Unlock a password-protected page
    ///
    /// `POST /_api/sites/{siteId}/pages/{pageIdOrHash}/unlock`
    ///
    /// Answers with the page, body included, when the password matches — and records the unlock on the session, so that reading the page again does not ask a second time. A wrong password is a 401 and says nothing more; a page with no password on it answers the same way, so that this cannot be used to find out which pages are protected, and so does a page the caller may not read (`read:pages`): the password is a lock on top of the page rules, never a way round them.
    ///
    /// Callable without a session, because a protected page is written for readers who have the password rather than an account. Unlocking one is what first gives an anonymous reader a session.
    ///
    /// Whoever may edit the page never needs this: they can read the source and remove the password, so `GET` already hands them the body.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// @param locale Optional, may be null.
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<Page> postPagesUnlock(
            UUID siteId,
            String pageIdOrHash,
            String locale,
            PostPagesUnlockRequest body,
            ResponseHandler<Page> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/pages/{pageIdOrHash}/unlock")
                        .path("siteId", siteId)
                        .path("pageIdOrHash", pageIdOrHash)
                        .query("locale", locale)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Update a page
    ///
    /// `PATCH /_api/sites/{siteId}/pages/{pageId}`
    ///
    /// Accepts any subset of the fields. Sending `render` replaces the stored HTML, its table of contents and its search text; sending `content` without it leaves the previous render in place, which is what a source-only edit means — less any `<iframe>` or `<style>` the caller may not embed in this page.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PatchPagesByPageIdResponse> patchPagesByPageId(
            UUID siteId,
            UUID pageId,
            PageInput body,
            ResponseHandler<PatchPagesByPageIdResponse> handler) {
        return client.call(ApiRequest.of("PATCH", "/_api/sites/{siteId}/pages/{pageId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Delete a page
    ///
    /// `DELETE /_api/sites/{siteId}/pages/{pageId}`
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<Void> deletePagesByPageId(
            UUID siteId,
            UUID pageId,
            ResponseHandler<Void> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/pages/{pageId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Change which editor a page is written with
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/editor`
    ///
    /// A page has one editor and everybody who opens it gets that one, so this is how a page moves between them. Only between editors that produce the same content type — Markdown and Visual are two views of one markdown source — which is what makes it a change of tooling rather than a translation.
    ///
    /// The optional `content` is that source written the way the new editor writes it; the Visual editor normalises spelling that markdown leaves free (quote style, list indentation, table padding), and sending it here spends that rewrite on one history version of its own instead of burying it in somebody's next real edit. Left out, the source is untouched.
    ///
    /// Recorded as an ordinary page edit, so the version it produces holds the page exactly as it now stands.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesEditorResponse> putPagesEditor(
            UUID siteId,
            UUID pageId,
            PutPagesEditorRequest body,
            ResponseHandler<PutPagesEditorResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/editor")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Move a page to another path
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/path`
    ///
    /// Also renames it when a title is given, and moves it to another locale when one is given. The tree entry moves with it, any folder the new path needs is created, and the copy on every storage target follows.
    ///
    /// Moving between locales needs `manage:pages` at the destination as well as at the source, since page rules are granted per locale.
    ///
    /// With `updateLinks`, every page linking to the old address by path is edited to point at the new one — its source and its stored render, as a new version with the move as its reason. Each needs `write:pages` of its own; a page the caller may not edit, or whose link could not be found in its source, is left alone and reported under `relinked.skipped`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesPathResponse> putPagesPath(
            UUID siteId,
            UUID pageId,
            PutPagesPathRequest body,
            ResponseHandler<PutPagesPathResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/path")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Queue a page to be rendered again from its source
    ///
    /// `POST /_api/sites/{siteId}/pages/{pageId}/render`
    ///
    /// For when a stored render has gone stale and nobody has the page open to re-save it. The markdown pipeline lives in the frontend, so the server drives it in a headless browser and the result matches what the editor would produce — which means this needs the Puppeteer extension, and answers 503 without it.
    ///
    /// Answers 202: a browser is far too heavy to hold a request open for, so the page joins a queue that is drained one page at a time and its render is replaced when its turn comes. Asking twice for the same page is one render of whatever the content has become by then. Rate limited, to bound how fast the queue can be filled.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostPagesRenderResponse> postPagesRender(
            UUID siteId,
            UUID pageId,
            ResponseHandler<PostPagesRenderResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/pages/{pageId}/render")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Lock a page against edits, or unlock it
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/edit-lock`
    ///
    /// A locked page cannot be saved, converted to another editor, moved, renamed or deleted, and its owners and lifecycle rules cannot be changed — each of those answers 423 until the page is unlocked. Nor does it take edit suggestions.
    ///
    /// Needs `manage:pages` on the page, both ways. Not a page edit: records no version, and is not undone by restoring one.
    ///
    /// Unrelated to a page password, which is `POST …/unlock`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesEditLockResponse> putPagesEditLock(
            UUID siteId,
            UUID pageId,
            PutPagesEditLockRequest body,
            ResponseHandler<PutPagesEditLockResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/edit-lock")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// List deleted pages
    ///
    /// `GET /_api/sites/{siteId}/pages/deleted`
    ///
    /// The site's recycle bin: every page whose newest version is its deletion, most recently deleted first, in one locale.
    ///
    /// Only the pages the caller holds `delete:pages` on, where each page was when it was deleted. Each entry names the version recording the deletion, which is what `GET /sites/:siteId/versions/:versionId` reads and `POST /sites/:siteId/pages/:pageId/restore` restores from.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param locale The locale the page was in when it was deleted.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetPagesDeletedResponseItem>> getPagesDeleted(
            UUID siteId,
            String locale,
            ResponseHandler<List<GetPagesDeletedResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/deleted")
                        .path("siteId", siteId)
                        .query("locale", locale),
                new TypeReference<>() {
                }, handler);
    }

    /// Restore a deleted page
    ///
    /// `POST /_api/sites/{siteId}/pages/{pageId}/restore`
    ///
    /// Bring a page back out of the recycle bin under its own id, so its whole history comes back with it. The page is restored as the deletion's snapshot held it; only its render is the caller's, produced from that snapshot's source the way an editor produces one, and sanitized against what the caller may embed. Its own scripts come back only if the caller holds `write:scripts` at the destination, and its CSS only with `write:styles`; otherwise each is restored empty.
    ///
    /// Back where it was unless `path` / `locale` say otherwise. A path another page has taken since answers 409 `pageDuplicatePath`, and a `versionId` that is no longer the page's deletion (it was restored and deleted again meanwhile) answers 409 `pageRestoreStale`.
    ///
    /// Needs `delete:pages` where the page was when it was deleted, and at the destination when that is somewhere else.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PostPagesRestoreResponse> postPagesRestore(
            UUID siteId,
            UUID pageId,
            PostPagesRestoreRequest body,
            ResponseHandler<PostPagesRestoreResponse> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/pages/{pageId}/restore")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a page's version history
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageId}/history`
    ///
    /// Every recorded version of the page, newest first — the first entry is the page as it stands now.
    ///
    /// Needs `read:history` ON THIS PAGE, granted by a group rule — the permission that says who may see what a page used to contain. Reading the page itself is required on top, so a page the caller could not open answers 404 and a password-protected one answers only once the session has satisfied `POST …/unlock`.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<PageHistoryEntry>> getPagesHistory(
            UUID siteId,
            UUID pageId,
            ResponseHandler<List<PageHistoryEntry>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageId}/history")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a single version of a page
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageId}/history/{versionId}`
    ///
    /// One version in full, source included — one side of a comparison. Needs `read:history` and the ability to read the page, on the same terms as the history list.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PageHistoryVersion> getPagesHistoryByVersionId(
            UUID siteId,
            UUID pageId,
            UUID versionId,
            ResponseHandler<PageHistoryVersion> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageId}/history/{versionId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .path("versionId", versionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get a page version by its ID alone
    ///
    /// `GET /_api/sites/{siteId}/versions/{versionId}`
    ///
    /// The same version as the history route, addressed WITHOUT naming the page — what a `/_version/<id>` link resolves. The page it came off is named in the reply, since that is what the reader is asking to be told.
    ///
    /// Needs `read:history` and the ability to read that page, on the same terms as the history list.
    ///
    /// A version of a page that is in the recycle bin is answered on the recycle bin's terms instead: `delete:pages` where the page was when it was deleted, since there is no page left for the rules to be matched against. `pageIsDeleted` is then true, and `pagePath` / `pageLocale` are where it was.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PageVersionById> getVersionsByVersionId(
            UUID siteId,
            UUID versionId,
            ResponseHandler<PageVersionById> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/versions/{versionId}")
                        .path("siteId", siteId)
                        .path("versionId", versionId),
                new TypeReference<>() {
                }, handler);
    }

    /// Resolve a page alias to its path
    ///
    /// `GET /_api/sites/{siteId}/pages/alias/{alias}`
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesAliasByAliasResponse> getPagesAliasByAlias(
            UUID siteId,
            String alias,
            ResponseHandler<GetPagesAliasByAliasResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/alias/{alias}")
                        .path("siteId", siteId)
                        .path("alias", alias),
                new TypeReference<>() {
                }, handler);
    }

    /// Resolve a page id to its path
    ///
    /// `GET /_api/sites/{siteId}/pages/id/{pageId}`
    ///
    /// The id half of the alias lookup, for the short link that names a page by the one thing about it that never changes: an alias can be retyped and a path can be moved, and neither breaks a link built on the id.
    ///
    /// Answers 404 rather than 403 for a page the caller may not read, and for one that is not live unless they may edit it — that a page exists at all is only theirs to know if they may read it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<GetPagesIdByPageIdResponse> getPagesIdByPageId(
            UUID siteId,
            UUID pageId,
            ResponseHandler<GetPagesIdByPageIdResponse> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/id/{pageId}")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the pages linking to a page
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageId}/backlinks`
    ///
    /// Every page of this instance whose content, redirection target or sidebar relations point at this one, with the href each of them wrote.
    ///
    /// Answers 404 where the site has `features.backlinks` off, which is the switch under General → Features. A page that has turned its own Links tab off with `allowBacklinks` still answers here — that flag hides the tab, and what it hides is not a secret.
    ///
    /// Filtered by what the caller may read, one page at a time: a backlink names a page, its title and where it sits, so listing one the caller has no `read:pages` rule for would hand them the existence of a page they cannot open. A link written on another SITE of this instance is included, since a move here breaks it just the same. A link written on a password-protected page is left out until this session has unlocked that page (`POST …/unlock`), unless the caller may edit it: it comes out of the body the password withholds.
    ///
    /// Note that links pointing at a page's OLD path are not listed here — after a move they address a path this page no longer has, which is what makes them findable as the links that move broke.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetPagesBacklinksResponseItem>> getPagesBacklinks(
            UUID siteId,
            UUID pageId,
            ResponseHandler<List<GetPagesBacklinksResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageId}/backlinks")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the links written on a page
    ///
    /// `GET /_api/sites/{siteId}/pages/{pageId}/links`
    ///
    /// Every link this page's content, redirection target or sidebar relations point at, each with the href as written and what it resolves to. `exists` is false for a link addressing a page that is not there — the state a wiki draws as a red link.
    ///
    /// Links leaving the wiki are not recorded and are not listed. Uploaded files are listed but never resolved: they are tracked so a moved file can be traced back to what pointed at it, and answering whether one exists is a different lookup.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetPagesLinksResponseItem>> getPagesLinks(
            UUID siteId,
            UUID pageId,
            ResponseHandler<List<GetPagesLinksResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/{pageId}/links")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the broken links on the pages the caller may edit
    ///
    /// `GET /_api/sites/{siteId}/pages/brokenLinks`
    ///
    /// Every link on this site's pages that points at no page at all — what a page draws as a red link — grouped by the page it is written on, and only for pages the caller holds `write:pages` on. A page that is not live is listed under the page view's rule: to a signed-in requester (or a personal access token) and never to a request acting as no user.
    ///
    /// A link is broken here exactly when it carries the broken-link class in the page's own render, so nothing is told that the render does not already say. Links leaving the wiki and links to uploaded files are not resolved and are never listed.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetPagesBrokenLinksResponseItem>> getPagesBrokenLinks(
            UUID siteId,
            ResponseHandler<List<GetPagesBrokenLinksResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/pages/brokenLinks")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// Get page user permissions
    ///
    /// `POST /_api/sites/{siteId}/pages/userPermissions`
    ///
    /// Which page permissions the caller holds AT THIS PATH, as their groups' rules decide. This is what the interface hides its controls by, so it answers the same question the endpoints themselves do rather than a broader one.
    ///
    /// A rule may address pages by tag, so the tags of the page actually sitting at the path are part of the answer — they are read here rather than sent, and a path with no page on it has none.
    ///
    /// An administrator holds all of them. Everybody else gets whatever their rules grant, which for a path nobody wrote a rule for is nothing at all.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<String>> postPagesUserPermissions(
            UUID siteId,
            PostPagesUserPermissionsRequest body,
            ResponseHandler<List<String>> handler) {
        return client.call(ApiRequest.of("POST", "/_api/sites/{siteId}/pages/userPermissions")
                        .path("siteId", siteId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Set a page's lifecycle rules
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/lifecycle-rules`
    ///
    /// Replaces the page’s lifecycle rules with these. A rule sent with its `id` and unchanged is left exactly as it was — its author, and when it last fired. A rule that is new or says something different is written with the caller as its author, and its actions are later carried out as them.
    ///
    /// Needs `write:pages` on the page. A new or changed rule that moves the page also needs `manage:pages` on it and at where it would go; one that applies tags needs `write:tags` on the page as it stands and as the tags leave it. Only one rule may show a banner. Records no page version.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesLifecycleRulesResponse> putPagesLifecycleRules(
            UUID siteId,
            UUID pageId,
            PutPagesLifecycleRulesRequest body,
            ResponseHandler<PutPagesLifecycleRulesResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/lifecycle-rules")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Mark a page as reviewed
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/reviewed`
    ///
    /// Says the page has been looked over and is accurate — as it stood, or after the edits that made it so. Takes down the lifecycle banner and restarts the count of every rule counting days since the content changed or since the last comment.
    ///
    /// For one of the page’s owners, or anybody holding `write:pages` or `manage:pages` on it.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesReviewedResponse> putPagesReviewed(
            UUID siteId,
            UUID pageId,
            ResponseHandler<PutPagesReviewedResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/reviewed")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Set a page's owners
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/ownership`
    ///
    /// Replaces the owners of a page with some users or some groups, or with nobody — `creator`, which is what a page with no owners is: owned by the user who created it.
    ///
    /// Needs `write:pages` on the page. Naming users needs `list:users` (or `read:users`, `write:users`, `manage:users`) as well, and naming groups `list:groups` (or `read:groups`, `write:groups`, `manage:groups`) — the permissions that let the caller find them in the first place. Sending back the owners the page already has needs neither, and neither does going back to `creator`.
    ///
    /// An owner must be an active user, or a group other than Guests. Records no page version.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesOwnershipResponse> putPagesOwnership(
            UUID siteId,
            UUID pageId,
            PutPagesOwnershipRequest body,
            ResponseHandler<PutPagesOwnershipResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/ownership")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Rate a page
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/rating`
    ///
    /// Records the caller’s rating of the page, replacing any they gave it before. The scale is the site’s ratings mode: `1` or `-1` for thumbs, `1` to `5` for stars.
    ///
    /// An idea on a feedback board is voted for instead: always thumbs, regardless of the site’s mode, and only `1` — an upvote. The board’s own voting switch stands in for the site’s ratings mode there, and an idea that is Completed or Closed takes no more votes.
    ///
    /// Needs a logged in user who may read the page, with ratings on for both the site and the page.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param body the request body
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesRatingResponse> putPagesRating(
            UUID siteId,
            UUID pageId,
            PutPagesRatingRequest body,
            ResponseHandler<PutPagesRatingResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/rating")
                        .path("siteId", siteId)
                        .path("pageId", pageId)
                        .json(body),
                new TypeReference<>() {
                }, handler);
    }

    /// Withdraw a rating
    ///
    /// `DELETE /_api/sites/{siteId}/pages/{pageId}/rating`
    ///
    /// Forgets the caller’s rating of the page. A page they had not rated answers the same way, since the outcome asked for already holds.
    ///
    /// Refused on an idea that is Completed or Closed, whose count is kept as it was settled.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeletePagesRatingResponse> deletePagesRating(
            UUID siteId,
            UUID pageId,
            ResponseHandler<DeletePagesRatingResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/pages/{pageId}/rating")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the tags in use on a site
    ///
    /// `GET /_api/sites/{siteId}/tags`
    ///
    /// Every tag carried by at least one page the caller may read, most used first, counted over those pages only. This is what the tag field offers as suggestions while a page is being edited, and what the search screen filters by.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `pages:read`
    ///
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetSitesBySiteIdTagsResponseItem>> getSitesBySiteIdTags(
            UUID siteId,
            Long limit,
            ResponseHandler<List<GetSitesBySiteIdTagsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/tags")
                        .path("siteId", siteId)
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// List the tags in use across every site
    ///
    /// `GET /_api/tags`
    ///
    /// Every tag carried by at least one page on the instance, most used first. This is what the group editor's page-rule tag field offers, since a rule is not limited to one site.
    ///
    /// Unlike the per-site listing this is not narrowed to the pages the caller may read: a rule acts on a tag whether or not the person writing it can see the pages carrying it, so a filtered list would hide tags the rule still matches.
    ///
    /// **Required Permissions:** `read:groups` or `manage:groups` or `manage:system`
    ///
    /// @param limit Optional, may be null.
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<GetTagsResponseItem>> getTags(
            Long limit,
            ResponseHandler<List<GetTagsResponseItem>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/tags")
                        .query("limit", limit),
                new TypeReference<>() {
                }, handler);
    }

    /// Watch a page
    ///
    /// `PUT /_api/sites/{siteId}/pages/{pageId}/watch`
    ///
    /// Records that the caller wants to hear about changes to this page. Watching a page already watched changes nothing and still answers 200, so the button can be pressed twice without it meaning anything different.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<PutPagesWatchResponse> putPagesWatch(
            UUID siteId,
            UUID pageId,
            ResponseHandler<PutPagesWatchResponse> handler) {
        return client.call(ApiRequest.of("PUT", "/_api/sites/{siteId}/pages/{pageId}/watch")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// Stop watching a page
    ///
    /// `DELETE /_api/sites/{siteId}/pages/{pageId}/watch`
    ///
    /// Forgets that the caller wanted to hear about this page. A page that was not being watched answers the same way, since the outcome asked for — no longer watching it — already holds.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:write`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<DeletePagesWatchResponse> deletePagesWatch(
            UUID siteId,
            UUID pageId,
            ResponseHandler<DeletePagesWatchResponse> handler) {
        return client.call(ApiRequest.of("DELETE", "/_api/sites/{siteId}/pages/{pageId}/watch")
                        .path("siteId", siteId)
                        .path("pageId", pageId),
                new TypeReference<>() {
                }, handler);
    }

    /// List the pages the caller is watching
    ///
    /// `GET /_api/sites/{siteId}/watching`
    ///
    /// The watch list of the caller on this site, most recently watched first. Titles and paths come from the pages themselves, so a page that has been renamed or moved is listed where it is now. A page the caller may no longer read, or may not see while it is not live, is left out.
    ///
    /// **No fixed permission.** What this returns, and what it acts on, is limited to what the caller is entitled to — their session, their groups' page rules, or their own account. A request that is entitled to nothing gets an empty answer or a refusal rather than an error about permissions.
    ///
    /// **Personal access token scope:** `profile:read`
    ///
    /// @param handler handler for this request, may be null
    public CompletableFuture<List<WatchedPage>> getWatching(
            UUID siteId,
            ResponseHandler<List<WatchedPage>> handler) {
        return client.call(ApiRequest.of("GET", "/_api/sites/{siteId}/watching")
                        .path("siteId", siteId),
                new TypeReference<>() {
                }, handler);
    }

    /// @param locale The site's primary locale when absent.
    /// @param tag Only posts carrying this tag.
    /// @param year Only posts published in this year.
    /// @param month Only posts published in this month of `year`. Ignored without it.
    /// @param page Which page of the listing to answer with. Clamped to the last one that exists.
    public record GetBlogsPostsOptions(
            String locale,
            String tag,
            Long year,
            Long month,
            Long page
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String locale;
            private String tag;
            private Long year;
            private Long month;
            private Long page;

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder tag(String tag) {
                this.tag = tag;
                return this;
            }

            public Builder year(Long year) {
                this.year = year;
                return this;
            }

            public Builder month(Long month) {
                this.month = month;
                return this;
            }

            public Builder page(Long page) {
                this.page = page;
                return this;
            }

            public GetBlogsPostsOptions build() {
                return new GetBlogsPostsOptions(locale, tag, year, month, page);
            }
        }
    }

    /// The posts, and what the sidebar should offer
    ///
    /// @param total How many posts match, ignoring which page was asked for.
    /// @param truncated Whether the blog holds more posts than one request will read, and the listing is therefore a prefix of it.
    public record GetBlogsPostsResponse(
            List<PostsItem> posts,
            Long total,
            Long page,
            Long pageCount,
            Facets facets,
            Boolean truncated
    ) {

        /// @param publishedAt The post's publication date: its scheduled start, or when it was created.
        public record PostsItem(
                UUID id,
                String path,
                String title,
                String description,
                String icon,
                List<String> tags,
                OffsetDateTime publishedAt,
                OffsetDateTime updatedAt,
                UUID authorId,
                String authorName
        ) {
        }

        public record Facets(
                List<TagsItem> tags,
                List<ArchiveItem> archive
        ) {

            public record TagsItem(
                    String tag,
                    Long count
            ) {
            }

            public record ArchiveItem(
                    Long year,
                    Long month,
                    Long count
            ) {
            }
        }
    }

    /// @param locale The site's primary locale when absent.
    /// @param q Words to search the ideas for. A password-protected idea is matched on its title and description only.
    /// @param status Comma-separated statuses, or `all`. The default for the sort when absent.
    /// @param category One category tag, or `none` for ideas filed under none of them.
    /// @param page Which page of the listing to answer with. Clamped to the last one that exists.
    public record GetFeedbackIdeasOptions(
            String locale,
            String q,
            FeedbackSort sort,
            String status,
            String category,
            Long page
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String locale;
            private String q;
            private FeedbackSort sort;
            private String status;
            private String category;
            private Long page;

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder q(String q) {
                this.q = q;
                return this;
            }

            public Builder sort(FeedbackSort sort) {
                this.sort = sort;
                return this;
            }

            public Builder status(String status) {
                this.status = status;
                return this;
            }

            public Builder category(String category) {
                this.category = category;
                return this;
            }

            public Builder page(Long page) {
                this.page = page;
                return this;
            }

            public GetFeedbackIdeasOptions build() {
                return new GetFeedbackIdeasOptions(locale, q, sort, status, category, page);
            }
        }
    }

    /// The ideas, and what the sidebar should offer
    ///
    /// @param total How many ideas match, ignoring which page was asked for.
    /// @param statuses The statuses the listing was narrowed to.
    public record GetFeedbackIdeasResponse(
            List<FeedbackIdea> ideas,
            Long total,
            Long page,
            Long pageCount,
            FeedbackSort sort,
            List<FeedbackStatus> statuses,
            Facets facets
    ) {

        public record Facets(
                List<StatusesItem> statuses,
                List<CategoriesItem> categories,
                Long uncategorized
        ) {

            public record StatusesItem(
                    FeedbackStatus status,
                    Long count
            ) {
            }

            public record CategoriesItem(
                    String tag,
                    String label,
                    Long count
            ) {
            }
        }
    }

    /// @param path Required. The board's own path.
    /// @param title Required.
    /// @param content Required. The description, as basic markdown.
    /// @param render Required. The HTML the browser rendered `content` to. Only what the prose markdown produces is kept (paragraphs, emphasis, code, quotes, lists and links); everything else is stripped, blocks and images included, regardless of what the submitter holds.
    /// @param categories Category tags, each one of the board’s own. Must be empty on a board that does not let submitters pick categories, unless the caller holds `review:pages` or `manage:pages` on it.
    public record PostFeedbackIdeasRequest(
            String path,
            String locale,
            String title,
            String content,
            String render,
            List<String> categories
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String path;
            private String locale;
            private String title;
            private String content;
            private String render;
            private List<String> categories;

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public Builder categories(List<String> categories) {
                this.categories = categories;
                return this;
            }

            public PostFeedbackIdeasRequest build() {
                return new PostFeedbackIdeasRequest(path, locale, title, content, render, categories);
            }
        }
    }

    /// The idea was created
    public record PostFeedbackIdeasResponse(
            UUID id,
            String path
    ) {
    }

    /// The ideas most like it
    public record GetFeedbackSimilarResponse(
            List<FeedbackIdea> ideas
    ) {
    }

    /// The idea as the form edits it
    public record GetFeedbackIdeasByPageIdResponse(
            UUID id,
            String title,
            String content,
            List<String> categories
    ) {
    }

    /// @param content The description, as basic markdown.
    /// @param render The HTML the browser rendered `content` to. Only what the prose markdown produces is kept (paragraphs, emphasis, code, quotes, lists and links); everything else is stripped, blocks and images included, regardless of what the submitter holds.
    /// @param categories Category tags, each one of the board’s own. Must be empty on a board that does not let submitters pick categories, unless the caller holds `review:pages` or `manage:pages` on it.
    public record PatchFeedbackIdeasByPageIdRequest(
            String title,
            String content,
            String render,
            List<String> categories
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String title;
            private String content;
            private String render;
            private List<String> categories;

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public Builder categories(List<String> categories) {
                this.categories = categories;
                return this;
            }

            public PatchFeedbackIdeasByPageIdRequest build() {
                return new PatchFeedbackIdeasByPageIdRequest(title, content, render, categories);
            }
        }
    }

    /// The idea was updated
    public record PatchFeedbackIdeasByPageIdResponse(
            UUID id,
            String path
    ) {
    }

    /// @param status Required.
    /// @param comment Markdown, as a comment is written. Empty or absent for none.
    public record PutFeedbackIdeasStatusRequest(
            FeedbackStatus status,
            String comment
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private FeedbackStatus status;
            private String comment;

            public Builder status(FeedbackStatus status) {
                this.status = status;
                return this;
            }

            public Builder comment(String comment) {
                this.comment = comment;
                return this;
            }

            public PutFeedbackIdeasStatusRequest build() {
                return new PutFeedbackIdeasStatusRequest(status, comment);
            }
        }
    }

    /// Where the idea stands now
    ///
    /// @param comment The comment that was posted with the change, if one was.
    public record PutFeedbackIdeasStatusResponse(
            FeedbackIdeaStatus status,
            CommentValue comment
    ) {

        /// @param parentId The comment this one answers, or null for one that starts a thread. Replies are one level deep: answering a reply attaches the answer to that reply’s own parent.
        /// @param content Markdown source, as it was typed. There is no stored HTML — a comment is rendered in the reader’s browser with raw HTML disabled.
        /// @param updatedAt Later than `createdAt` for a comment that has been edited.
        /// @param authorId Null for a guest, and null again once the account behind it is deleted.
        /// @param authorHandle The handle this author is mentioned by, or null if they have not set one.
        /// @param isDeleted Whether this is the placeholder a deleted comment leaves for its replies. It carries nothing of what was deleted: empty content, no author, no annotations.
        /// @param annotations The passages of the article this comment is about, in the order they were picked. Only a comment that starts a thread has any.
        /// @param statusChange The status change this comment was posted with, on a feedback board’s idea — the comment explaining why an idea moved. Null for every other comment.
        public record CommentValue(
                UUID id,
                UUID parentId,
                String content,
                OffsetDateTime createdAt,
                OffsetDateTime updatedAt,
                UUID authorId,
                String authorName,
                Boolean authorHasAvatar,
                String authorHandle,
                Boolean isGuest,
                Boolean isDeleted,
                List<CommentAnnotation> annotations,
                StatusChange statusChange
        ) {

            /// The status change this comment was posted with, on a feedback board’s idea — the comment explaining why an idea moved. Null for every other comment.
            public record StatusChange(
                    FeedbackStatus from,
                    FeedbackStatus to
            ) {
            }
        }
    }

    /// @param updatedAt RFC 3339 Date Time
    /// @param isNew Whether this is the page first appearing rather than a later edit of it.
    /// @param url Where the page is, as a path on its own site — carrying a locale prefix only where that site's settings put one there.
    /// @param hostname The host that site answers on, for linking to a page on a site other than the one being browsed. Null for the catch-all site.
    /// @param authorName Who wrote the version that stands. Null once that account is gone.
    public record GetPagesRecentResponseItem(
            UUID id,
            UUID siteId,
            String locale,
            String path,
            String title,
            OffsetDateTime updatedAt,
            Boolean isNew,
            String url,
            String hostname,
            String authorName
    ) {
    }

    /// @param createdAt RFC 3339 Date Time
    /// @param url Where the page is, as a path on its own site — carrying a locale prefix only where that site's settings put one there.
    /// @param hostname The host that site answers on, for linking to a page on a site other than the one being browsed. Null for the catch-all site.
    /// @param creatorName Who created the page. Null once that account is gone.
    public record GetPagesNewestResponseItem(
            UUID id,
            UUID siteId,
            String locale,
            String path,
            String title,
            OffsetDateTime createdAt,
            String url,
            String hostname,
            String creatorName
    ) {
    }

    /// @param path Required. Where the page lives, without a leading slash. Lowercased when stored, with spaces and underscores turned into hyphens.
    /// @param title Required.
    /// @param iconColor The color the icon is drawn in, by Tailwind palette name. Empty draws it in the site’s primary color.
    /// @param locale The site's primary locale when absent.
    /// @param editor Required. Which editor authored the content, e.g. `markdown`. `redirect` is a page with no body at all: it sends its reader elsewhere, is never searchable, and its content is the JSON below rather than a document.
    /// @param content Required. The source, in whatever the editor writes. For a `redirect` page, `{ "kind": "page" | "url", "target": string, "showInterstitial": boolean }` — a page target is a rooted path within this wiki, a URL target a complete http(s) address.
    /// @param render The HTML the editor produced. Sanitized against the author's permissions before it is stored, and the table of contents and search text are derived from the result — so what comes back may differ from what was sent.
    /// @param publishStartDate Empty or null when there is no date.
    /// @param publishEndDate Empty or null when there is no date.
    /// @param isTemplate Offer the page as a template. Ignored unless the author holds `manage:pages` on the page: the page is saved, and the flag stays as it was (a new page is not a template).
    /// @param localeRelations This page's counterparts in other locales — the same page in another language, which is what the locale selector sends a reader to. The list states the WHOLE set rather than adding to it: a locale left out has no counterpart, and a page that was in the set and is not listed leaves it. Leave the field out to keep the set as it is. Naming a page that already belongs to a set joins that set, bringing its other members along. It is refused with a 409 when that set already holds a page for a locale this list speaks for — including this page's own locale, which is the case of a page that is already another page's translation. A page the caller may not see — outside `read:pages` for them, or not live and not theirs to edit — is answered as no page when named, and when it is already a member of the set and left out of the list, it stays in the set: nobody can mean to remove a page they were never shown.
    /// @param tags Changing these requires the `write:tags` permission, on the page as it stands and as the tags leave it. Sending the tags the page already carries asks nothing, which is what lets somebody without it save a tagged page. A tag may only contain letters and numbers (in any script), spaces, hyphens, underscores and dots, with no surrounding whitespace. A tag the page already carries is not checked, so a page tagged before this rule existed can still be saved.
    /// @param allowGlossaryLinks Whether glossary terms are linked where they occur in this page’s text. On unless turned off; the site-wide switch is `features.glossaryAutoLink`.
    /// @param scriptJsLoad Requires the `write:scripts` permission. Ignored without it.
    /// @param scriptJsUnload Requires the `write:scripts` permission. Ignored without it.
    /// @param scriptCss Requires the `write:styles` permission. Ignored without it.
    /// @param reasonForChange Why this save is being made, as the editor's reason-for-change prompt collected it. Not stored on the page: it is recorded on the history version this save produces.
    public record PostPagesRequest(
            String path,
            String title,
            String description,
            String icon,
            IconColor iconColor,
            String alias,
            String locale,
            String editor,
            String content,
            String render,
            PublishState publishState,
            String publishStartDate,
            String publishEndDate,
            Boolean isBrowsable,
            Boolean isSearchable,
            Boolean isTemplate,
            String password,
            List<Map<String, Object>> relations,
            List<LocaleRelationsItem> localeRelations,
            List<String> tags,
            Boolean allowBacklinks,
            Boolean allowComments,
            Boolean allowContributions,
            Boolean allowGlossaryLinks,
            Boolean allowRatings,
            Boolean showLastEditedBy,
            Boolean showSidebar,
            Boolean showTags,
            Boolean showToc,
            TocDepth tocDepth,
            String scriptJsLoad,
            String scriptJsUnload,
            String scriptCss,
            String reasonForChange
    ) {

        /// The color the icon is drawn in, by Tailwind palette name. Empty draws it in the site’s primary color.
        public enum IconColor {
            EMPTY(""),
            RED("red"),
            ORANGE("orange"),
            AMBER("amber"),
            YELLOW("yellow"),
            LIME("lime"),
            GREEN("green"),
            EMERALD("emerald"),
            TEAL("teal"),
            CYAN("cyan"),
            SKY("sky"),
            BLUE("blue"),
            INDIGO("indigo"),
            VIOLET("violet"),
            PURPLE("purple"),
            FUCHSIA("fuchsia"),
            PINK("pink"),
            ROSE("rose"),
            SLATE("slate"),
            GRAY("gray");

            private final String value;

            IconColor(String value) {
                this.value = value;
            }

            @JsonValue
            public String value() {
                return value;
            }

            @Override
            public String toString() {
                return value;
            }
        }

        public enum PublishState {
            DRAFT("draft"),
            PUBLISHED("published"),
            SCHEDULED("scheduled");

            private final String value;

            PublishState(String value) {
                this.value = value;
            }

            @JsonValue
            public String value() {
                return value;
            }

            @Override
            public String toString() {
                return value;
            }
        }

        /// @param locale Required. The locale this counterpart is written in.
        /// @param path Required. Path of the page in that locale, without a leading slash.
        public record LocaleRelationsItem(
                String locale,
                String path
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private String locale;
                private String path;

                public Builder locale(String locale) {
                    this.locale = locale;
                    return this;
                }

                public Builder path(String path) {
                    this.path = path;
                    return this;
                }

                public LocaleRelationsItem build() {
                    return new LocaleRelationsItem(locale, path);
                }
            }
        }

        public record TocDepth(
                Long min,
                Long max
        ) {

            public static Builder builder() {
                return new Builder();
            }

            public static final class Builder {

                private Long min;
                private Long max;

                public Builder min(Long min) {
                    this.min = min;
                    return this;
                }

                public Builder max(Long max) {
                    this.max = max;
                    return this;
                }

                public TocDepth build() {
                    return new TocDepth(min, max);
                }
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String path;
            private String title;
            private String description;
            private String icon;
            private IconColor iconColor;
            private String alias;
            private String locale;
            private String editor;
            private String content;
            private String render;
            private PublishState publishState;
            private String publishStartDate;
            private String publishEndDate;
            private Boolean isBrowsable;
            private Boolean isSearchable;
            private Boolean isTemplate;
            private String password;
            private List<Map<String, Object>> relations;
            private List<LocaleRelationsItem> localeRelations;
            private List<String> tags;
            private Boolean allowBacklinks;
            private Boolean allowComments;
            private Boolean allowContributions;
            private Boolean allowGlossaryLinks;
            private Boolean allowRatings;
            private Boolean showLastEditedBy;
            private Boolean showSidebar;
            private Boolean showTags;
            private Boolean showToc;
            private TocDepth tocDepth;
            private String scriptJsLoad;
            private String scriptJsUnload;
            private String scriptCss;
            private String reasonForChange;

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public Builder description(String description) {
                this.description = description;
                return this;
            }

            public Builder icon(String icon) {
                this.icon = icon;
                return this;
            }

            public Builder iconColor(IconColor iconColor) {
                this.iconColor = iconColor;
                return this;
            }

            public Builder alias(String alias) {
                this.alias = alias;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder editor(String editor) {
                this.editor = editor;
                return this;
            }

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public Builder publishState(PublishState publishState) {
                this.publishState = publishState;
                return this;
            }

            public Builder publishStartDate(String publishStartDate) {
                this.publishStartDate = publishStartDate;
                return this;
            }

            public Builder publishEndDate(String publishEndDate) {
                this.publishEndDate = publishEndDate;
                return this;
            }

            public Builder isBrowsable(Boolean isBrowsable) {
                this.isBrowsable = isBrowsable;
                return this;
            }

            public Builder isSearchable(Boolean isSearchable) {
                this.isSearchable = isSearchable;
                return this;
            }

            public Builder isTemplate(Boolean isTemplate) {
                this.isTemplate = isTemplate;
                return this;
            }

            public Builder password(String password) {
                this.password = password;
                return this;
            }

            public Builder relations(List<Map<String, Object>> relations) {
                this.relations = relations;
                return this;
            }

            public Builder localeRelations(List<LocaleRelationsItem> localeRelations) {
                this.localeRelations = localeRelations;
                return this;
            }

            public Builder tags(List<String> tags) {
                this.tags = tags;
                return this;
            }

            public Builder allowBacklinks(Boolean allowBacklinks) {
                this.allowBacklinks = allowBacklinks;
                return this;
            }

            public Builder allowComments(Boolean allowComments) {
                this.allowComments = allowComments;
                return this;
            }

            public Builder allowContributions(Boolean allowContributions) {
                this.allowContributions = allowContributions;
                return this;
            }

            public Builder allowGlossaryLinks(Boolean allowGlossaryLinks) {
                this.allowGlossaryLinks = allowGlossaryLinks;
                return this;
            }

            public Builder allowRatings(Boolean allowRatings) {
                this.allowRatings = allowRatings;
                return this;
            }

            public Builder showLastEditedBy(Boolean showLastEditedBy) {
                this.showLastEditedBy = showLastEditedBy;
                return this;
            }

            public Builder showSidebar(Boolean showSidebar) {
                this.showSidebar = showSidebar;
                return this;
            }

            public Builder showTags(Boolean showTags) {
                this.showTags = showTags;
                return this;
            }

            public Builder showToc(Boolean showToc) {
                this.showToc = showToc;
                return this;
            }

            public Builder tocDepth(TocDepth tocDepth) {
                this.tocDepth = tocDepth;
                return this;
            }

            public Builder scriptJsLoad(String scriptJsLoad) {
                this.scriptJsLoad = scriptJsLoad;
                return this;
            }

            public Builder scriptJsUnload(String scriptJsUnload) {
                this.scriptJsUnload = scriptJsUnload;
                return this;
            }

            public Builder scriptCss(String scriptCss) {
                this.scriptCss = scriptCss;
                return this;
            }

            public Builder reasonForChange(String reasonForChange) {
                this.reasonForChange = reasonForChange;
                return this;
            }

            public PostPagesRequest build() {
                return new PostPagesRequest(path, title, description, icon, iconColor, alias, locale, editor, content, render, publishState, publishStartDate, publishEndDate, isBrowsable, isSearchable, isTemplate, password, relations, localeRelations, tags, allowBacklinks, allowComments, allowContributions, allowGlossaryLinks, allowRatings, showLastEditedBy, showSidebar, showTags, showToc, tocDepth, scriptJsLoad, scriptJsUnload, scriptCss, reasonForChange);
            }
        }
    }

    /// Page created successfully
    public record PostPagesResponse(
            Boolean ok,
            String message,
            Page page
    ) {
    }

    /// @param query Free text. Understands quoted phrases, `or` and `-exclusions`.
    /// @param path Only pages whose path starts with this.
    /// @param locales Comma-separated locale codes. Every locale when absent.
    /// @param tags Comma-separated tags to match against a page's own, as `tagsMatch` says.
    /// @param tagsMatch Whether a page must carry `all` of the tags given (the default) or `any` one of them.
    /// @param creatorId Only pages this user created.
    /// @param authorId Only pages this user edited last.
    public record GetPagesSearchOptions(
            String query,
            String path,
            String locales,
            String tags,
            TagsMatch tagsMatch,
            String editor,
            PublishState publishState,
            UUID creatorId,
            UUID authorId,
            OrderBy orderBy,
            OrderByDirection orderByDirection,
            Long offset,
            Long limit
    ) {

        /// Whether a page must carry `all` of the tags given (the default) or `any` one of them.
        public enum TagsMatch {
            ALL("all"),
            ANY("any");

            private final String value;

            TagsMatch(String value) {
                this.value = value;
            }

            @JsonValue
            public String value() {
                return value;
            }

            @Override
            public String toString() {
                return value;
            }
        }

        public enum PublishState {
            DRAFT("draft"),
            PUBLISHED("published"),
            SCHEDULED("scheduled");

            private final String value;

            PublishState(String value) {
                this.value = value;
            }

            @JsonValue
            public String value() {
                return value;
            }

            @Override
            public String toString() {
                return value;
            }
        }

        public enum OrderBy {
            RELEVANCY("relevancy"),
            ID("id"),
            PATH("path"),
            TITLE("title"),
            CREATED_AT("createdAt"),
            UPDATED_AT("updatedAt");

            private final String value;

            OrderBy(String value) {
                this.value = value;
            }

            @JsonValue
            public String value() {
                return value;
            }

            @Override
            public String toString() {
                return value;
            }
        }

        public enum OrderByDirection {
            ASC("asc"),
            DESC("desc");

            private final String value;

            OrderByDirection(String value) {
                this.value = value;
            }

            @JsonValue
            public String value() {
                return value;
            }

            @Override
            public String toString() {
                return value;
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String query;
            private String path;
            private String locales;
            private String tags;
            private TagsMatch tagsMatch;
            private String editor;
            private PublishState publishState;
            private UUID creatorId;
            private UUID authorId;
            private OrderBy orderBy;
            private OrderByDirection orderByDirection;
            private Long offset;
            private Long limit;

            public Builder query(String query) {
                this.query = query;
                return this;
            }

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder locales(String locales) {
                this.locales = locales;
                return this;
            }

            public Builder tags(String tags) {
                this.tags = tags;
                return this;
            }

            public Builder tagsMatch(TagsMatch tagsMatch) {
                this.tagsMatch = tagsMatch;
                return this;
            }

            public Builder editor(String editor) {
                this.editor = editor;
                return this;
            }

            public Builder publishState(PublishState publishState) {
                this.publishState = publishState;
                return this;
            }

            public Builder creatorId(UUID creatorId) {
                this.creatorId = creatorId;
                return this;
            }

            public Builder authorId(UUID authorId) {
                this.authorId = authorId;
                return this;
            }

            public Builder orderBy(OrderBy orderBy) {
                this.orderBy = orderBy;
                return this;
            }

            public Builder orderByDirection(OrderByDirection orderByDirection) {
                this.orderByDirection = orderByDirection;
                return this;
            }

            public Builder offset(Long offset) {
                this.offset = offset;
                return this;
            }

            public Builder limit(Long limit) {
                this.limit = limit;
                return this;
            }

            public GetPagesSearchOptions build() {
                return new GetPagesSearchOptions(query, path, locales, tags, tagsMatch, editor, publishState, creatorId, authorId, orderBy, orderByDirection, offset, limit);
            }
        }
    }

    /// Matching pages, plus how many there are in total
    ///
    /// @param totalHits How many pages match, ignoring `limit` and `offset`.
    public record GetPagesSearchResponse(
            List<ResultsItem> results,
            Long totalHits
    ) {

        /// @param iconColor The color the icon is drawn in, by Tailwind palette name. Empty for the site's primary color.
        /// @param highlight Excerpt with matched terms in `<b>`, everything else escaped.
        public record ResultsItem(
                UUID id,
                String path,
                String locale,
                String title,
                String description,
                String icon,
                String iconColor,
                List<String> tags,
                OffsetDateTime createdAt,
                OffsetDateTime updatedAt,
                Double relevancy,
                String highlight
        ) {
        }
    }

    /// Suggested pages, best match first
    public record GetPagesSuggestResponse(
            List<ResultsItem> results
    ) {

        public record ResultsItem(
                UUID id,
                String path,
                String locale,
                String title,
                String description,
                String icon
        ) {
        }
    }

    /// The templates, title order
    public record GetPagesTemplatesResponse(
            List<TemplatesItem> templates
    ) {

        public record TemplatesItem(
                UUID id,
                String path,
                String locale,
                String title,
                String description,
                String icon,
                String iconColor,
                String editor,
                OffsetDateTime updatedAt
        ) {
        }
    }

    /// Suggested pages, shallowest first
    public record GetPagesSuggestPathResponse(
            List<ResultsItem> results
    ) {

        public record ResultsItem(
                UUID id,
                String path,
                String locale,
                String title,
                String icon
        ) {
        }
    }

    /// The page, and the rest of its translation set
    ///
    /// @param relations Every other page of the set. Empty when the page is in none.
    public record GetPagesLocaleRelationsResponse(
            PageLocaleRelation page,
            List<PageLocaleRelation> relations
    ) {
    }

    /// @param withContent Include the source. Withheld from a requester who may neither read the source nor write the page here.
    /// @param path Slash-separated path being asked for. Decides between 403 and 404 for a page the requester may not read.
    public record GetPagesByPageIdOrHashOptions(
            Boolean withContent,
            String locale,
            String path
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean withContent;
            private String locale;
            private String path;

            public Builder withContent(Boolean withContent) {
                this.withContent = withContent;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public GetPagesByPageIdOrHashOptions build() {
                return new GetPagesByPageIdOrHashOptions(withContent, locale, path);
            }
        }
    }

    /// @param password Required.
    public record PostPagesUnlockRequest(
            String password
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String password;

            public Builder password(String password) {
                this.password = password;
                return this;
            }

            public PostPagesUnlockRequest build() {
                return new PostPagesUnlockRequest(password);
            }
        }
    }

    /// Page updated successfully
    public record PatchPagesByPageIdResponse(
            Boolean ok,
            String message,
            Page page
    ) {
    }

    /// @param editor Required. The editor to open this page with from now on.
    /// @param content The source, rewritten for the new editor.
    /// @param render The HTML that source renders to.
    public record PutPagesEditorRequest(
            String editor,
            String content,
            String render,
            String reasonForChange
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String editor;
            private String content;
            private String render;
            private String reasonForChange;

            public Builder editor(String editor) {
                this.editor = editor;
                return this;
            }

            public Builder content(String content) {
                this.content = content;
                return this;
            }

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public Builder reasonForChange(String reasonForChange) {
                this.reasonForChange = reasonForChange;
                return this;
            }

            public PutPagesEditorRequest build() {
                return new PutPagesEditorRequest(editor, content, render, reasonForChange);
            }
        }
    }

    /// Page converted successfully
    public record PutPagesEditorResponse(
            Boolean ok,
            String message,
            Page page
    ) {
    }

    /// @param path Required.
    /// @param locale The locale to move it to. Stays in its own when absent.
    /// @param updateLinks Rewrite the links of every page pointing at the old address so they point at the new one.
    public record PutPagesPathRequest(
            String path,
            String locale,
            String title,
            Boolean updateLinks
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String path;
            private String locale;
            private String title;
            private Boolean updateLinks;

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public Builder updateLinks(Boolean updateLinks) {
                this.updateLinks = updateLinks;
                return this;
            }

            public PutPagesPathRequest build() {
                return new PutPagesPathRequest(path, locale, title, updateLinks);
            }
        }
    }

    /// Page moved successfully
    ///
    /// @param relinked Present when `updateLinks` was asked for and the page changed address.
    public record PutPagesPathResponse(
            Boolean ok,
            String message,
            Page page,
            Relinked relinked
    ) {

        /// Present when `updateLinks` was asked for and the page changed address.
        ///
        /// @param updated How many linking pages were edited.
        /// @param skippedCount How many linking pages were left as they were, including any the caller may not read.
        /// @param skipped The skipped pages the caller may read. `forbidden`: the caller may not edit it. `locked`: it is locked against edits. `notInSource`: the link could not be found in its source. `failed`: the save was refused.
        /// @param glossary The glossary terms documented by the page. `updated`: now pointing at its new path. `cleared`: their documentation page was removed, because the page moved to another locale and a term may only be documented in its own.
        public record Relinked(
                Long updated,
                Long skippedCount,
                List<SkippedItem> skipped,
                Glossary glossary
        ) {

            public record SkippedItem(
                    UUID id,
                    String locale,
                    String path,
                    String title,
                    Reason reason
            ) {

                public enum Reason {
                    FORBIDDEN("forbidden"),
                    LOCKED("locked"),
                    NOT_IN_SOURCE("notInSource"),
                    FAILED("failed");

                    private final String value;

                    Reason(String value) {
                        this.value = value;
                    }

                    @JsonValue
                    public String value() {
                        return value;
                    }

                    @Override
                    public String toString() {
                        return value;
                    }
                }
            }

            /// The glossary terms documented by the page. `updated`: now pointing at its new path. `cleared`: their documentation page was removed, because the page moved to another locale and a term may only be documented in its own.
            public record Glossary(
                    Long updated,
                    Long cleared
            ) {
            }
        }
    }

    /// Page queued for rendering
    public record PostPagesRenderResponse(
            Boolean ok,
            String message
    ) {
    }

    /// @param isEditLocked Required.
    public record PutPagesEditLockRequest(
            Boolean isEditLocked
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Boolean isEditLocked;

            public Builder isEditLocked(Boolean isEditLocked) {
                this.isEditLocked = isEditLocked;
                return this;
            }

            public PutPagesEditLockRequest build() {
                return new PutPagesEditLockRequest(isEditLocked);
            }
        }
    }

    /// The lock as it now stands
    public record PutPagesEditLockResponse(
            Boolean ok,
            Boolean isEditLocked
    ) {
    }

    /// @param versionId The version recording the deletion.
    /// @param path Where the page was when it was deleted.
    /// @param icon An Iconify reference. Empty when the page had none of its own.
    /// @param isFeedbackIdea Whether the page was deleted from the folder of a feedback board that still stands.
    /// @param deletedAt RFC 3339 Date Time
    /// @param deletedBy Who deleted it. Null id and empty name once that account is deleted.
    public record GetPagesDeletedResponseItem(
            UUID versionId,
            UUID pageId,
            String locale,
            String path,
            String title,
            String icon,
            String editor,
            Boolean isFeedbackIdea,
            OffsetDateTime deletedAt,
            DeletedBy deletedBy
    ) {

        /// Who deleted it. Null id and empty name once that account is deleted.
        public record DeletedBy(
                UUID id,
                String name
        ) {
        }
    }

    /// @param versionId Required. The deletion being undone, as the recycle bin listed it.
    /// @param render The HTML produced from the snapshot's source.
    /// @param path Where to restore it, when not back where it was.
    /// @param locale The locale to restore it into, when not the one it was in.
    /// @param title A new title, when not the one it had.
    public record PostPagesRestoreRequest(
            UUID versionId,
            String render,
            String path,
            String locale,
            String title
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private UUID versionId;
            private String render;
            private String path;
            private String locale;
            private String title;

            public Builder versionId(UUID versionId) {
                this.versionId = versionId;
                return this;
            }

            public Builder render(String render) {
                this.render = render;
                return this;
            }

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public Builder title(String title) {
                this.title = title;
                return this;
            }

            public PostPagesRestoreRequest build() {
                return new PostPagesRestoreRequest(versionId, render, path, locale, title);
            }
        }
    }

    /// Page restored successfully
    public record PostPagesRestoreResponse(
            Boolean ok,
            String message,
            Page page
    ) {
    }

    /// The page the alias points at
    public record GetPagesAliasByAliasResponse(
            UUID id,
            String path,
            String locale
    ) {
    }

    /// The page with this id
    public record GetPagesIdByPageIdResponse(
            UUID id,
            String path,
            String locale
    ) {
    }

    /// @param icon The page's own icon as an Iconify reference, or empty where it has none.
    /// @param url Where that page is, as a path on this site.
    /// @param href The link as that page writes it, which is what a repair would edit.
    /// @param kind How the link addresses this page: by path, by alias or by id.
    public record GetPagesBacklinksResponseItem(
            UUID id,
            UUID siteId,
            String locale,
            String path,
            String title,
            String description,
            String icon,
            String url,
            String href,
            String kind
    ) {
    }

    public record GetPagesLinksResponseItem(
            String href,
            String kind,
            UUID targetSiteId,
            String targetLocale,
            String targetPath,
            UUID targetId,
            String targetTitle,
            Boolean exists
    ) {
    }

    /// @param icon The page's own icon as an Iconify reference, or empty where it has none.
    /// @param url Where the page is, as a path on this site.
    public record GetPagesBrokenLinksResponseItem(
            UUID id,
            String locale,
            String path,
            String title,
            String icon,
            String editor,
            String url,
            List<LinksItem> links
    ) {

        /// @param href The link as the page writes it, which is what a repair edits.
        /// @param kind How the link addresses its target: by path, by alias or by id.
        public record LinksItem(
                String href,
                String kind,
                UUID targetSiteId,
                String targetLocale,
                String targetPath
        ) {
        }
    }

    /// @param path Required.
    /// @param locale The locale the path is in. Rules are granted per locale, so a path answers differently in each. The site's primary one when absent.
    public record PostPagesUserPermissionsRequest(
            String path,
            String locale
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private String path;
            private String locale;

            public Builder path(String path) {
                this.path = path;
                return this;
            }

            public Builder locale(String locale) {
                this.locale = locale;
                return this;
            }

            public PostPagesUserPermissionsRequest build() {
                return new PostPagesUserPermissionsRequest(path, locale);
            }
        }
    }

    /// @param rules Required.
    public record PutPagesLifecycleRulesRequest(
            List<LifecycleRuleInput> rules
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private List<LifecycleRuleInput> rules;

            public Builder rules(List<LifecycleRuleInput> rules) {
                this.rules = rules;
                return this;
            }

            public PutPagesLifecycleRulesRequest build() {
                return new PutPagesLifecycleRulesRequest(rules);
            }
        }
    }

    /// The page's lifecycle rules as they now stand
    public record PutPagesLifecycleRulesResponse(
            Boolean ok,
            List<LifecycleRule> rules
    ) {
    }

    /// The page is marked reviewed
    public record PutPagesReviewedResponse(
            Boolean ok
    ) {
    }

    /// @param mode Required.
    /// @param ids The users or the groups, as `mode` says. Ignored for `creator`; empty means `creator`.
    public record PutPagesOwnershipRequest(
            Mode mode,
            List<UUID> ids
    ) {

        public enum Mode {
            CREATOR("creator"),
            USERS("users"),
            GROUPS("groups");

            private final String value;

            Mode(String value) {
                this.value = value;
            }

            @JsonValue
            public String value() {
                return value;
            }

            @Override
            public String toString() {
                return value;
            }
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Mode mode;
            private List<UUID> ids;

            public Builder mode(Mode mode) {
                this.mode = mode;
                return this;
            }

            public Builder ids(List<UUID> ids) {
                this.ids = ids;
                return this;
            }

            public PutPagesOwnershipRequest build() {
                return new PutPagesOwnershipRequest(mode, ids);
            }
        }
    }

    /// The page's owners as they now stand
    public record PutPagesOwnershipResponse(
            Boolean ok,
            PageOwnership ownership
    ) {
    }

    /// @param value Required.
    public record PutPagesRatingRequest(
            Long value
    ) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {

            private Long value;

            public Builder value(Long value) {
                this.value = value;
                return this;
            }

            public PutPagesRatingRequest build() {
                return new PutPagesRatingRequest(value);
            }
        }
    }

    /// How the page is rated now, and what the caller gave it
    ///
    /// @param value The caller’s own rating, 0 once withdrawn.
    public record PutPagesRatingResponse(
            Boolean ok,
            PageRatingSummary rating,
            Long value
    ) {
    }

    /// How the page is rated now, and what the caller gave it
    ///
    /// @param value The caller’s own rating, 0 once withdrawn.
    public record DeletePagesRatingResponse(
            Boolean ok,
            PageRatingSummary rating,
            Long value
    ) {
    }

    /// @param usageCount How many pages carry the tag.
    public record GetSitesBySiteIdTagsResponseItem(
            String tag,
            Long usageCount
    ) {
    }

    /// @param usageCount How many pages carry the tag, counted across every site.
    public record GetTagsResponseItem(
            String tag,
            Long usageCount
    ) {
    }

    /// The page is being watched
    public record PutPagesWatchResponse(
            Boolean ok,
            Boolean isWatching
    ) {
    }

    /// The page is no longer being watched
    public record DeletePagesWatchResponse(
            Boolean ok,
            Boolean isWatching
    ) {
    }
}
