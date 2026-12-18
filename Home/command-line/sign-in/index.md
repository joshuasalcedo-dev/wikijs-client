# Sign in

```bash
wikijs auth
```

It asks for the address of your wiki, shows where to create a token, and saves it for all other commands.

## Token and API key

Wiki.js has two kinds, and refuses the first one for most of the administration, also if you are an administrator.

| | Personal access token | API key |
|---|---|---|
| Where you create it | Your profile in the wiki | The administration area |
| Acts as | You | Nobody: it only has rights |
| Needed for | Pages, comments, search, files, AI tools | See below |

`wikijs auth` asks for both, and the API key can be left out. Then these do not work:

- Creating a site, and seeing all your sites in `wikijs site init` and `wikijs site list`
- An own account for each [AI tool](/ai)
- `wikijs mcp allow` and `deny`
- Commands for users, groups and the system

Some endpoints accept neither, and only a browser in which you are signed in: live notes, and your own password, 2FA, passkeys and tokens.

## Where they are saved

In `.wikijs/credentials.json` in your home directory, as plain text. Keep that directory to yourself.

On servers, set these instead. They go before what is saved:

| Variable | |
|---|---|
| `WIKIJS_HOST` | Address of the wiki |
| `WIKIJS_PAT` | The token |
| `WIKIJS_API_KEY` | The API key, if you need it |

If something is refused, see [Troubleshooting](/troubleshooting).
