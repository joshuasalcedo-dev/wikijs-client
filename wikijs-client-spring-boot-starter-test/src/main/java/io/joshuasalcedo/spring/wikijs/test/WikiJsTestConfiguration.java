package io.joshuasalcedo.spring.wikijs.test;

import io.joshuasalcedo.wikijs.test.TestWiki;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

/**
 * Starts a throwaway Wiki.js and points {@code wikijs.host} and {@code wikijs.token} at it. Add it to a test with
 * {@code @Import(WikiJsTestConfiguration.class)}. The token acts as a user; for the administration area, make a
 * client from {@link TestWiki#asAdministrator()}.
 */
@TestConfiguration(proxyBeanMethods = false)
public class WikiJsTestConfiguration {

    @Bean(destroyMethod = "stop")
    WikiJsContainer wikiJsContainer() {
        WikiJsContainer container = new WikiJsContainer();
        container.start();
        return container;
    }

    @Bean
    TestWiki testWiki(WikiJsContainer container) {
        return container.wiki();
    }

    @Bean
    DynamicPropertyRegistrar wikiJsTestProperties(TestWiki wiki) {
        return registry -> {
            registry.add("wikijs.host", wiki::url);
            registry.add("wikijs.token", wiki::userToken);
        };
    }
}
