# GitHub wiki

The folder of a site can also become the wiki of a repository on GitHub, with a sidebar and links that work there:

```bash
wikijs wiki build --github          # only makes the files, so that you can look at them
wikijs wiki build --github --push   # also sends them to GitHub
```

Run it in the repository that has the folder of the site, or name the folder: `wikijs wiki build docs --github`. Outside of a
repository from GitHub, add `--repo OWNER/NAME`. It uses the files in the
folder, so run `wikijs site sync` first to have the newest ones. It needs git, but no login to Wiki.js, so it also works in a build.

## Before the first time

GitHub only makes the wiki of a repository with its first page. Open the tab "Wiki" of the repository, choose "Create the first page", and
save it as it is. The first `--push` replaces it.

## What changes

| In the site | On GitHub |
|---|---|
| `home` | `Home` |
| `java/spring-boot` | `java-spring-boot`, because GitHub has no folders in addresses |
| Folders and pages | The sidebar |
| Links between pages | Lead to the pages on GitHub |
| Images and files that pages use | Copied to the wiki |
| Links to pages that stay out | Lead to the site |

Paths in `ignore` of `.site/site.toml` stay out, and so does `AGENTS.md`.

## Good to know

- Everyone who can see the repository can read these pages, also if the site needs a login.
- It is a copy in one direction. Change the pages in the site. If somebody wrote on GitHub, `--push` stops and says so, and `--force`
  replaces it.
- AI tools can build the files, but only you can send them to GitHub.
