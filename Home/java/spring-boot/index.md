# Spring Boot

The starters have the same version as the [library](/java), and are for Spring Boot 4.2.

```yaml
wikijs:
  host: https://docs.example.com
  token: ${WIKIJS_PAT}
```

Then inject `WikiJsApi`.

| Artifact | What it adds |
|---|---|
| `wikijs-client-spring-boot-starter` | `WikiJsApi` as a bean. Every `ResponseHandler` bean receives the responses of its type |
| `wikijs-client-graphql-spring-boot-starter` | The whole API as GraphQL |
| `wikijs-client-spring-boot-starter-test` | A real Wiki.js in a container, for tests |

The [README](https://github.com/joshuasalcedo-dev/wikijs-client#spring-boot) has the dependencies and examples.
