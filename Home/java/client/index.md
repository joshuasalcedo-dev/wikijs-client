# Client and handlers

## One wiki, or several

```java
WikiJsClient.initialize(new ClientConfiguration(host, token));   // once, then anywhere:
WikiJsClient client = WikiJsClient.getInstance();

WikiJsClient other = WikiJsClient.create(new ClientConfiguration(otherHost, otherToken));   // independent
```

Close a client when you no longer need it. `ClientConfiguration` is in the package `io.joshuasalcedo.wikijs.property`.

## With a handler

The last argument of every method receives the answer, and may be null:

```java
api.sites().getSites(sites -> sites.forEach(site -> System.out.println(site.title())));
```

To also learn about a failure, override `onError`.

## Every response in one place

```java
client.publisher().register(new LoggingResponseHandler<>());
client.publisher().register(Page.class, page -> System.out.println(page.title()));
```

Each handler runs on its own virtual thread and gets the outcomes one after the other. A slow or failing one does not stop anything else.

## Threads and timeouts

No thread waits for the wiki. Answers are read, and handlers and the steps after a future run, on virtual threads, so they may block.

Connecting may take 5 seconds, and a request 30 seconds. Methods that are known to take long have 30 minutes.

## Without types

`client.send(...)` returns the response as it is, whatever its status. A few methods return `JsonNode`, because Wiki.js does not describe their answer.
