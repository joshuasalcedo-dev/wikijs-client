# AI tools

```bash
wikijs mcp install
```

It finds Claude Code, Codex, Copilot, Cursor, Gemini, Windsurf and Antigravity on your computer, and lets you choose. Each one gets an
account of its own, so that its pages and comments do not have your name. After that, just ask, such as "write down in the wiki how we deploy".

There is one server for everything:

| Tools | For |
|---|---|
| Those of Wiki.js | Pages, comments, glossary, navigation |
| `graph_...` | [Search and graph](/command-line/graph) |
| `schema_...` | [Schemas](/ai/schemas) |
| `wikijs_command` | Runs the [command line](/command-line), so that you do not have to |

## What they may do

Writing pages, navigation and managing the wiki is allowed from the start. The rest waits for you:

```bash
wikijs mcp allow delete        # move and delete single pages
wikijs mcp allow bulk-delete   # folders, and more than 5 pages in 10 minutes
wikijs mcp allow sites         # create and delete sites, and change their hostname
```

`wikijs mcp allow` without a name shows what is allowed, and `deny` takes it back. Accounts, rights and logins always stay with you.

Next: [Agents, skills and plugins](/ai/agents)
