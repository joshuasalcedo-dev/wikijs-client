package io.joshuasalcedo.wikijs.spring;

import com.sun.net.httpserver.HttpServer;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.SystemFlags;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class WikiJsAutoConfigurationTest {

    private final List<String> authorizations = new CopyOnWriteArrayList<>();
    private HttpServer server;
    private ApplicationContextRunner runner;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = (exchange.getRequestURI().getPath().endsWith("/flags") ? "{\"sqlLog\":true}" : "[]")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(WikiJsAutoConfiguration.class))
                .withPropertyValues("wikijs.host=http://localhost:" + server.getAddress().getPort(),
                        "wikijs.token=secret");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void createsAWorkingApi() {
        runner.run(context -> {
            assertThat(context.getBean(WikiJsApi.class).sites().getSites(null).join()).isEmpty();
            assertThat(authorizations).containsExactly("Bearer secret");
        });
    }

    @Test
    void runsInSeveralContextsAtOnce() {
        runner.run(first -> runner.withPropertyValues("wikijs.token=other").run(second -> {
            assertThat(second).hasNotFailed();
            assertThat(second.getBean(WikiJsClient.class)).isNotSameAs(first.getBean(WikiJsClient.class));
        }));
    }

    @Test
    void registersHandlersForTheirType() {
        runner.withUserConfiguration(Handlers.class).run(context -> {
            WikiJsApi api = context.getBean(WikiJsApi.class);
            api.sites().getSites(null).join();
            api.system().getSystemFlags(null).join();
            context.getBean(WikiJsClient.class).close(); // Waits for the handlers.

            assertThat(context.getBean(Handlers.class).everything).hasSize(2);
            assertThat(context.getBean(Handlers.class).flags).hasSize(1);
            assertThat(context.getBean(FlagsComponent.class).flags).hasSize(1);
        });
    }

    @Test
    void explainsMissingSettings() {
        runner.withPropertyValues("wikijs.host=").run(context ->
                assertThat(context).getFailure().rootCause().hasMessageContaining("Set wikijs.host"));
    }

    @Test
    void canBeDisabled() {
        runner.withPropertyValues("wikijs.enabled=false", "wikijs.host=").run(context ->
                assertThat(context).hasNotFailed().doesNotHaveBean(WikiJsApi.class));
    }

    @Test
    void usesTheApplicationsOwnClient() {
        WikiJsClient own = WikiJsClient.create(new ClientConfiguration("https://wiki.example.com", "own"));
        runner.withBean(WikiJsClient.class, () -> own).run(context ->
                assertThat(context.getBean(WikiJsClient.class)).isSameAs(own));
    }

    @Test
    void keepsTheTokenOutOfToString() {
        runner.run(context -> assertThat(context.getBean(WikiJsProperties.class).toString()).doesNotContain("secret"));
    }

    @Configuration(proxyBeanMethods = false)
    static class Handlers {
        final List<Object> everything = new CopyOnWriteArrayList<>();
        final List<SystemFlags> flags = new CopyOnWriteArrayList<>();

        @Bean
        ResponseHandler<Object> everythingHandler() {
            return everything::add;
        }

        @Bean
        ResponseHandler<SystemFlags> flagsHandler() {
            return flags::add;
        }

        @Bean
        FlagsComponent flagsComponent(WikiJsApi api) {
            return new FlagsComponent();
        }
    }

    @Component
    static class FlagsComponent implements ResponseHandler<SystemFlags> {
        final List<SystemFlags> flags = new CopyOnWriteArrayList<>();

        @Override
        public void onResponse(SystemFlags response) {
            flags.add(response);
        }
    }
}
