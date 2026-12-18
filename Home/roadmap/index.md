# Roadmap

What comes next, one step at a time. Each is a commit of its own that works.

```mermaid
flowchart LR
    talk["Conversations in the wiki (done)"]:::done --> resume["Resume a session (done)"]:::done
    resume --> find["One place to find sites and pages (next)"]:::next
    resume --> try["Agents on real work (next)"]:::next
    find --> tools["One list of AI tools (later)"]:::later
    find --> jspecify["@Nullable in the library (later)"]:::later
    try --> release["Release with downloads (later)"]:::later
    jspecify --> release
    classDef done fill:#1b5e20,color:#ffffff
    classDef next fill:#0d47a1,color:#ffffff
    classDef later fill:#e0e0e0,color:#212121
```

## Bugs

| Bug | State |
|---|---|
| `wikijs view` asks to sign in again for each site. Every site had its own browser data, so a session was only known to the site where it began | Repaired on 2026-12-19: all sites of a wiki share it |

Found another one? [Open an issue](https://github.com/joshuasalcedo-dev/wikijs-client/issues).

## Next

1. One place that finds sites and pages, instead of about ten copies, see [design patterns](/conventions/patterns).
2. Try the agents `wiki-migration-builder`, `wiki-memory-sync` and `wiki-resume` on real work, and repair what they get wrong.

## Later, not decided

- One list for the tools that `wikijs mcp run` adds.
- `@Nullable` from JSpecify in the library, checked by the build.
- Only the settings of a site in Git, for private projects. The pages are then downloaded after a clone.
- A release on Maven Central, with downloads of the program.
