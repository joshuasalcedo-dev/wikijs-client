# Conventions

For everyone who works on the code, people and AI tools.

## Design

- Few dependencies. The library itself stays small, and what only the program needs goes into `wikijs-client-cli`.
- The API classes are generated from `openapi.json` by a script. Do not edit them, change the script.
- Requests run on virtual threads.
- What the wiki refuses is a `WikiJsException`, which is sealed. What a user of the program did wrong is a `CliException` with a sentence that
  says what to do.
- All modules have the version of Wiki.js whose API they are generated from. A fix in between adds a fourth number.

## The program

- Use existing tools instead of copying them, such as `npx skills`.
- Settings for people are TOML, and agents and plugins are YAML. JSON is only for data that the program makes.
- Files of the program stay in `.wikijs` in the home directory.
- Ask before changing something outside of it, and never replace what somebody else made.
- Normal work in the wiki is allowed for AI tools. Creating and deleting sites, changing hostnames and deleting a lot need a permission.
- Never print or save a token anywhere but in `credentials.json`.

## Tests

- Every command has a test against a pretended wiki. What depends on Wiki.js also has one against a real Wiki.js in a container.
- A new subcommand changes the number in `WikiJsCliTest`.
- `skills/wikijs/SKILL.md` has to be the same as the one in `McpSetup`.
