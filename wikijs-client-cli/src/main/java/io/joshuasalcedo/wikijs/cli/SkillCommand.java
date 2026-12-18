package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.client.McpSetup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Command(name = "skill", mixinStandardHelpOptions = true,
        description = "Teach AI tools how to work with the wiki. Install the MCP server as well.")
final class SkillCommand {

    /** The directory skills/wikijs of this repository on GitHub. */
    private static final String SOURCE = "joshuasalcedo-dev/wikijs-client";

    private final WikiJsCli cli;
    private final PrintStream out;

    /** One of those in skills.yml. */
    record Offer(String name, String source, String about) {
    }

    SkillCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "show", mixinStandardHelpOptions = true, description = "Print the SKILL.md.")
    void show() {
        out.print(new McpSetup("").skill());
    }

    @Command(name = "install", mixinStandardHelpOptions = true,
            description = "Install the skill for all your projects, with \"npx skills\". It needs Node.js.",
            footer = {"", "Without a TOOL, it finds the tools on this computer and lets you choose."})
    void install(@Parameters(paramLabel = "TOOL", arity = "0..*",
            description =
            "Such as claude, codex, cursor, gemini, copilot, windsurf, antigravity, or any other name that"
                    + " \"npx skills\" knows.") List<String> tools) throws InterruptedException {
        install(SOURCE, "wikijs", tools == null ? List.of() : tools, null);
    }

    static List<Offer> offers() {
        try (InputStream in = SkillCommand.class.getResourceAsStream("skills.yml")) {
            return List.of(new YAMLMapper().readValue(in, Offer[].class));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Command(name = "add", mixinStandardHelpOptions = true,
            description =
                    "Choose skills from a list, also for Java, Rust, DDD and design, and install them for all "
                    + "projects.",
            footer = {"", "With a SOURCE, \"npx skills\" shows the skills that are there and lets you choose.",
                    "A skill tells your AI tools what to do, so only add those you trust."})
    void add(@Parameters(paramLabel = "SOURCE", arity = "0..1",
            description = "Such as owner/repository on GitHub, or its address.") String source)
            throws InterruptedException {
        if (source != null) {
            if (!source.matches("(https://)?[A-Za-z0-9][A-Za-z0-9._/#@-]*")) { // Also keeps it safe for cmd.exe.
                throw new CliException("Not a repository: " + source);
            }
            run(List.of("npx", "-y", "skills", "add", source, "-g"), null);
            return;
        }
        List<Offer> offers = offers();
        Path installed = Path.of(System.getProperty("user.home"), ".agents", "skills");
        List<Integer> picked = pick(cli.prompt(), offers.stream()
                .map(offer -> new Picker.Choice(offer.name(), offer.about()
                + (Files.exists(installed.resolve(offer.name())) ? " - installed, choose it to update" : ""), false))
                .toList());
        if (picked.isEmpty()) {
            throw new CliException("Nothing was chosen, so nothing was installed");
        }
        List<String> tools = McpCommand.choose(cli, out, "skill").stream().map(AiTool::toString).toList();
        Map<String, List<String>> sources = new LinkedHashMap<>();
        picked.stream().map(offers::get).forEach(offer ->
                sources.computeIfAbsent(offer.source(), _ -> new ArrayList<>()).add(offer.name()));
        List<String> problems = new ArrayList<>();
        for (var entry : sources.entrySet()) {
            try {
                run(command(entry.getKey(), entry.getValue(), tools), null);
            } catch (CliException e) { // The others still get installed.
                problems.add(e.getMessage());
            }
        }
        if (!problems.isEmpty()) {
            throw new CliException(String.join("\n", problems));
        }
    }

    private List<Integer> pick(AuthCommand.Prompt prompt, List<Picker.Choice> choices) {
        List<Integer> picked = prompt.pick("Which skills?", choices);
        if (picked != null) {
            return picked;
        }
        for (int i = 0; i < choices.size(); i++) {
            out.printf("  %2d. %-29s%s%n", i + 1, choices.get(i).name(), choices.get(i).about());
        }
        String answer = prompt.line("Which ones? Numbers: ");
        List<Integer> chosen = new ArrayList<>();
        for (String number : answer == null || answer.isBlank() ? new String[0] : answer.strip().split("[\\s,]+")) {
            if (!number.matches("[0-9]{1,3}") || Integer.parseInt(number) < 1
                    || Integer.parseInt(number) > choices.size()) {
                throw new CliException("Not one of the numbers: " + number);
            }
            chosen.add(Integer.parseInt(number) - 1);
        }
        return chosen.stream().distinct().toList();
    }

    /** @param directory where the command runs, or null */
    static void install(String source, String skill, List<String> tools, Path directory) throws InterruptedException {
        run(command(source, List.of(skill), tools), directory);
    }

    private static void run(List<String> command, Path directory) throws InterruptedException {
        List<String> started = new ArrayList<>(command);
        if (System.getProperty("os.name").startsWith("Windows")) {
            started.addAll(0, List.of("cmd.exe", "/c")); // There, npx is a script.
        }
        int status;
        try {
            status = new ProcessBuilder(started).directory(directory == null ? null : directory.toFile()).inheritIO()
                    .start().waitFor();
        } catch (IOException e) {
            status = -1;
        }
        if (status != 0) {
            throw new CliException("The skill was not installed. This needs Node.js (https://nodejs.org), and runs:\n  "
                    + String.join(" ", command));
        }
    }

    static List<String> command(List<String> tools) {
        return command(SOURCE, List.of("wikijs"), tools);
    }

    static List<String> command(String source, List<String> skills, List<String> tools) {
        List<String> command = new ArrayList<>(List.of("npx", "-y", "skills", "add", source));
        for (String skill : skills) {
            command.addAll(List.of("--skill", skill));
        }
        command.add("-g");
        if (!tools.isEmpty()) {
            command.add("-a");
            for (String name : tools) {
                if (!name.matches("[A-Za-z0-9][A-Za-z0-9-]*")) { // Also keeps it safe for cmd.exe.
                    throw new CliException("Not the name of a tool: " + name);
                }
                AiTool tool = AiTool.find(name);
                command.add(tool == null ? name : tool.skillsName);
            }
            command.add("-y");
        }
        return command;
    }
}
