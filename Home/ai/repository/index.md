# Repositories

The wiki and a code repository can feed each other.

| Ask for | Agent | Result |
|---|---|---|
| "Write the README from the wiki" | `wiki-repository` | A README with examples that were run |
| "Start the billing domain as documented" | `wiki-repository` | Packages, types, rules and tests |
| "Update the wiki after the last changes" | `wiki-repository` | Pages that match the code again |
| "What is a good architecture for this?" | `wiki-pattern-builder` | One recommendation, with what it costs |
| "Write down our conventions" | `wiki-conventions-builder` | A page, and the most important ones in `AGENTS.md` |

After a decision on a pattern or an architecture, the AI tool asks whether it should become a convention of the codebase. If you agree, it goes
on the page `conventions`, with a page that explains the decision.

## A page in a file

```bash
wikijs repo add conventions AGENTS.md --site=docs.example.com
```

puts the page between two comments in the file:

```markdown
<!-- wiki: docs.example.com/conventions 3fa9c1d2 -->
...
<!-- /wiki -->
```

Move it where you like. The rest of the file is yours. After a change in the wiki:

```bash
wikijs repo sync            # updates all Markdown files below this directory
wikijs repo sync --check    # for a build: fails if one is not up to date
```

It leaves out hidden folders except `.github`, folders of sites, and those that are generated, such as `target`, `build` and `node_modules`.

If somebody changed the text in the file, it stays, and the command says so. Put the change into the wiki, or use `--force`.

Links to other pages get the full address, and headings move one level down if the file has a title of its own. Everyone who can read
the file can read that text, also if the wiki is private.
