# Decisions

Why some things are the way they are. If you want to change one, check whether its reason is still true.

## Versions follow Wiki.js

All modules have the version of the Wiki.js whose API they are generated from. The version then says which wiki it fits. A version of its own, or the one of
Spring Boot for the starters, would need a table to find the right one. Fixes in between add a fourth number.

## The API is generated

326 methods written by hand would have mistakes, and be out of date with the next Wiki.js. The errors are missing in the description of the API, so a script
[collects them](/contributing) from a running Wiki.js.

## GraphQL comes from the Java types

The schema is made when the application starts, from the same records as the Java API. A schema file would be a second source that gets out of step.

## Skills are installed with `npx skills`

The official tool knows where each AI tool wants its skills. The price is that it needs Node.js.

## Each AI tool has its own account

Otherwise all pages and comments of an AI would have the name of a person. It also makes it possible to take back the access of one tool.

The account gets the logo of the tool as its picture. Only an account itself can change its picture, so the program does it while it is signed in to create the token.
For an account that exists already, it asks first, because that replaces the password.

## A site is a folder

Pages are Markdown files that are synced, so that people and AI tools can use their usual editors, search and Git. If a page was changed on both sides, the sync
leaves both alone until somebody decides.

## The GitHub wiki is a copy, made by a command

Wiki.js is where pages are changed, and GitHub gets a copy. With two places to edit, they would drift apart. It is a command and not an agent, because converting
links and making a sidebar follows fixed rules, and an AI could change the text.

## Sites and pages are found with `Lookup`

Seven classes of the program did it themselves, and said different things if something was missing. `Lookup` is a Facade (Gang of Four): one small class in front
of the API. The alternative was to leave the copies, and repair each mistake seven times. See [design patterns](/conventions/patterns).

## `wikijs view` shares one session between all sites

A browser keeps the session for each site, but Wiki.js accepts it on all of its sites. So the windows share their data, and a new site gets the session that was used
last. Signing out on one site can therefore sign you out on the others.
