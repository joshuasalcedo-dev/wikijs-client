# Instructions for AI tools

A Java library, Spring Boot starters and a command line program for Wiki.js 3. Java 25, Maven.

The documentation is the folder `Home`, which is synced with https://wikijs.joshuasalcedo.io. If you cannot open a link to that site, read the file:
`/conventions/java` is `Home/conventions/java/index.md`.

- Build and test: `mvn package`. With a real Wiki.js, which needs Docker: `mvn -Pintegration verify`.
- Change the conventions below in `Home/conventions/index.md`. Then run `wikijs site sync Home` and `wikijs repo sync`.

<!-- wiki: wikijs.joshuasalcedo.io/conventions f91c9099 -->
## Conventions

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

More: [Philosophy](https://wikijs.joshuasalcedo.io/conventions/philosophy), [design patterns](https://wikijs.joshuasalcedo.io/conventions/patterns), [Java](https://wikijs.joshuasalcedo.io/conventions/java), [the program](https://wikijs.joshuasalcedo.io/conventions/program), [tests](https://wikijs.joshuasalcedo.io/conventions/testing),
[decisions and their reasons](https://wikijs.joshuasalcedo.io/decisions), [roadmap](https://wikijs.joshuasalcedo.io/roadmap), [how to build](https://wikijs.joshuasalcedo.io/contributing)
<!-- /wiki -->
