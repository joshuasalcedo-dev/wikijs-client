# Wiki.js Java Client

A typed, asynchronous Java client for the REST API of [Wiki.js](https://js.wiki) 3. Its 326 methods are generated from
the OpenAPI spec of Wiki.js 3.10.1. It does not work with Wiki.js 2, which has a GraphQL API.

> **Status:** not released yet. Every method is called against a running Wiki.js 3.10.1 in the tests. About 235 of the
> 326 succeed there; Wiki.js refuses the others, for the reasons in
> [refused.txt](wikijs-client-spring-boot-starter-test/src/test/resources/refused.txt).

## Versions

All modules have the version of Wiki.js whose API they are generated from. A fix in between adds a fourth number, such as
`3.10.1.1`.

| Version | Wiki.js | Spring Boot (starter) | Java |
|---|---|---|---|
| 3.10.1 | 3.10.1 | 4.2.0 | 25 |

## Install

Needs Java 25. Until the first release, build it yourself:

```bash
git clone https://github.com/joshuasalcedo-dev/wikijs-client.git
cd wikijs-client
mvn install
```

<!-- dependency: wikijs-client -->
```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client</artifactId>
    <version>3.10.1-SNAPSHOT</version>
</dependency>
```
<!-- /dependency -->

## Use

Create a personal access token in your Wiki.js profile, then initialize the client once:

```java
var client = WikiJsClient.initialize(new ClientConfiguration("https://wiki.example.com", System.getenv("WIKIJS_PAT")));
var api = new WikiJsApi(client);

// With a handler
api.sites().getSites(sites -> sites.forEach(site -> System.out.println(site.title())));

// Or with the returned CompletableFuture; every handler may be null
Page page = api.pages().getPagesByPageIdOrHash(siteId, pageId, null, null).join();
```

Method names follow the HTTP method and path: `GET /_api/sites/{siteId}/pages/search` is `pages().getPagesSearch(...)`.

Wiki.js refuses personal access tokens for its administration endpoints, whatever their scopes. Use an API key there.
Some endpoints accept neither, only a signed-in browser: live notes, and your own password, 2FA, passkeys and tokens.

For a second wiki, `WikiJsClient.create(...)` makes a client that is independent of the singleton.

A page created or changed without `render` has no visible content until `pages().postPagesRender(...)` is called.

### Errors

Every failure is a `WikiJsException`. It is sealed, so the compiler can check that a `switch` covers everything:

| Exception | When |
|---|---|
| `WikiJsApiException` | The wiki answered with an error. One of: |
| · `WikiJsBadRequestException` | 400 and other 4xx: invalid input |
| · `WikiJsUnauthorizedException` | 401: bad token, API turned off, or an API key where a user is needed |
| · `WikiJsForbiddenException` | 403: missing scope or permission |
| · `WikiJsNotFoundException` | 404 |
| · `WikiJsConflictException` | 409, and a duplicate user email or site hostname |
| · `WikiJsLockedException` | 423: the page is locked |
| · `WikiJsRateLimitException` | 429, with `retryAfter()` |
| · `WikiJsServerException` | 5xx |
| · `WikiJsUnexpectedStatusException` | Anything else, such as a redirect to a login page |
| `WikiJsConnectionException` | No answer: unreachable, or `isTimeout()` |
| `WikiJsInvalidResponseException` | An answer that is not what the client expects |

A handler receives the exception directly. `join()` wraps it in a `CompletionException`:

```java
try {
    page = api.pages().getPagesByPageIdOrHash(siteId, pageId, null, null).join();
} catch (CompletionException e) {
    switch (e.getCause()) {
        case WikiJsNotFoundException _ -> page = null;
        case WikiJsApiException api -> log.warn("{}: {}", api.error(), api.serverMessage());
        default -> throw e;
    }
}
```

`error()` is the name Wiki.js gives the error, such as `pageDuplicatePath`. A new Wiki.js has its API turned off and
answers 401 to every token until you turn it on in the administration area.

`client.send(...)` is the raw alternative: it returns the response whatever its status.

### Every response in one place

Handlers registered with the publisher receive the outcome of every request, each on its own virtual thread:

```java
client.publisher().register(new LoggingResponseHandler<>());
client.publisher().register(Page.class, page -> System.out.println(page.title()));
```

```
GET /_api/sites -> 1 x Site (10 ms)
GET /_api/sites -> FAILED: HTTP 404 nope (4 ms)
```

### AI tools

`client.mcp()` returns the configuration that connects Claude Code, Cursor, VS Code, Codex, Gemini CLI and Windsurf to
the MCP server built into Wiki.js, and the content of a `SKILL.md` and an `AGENTS.md`. None of them contain your token.

## Spring Boot

The starter has the same version as the client:

<!-- dependency: wikijs-client-spring-boot-starter -->
```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client-spring-boot-starter</artifactId>
    <version>3.10.1-SNAPSHOT</version>
</dependency>
```
<!-- /dependency -->

```yaml
wikijs:
  host: https://wiki.example.com
  token: ${WIKIJS_PAT}
```

Then inject `WikiJsApi`. Every `ResponseHandler` bean is registered with the publisher; a `ResponseHandler<Page>` only
receives pages. `wikijs.enabled=false` turns the client off.

### Tests

`wikijs-client-spring-boot-starter-test` runs your tests against a real Wiki.js in a container. It needs Docker:

<!-- dependency: wikijs-client-spring-boot-starter-test test -->
```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client-spring-boot-starter-test</artifactId>
    <version>3.10.1-SNAPSHOT</version>
    <scope>test</scope>
</dependency>
```
<!-- /dependency -->

```java
@SpringBootTest
@Import(WikiJsTestConfiguration.class)
class MyTest {

    @Autowired
    WikiJsApi api; // Talks to the wiki in the container.
}
```

Without Spring, `TestWiki.prepare(...)` in `wikijs-client-test` turns on the API of a new Wiki.js and creates tokens.

The tests of this project that need Docker only run with `mvn -Pintegration verify`.

## Regenerate the API

The classes in `io.joshuasalcedo.wikijs.api` are generated, so do not edit them. The script needs only a JDK, and Docker
if you give it a version:

```bash
java scripts/GenerateApi.java           # from scripts/openapi.json
java scripts/GenerateApi.java 3.10.1    # from that Wiki.js version, started in a throwaway container
```

## Update this file

The dependencies above are written from the poms. After changing the version:

```bash
java scripts/UpdateReadme.java
```

## Capture errors

The spec of Wiki.js does not describe its errors. This sends invalid requests to every operation of a Wiki.js in a
throwaway container and saves the answers, and the errors in its source code that were not triggered, to
`scripts/errors.json`:

```bash
java scripts/CaptureErrors.java 3.10.1
```

## License

[MIT](LICENSE)
