# Pages

## Read

```java
Site site = api.sites().getSitesBySiteIdorHostname("current", null, null).join();

// Wiki.js finds a page by its ID, or by a hash of its path
Page page = api.pages().getPagesByPageIdOrHash(site.id(), PageHash.of("guides/install"),
        new PagesApi.GetPagesByPageIdOrHashOptions(true, null, null), null).join();
System.out.println(page.content());
```

The first option asks for the content. Without it, `content()` is null.

## Create

```java
var created = api.pages().postPages(site.id(), PagesApi.PostPagesRequest.builder()
        .path("guides/install").title("Install").editor("markdown").content("# Install")
        .locale("en").build(), null).join();

api.pages().postPagesRender(site.id(), created.page().id(), null).join();
```

Do not forget the last line: without it, the page exists, but shows nothing. Wiki.js needs its Puppeteer extension for that.

## Change

```java
api.pages().patchPagesByPageId(site.id(), page.id(),
        PageInput.builder().content("# Install\n\nNew text").build(), null).join();
api.pages().postPagesRender(site.id(), page.id(), null).join();
```

What you leave out stays as it is.
