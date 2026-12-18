package io.joshuasalcedo.wikijs.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** With the real Mermaid, so it needs Node.js and the internet. */
class MermaidToolIT {

    private final JsonMapper json = new JsonMapper();
    @TempDir
    private Path directory;

    private JsonNode check(String text) {
        ObjectNode result = MermaidTool.call(directory, json.createObjectNode().put("text", text));
        String answer = result.at("/content/0/text").asString();
        return result.path("isError").asBoolean(false) ? json.createObjectNode().put("error", answer)
                : json.readTree(answer);
    }

    @Test
    void saysWhatIsWrongWithADiagram() throws Exception {
        assertThat(check("# Only text").path("error").asString()).contains("no diagram");
        JsonNode page =
                check("# Page\n\n```mermaid\nflowchart LR\n  a[\"x (y)\"] --> b\n```\n\n```mermaid\nflowchart LR\n"
                + "  a[x (y)] --> b\n```\n");
        assertThat(page.path("fine").asBoolean()).isFalse();
        assertThat(page.at("/diagrams/0/type").asString()).startsWith("flowchart");
        assertThat(page.at("/diagrams/1/error").asString()).contains("line 2");
        assertThat(page.at("/diagrams/1/startsAtLine").asInt()).isEqualTo(9);

        // The diagrams that this project has itself.
        for (String file : new String[]{"../Home/roadmap/index.md", "../skills/mermaid/SKILL.md"}) {
            JsonNode own = check(Files.readString(Path.of(file)));
            assertThat(own.path("fine").asBoolean()).as(own.toString()).isTrue();
        }
    }
}
