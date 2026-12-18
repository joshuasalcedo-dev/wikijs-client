# AI tools

```bash
wikijs mcp install
```

It finds Claude Code, Codex, Copilot, Cursor, Gemini, Windsurf and Antigravity on your computer, and lets you choose. Each one gets an
account of its own, so that its pages and comments do not have your name. That needs the [API key](/command-line/sign-in); without one, it uses your account. After that, just ask, such as "write down in the wiki how we deploy".

There is one server for everything:

| Tools | For |
|---|---|
| Those of Wiki.js | Pages, comments, glossary, navigation |
| `graph_...` | [Search and graph](/command-line/graph) |
| `schema_...` | [Schemas](/ai/schemas) |
| `wikijs_command` | Runs the [command line](/command-line), so that you do not have to |

## What they may do

An AI tool can never do more than its account, and you choose whether that may do the same as you, or only read, comment and write
pages. On top of that, these wait for your permission:

```bash
wikijs mcp allow delete        # move and delete single pages
wikijs mcp allow bulk-delete   # folders, and more than 5 pages in 10 minutes
wikijs mcp allow sites         # create and delete sites, and change their hostname
```

`delete` is a setting of the wiki, for everyone and all tools. The other two are only for this computer. `wikijs mcp allow` without a name shows
what is allowed, and `deny` takes it back. All of them need the API key. Accounts, rights and logins always stay with you.

Next: [Agents, skills and plugins](/ai/agents), [keep conversations in the wiki](/ai/talk)
