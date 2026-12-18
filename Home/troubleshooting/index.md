# Troubleshooting

| What you see | Why, and what to do |
|---|---|
| 401 for every request | The API of a new Wiki.js is off. Turn it on in the administration area |
| 401 or 403, although you are an administrator | Wiki.js refuses personal tokens for the administration. [Add an API key](/command-line/sign-in) |
| 403 for one kind of request | The token lacks the scope for it. Scopes are chosen when you create the token |
| "The saved token is for ..." | You are signed in to another wiki. Run `wikijs auth`, or set `WIKIJS_PAT` |
| A new page is empty | It was not rendered, see [Pages](/java/pages). Or Wiki.js lacks its Puppeteer extension |
| An AI tool cannot connect | An administrator has to turn on the MCP server of the wiki, and the token needs an `mcp` scope |
| An AI tool stops working after a year | Its token has expired. Run `wikijs mcp install` again |
| Comments of an AI have your name | There was no API key when you connected it. Add one with `wikijs auth`, then run `wikijs mcp install` again |
| "changed in the folder and in the wiki" | Look at both, then use `--keep=mine` or `--keep=wiki` with `wikijs site sync` |
| A page is missing in the folder | Only Markdown pages in the main language of the site are synced |
| A change to an agent has no effect | Run `wikijs agent install` again, or `wikijs plugin build` if you use the plugin. Then restart the AI tool |
| Visitors get "page does not exist" | Guests may not read the site. Change that in the groups of the wiki |

Still stuck? [Open an issue](https://github.com/joshuasalcedo-dev/wikijs-client/issues), without tokens in it.
