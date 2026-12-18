# Philosophy

What the maintainer chose on 2026-12-19, what it means here, and how it is checked.

| Philosophy | What it means here | Checked by |
|---|---|---|
| **YAGNI** (you aren't gonna need it) | No interface, option or layer before something needs it. Nothing is built "for later" | Review |
| **KISS** (keep it simple) | The simplest solution that works. Clever code needs a comment with its reason | Review |
| **Requirement first** | Before something bigger is built, a page says what is wanted and what is not. Bigger is a new command, a new module, or a change of the public API | Review |
| **Small steps** | A commit does one thing, and works. No second feature before the first one is finished | Review of the commits |
| **Tests for important parts** | See below | Review |
| **Review before commit** | The AI checks its changes against the conventions, and says what it broke | `conventions_check`, then the agent |

If KISS and YAGNI are not enough to decide, the version with less code wins.

## Which parts are important

Something needs a test if it would hurt when it broke:

- What deletes, overwrites or publishes something.
- Sign-in, permissions, and what keeps secrets out.
- The public API of the library, and what talks to Wiki.js.
- A bug that somebody had. The test comes with the repair.

The rest does not need one. Tests that are there stay, see [tests](/conventions/testing).

## If a rule is broken

The AI repairs what it broke itself. It reports older places, and does not touch them. If it breaks a rule on purpose, it says so and why.

## How it is checked

- **What a pattern can find** is in `conventions.yml` at the top of the repository. The AI runs the tool `conventions_check` after it changed code and before a commit. The file can
  only describe what to look for, and cannot run anything.
- **What needs judgement** is checked by the agent `wiki-conventions-builder`. Ask: "check my changes against our conventions". It only reports.

To change this, tell your AI tool, for example "we follow TDD from now on".
