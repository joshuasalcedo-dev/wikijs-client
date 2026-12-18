package io.joshuasalcedo.wikijs.cli;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A tool for AI that checks Mermaid diagrams with Mermaid itself, which is downloaded with npm the first time. */
final class MermaidTool {

    static final String NAME = "mermaid_check";
    private static final JsonMapper JSON = new JsonMapper();
    /** The scripts of packages are not run when they are installed. */
    private static final List<String> INSTALL = List.of("npm", "install", "--ignore-scripts", "--no-audit", "--no-fund",
            "--save-exact", "mermaid@13.0.0", "jsdom@31.3.0");
    private static final Pattern BLOCK = Pattern.compile("(?ms)^[ \\t]*(`{3,}|~{3,})mermaid[^\\n]*\\n(.*?)^[ \\t]*\\1");

    private MermaidTool() {
    }

    private record Diagram(int line, String text) {
    }

    static JsonNode tool() {
        try (InputStream in = resource("mermaid-tool.json")) {
            return JSON.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static InputStream resource(String name) {
        return MermaidTool.class.getResourceAsStream(name);
    }

    /** @param home where Mermaid is kept */
    static ObjectNode call(Path home, JsonNode arguments) {
        try {
            return AiCommands.result(JSON.writeValueAsString(check(home,
                    arguments.path("text").asString(""))), false);
        } catch (CliException e) {
            return AiCommands.result(e.getMessage(), true);
        } catch (IOException e) {
            return AiCommands.result("The diagram was not checked: " + e.getMessage(), true);
        }
    }

    private static ObjectNode check(Path home, String text) throws IOException {
        List<Diagram> diagrams = diagrams(text);
        if (diagrams.isEmpty()) {
            throw new CliException("There is no diagram in the text");
        }
        install(home);
        ArrayNode input = JSON.createArrayNode();
        diagrams.forEach(diagram -> input.add(diagram.text()));
        JsonNode answers = JSON.readTree(run(home, 60, JSON.writeValueAsString(input), List.of("node", "check.mjs")));
        ObjectNode result = JSON.createObjectNode();
        boolean fine = true;
        ArrayNode list = result.putArray("diagrams");
        for (int i = 0; i < diagrams.size(); i++) {
            ObjectNode answer = (ObjectNode) answers.get(i);
            fine &= !answer.has("error");
            list.add(answer.put("startsAtLine", diagrams.get(i).line()));
        }
        return result.put("fine", fine);
    }

    /** Those of a page, or the text itself. */
    private static List<Diagram> diagrams(String text) {
        String page = text.replace("\r\n", "\n");
        List<Diagram> found = new ArrayList<>();
        Matcher block = BLOCK.matcher(page);
        while (block.find()) {
            found.add(new Diagram((int) page.substring(0, block.start(2)).lines().count() + 1, block.group(2)));
        }
        if (found.isEmpty() && !page.isBlank() && !page.stripLeading().startsWith("#")) {
            found.add(new Diagram(1, page));
        }
        return found;
    }

    private static void install(Path home) throws IOException {
        Files.createDirectories(home);
        // Each time, so that a newer version of this program brings its own.
        try (InputStream in = resource("mermaid-check.mjs")) {
            TextFiles.write(home.resolve("check.mjs"), new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        Path done = home.resolve("installed.txt");
        String packages = String.join(" ", INSTALL);
        if (Files.exists(done) && Files.readString(done).equals(packages)) {
            return;
        }
        Files.writeString(home.resolve("package.json"), "{\"private\": true}\n");
        List<String> command = new ArrayList<>(INSTALL);
        if (System.getProperty("os.name").startsWith("Windows")) {
            command.addAll(0, List.of("cmd.exe", "/c")); // There, npm is a script.
        }
        run(home, 240, "", command);
        Files.writeString(done, packages);
    }

    private static String run(Path directory, int seconds, String input, List<String> command) throws IOException {
        Path out = Files.createTempFile("wikijs", ".out");
        Path in = Files.createTempFile("wikijs", ".in");
        try {
            Files.writeString(in, input);
            Process process;
            try {
                process = new ProcessBuilder(command).directory(directory.toFile()).redirectInput(in.toFile())
                        .redirectOutput(out.toFile()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            } catch (IOException e) {
                throw new CliException("The diagram was not checked. This needs Node.js 22 (https://nodejs.org)");
            }
            boolean ended = process.waitFor(seconds, TimeUnit.SECONDS);
            if (!ended) {
                process.descendants().forEach(ProcessHandle::destroy);
                process.destroy();
            }
            if (!ended || process.exitValue() != 0) {
                throw new CliException("The diagram was not checked. This needs Node.js 22, and runs in " + directory
                        + ": " + String.join(" ", command));
            }
            return Files.readString(out);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CliException("Interrupted");
        } finally {
            Files.deleteIfExists(in);
            Files.deleteIfExists(out);
        }
    }
}
