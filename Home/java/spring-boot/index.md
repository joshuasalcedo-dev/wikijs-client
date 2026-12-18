# Spring Boot

For Spring Boot 4.2. The starter has the same version as the [library](/java).

```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client-spring-boot-starter</artifactId>
    <version>3.10.1-SNAPSHOT</version>
</dependency>
```

```yaml
wikijs:
  host: https://docs.example.com
  token: ${WIKIJS_PAT}
```

Then inject `WikiJsApi`:

```java
@Service
class Docs {

    private final WikiJsApi api;

    Docs(WikiJsApi api) {
        this.api = api;
    }
}
```

| Property | |
|---|---|
| `wikijs.host` | Address of the wiki. Without it, the application does not start |
| `wikijs.token` | [Token or API key](/command-line/sign-in). Without it, the application does not start |
| `wikijs.enabled` | `false` turns the client off, such as in tests |

## Handlers

Every `ResponseHandler` bean gets the responses of its type. This one only gets pages:

```java
@Component
class PageLog implements ResponseHandler<Page> {

    @Override
    public void onResponse(Page page) {
        System.out.println(page.title());
    }
}
```

To set up the client yourself, add a bean of the type `WikiJsClient` or `WikiJsApi`. It replaces the one of the starter.

More: [GraphQL](/java/graphql), [Testing](/java/testing)
