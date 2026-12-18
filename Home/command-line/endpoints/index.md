# Commands for every endpoint

Each method of Wiki.js has a command. Its name follows the HTTP method and the path:

```bash
wikijs --help                                         # all groups
wikijs pages --help                                   # all commands for pages
wikijs pages get-search --query docker --limit 5
wikijs assets post --file photo.png --file-name photo.png
```

Answers are JSON. Use `--output FILE` to save one to a file. If something fails, the message says why, and the exit code is not 0.

| To give | Write |
|---|---|
| A whole input, with fields that have no option | `--body='{"title": "New"}'` |
| A value from a file | `--body=@page.json` |
| A value from another program | `--body=@-` |
| Another site | `--site=docs.example.com` |

## Make a page of a file

```bash
wikijs add install.md --path=guides/install --tags=setup,docker
```

It takes Markdown, AsciiDoc and HTML, and updates the page if there is one at that path. The title is the first heading.

For many files, [a folder for the site](/command-line/sites) is easier.
