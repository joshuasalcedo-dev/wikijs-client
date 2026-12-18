# Conventions

The rules for working on the code, for people and AI tools. These are the most important ones, and the pages below have the rest.

- **Few dependencies.** Look for what is there before you add one. What only the program needs goes into `wikijs-client-cli`.
- **Do not edit generated code.** Everything in `io.joshuasalcedo.wikijs.api` comes from `scripts/GenerateApi.java`. Change the script.
- **Typed, not maps.** Requests and responses are records.
- **Errors are sealed.** What goes wrong with the wiki is a `WikiJsException`. What a user of the program can fix is a `CliException` that says
  what to do.
- **Use existing tools** instead of copying what they do, such as `npx skills` and git.
- **Test with a real Wiki.js** what depends on Wiki.js. Never weaken or delete a test to make it pass.
- **No secrets** in code, tests, documentation or output.
- **Nothing is published without the maintainer:** no push, no release, no public page.
- **Simple, and only what is needed** (KISS, YAGNI). Nothing is built "for later".
- **Say what is wanted before you build something bigger,** then take small steps that each work.
- **Check your changes before a commit** with `conventions_check`. Repair what you broke, and report older places.
- **Change the documentation with the code.**

More: [Philosophy](/conventions/philosophy), [design patterns](/conventions/patterns), [Java](/conventions/java), [the program](/conventions/program), [tests](/conventions/testing),
[decisions and their reasons](/decisions), [roadmap](/roadmap), [how to build](/contributing)
