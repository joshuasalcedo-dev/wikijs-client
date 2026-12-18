# The program

For `wikijs-client-cli`.

## For the user

- **Plain words.** A message says what happened and what to do next. No jargon, and no stack trace.
- **Ask with a list, not with a blank.** Arrow keys, typing to search, Enter. Everything that is asked also has an option, so that scripts and AI tools
  can use it.
- **Do not make the user run what the program or an AI tool can run.**
- **Show first, then do.** What changes a lot has `--dry-run`, or asks before it starts.
- **Never replace or delete what somebody else made.** Stop, say what is there, and offer `--force` if it makes sense.

## Files

| For | Format |
|---|---|
| Settings that people change | TOML |
| Agents and plugins | YAML |
| Pages, skills, instructions | Markdown |
| What only the program writes, such as `sitemap.json` | JSON |

Files of the program stay in `.wikijs` in the home directory. Ask before changing anything else outside of the project. The token is only in
`credentials.json`, and never in output or a file of a project.

## AI tools

- Each tool has its own account, so that people see who wrote something.
- Normal work is allowed: pages, navigation, managing the wiki.
- A permission of the user is needed for: deleting, creating and deleting sites, changing a hostname. See [AI tools](/ai).
- Only the user can: sign in, give permissions, manage accounts and rights, publish something.
- **If fixed rules can do it, make it a command. If something has to be understood or written, make it an agent.** An agent runs the command, and does
  not repeat its work.
