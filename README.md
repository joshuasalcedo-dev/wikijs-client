# Wiki.js Java Client

A typed, asynchronous Java client for the REST API of [Wiki.js](https://js.wiki) 3. Its 326 methods are generated from
the OpenAPI spec of Wiki.js 3.10.1. It does not work with Wiki.js 2, which has a GraphQL API.

> **Status:** not released yet. Every method is called against a running Wiki.js 3.10.1 in the tests. About 235 of the
> 326 succeed there; Wiki.js refuses the others, for the reasons in
> [refused.txt](wikijs-client-spring-boot-starter-test/src/test/resources/refused.txt).

## Versions

All modules have the version of Wiki.js whose API they are generated from. A fix in between adds a fourth number, such as
`3.10.1.1`.

| Version | Wiki.js | Spring Boot (starters) | Java |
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

Wiki.js finds a page by its ID or the hash of its path: `getPagesByPageIdOrHash(siteId, PageHash.of("guides/install"), null, null)`.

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

### Threads

No thread waits for the wiki. Answers are decoded, and handlers and the steps after a future run, on virtual threads, so
they may block. Only the few network threads of Netty are platform threads.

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

### GraphQL

This starter adds all 326 methods to the GraphQL schema of your application. The schema is made from the typed Java
classes when the application starts: every record is a type, methods that read are queries, and all others are mutations.

<!-- dependency: wikijs-client-graphql-spring-boot-starter -->
```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>wikijs-client-graphql-spring-boot-starter</artifactId>
    <version>3.10.1-SNAPSHOT</version>
</dependency>
```
<!-- /dependency -->

It needs a web starter such as `spring-boot-starter-webmvc` to answer over HTTP, and the same properties as above. With
`spring.threads.virtual.enabled=true`, your own controllers run on virtual threads too.

```graphql
{
  wiki {
    page(path: "guides/install") { title content comments { comments { authorName content } } }
    search(options: {query: "docker", limit: 5}) { totalHits results { title path } }
  }
}
```

`wiki` is the site at `wikijs.host`. Every method is also there under its own name, such as `getSystemInfo` as
`wikiGetSystemInfo`:

```graphql
mutation {
  wikiPostPages(siteId: "...", body: {path: "guides/new", title: "New", editor: "markdown", content: "Hello", locale: "en"}) {
    page { id }
  }
}
```

> **Everyone who can reach `/graphql` can do what your token can, such as delete pages.** Protect the endpoint, for
> example with Spring Security, and give the token only the scopes you need.

| Property | Default | |
|---|---|---|
| `wikijs.graphql.mutations` | `true` | `false` leaves out everything that changes the wiki |
| `wikijs.graphql.enabled` | `true` | `false` leaves out the wiki |

Reading something that does not exist gives null. Files are sent as `{contentType, base64}`. Add fields to the types with
`extend type WikiPage` in your own schema, and print the whole schema at `/graphql/schema` with
`spring.graphql.schema.printer.enabled=true`.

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

## Command line

`wikijs` has a command for every method, made from the API classes when it starts. It brings its own Java, so there is
nothing else to install:

| System | Download | Program in it |
|---|---|---|
| Windows | [wikijs-windows-x64.zip](https://github.com/joshuasalcedo-dev/wikijs-client/releases/latest/download/wikijs-windows-x64.zip) | `wikijs\wikijs.exe` |
| Linux | [wikijs-linux-x64.tar.gz](https://github.com/joshuasalcedo-dev/wikijs-client/releases/latest/download/wikijs-linux-x64.tar.gz) | `wikijs/bin/wikijs` |
| macOS (Apple silicon) | [wikijs-macos-arm64.tar.gz](https://github.com/joshuasalcedo-dev/wikijs-client/releases/latest/download/wikijs-macos-arm64.tar.gz) | `wikijs.app/Contents/MacOS/wikijs` |

The links work from the first release on, and always lead to the latest one. Keep the folder together and add the folder
of the program to your `PATH`. The programs are not signed, so Windows and macOS may warn about them.

To build it for your own system, in `wikijs-client-cli/target/dist`:

```bash
mvn package
java scripts/PackageCli.java
```

Sign in once. It asks for the address of your wiki, shows you where to create a token, and saves both in
`.wikijs/credentials.json` in your home directory, as plain text:

```bash
wikijs auth
```

Wiki.js refuses personal access tokens for most of the administration, also those of administrators. For that,
`wikijs auth` also takes an API key, and uses it only for the commands that need it.

In scripts and on servers, set `WIKIJS_HOST` and `WIKIJS_PAT` instead. Then:

```bash
wikijs add install.md --path guides/install     # or .adoc, .html
wikijs pages --help
wikijs pages get-search --query docker --limit 5
wikijs assets post --file photo.png --file-name photo.png
```

`add` makes a page of a file, or updates the page at that path. The title is the first heading. Wiki.js needs its
Puppeteer extension to show Markdown and AsciiDoc that did not come from its editor, and `add` tells you if it is missing.

Answers are JSON. `--body` takes the whole input as JSON, for fields without an option.

A wiki can have several sites. All commands use the one at the address of the wiki, or the one you name:

```bash
wikijs sites get                                                  # needs the API key, as does the next one
wikijs sites post --hostname=docs.example.com --title="Docs"
wikijs add install.md --path=guides/install --site=docs.example.com
```

Commands that change or delete a site always need its name.

For a wiki behind a Cloudflare tunnel, one command sets up a whole site. It asks for the hostname and a Cloudflare token,
shows what it will do, and then creates the site, leads the hostname through the tunnel of the wiki, and makes a folder
for the pages:

```bash
wikijs site init
```

It starts with a list of the sites you have. Choose one of them to get it as a folder on your computer, or to add a page to it,
also below a page that is there.

A whole folder, in which `index.md` becomes the page of its folder. Running it again updates the pages:

```bash
cd docs
find . -type f \( -name '*.md' -o -name '*.adoc' -o -name '*.html' \) | while IFS= read -r file; do
  path="${file#./}"; path="${path%.*}"; path="${path%/index}"
  wikijs add "$file" --path "$path" < /dev/null
done
```

Each site has a folder in `.wikijs/sites` in your home directory, with its pages in Markdown. This makes the folders and
the wiki the same, in both directions:

```bash
wikijs site sync            # once
wikijs site sync --watch    # goes on until Ctrl+C: syncs when you save a file
```

Files in `[files]` are uploaded, and links to them in your pages become links to the uploaded ones. `sitemap.json` lists
which file is which page. A page that was changed on both sides is left as it is until you choose with `--keep=mine` or
`--keep=wiki`, and nothing is deleted without `--delete`. To keep pages out of the wiki, such as drafts, add their path to
`ignore` in `.site/site.toml`. Only pages in Markdown and in the main language of the site are synced.

A folder can also be somewhere else, such as in the project it documents. `wikijs site init` asks for it, and all commands find it
from then on.

`AGENTS.md` in the folder is for you to write how AI tools should behave for this wiki. It is never a page. Together with
the list of pages, it can become a skill that AI tools use in all your projects:

```bash
wikijs site skill --install=claude,codex
```

`wikijs view` opens a site in a window of its own, made with [tao](https://github.com/tauri-apps/tao) and
[wry](https://github.com/tauri-apps/wry). Sign in there once for all sites of your wiki: it keeps the session, and opens the last
page of a site the next time. To build it, run `cargo build --release` in `wikijs-view` before `PackageCli.java`.

It also connects AI tools to the wiki, for all your projects:

```bash
wikijs mcp install       # finds your AI tools and asks which ones
wikijs skill install     # the same, with "npx skills", which needs Node.js
wikijs skill add         # choose more skills from a list: Java, Rust, DDD, iOS, Fluent...
wikijs agents install    # a section in the AGENTS.md of this directory
```

AI tools know all your sites and their folders, in whatever directory you start them. `wikijs site list` shows the same.

They work on the site at the address you signed in with, or on the one you name with `--site`.

To skip the question, name them: `claude`, `codex`, `copilot`, `cursor`, `gemini`, `windsurf` or `antigravity`.

Each tool gets an account of its own on the wiki, such as "Claude (AI)", so that its comments and pages have its name
and not yours. Its picture is the logo of the tool. It may do the same as you, or only read, comment and write pages:
you choose. This needs the API key of `wikijs auth`; without one, or with `--as-me`, the tool uses your account.

```bash
wikijs mcp allow            # shows what AI tools can do on this wiki
wikijs mcp allow delete     # lets them delete and move, if their account may
wikijs mcp deny delete
```

The tools start `wikijs mcp run`, which uses what is saved in `~/.wikijs`, so no token is ever in their files. An
administrator has to turn on the MCP server of the wiki, which needs a personal access token with an `mcp` scope.

Through the same MCP server, AI tools get a graph of the wiki: pages, folders, tags, glossary terms and files, and how they are
connected. It is a copy in a small database on your computer, one for each account, so that each only sees what it may read.
You can use it as well:

```bash
wikijs graph search deploy library        # the passages that fit best
wikijs graph neighbors engineering        # what a page, tag or term is connected to
wikijs graph path "Publish a library" "Deployment"
wikijs graph overview                     # main pages, groups, and pages without links
```

To design data models, they get the types of schema.org together with the glossary of your wiki, so that a schema uses your words:

```bash
wikijs schema search customer order              # terms of your glossary, and types of schema.org
wikijs schema type Order price status            # what a type has
wikijs schema check shop.yml --write java --package shop --to src/main/java      # or --write sql
```

The check and the code come from [schema-model](https://github.com/joshuasalcedo-dev/schema-model).

A page can also be part of a file in a project, such as the conventions in `AGENTS.md`. It goes between two comments, and the rest of the
file stays yours:

```bash
wikijs repo add conventions AGENTS.md --site=docs.example.com
wikijs repo sync            # updates all pages in the files of this directory
wikijs repo sync --check    # for a build: fails if one is not up to date
```

The folder of a site can also become the wiki of a repository on GitHub, with a sidebar and links that work there:

```bash
wikijs wiki build --github          # only makes the files, so that you can look at them
wikijs wiki build --github --push   # also sends them to GitHub
```

It is a copy in one direction. If somebody writes in the wiki on GitHub, it stops and says so.

Your conversations with Claude Code can become discussions in the wiki. What you write is posted with your account, the answers with the one of
Claude, on the page that you talk about, with the time. What was decided goes on the pages it belongs to. Everyone who can read the site
can read it:

```bash
wikijs talk on      # in the directory of a project
wikijs talk off
```

They can run `wikijs` themselves as well, with their own account: sync the folders of sites, and manage pages, navigation, files,
themes and site settings. Accounts, rights, logins and security stay with you. So do these, until you allow them:

```bash
wikijs mcp allow delete        # move and delete single pages
wikijs mcp allow bulk-delete   # folders, and more than 5 pages in 10 minutes
wikijs mcp allow sites         # create and delete sites, and change their hostname
```

There are also agents for the wiki, which do one job each:

| Agent | What it does |
|---|---|
| `wiki-discovery` | Finds what is documented, missing, outdated or contradictory |
| `wiki-discussion` | Posts and answers comments, and never writes articles |
| `wiki-reference-builder` | Studies a directory, code or PDFs, and makes reference pages of it |
| `wiki-schema-builder` | Designs data models with your glossary and schema.org |
| `wiki-srs-builder` | Writes and checks requirements (SRS) |
| `wiki-repository` | Writes the README and sets up domains from the wiki, and documents the code in the wiki |
| `wiki-resume` | Says where the work stands at the start of a new session: what is new, decided and open |
| `wiki-memory-sync` | Keeps what was decided and learned in conversations |
| `wiki-migration-builder` | Merges several old projects into one contract for a new one, and finds out why they had to be made again |
| `wiki-roadmap-builder` | Keeps the roadmap, with a diagram |
| `wiki-project-manager` | Cuts work into small steps, says what is next and what is at risk |
| `wiki-architect` | Designs and reviews the architecture of a system, with diagrams |
| `wiki-pattern-builder` | Advises on patterns and architecture, and refactors to them |
| `wiki-code-builder` | Writes code from what the wiki documents |
| `wiki-ui-builder` | Builds screens and components from it |
| `wiki-conventions-builder` | Keeps the rules and the philosophy you choose, and checks if the code follows them |
| `wiki-definitions-builder` | Builds the glossary |
| `wiki-agent-builder` | Creates more agents |
| `wiki-skill-builder` | Turns pages into skills |
| `wiki-plugin-builder` | Packs agents and skills as a plugin |
| `wiki-improver` | Improves skills, agents and tools that made a mistake |
| `wiki-llmstxt-builder` | Writes the `llms.txt` of a site |

```bash
wikijs agent install claude codex   # also antigravity, copilot, cursor and gemini
```

They are the `.yml` files in `.wikijs/agents` in your home directory. Change them or add your own, and run it again. The
`AGENTS.md` there has rules for all of them. If an agent makes a mistake, teach it:

```bash
wikijs agent learn wiki-discussion "Answer in the language of the page."   # or "all"
```

All agents and the skills `wikijs`, `design-patterns`, `mermaid`, `schema-model` and `value-object` are also one plugin for Claude Code, where they are called
`wikijs:wiki-discovery` and so on. Codex gets the skills:

```bash
wikijs plugin install            # builds it, and adds it to Claude Code and Codex
wikijs plugin build              # after a change
wikijs plugin build --to DIR     # to publish it in a repository
```

For a plugin of your own, add a `.yml` file next to `wikijs.yml` in `.wikijs/plugins`. To change a built-in skill, put your version in
`.wikijs/skills/NAME`.

Without the program, install the skill with `npx skills add joshuasalcedo-dev/wikijs-client`.

## Regenerate the API

The classes in `io.joshuasalcedo.wikijs.api` are generated, so do not edit them. The commands and the GraphQL schema
are made from them and follow on their own. The script needs only a JDK, and Docker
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

## Release the command line client

Set the version in the poms, then push a tag with the same version. GitHub builds the downloads above and makes a release:

```bash
git tag v3.10.1 && git push origin v3.10.1
```

To try the build without a release, start the workflow "Command line client" by hand on GitHub.

## Capture errors

The spec of Wiki.js does not describe its errors. This sends invalid requests to every operation of a Wiki.js in a
throwaway container and saves the answers, and the errors in its source code that were not triggered, to
`scripts/errors.json`:

```bash
java scripts/CaptureErrors.java 3.10.1
```

## License

[MIT](LICENSE)
