---
name: mermaid
description: Draw diagrams as text with Mermaid (mermaid.js) that render in Wiki.js, GitHub and most Markdown viewers. Use for flowcharts, sequence diagrams, class, state and entity relationship diagrams, C4 architecture, roadmaps, timelines, Gantt charts and Git graphs, and to repair a Mermaid diagram that does not render.
---

# Mermaid diagrams

A diagram has to answer one question. Write that question down first. If a list or a table answers it as well, use that.

## Which one

| Question | Type | Starts with |
|---|---|---|
| What happens in which order, with decisions? What depends on what? | Flowchart | `flowchart LR` or `flowchart TD` |
| Who calls whom, and when? | Sequence | `sequenceDiagram` |
| Which states are there, and what leads to the next? | State | `stateDiagram-v2` |
| Which data is there, and how does it belong together? | Entity relationship | `erDiagram` |
| Which classes are involved in a pattern? | Class | `classDiagram` |
| Which systems and people are involved? | Flowchart with `subgraph`, or C4 (experimental) | `flowchart TB`, `C4Context` |
| What was or is planned when? Only with real dates | Timeline, Gantt | `timeline`, `gantt` |
| How do branches and releases work? | Git graph | `gitGraph` |

## In a page

Put it into a code block with the language `mermaid`, and one sentence above it that says what it shows:

````markdown
```mermaid
flowchart LR
    plan["Write the requirement"] --> build["Build a small step"]
    build --> check{"Does the check pass?"}
    check -->|yes| push["Commit and push"]
    check -->|no| build
```
````

## Rules that prevent most errors

- Put every label into double quotes: `a["Sign in (PAT)"]`. Brackets, colons, slashes and commas break it otherwise.
- A double quote in a label is `#quot;`, and a line break is `<br/>`.
- IDs are short words without spaces: `api`, `db`. Never use `end` as an ID: it closes a `subgraph`.
- An ID that starts with `o` or `x` directly after `---` changes the arrow: write a space, `a --- ops`.
- Comments stand on a line of their own, and start with `%%`.
- In a `sequenceDiagram`, a `;` in a text ends it. In a `gantt` or `timeline`, a `:` separates the fields.
- In an `erDiagram`, write `CUSTOMER ||--o{ ORDER : places`: the label after the colon is needed.

## Rules that make it readable

- At most about 15 boxes. Split a bigger one, or leave out what does not answer the question.
- Say with words what a line means: `-->|publishes|`.
- Never show a state by color alone. Write it into the label too. Set the text color together with the background, so that it can be
  read in light and dark:

```mermaid
flowchart LR
    a["Facade (done)"]:::done --> b["Registry (next)"]:::next --> c["JSpecify (later)"]:::later
    classDef done fill:#1b5e20,color:#ffffff
    classDef next fill:#0d47a1,color:#ffffff
    classDef later fill:#e0e0e0,color:#212121
```

## Check it

If there is a tool `mermaid_check` (from the program `wikijs`), run it with the text of the diagram before you save it, and repair what it
reports. Without it, say that the diagram was not checked. Only use what you know from the code or the wiki, and do not draw parts that you guess.
