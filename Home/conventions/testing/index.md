# Tests

- **Test the important parts,** as listed in the [philosophy](/conventions/philosophy). Not everything needs a test, but those that are there stay.
- **Test commands against a pretended wiki,** a small HTTP server in the test. Why: it also shows what is really sent.
- **If an important part depends on Wiki.js, also test it against a real Wiki.js** in a container. These have names that end with `IT`.
- **Test that nothing bad happens:** no token in the output or at the wrong address, nothing of others replaced, nothing done after "no".
- **JUnit and AssertJ,** without mocks.
- **The name of a test says what it does,** such as `sendsThemToGitHubWithoutLosingWhatSomebodyWroteThere`.
- **If a test fails, find out why.** Do not skip it, and do not run it until it passes by chance.

## These fail when you forget something

| Test | Means |
|---|---|
| The number of commands in `WikiJsCliTest` | You added or removed a subcommand. Change the number |
| The skill in `WikiJsCliTest` | `skills/wikijs/SKILL.md` and the text in `McpSetup` have to be the same |
| `EveryMethodIT` | Wiki.js refuses other calls than before. `refused.txt` lists those that are expected |

How to run them is in [Contributing](/contributing).
