# Java library

`wikijs-client` has a method for every endpoint of Wiki.js 3, with typed requests and responses. It needs Java 25, and its version is the
version of Wiki.js it is made for.

```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client</artifactId>
    <version>3.10.1-SNAPSHOT</version>
</dependency>
```

There is no release yet. Until then, build it yourself:

```bash
git clone https://github.com/joshuasalcedo-dev/wikijs-client.git
cd wikijs-client
mvn install
```

```java
try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration("https://docs.example.com", token))) {
    WikiJsApi api = new WikiJsApi(client);
    Site site = api.sites().getSitesBySiteIdorHostname("current", null, null).join();
    List<GlossaryTermSummary> terms = api.glossary().getGlossary(site.id(), "en", null).join();
}
```

- Every method returns a `CompletableFuture`. `join()` waits for the answer.
- The last argument is a handler for that one response, and may be null.
- What the wiki refuses is a `WikiJsException`, as the cause of the `CompletionException` that `join()` throws. It is sealed, so a
  `switch` can cover all cases.

Create the token in your profile in the wiki. Wiki.js refuses such tokens for most of the administration. That needs an API key from
the administration area.

For Spring, see [Spring Boot](/java/spring-boot).
