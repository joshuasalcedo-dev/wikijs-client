package io.joshuasalcedo.spring.wikijs;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.ResponsePublisher;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.ResolvableType;
import org.springframework.util.Assert;

/**
 * Creates a {@link WikiJsClient} and a {@link WikiJsApi} from the {@code wikijs.*} properties, and registers every
 * {@link ResponseHandler} bean with the client's publisher.
 */
@AutoConfiguration
@ConditionalOnProperty(name = "wikijs.enabled", matchIfMissing = true)
@EnableConfigurationProperties(WikiJsProperties.class)
public class WikiJsAutoConfiguration {

    /** Not the singleton, so that several application contexts can run in one JVM, as in tests. */
    @Bean
    @ConditionalOnMissingBean
    WikiJsClient wikiJsClient(WikiJsProperties properties) {
        Assert.hasText(properties.host(), "Set wikijs.host, or wikijs.enabled=false to do without the Wiki.js client");
        Assert.hasText(properties.token(),
                "Set wikijs.token, or wikijs.enabled=false to do without the Wiki.js client");
        return WikiJsClient.create(new ClientConfiguration(properties.host(), properties.token()));
    }

    @Bean
    @ConditionalOnMissingBean
    WikiJsApi wikiJsApi(WikiJsClient client) {
        return new WikiJsApi(client);
    }

    /** Runs after all beans exist, so that a handler may itself use the client. */
    @Bean
    SmartInitializingSingleton wikiJsResponseHandlerRegistrar(
            WikiJsClient client, ConfigurableListableBeanFactory beanFactory) {
        return () -> beanFactory.getBeansOfType(ResponseHandler.class).forEach((name, handler) ->
                register(client.publisher(), responseType(beanFactory, name), handler));
    }

    /** A ResponseHandler&lt;Page&gt; bean only receives pages. Without a known type it receives everything. */
    private static Class<?> responseType(ConfigurableListableBeanFactory beanFactory, String name) {
        ResolvableType type = beanFactory.containsBeanDefinition(name)
                ? beanFactory.getMergedBeanDefinition(name).getResolvableType() : ResolvableType.NONE;
        return type.as(ResponseHandler.class).getGeneric(0).resolve(Object.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(ResponsePublisher publisher, Class<T> type, ResponseHandler<?> handler) {
        publisher.register(type, (ResponseHandler<T>) handler);
    }
}
