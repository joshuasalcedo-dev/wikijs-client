# Java

## Design

- **Records for data, sealed types for a fixed set of cases.** Why: the compiler finds the case that is missing.
- **No Lombok, no mocking library.** Why: records and a small HTTP server do it, see [tests](/conventions/testing).
- **Every method of the API is asynchronous,** and returns a `CompletableFuture`. Handlers and the steps after a future run on virtual threads, so
  they may block.
- **A class is package-private** unless users of the library need it. Why: everything public has to stay the same.
- **A script in `scripts` is plain Java** that runs with `java scripts/NAME.java`. Why: contributors need nothing but a JDK.

## Lines

A line has at most 120 characters, also in scripts and tests. Generated classes and text blocks are left out. This checks it, and so does GitHub for every change:

```bash
java scripts/CheckLines.java
```

## Generated code

`GenerateApi.java` makes the API classes from `openapi.json`. To change them, change the script and run it. If Wiki.js describes something wrong, the
correction goes into the script as well, or the next run removes it.

## Modules

| Module | Has | Does not have |
|---|---|---|
| `wikijs-client` | The library | Spring, the command line |
| `wikijs-client-spring-boot-starter` | The setup for Spring Boot | GraphQL |
| `wikijs-client-graphql-spring-boot-starter` | The API as GraphQL | Hand-written schema files |
| `wikijs-client-test` | A Wiki.js in a container | Spring |
| `wikijs-client-spring-boot-starter-test` | The same for tests with Spring Boot | |
| `wikijs-client-cli` | The program `wikijs` | Anything the library needs |
| `wikijs-view` | The window for `wikijs view`, in Rust | |

All have the same version, which is the one of Wiki.js. A fix in between adds a fourth number, such as `3.10.1.1`.

## Comments

Write why, not what. A comment on a class says in one sentence what it is for.
