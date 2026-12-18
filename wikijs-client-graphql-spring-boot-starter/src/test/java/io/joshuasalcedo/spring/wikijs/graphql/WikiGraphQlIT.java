package io.joshuasalcedo.spring.wikijs.graphql;

import io.joshuasalcedo.spring.wikijs.test.WikiJsTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;

/** With a real Wiki.js. */
@SpringBootTest(properties = "spring.graphql.schema.locations=classpath:nothing/")
@Import(WikiJsTestConfiguration.class)
class WikiGraphQlIT {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class Application {
    }

    @Autowired
    private ExecutionGraphQlService service;

    private ExecutionGraphQlServiceTester.Response run(String document) {
        return ExecutionGraphQlServiceTester.create(service).document(document).execute();
    }

    @Test
    void writesAndReadsAPage() {
        String site = run("{ wiki { id } }").path("wiki.id").entity(String.class).get();
        // Reading a path fails if there is an error anywhere in the answer.
        String page = run("""
                mutation { wikiPostPages(siteId: "%s", body: {path: "guides/graphql", title: "GraphQL",
                    editor: "markdown", content: "Hello", locale: "en", tags: ["api"]}) { page { id } } }
                """.formatted(site)).path("wikiPostPages.page.id").entity(String.class).get();
        run("""
                mutation { wikiPostPagesComments(siteId: "%s", pageId: "%s", body: {content: "Nice"}) { __typename } }
                """.formatted(site, page)).path("wikiPostPagesComments").hasValue();

        run("""
                { wiki {
                    title
                    page(path: "/guides/graphql") {
                        title content publishState createdAt viewer { __typename }
                        comments { total comments { content } } history { id action } backlinks { title } }
                    search(options: {path: "guides", tags: "api", tagsMatch: ANY, orderBy: UPDATED_AT}) {
                        totalHits results { title page { path } } }
                    tree(options: {parentPath: "guides"}) { title type }
                    tags { tag usageCount }
                    asset(assetId: "%s") { fileName }
                } }
                """.formatted(page))
                .path("wiki.page.title").entity(String.class).isEqualTo("GraphQL")
                .path("wiki.page.content").entity(String.class).isEqualTo("Hello")
                .path("wiki.page.publishState").entity(String.class).isEqualTo("PUBLISHED")
                .path("wiki.page.comments.comments[0].content").entity(String.class).isEqualTo("Nice")
                .path("wiki.page.history").hasValue()
                .path("wiki.search.totalHits").entity(Integer.class).isEqualTo(1)
                .path("wiki.search.results[0].page.path").entity(String.class).isEqualTo("guides/graphql")
                .path("wiki.tree[0].title").entity(String.class).isEqualTo("GraphQL")
                .path("wiki.tags[0].tag").entity(String.class).isEqualTo("api")
                .path("wiki.asset").valueIsNull();

        run("mutation { wikiDeletePagesByPageId(siteId: \"%s\", pageId: \"%s\") }".formatted(site, page))
                .path("wikiDeletePagesByPageId").entity(Boolean.class).isEqualTo(true);
        run("{ wiki { page(path: \"guides/graphql\") { title } } }").path("wiki.page").valueIsNull();
    }
}
