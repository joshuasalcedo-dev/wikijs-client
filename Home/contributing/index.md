# Contributing

Read the [conventions](/conventions) first. You need JDK 25 and Maven. The tests with a real Wiki.js also need Docker, and `wikijs-view` needs Rust.

```bash
mvn package                  # builds everything and runs the quick tests
mvn -Pintegration verify     # also the tests with a real Wiki.js
```

To try the program without installing it:

```bash
java --enable-native-access=ALL-UNNAMED -jar wikijs-client-cli/target/wikijs-client-cli-VERSION-all.jar --help
```

## Scripts

Run them in the root of the project.

| Command | Does |
|---|---|
| `java scripts/GenerateApi.java` | Makes the API classes from `scripts/openapi.json` |
| `java scripts/GenerateApi.java 3.10.1` | The same, with the API of that Wiki.js, which it starts in a container |
| `java scripts/CaptureErrors.java 3.10.1` | Collects the errors that Wiki.js answers with |
| `java scripts/CheckLines.java` | Fails if a line has more than 120 characters |
| `java scripts/UpdateReadme.java` | Writes the current versions into the README |
| `java scripts/PackageCli.java` | Makes the program `wikijs` with its own Java, after `mvn package` |

## Add a command to the program

1. Write the class in `wikijs-client-cli`, with its description and an example in `--help`. Add it in `WikiJsCli`.
2. Decide in `AiCommands` whether AI tools may use it. What is not listed there is refused, except reading from the API.
3. Write tests as in [Tests](/conventions/testing), and change the number of commands in `WikiJsCliTest`.
4. Change the README and the page about it here.

## Change the documentation

The folder `Home` is this site. `wikijs site sync Home` brings it to the wiki, if you have access. Otherwise, change the files and send a pull request.

## Releases

The maintainer makes them. A tag such as `v3.10.1` builds the program for Windows, Linux and macOS.
