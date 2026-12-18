# Conversations and memory

`wikijs talk` keeps what you discuss with Claude Code in the wiki, and what came out of it.

```bash
wikijs talk on     # in the directory of your project
wikijs talk off
```

| What | Where | Who does it |
|---|---|---|
| What you and Claude said, and when | A thread in the comments of the page you talk about, or of the page `discussions` | A hook, after each answer |
| What was decided or learned | The page it belongs to, such as `conventions` or `decisions`. Everything else on the page `memory` | The agent `wiki-memory-sync` |

What you write is posted with **your** account, and the answers with the account of **Claude**. Each comment starts with the time at which it was said.

Claude starts the agent itself when there is something worth keeping. You can also ask: "sync your memory to the wiki". In the next session, Claude
reads the page `memory` when it needs it.

## When you come back

At the start of a new session, Claude starts the agent `wiki-resume`. It reads what changed in the wiki, the last conversations and the commits, and says in a few
lines what is new, decided and open. You can also ask at any time: "where were we?"

## What stays out

- A message that starts with `private:`, and the answer to it.
- What you did not type: reports of agents, pasted text, commands such as `/clear`, and the work between the answers.
- Passwords, tokens, email addresses and the values in `.env`, as far as they are recognized. **Do not rely on that.**
- From the memory: what is only about a person, and what is marked as internal.

Everyone who can read the site can read the conversations. They are not copied to a [GitHub wiki](/command-line/github), but the pages are.

## How it works

An agent cannot see your conversation, and only runs when somebody starts it. So a hook writes down the exact words and the time, and the agent does
the part that needs thinking.

`wikijs talk on` adds the hook to `.claude/settings.local.json` of the project. That file is only for you, and is kept out of Git, so others who work on the
project decide for themselves. Posting happens in the background, also if you close Claude. If the wiki cannot be reached, it is done the next time.

It needs `wikijs auth`, and the folder of a [site](/command-line/sites) in the project, or `--site=docs.example.com`. If Claude has no account of its own,
its answers are posted with yours and start with "Claude:". If something is missing in the wiki, look in `.wikijs/talk/problems.log` in your home directory.

This only works with Claude Code so far.
