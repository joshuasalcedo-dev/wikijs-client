package io.joshuasalcedo.spring.wikijs.graphql;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import io.joshuasalcedo.wikijs.client.WikiJsApiException;
import io.joshuasalcedo.wikijs.client.WikiJsBadRequestException;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.client.WikiJsForbiddenException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;

import java.util.concurrent.CompletionException;

/** Passes on what the sender of a query can act on. Everything else, such as a bad token, only goes to the log. */
class WikiGraphQlExceptionResolver extends DataFetcherExceptionResolverAdapter {

    private static final Logger log = LoggerFactory.getLogger(WikiGraphQlExceptionResolver.class);

    @Override
    protected GraphQLError resolveToSingleError(Throwable exception, DataFetchingEnvironment environment) {
        Throwable cause = exception instanceof CompletionException && exception.getCause() != null
                ? exception.getCause() : exception;
        return switch (cause) {
            case WikiJsBadRequestException e -> error(environment, ErrorType.BAD_REQUEST, message(e));
            case WikiJsForbiddenException e -> error(environment, ErrorType.FORBIDDEN, message(e));
            case WikiJsNotFoundException e -> error(environment, ErrorType.NOT_FOUND, message(e));
            case WikiGraphQlFetchers.InvalidInputException e ->
                    error(environment, ErrorType.BAD_REQUEST, e.getMessage());
            case WikiJsException e -> {
                log.warn("Could not fetch {} from the wiki", environment.getExecutionStepInfo().getPath(), e);
                yield error(environment, ErrorType.INTERNAL_ERROR, "The wiki is not available");
            }
            default -> null;
        };
    }

    private static String message(WikiJsApiException e) {
        return e.serverMessage() == null ? "The wiki refused the request" : e.serverMessage();
    }

    private static GraphQLError error(DataFetchingEnvironment environment, ErrorType type, String message) {
        return GraphqlErrorBuilder.newError(environment).errorType(type).message(message).build();
    }
}
