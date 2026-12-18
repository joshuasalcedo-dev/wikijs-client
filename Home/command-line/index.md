# Command line

`wikijs` has a command for every method of the [Java library](/java), and more for daily work. It brings its own Java.

```bash
wikijs auth                                  # sign in once
wikijs add install.md --path guides/install  # make a page of a file
wikijs pages get-search --query docker       # every endpoint has a command
wikijs --help
```

Answers of the endpoints are JSON. With several sites, `--site docs.example.com` chooses one.

- [Sites as folders](/command-line/sites): create sites, and keep their pages as files
- [Search and graph](/command-line/graph): find passages, and see how pages are connected
- [GitHub wiki](/command-line/github): copy a site to the wiki of a repository
- [AI tools](/ai): connect them, and decide what they may do

`wikijs auth` saves the token, and an API key if you want to manage sites, in `.wikijs/credentials.json` in your home directory. It is
plain text, so keep that directory to yourself. On servers, use `WIKIJS_HOST` and `WIKIJS_PAT` instead.
