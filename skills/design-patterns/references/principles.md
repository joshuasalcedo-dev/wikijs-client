# Principles, and where each one ends

Use them as reasons in a discussion, not as laws. Most of them contradict another one, so say which one counts more here, and why. If a
project follows one on purpose, it belongs in its conventions, with an example.

## For code

| Principle | Means | Ends where |
|---|---|---|
| KISS | The simplest thing that works | It only hides the difficulty somewhere else |
| YAGNI | Build it when it is needed | It is very expensive to change later: public APIs, stored data, security |
| DRY | Each piece of knowledge is in one place | Two things only look the same by chance, and change for different reasons |
| Single source of truth | One place decides, others are made from it | Copies for speed are fine, if it is clear which one counts |
| Separation of concerns | Things that change for different reasons are apart | Every change touches all of them anyway |
| Loose coupling, Law of Demeter | Know little about others, and do not reach through them | Chains on plain data, streams and builders are fine |
| Composition before inheritance | Use another object instead of extending it | It really is a kind of the other, and both are yours |
| Convention over configuration | Good defaults, and settings for exceptions | Nobody can find out why something happens |
| Least astonishment | It does what its name says, and nothing else | - |
| Fail fast | Stop at the first wrong value, with a clear message | One bad record should not stop the whole import |
| Robustness (Postel) | Strict in what you send, tolerant in what you accept | Wrong input is guessed at and stored. At security borders, be strict |
| Command-query separation | A method changes something or answers something | Doing both at once is needed to be safe, such as taking from a queue |
| Least power | Use the weakest tool that can do it: data, then configuration, then code | The configuration turns into a programming language |

**SOLID**, in short: one reason to change; extend without changing what works; a subtype keeps the promises of its type; small
interfaces; depend on interfaces that belong to the domain. The second and the last one cause most of the needless interfaces, so ask for
the second case first.

**GRASP** answers "which class should do this?": the one that has the data for it, unless that ties things together that should be
apart.

## For systems

| Law | Why it matters for a decision |
|---|---|
| Conway's law | The system will look like the teams. Draw borders where the teams have theirs |
| Gall's law | A complex system that works grew from a simple one that worked. Start with that one |
| Conservation of complexity (Tesler) | Some of it cannot be removed. Decide who has it: the user, the code or the operator |
| CAP | When the network between parts breaks, choose: answer with old data, or do not answer |
| ACID | Inside one database you get it for free. Every split into services gives some of it up |
| Lehman's laws | A system that is used has to change, and gets more complex unless somebody works against it |
| Brooks's law | More people make a late project later |
| Worse is better | Simple and available beats complete and late, if it can be improved |

## For working

| Approach | Fits when | In a codebase, it means |
|---|---|---|
| Test-driven (TDD) | Rules are clear and have many cases | The test is written first, and no code without one |
| Behavior-driven (BDD) | Business and developers misunderstand each other | Examples in the words of the glossary are the tests |
| Domain-driven design (DDD) | The business is the hard part | Names from the glossary, and borders between areas |
| Readme-driven | Others will use it: libraries, tools, APIs | The documentation is written first, and the code follows it |
| Specification by example | Requirements are argued about | Each requirement has an example that runs as a test |
| Secure by design | Always, and most of all with personal data or money | Input is checked at the border, rights are refused by default, secrets never in code |
| Data-oriented design | Speed with a lot of data is the goal | Data is laid out for how it is read. Measure before and after |
| Twelve-factor | It runs in containers or a cloud | Settings from the environment, no state in the process, logs to the output |
| Local-first | It must work without a connection | Data is on the device, and merging is designed from the start |
| Iterative, lean, Kanban, Scrum, XP | Planning work, not code | Small changes that are finished, and often merged |
| Waterfall, formal methods | Mistakes are very expensive, such as in medical devices | Specification and proof before code |

## Warning signs with a name

- **Big ball of mud:** everything knows everything. Start with one border, around the part that changes most.
- **Yo-yo problem:** you jump up and down a class hierarchy to understand one method. Flatten it.
- **Cowboy coding:** nobody agreed on anything. A page with five conventions helps more than a process.
- **Ninety-ninety rule:** the last tenth takes as long as the rest. Plan for errors, migration and operation.

A longer list is on [Wikipedia](https://en.wikipedia.org/wiki/List_of_software_development_philosophies).
