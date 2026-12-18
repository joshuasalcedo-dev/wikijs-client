# Install

`wikijs` brings its own Java, so there is nothing else to install.

There is no release with a download yet. Until then, build it. You need JDK 25, Maven, and Rust if you want `wikijs view`:

```bash
git clone https://github.com/joshuasalcedo-dev/wikijs-client.git
cd wikijs-client
mvn package
cargo build --release --manifest-path wikijs-view/Cargo.toml    # only for "wikijs view"
java scripts/PackageCli.java
```

The program is then in `wikijs-client-cli/target/dist`. Keep its folder together, and add the folder of the program to your `PATH`:

| System | Program |
|---|---|
| Windows | `wikijs\wikijs.exe` |
| Linux | `wikijs/bin/wikijs` |
| macOS | `wikijs.app/Contents/MacOS/wikijs` |

It is not signed, so Windows and macOS may warn about it.

Next: [Sign in](/command-line/sign-in)
