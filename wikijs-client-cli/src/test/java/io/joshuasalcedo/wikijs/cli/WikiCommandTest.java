package io.joshuasalcedo.wikijs.cli;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** With a directory instead of GitHub. */
class WikiCommandTest {

    private static final String WIKI = "https://github.com/acme/shop/wiki";
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final StringWriter err = new StringWriter();
    @TempDir
    private Path directory;
    private Path site;
    private Path built;

    @BeforeEach
    void start() throws Exception {
        site = directory.resolve("shop/docs");
        built = directory.resolve("built");
        write(".site/site.toml", "hostname = \"docs.example.com\"\nignore = [\"drafts\"]\n");
        write("index/index.md",
                "# Shop\n\n[Boot](/java/boot#start) [Home](/) [Site](https://docs.example.com/en/java/boot?x=1)"
                + " [Draft](/drafts/new) [Other](https://example.org/java)\n\n```\n[Code](/java/boot)\n```\n");
        write("java/boot/index.md", "# Boot [x]\n\n![Plan](../../[files]/plan.png) ![Old](/_files/files/plan.png)"
                + " [Home](../../index/index.md)\n");
        write("java-boot.md", "# The same name\n");
        write("drafts/new/index.md", "# Secret\n");
        write("AGENTS.md", "For AI\n");
        write("[files]/plan.png", "PNG");
        write("[files]/unused.png", "PNG");
        write("sitemap.json", "{\"files\":{\"[files]/plan.png\":{\"url\":\"/_files/files/plan.png\"}}}");
        git(directory.resolve("shop"), "init", "--quiet");
        git(directory.resolve("shop"), "remote", "add", "origin", "git@github.com:acme/shop.git");
    }

    private void write(String name, String text) throws Exception {
        Path file = site.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static String git(Path where, String... arguments) throws Exception {
        List<String> command = new ArrayList<>(List.of("git", "-c", "user.name=Test", "-c",
                "user.email=test@example.com",
                "-c", "commit.gpgsign=false"));
        command.addAll(List.of(arguments));
        Process process = new ProcessBuilder(command).directory(where.toFile()).redirectErrorStream(true).start();
        String text = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(process.waitFor()).as(text).isZero();
        return text;
    }

    private int build(String... options) {
        List<String> command = new ArrayList<>(List.of("wiki", "build", site.toString(), "--github", "--to=" + built));
        command.addAll(List.of(options));
        out.reset();
        err.getBuffer().setLength(0);
        return WikiJsCli.commandLine(Map.of("GIT_CONFIG_COUNT", "2",
                        "GIT_CONFIG_KEY_0", "url." + directory.resolve("github").toUri() + ".insteadOf",
                        "GIT_CONFIG_VALUE_0", "git@github.com:acme/",
                        "GIT_CONFIG_KEY_1", "commit.gpgsign", "GIT_CONFIG_VALUE_1", "false"),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new Credentials.Store(directory.resolve("home/credentials.json")), () -> null)
                .setErr(new PrintWriter(err, true)).execute(command.toArray(String[]::new));
    }

    private String output() {
        return out.toString(StandardCharsets.UTF_8) + err;
    }

    @Test
    void makesPagesLinksFilesAndASidebar() throws Exception {
        assertThat(build()).as(output()).isZero();
        assertThat(output()).contains("Built 3 pages", "Nothing was sent");
        // Paths are sorted, so it is always the same one that gets the number.
        assertThat(built.resolve("Home.md")).content().contains("[Boot](" + WIKI + "/java-boot-2#start)", "[Home]("
                + WIKI + "/Home)",
                "[Site](" + WIKI + "/java-boot-2)", "[Draft](https://docs.example.com/drafts/new)",
                "[Other](https://example.org/java)", "[Code](/java/boot)");
        assertThat(built.resolve("java-boot-2.md")).content().contains("![Plan](" + WIKI + "/files/plan.png)",
                "![Old](" + WIKI + "/files/plan.png)", "[Home](" + WIKI + "/Home)");
        assertThat(built.resolve("_Sidebar.md")).content()
                .isEqualTo("- [Shop](" + WIKI + "/Home)\n- java\n  - [Boot \\[x\\]]("
                + WIKI + "/java-boot-2)\n- [The same name](" + WIKI + "/java-boot)\n");
        assertThat(built.resolve("files/plan.png")).exists();
        try (var all = Files.walk(built)) {
            assertThat(all.filter(Files::isRegularFile)).hasSize(6); // No draft, instructions or unused file.
        }

        // What is gone in the site is gone here as well, but nothing that belongs to others.
        Files.delete(site.resolve("java-boot.md"));
        assertThat(build()).isZero();
        assertThat(built.resolve("java-boot-2.md")).doesNotExist();
        assertThat(built.resolve("java-boot.md")).exists();
        Files.delete(built.resolve("_Footer.md"));
        assertThat(build()).isEqualTo(1);
        assertThat(output()).contains("other files");
        assertThat(built.resolve("java-boot.md")).exists();
    }

    @Test
    void refusesWhatWouldGoWrong() throws Exception {
        assertThat(build("--repo=nonsense")).isEqualTo(1);
        assertThat(build("--to=" + site.resolve("out"))).isNotZero();
        write("java-boot.md", "[Key](.site/site.toml)\n");
        assertThat(build("--push")).isEqualTo(1);
        assertThat(output()).contains("not meant for others", "Nothing was sent").doesNotContain("Cannot open");
        assertThat(built.resolve(".site")).doesNotExist();
    }

    @Test
    void sendsThemToGitHubWithoutLosingWhatSomebodyWroteThere() throws Exception {
        assertThat(build("--push")).isEqualTo(1);
        assertThat(output()).contains("Create the first page");

        Path github = Files.createDirectories(directory.resolve("github/shop.wiki.git"));
        git(github, "init", "--quiet", "--bare", "--initial-branch=master");
        Path person = directory.resolve("person");
        git(directory, "clone", "--quiet", github.toString(), person.toString());
        Files.writeString(person.resolve("Home.md"), "Welcome to the shop wiki!\n");
        git(person, "add", "-A");
        git(person, "commit", "-m", "Initial Home page");
        git(person, "push", "origin", "HEAD");

        assertThat(build("--push")).as(output()).isZero();
        assertThat(output()).contains("Sent to " + WIKI);
        assertThat(git(github, "show", "master:Home.md")).startsWith("# Shop");
        assertThat(git(github, "log", "-1", "--format=%s", "master"))
                .startsWith("Update from https://docs.example.com");
        assertThat(build("--push")).isZero();
        assertThat(output()).contains("the same already");

        git(person, "pull", "--quiet");
        Files.writeString(person.resolve("Home.md"), "Written on GitHub\n");
        git(person, "commit", "-a", "-m", "My change");
        git(person, "push", "origin", "HEAD");
        assertThat(build("--push")).isEqualTo(1);
        assertThat(output()).contains("My change", "--force");
        assertThat(git(github, "show", "master:Home.md")).startsWith("Written on GitHub");
        assertThat(build("--push", "--force")).isZero();
        assertThat(git(github, "show", "master:Home.md")).startsWith("# Shop");
    }
}
