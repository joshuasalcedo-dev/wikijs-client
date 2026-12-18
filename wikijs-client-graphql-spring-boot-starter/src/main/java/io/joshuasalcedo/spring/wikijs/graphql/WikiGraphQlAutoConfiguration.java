package io.joshuasalcedo.spring.wikijs.graphql;

import graphql.language.ObjectTypeDefinition;
import io.joshuasalcedo.spring.wikijs.WikiJsAutoConfiguration;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.graphql.autoconfigure.GraphQlAutoConfiguration;
import org.springframework.boot.graphql.autoconfigure.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Adds every method of the client to the GraphQL schema of the application. */
@AutoConfiguration(after = WikiJsAutoConfiguration.class, before = GraphQlAutoConfiguration.class)
@ConditionalOnBean(WikiJsApi.class)
@ConditionalOnProperty(name = "wikijs.graphql.enabled", matchIfMissing = true)
public class WikiGraphQlAutoConfiguration {

    @Bean
    GraphQlSourceBuilderCustomizer wikiGraphQlSchema(
            WikiJsApi api, @Value("${wikijs.graphql.mutations:true}") boolean mutations) {
        WikiGraphQlSchema schema = new WikiGraphQlSchema();
        WikiGraphQlFetchers fetchers = new WikiGraphQlFetchers(api, schema);
        byte[] text = schema.print(mutations).getBytes(StandardCharsets.UTF_8);
        return builder -> builder
                .schemaResources(new ByteArrayResource(text, "the schema of wikijs-client"))
                // The schema extends these, and they only exist if the application has operations of its own.
                .configureTypeDefinitions(registry -> {
                    for (String name : mutations ? List.of("Query", "Mutation") : List.of("Query")) {
                        if (registry.getTypeOrNull(name) == null) {
                            registry.add(ObjectTypeDefinition.newObjectTypeDefinition().name(name).build());
                        }
                    }
                })
                .configureRuntimeWiring(wiring -> fetchers.addTo(wiring, mutations));
    }

    @Bean
    WikiGraphQlExceptionResolver wikiGraphQlExceptionResolver() {
        return new WikiGraphQlExceptionResolver();
    }
}
