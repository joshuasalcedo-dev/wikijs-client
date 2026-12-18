# Sites as folders

## Create, choose or extend a site

```bash
wikijs site init
```

To see all your sites and to create one, you need an [API key](/command-line/sign-in). With it, you get a list. Arrow keys move, typing searches, and Enter chooses:

- **A new site** asks for a hostname, a title and a folder. With a Cloudflare token, it also leads the hostname to your wiki. It shows all
  steps first, and does nothing without your yes.
- **A site that is there** asks what you want to do:
  - *Migrate it to a folder* copies its pages to your computer, and keeps both the same from then on.
  - *Add a page* asks below which page it goes, for a title, and for a file with the text. It never replaces a page that is there.

## Keep both the same

```bash
wikijs site sync            # all sites that have a folder
wikijs site sync --watch    # goes on until Ctrl+C
wikijs site sync --dry-run  # only shows what would happen
wikijs site list            # your sites and their folders
```

| In the folder | What it is |
|---|---|
| `guides/install/index.md` | The page `guides/install` |
| `[files]` | Files that are uploaded. Links to them in your pages lead to the uploaded ones |
| `AGENTS.md` | How AI tools should behave for this site. Never a page |
| `.site/site.toml` | Settings, such as `ignore` for paths that stay out of the wiki |
| `sitemap.json` | Which file is which page. Made by the sync |

Only Markdown pages in the main language of the site are synced. A page that changed on both sides stays as it is until you choose with `--keep=mine` or `--keep=wiki`. Nothing is deleted without
`--delete`.

The usual place is `.wikijs/sites` in your home directory. A folder can also be somewhere else, such as in the project it documents.
