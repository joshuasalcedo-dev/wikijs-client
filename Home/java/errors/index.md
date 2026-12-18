# Errors

Everything that can go wrong is a `WikiJsException`. It is sealed, so the compiler can check that a `switch` covers everything.

```java
try {
    page = api.pages().getPagesByPageIdOrHash(siteId, pageId, null, null).join();
} catch (CompletionException e) {
    switch (e.getCause()) {
        case WikiJsNotFoundException _ -> page = null;
        case WikiJsApiException refused -> log.warn("{}: {}", refused.error(), refused.serverMessage());
        default -> throw e;
    }
}
```

`join()` wraps the exception in a `CompletionException`. A [handler](/java/client) gets it directly.

| Exception | When |
|---|---|
| `WikiJsApiException` | The wiki answered with an error. One of: |
| · `WikiJsBadRequestException` | 400 and other 4xx: invalid input |
| · `WikiJsUnauthorizedException` | 401: bad token, API turned off, or an API key where a user is needed |
| · `WikiJsForbiddenException` | 403: a scope or right is missing |
| · `WikiJsNotFoundException` | 404 |
| · `WikiJsConflictException` | 409, and an email or hostname that exists already |
| · `WikiJsLockedException` | 423: the page is locked |
| · `WikiJsRateLimitException` | 429. `retryAfter()` says how long to wait |
| · `WikiJsServerException` | 5xx |
| · `WikiJsUnexpectedStatusException` | Anything else, such as a redirect to a login page |
| `WikiJsConnectionException` | No answer. `isTimeout()` says whether it took too long |
| `WikiJsInvalidResponseException` | An answer that the client does not understand |

`error()` is the name that Wiki.js gives the error, such as `pageDuplicatePath`, and `serverMessage()` its text.
