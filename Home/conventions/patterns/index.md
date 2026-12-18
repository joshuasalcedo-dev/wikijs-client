# Design patterns

Which patterns this code uses, with their exact names and the classes involved, and what should be repaired.

## The standard

There is no official standard, but these books gave the patterns the names that everybody uses. Use these names here too:

| For | Source |
|---|---|
| Design patterns, such as Facade or Strategy | *Design Patterns*, Gamma, Helm, Johnson, Vlissides, 1994 ("Gang of Four", GoF) |
| Patterns for applications, such as Gateway | *Patterns of Enterprise Application Architecture*, Fowler, 2002 |
| Signs of bad code, such as Shotgun Surgery | *Refactoring*, Fowler, 1999 and 2018 ("code smells") |

## Before a pattern is chosen

Whoever suggests one, person or AI, explains this first. The maintainer decides, and the result goes to the [decisions](/decisions):

1. **The problem,** with the places in the code.
2. **The exact name,** its source, and what it does in one sentence.
3. **Who is involved:** each role of the pattern, and the class here that has it.
4. **Before and after,** in a few lines of code.
5. **What it costs,** and what happens if nothing is done.

If it does not make the code shorter or the next change smaller, leave it out ([KISS and YAGNI](/conventions/philosophy)).

## Patterns in use

| Pattern | What it does | Who is involved |
|---|---|---|
| **Facade** (GoF) | One simple entrance to many parts | Facade: `WikiJsApi`. Parts: `PagesApi`, `SitesApi` and the others |
| **Facade** (GoF) | The same, for finding something in the program | Facade: `Lookup`. Parts: `SitesApi`, `PagesApi`, `PageHash` and the error for "not found". Used by: `AddCommand`, `RepoCommand`, `SiteCommand`, `SiteSync`, `TalkCommand`, `ViewCommand`, `WikiJsCli` |
| **Observer** (GoF) | Tells others that something happened | Subject: `ResponsePublisher`. Observer: `ResponseHandler`. Concrete observer: `LoggingResponseHandler` |
| **Builder** (GoF, in the form for many optional values) | Makes an object step by step | The `builder()` of the request records. Generated |
| **Factory Method**, as a static method | Chooses the class for the caller | `WikiJsApiException` makes the fitting exception for a status, such as `WikiJsNotFoundException` |
| **Command** (GoF) | An action as an object | The classes that end with `Command`, run by picocli |
| **Strategy** (GoF), as a small interface | Exchanges a way of doing it | `AuthCommand.Prompt` and `ViewCommand.Starter`. The program uses the real one, the tests another |
| **Proxy** (GoF) | Stands in front of something, and controls access | `wikijs mcp run` stands between the AI tool and the MCP server of the wiki. It adds tools and refuses some |
| **Singleton** (GoF) | Exactly one object, reachable from everywhere | `WikiJsClient.initialize` and `getInstance`. See below |

## What should be repaired

| Sign (exact name) | Where | How important | Suggestion |
|---|---|---|---|
| **Repeated Switches** | `McpCommand` asks for the name of each tool of the program, and lists them in a second place | Medium. Each new tool changes both | A map from name to handler |
| **Shotgun Surgery** | What is special about Claude, Codex and the others is spread over `AgentCommand`, `McpCommand` and `PluginCommand` | Low, until there is another AI tool | **Strategy**, or values in `AiTool` |
| **Large Class** | `SiteCommand`, `WikiGraph`, `SchemaCommand` and `SiteSync` have more than 600 lines | Low. They do one thing each, but are long to read | Split when something in them is changed anyway |
| **Global Data** | The Singleton of `WikiJsClient`: code that uses it hides what it needs, and only one wiki is possible | Low. The program and the Spring starter use `create` instead | Leave it, because users of the library may call it. Use `WikiJsClient.create` in new code |

These are signs, and not mistakes: the program works. None of them is decided.

## Repaired

- **Duplicated Code** (2026-12-19): seven classes looked up sites and pages themselves, with different messages. Now `Lookup` does it. New code that needs a site
  or page by its name uses it too.
