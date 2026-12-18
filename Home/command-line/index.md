# Command line

`wikijs` has a command for every method of the [Java library](/java), and more for daily work. It brings its own Java.

```bash
wikijs auth                                  # sign in once
wikijs add install.md --path guides/install  # make a page of a file
wikijs pages get-search --query docker       # every endpoint has a command
wikijs --help
```

Answers of the endpoints are JSON. With several sites, `--site docs.example.com` chooses one.

- [Install](/command-line/install) and [sign in](/command-line/sign-in)
- [Commands for every endpoint](/command-line/endpoints): how to give values, and use it in scripts
- [Sites as folders](/command-line/sites): create sites, and keep their pages as files
- [Search and graph](/command-line/graph): find passages, and see how pages are connected
- [GitHub wiki](/command-line/github): copy a site to the wiki of a repository
- [Repositories](/ai/repository): put pages into files such as `AGENTS.md`
- [Schemas](/ai/schemas): design and check data models
- [AI tools](/ai): connect them, and decide what they may do

`wikijs view` opens a site in a window of its own, and remembers where you were. Sign in once, for all sites of your wiki. The session is kept in
`.wikijs/view` in your home directory.
