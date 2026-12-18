package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.client.PageHash;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Finds sites and pages by their names, with the same answer everywhere if they are not there. */
record Lookup(WikiJsApi api) {

    /** Null if there is none. */
    Site findSite(String hostname) {
        // Strict, or a typing mistake would lead to the main site.
        return orNull(api.sites().getSitesBySiteIdorHostname(hostname, true, null));
    }

    Site site(String hostname) {
        Site site = findSite(hostname);
        if (site == null) {
            throw new CliException("There is no site " + hostname + ". \"wikijs site list\" shows yours");
        }
        return site;
    }

    /**
     * Null if there is none.
     *
     * @param locale the main language of the site if null
     */
    Page findPage(UUID site, String path, String locale) {
        return orNull(requestPage(site, path, locale));
    }

    /** For several at the same time. With the source, if the user may read it. */
    CompletableFuture<Page> requestPage(UUID site, String path, String locale) {
        return api.pages().getPagesByPageIdOrHash(site, PageHash.of(path),
                new PagesApi.GetPagesByPageIdOrHashOptions(true, locale, null), null);
    }

    static <T> T orNull(CompletableFuture<T> request) {
        try {
            return request.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                return null;
            }
            throw e;
        }
    }
}
