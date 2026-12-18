# Instructions for AI tools

This is the folder of the wiki "WikiJS Java Client", at https://wikijs.joshuasalcedo.io. A page is a directory with an `index.md`, and files go in
`[files]`. After a change, run `wikijs site sync`.

A discussion, question or proposal is a comment on the page it is about, not a new page.

## For this wiki

The readers are Java developers who use the library, and people who use the `wikijs` program.

- Write plain, short sentences in English. Start each page with what it is for, then an example that can be copied.
- Only document what the code does now. Check commands with `wikijs COMMAND --help`, and code by compiling it.
- The source is https://github.com/joshuasalcedo-dev/wikijs-client. When a change there affects a page, change the page with it.
- If something about tokens, versions or installing changes, it is in one place: `command-line/sign-in`, `java`, `command-line/install`. Link to it.
- `conventions` has the rules for working on the code. Read it before you change the code, and add rules the maintainer states.
- The site can be read by everyone. Never write tokens, keys, email addresses, paths on somebody's computer or private hostnames.
  Use `docs.example.com` in examples.
