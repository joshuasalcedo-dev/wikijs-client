package io.joshuasalcedo.wikijs.cli;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConventionsToolTest {

    private final JsonMapper json = new JsonMapper();
    @TempDir
    private Path project;

    @BeforeEach
    void start() throws Exception {
        git("init", "-q");
        Files.writeString(project.resolve(".gitignore"), ".env\n");
        Files.writeString(project.resolve(".env"), "import a.*;\n");
        Files.createDirectories(project.resolve("src/generated"));
        Files.writeString(project.resolve("src/Old.java"), "import old.*;\n");
        Files.writeString(project.resolve("src/generated/Api.java"), "import api.*;\n");
        Files.writeString(project.resolve("conventions.yml"), """
                philosophy: [YAGNI]
                rules:
                  - rule: No wildcard imports
                    why: You cannot see where a name comes from
                    files: "**/*.java"
                    except: ["src/generated/**"]
                    forbid: '^import .*\\*;'
                  - rule: Small classes
                    files: "**/*.java"
                    mostLines: 3
                    mostCharacters: 30
                  - rule: Every page has a title
                    files: "*.md"
                    require: "^# "
                """);
        git("add", ".");
        git("-c", "user.name=a", "-c", "user.email=a@example.com", "commit", "-qm", "a");
        Files.writeString(project.resolve("New.java"), "import neu.*;\n\n\n// " + "x".repeat(40) + "\n");
        Files.writeString(project.resolve("page.md"), "No title\n");
        git("add", "page.md"); // Not committed yet, so it counts as well.
    }

    private void git(String... arguments) throws Exception {
        List<String> command = new java.util.ArrayList<>(List.of("git"));
        command.addAll(List.of(arguments));
        // Not with inheritIO: Git then waits for the input, which the test runner is reading.
        Process process = new ProcessBuilder(command).directory(project.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes());
        assertThat(process.waitFor()).as(output).isZero();
    }

    private JsonNode call(boolean all) {
        ObjectNode result = ConventionsTool.call(json.createObjectNode().put("directory", project.toString())
                .put("all", all));
        String text = result.at("/content/0/text").asString();
        return result.path("isError").asBoolean(false) ? json.createObjectNode().put("error", text)
                : json.readTree(text);
    }

    private static List<String> places(JsonNode answer) {
        return answer.path("broken").valueStream()
                .map(each -> each.path("file").asString() + ":" + each.path("line").asInt()).toList();
    }

    @Test
    void findsWhatBreaksARule() {
        JsonNode changed = call(false);
        assertThat(changed.at("/philosophy/0").asString()).isEqualTo("YAGNI");
        assertThat(places(changed)).containsExactly("New.java:1", "New.java:4", "New.java:1", "page.md:1");
        assertThat(changed.at("/broken/0/why").asString()).contains("where a name comes from");
        assertThat(places(call(true))).contains("src/Old.java:1").hasSize(5)
                .noneMatch(place -> place.contains("generated") || place.contains(".env"));
    }

    @Test
    void saysWhatIsWrongWithTheFile() throws Exception {
        Path file = project.resolve("conventions.yml");
        Files.writeString(file, "rules: [{rule: A, files: '*', forbid: '('}]");
        assertThat(call(false).path("error").asString()).contains("\"A\"");
        Files.writeString(file, "rules: [{rule: A, files: '*', run: 'rm'}]");
        assertThat(call(false).path("error").asString()).contains("run");
        Files.writeString(file, "rules: [{rule: A, files: '*'}]");
        assertThat(call(false).path("error").asString()).contains("one of forbid");
        Files.delete(file);
        assertThat(call(false).path("error").asString()).contains("There is no conventions.yml");
    }
}
