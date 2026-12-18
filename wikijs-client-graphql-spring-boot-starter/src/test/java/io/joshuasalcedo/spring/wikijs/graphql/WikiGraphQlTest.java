package io.joshuasalcedo.spring.wikijs.graphql;

import com.sun.net.httpserver.HttpServer;
import io.joshuasalcedo.wikijs.api.model.Page;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.graphql.autoconfigure.GraphQlAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/** In an application with a schema of its own, and a mock server as the wiki. */
@SpringBootTest(properties = {"spring.threads.virtual.enabled=true", "wikijs.token=secret"})
class WikiGraphQlTest {

    private static final String SITE = "00000000-0000-0000-0000-000000000001";
    private static final String PAGE = "00000000-0000-0000-0000-000000000002";
    private static final List<String> requests = new CopyOnWriteArrayList<>();
    private static HttpServer server;

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class Application {

        @Bean
        Greeting greeting() {
            return new Greeting();
        }

    }

    @Controller
    static class Greeting {

        @QueryMapping
        String hello() {
            return "hello";
        }

        @SchemaMapping(typeName = "WikiPage")
        boolean onVirtualThread(Page page) {
            return Thread.currentThread().isVirtual();
        }
    }

    @BeforeAll
    static void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            String request = exchange.getRequestURI().toString();
            requests.add(request);
            int status = request.contains("/pages/1867eaf483ceab") || !request.contains("/pages/") ? 200
                    : request.contains("/comments") ? 403 : request.contains("/backlinks") ? 401 : 404;
            byte[] body = (status != 200
                    ? "{\"ok\":false,\"error\":\"X\",\"statusCode\":" + status + ",\"message\":\"Not for you\"}"
                    : request.contains("/pages/") ? "{\"id\":\"" + PAGE + "\",\"path\":\"home\",\"title\":\"Home\"}"
                    : "{\"id\":\"" + SITE + "\",\"title\":\"Wiki\"}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("wikijs.host", () -> "http://localhost:" + server.getAddress().getPort());
    }

    @Autowired
    private ExecutionGraphQlService service;

    private ExecutionGraphQlServiceTester.Response query(String document) {
        return ExecutionGraphQlServiceTester.create(service).document(document).execute();
    }

    @Test
    void worksNextToTheSchemaOfTheApplication() {
        query("{ hello wiki { title page(path: \"/home\") { title onVirtualThread } } }")
                .path("hello").entity(String.class).isEqualTo("hello")
                .path("wiki.page.title").entity(String.class).isEqualTo("Home")
                .path("wiki.page.onVirtualThread").entity(Boolean.class).isEqualTo(true);
    }

    @Test
    void asksForTheSourceOnlyIfTheQueryDoes() {
        requests.clear();
        query("{ wiki { page(path: \"home\") { title } } }").path("wiki.page.title").hasValue();
        assertThat(requests).noneMatch(request -> request.contains("withContent"));
        query("{ wiki { page(path: \"home\") { content } } }").errors().verify();
        assertThat(requests).anyMatch(request -> request.contains("withContent=true"));
    }

    @Test
    void whatDoesNotExistIsNull() {
        query("{ wiki { page(path: \"nothing\") { title } } }").path("wiki.page").valueIsNull();
    }

    @Test
    void tellsWhatIsForbiddenButNotThatTheTokenIsBad() {
        query("{ wiki { page(path: \"home\") { title comments { comments { content } } backlinks { title } } } }")
                .errors().satisfy(errors -> assertThat(errors)
                        .extracting(error -> error.getErrorType() + ": " + error.getMessage())
                        .containsExactlyInAnyOrder(ErrorType.FORBIDDEN + ": Not for you",
                                ErrorType.INTERNAL_ERROR + ": The wiki is not available"))
                .path("wiki.page.title").entity(String.class).isEqualTo("Home");
    }

    @Test
    void refusesInputOfTheWrongForm() {
        requests.clear();
        query("{ wikiGetPages(siteId: \"x\") { title } }").errors().satisfy(errors -> assertThat(errors)
                .singleElement().satisfies(error -> {
                    assertThat(error.getErrorType()).isEqualTo(ErrorType.BAD_REQUEST);
                    assertThat(error.getMessage()).contains("siteId");
                }));
        assertThat(requests).isEmpty();
    }

    /** The schema of an application without queries has no Query to extend. */
    @Test
    void worksWithoutASchemaOfTheApplicationAndCanBeTurnedOff() {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        io.joshuasalcedo.spring.wikijs.WikiJsAutoConfiguration.class,
                        WikiGraphQlAutoConfiguration.class, GraphQlAutoConfiguration.class))
                .withPropertyValues("wikijs.host=localhost", "wikijs.token=secret",
                        "spring.graphql.schema.locations=classpath:nothing/");
        runner.run(context -> {
            var schema = context.getBean(GraphQlSource.class).schema();
            assertThat(schema.getQueryType().getFieldDefinitions().size()
                    + schema.getMutationType().getFieldDefinitions().size()).isEqualTo(326 + 1);
        });
        runner.withPropertyValues("wikijs.graphql.mutations=false").run(context -> {
            var schema = context.getBean(GraphQlSource.class).schema();
            assertThat(schema.getMutationType()).isNull();
            assertThat(schema.getQueryType().getFieldDefinition("wikiGetPagesSearch")).isNotNull();
        });
        runner.withPropertyValues("wikijs.graphql.enabled=false")
                .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(GraphQlSource.class));
    }
}
