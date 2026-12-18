# Agents, skills and plugins

An agent does one job. A skill tells an AI tool how to do something. A plugin has several of both.

## Agents

| Agent | What it does |
|---|---|
| `wiki-discovery` | Finds what is documented, missing, outdated or contradictory |
| `wiki-discussion` | Posts and answers comments |
| `wiki-definitions-builder` | Builds the glossary |
| `wiki-srs-builder` | Writes and checks requirements |
| `wiki-schema-builder` | Designs data models, see [Schemas](/ai/schemas) |
| `wiki-code-builder`, `wiki-ui-builder` | Write code and screens from what is documented |
| `wiki-repository` | Keeps a repository and the wiki in step, see [Repositories](/ai/repository) |
| `wiki-resume` | Says where the work stands at the start of a new session: what is new, decided and open |
| `wiki-memory-sync` | Keeps what was decided and learned, see [Conversations](/ai/talk) |
| `wiki-migration-builder` | Merges several old projects into one contract for a new one, and finds out why they had to be made again |
| `wiki-roadmap-builder` | Keeps the [roadmap](/roadmap), with a diagram |
| `wiki-project-manager` | Cuts work into small steps, says what is next, blocked and at risk |
| `wiki-architect` | Designs and reviews the architecture of a system, with diagrams. For patterns inside the code, use the next one |
| `wiki-pattern-builder` | Advises on patterns and architecture, and refactors to them |
| `wiki-conventions-builder` | Keeps the rules and the philosophy you choose, and checks if the code follows them |
| `wiki-reference-builder` | Makes reference pages of a directory, code or PDFs |
| `wiki-llmstxt-builder` | Writes the `llms.txt` of a site |
| `wiki-agent-builder`, `wiki-skill-builder`, `wiki-plugin-builder` | Make more of them |
| `wiki-improver` | Improves skills, agents and tools that made a mistake |

The AI tool chooses one by itself, or you name it: "use wiki-discovery to find what is missing".

```bash
wikijs agent install claude codex
wikijs agent learn wiki-discussion "Answer in the language of the page."   # or "all"
```

Each one is a `.yml` file in `.wikijs/agents` in your home directory, which you can change. Afterwards, run `wikijs agent install` again, or
`wikijs plugin build` if you use the plugin.

## Skills

`wikijs skill add` shows a list to choose from, for Java, Rust, domain-driven design, iOS, Fluent and others. These come from this project:

- `wikijs`: how to work with your wiki
- `design-patterns`: which pattern or architecture fits, or none
- `mermaid`: diagrams as text. The tool `mermaid_check` checks them with Mermaid itself, and needs Node.js
- `schema-model`, for [schema-model](https://github.com/joshuasalcedo-dev/schema-model): models, rules and lifecycles as data
- `value-object`, for [value-object](https://github.com/joshuasalcedo-dev/value-object): Email, Money, Iban and others that check themselves

## Plugins

```bash
wikijs plugin install
```

Builds the plugin `wikijs` with all agents and the skills above, and adds it to Claude Code and Codex. In Claude Code, the names then start with
`wikijs:`, such as `wikijs:wiki-discovery`. Codex plugins only have skills, so its agents come from `wikijs agent install codex`.

For your own plugin, add a file next to `wikijs.yml` in `.wikijs/plugins`, with the name of the plugin, such as `acme-docs.yml`:

```yaml
name: acme-docs
description: How we write documentation at Acme.
agents: [wiki-discovery, wiki-discussion]
skills: [value-object]
```

`wikijs plugin build` builds it, and `--to DIRECTORY` puts it where you can publish it. To change a skill of the program, put your version in
`.wikijs/skills/NAME`.
