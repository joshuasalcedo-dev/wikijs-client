# GraphQL

`wikijs-client-graphql-spring-boot-starter` adds all methods to the GraphQL schema of your Spring Boot application.

> **Everyone who can reach `/graphql` can do what your token can, such as delete pages.** Protect the address, for example with Spring
> Security, and give the token only the scopes you need.

```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client-graphql-spring-boot-starter</artifactId>
    <version>3.10.1-SNAPSHOT</version>
</dependency>
```

It needs a web starter, such as `spring-boot-starter-webmvc`, and the properties of [Spring Boot](/java/spring-boot).

```graphql
{
  wiki {
    page(path: "guides/install") { title content }
    search(options: {query: "docker", limit: 5}) { totalHits results { title path } }
  }
}
```

`wiki` is the site at `wikijs.host`. Every method is also there under its own name, such as `getSystemInfo` as `wikiGetSystemInfo`. What reads is a query,
and everything else a mutation:

```graphql
mutation {
  wikiPostPages(siteId: "...", body: {path: "guides/new", title: "New", editor: "markdown", content: "Hello", locale: "en"}) {
    page { id }
  }
}
```

| Property | Default | |
|---|---|---|
| `wikijs.graphql.mutations` | `true` | `false` leaves out everything that changes the wiki |
| `wikijs.graphql.enabled` | `true` | `false` leaves out the wiki |

- Something that does not exist is null.
- Files are sent as `{contentType, base64}`.
- Add fields to the types with `extend type WikiPage` in your own schema.
- `spring.graphql.schema.printer.enabled=true` shows the whole schema at `/graphql/schema`.
