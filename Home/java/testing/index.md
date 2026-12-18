# Testing

Run your tests against a real Wiki.js in a container. You need Docker.

## With Spring Boot

```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client-spring-boot-starter-test</artifactId>
    <version>3.10.1-SNAPSHOT</version>
    <scope>test</scope>
</dependency>
```

```java
@SpringBootTest
@Import(WikiJsTestConfiguration.class)
class MyTest {

    @Autowired
    WikiJsApi api; // Talks to the wiki in the container
}
```

`api` acts as a user. For the administration, inject `TestWiki`, and make a client with
`WikiJsClient.create(wiki.asAdministrator())`.

## Without Spring

`wikijs-client-test` has `TestWiki.prepare(url, email, password)`. It turns on the API of a new Wiki.js and creates both kinds of
[tokens](/command-line/sign-in). Only use it for a wiki that you throw away.
