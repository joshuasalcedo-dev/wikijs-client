package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.client.McpSetup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

@Command(name = "skill", mixinStandardHelpOptions = true,
        description = "Teach AI tools how to work with the wiki. Install the MCP server as well.")
final class SkillCommand {

    /** The directory skills/wikijs of this repository on GitHub. */
    private static final String SOURCE = "joshuasalcedo-dev/wikijs-client";

    private final PrintStream out;

    SkillCommand(PrintStream out) {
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
            description = "Such as claude, codex, cursor, gemini, copilot, windsurf, antigravity, or any other name that"
                    + " \"npx skills\" knows.") List<String> tools) throws InterruptedException {
        List<String> command = command(tools == null ? List.of() : tools);
        List<String> started = new ArrayList<>(command);
        if (System.getProperty("os.name").startsWith("Windows")) {
            started.addAll(0, List.of("cmd.exe", "/c")); // There, npx is a script.
        }
        int status;
        try {
            status = new ProcessBuilder(started).inheritIO().start().waitFor();
        } catch (IOException e) {
            status = -1;
        }
        if (status != 0) {
            throw new CliException("The skill was not installed. This needs Node.js (https://nodejs.org), and runs:\n  "
                    + String.join(" ", command));
        }
    }

    static List<String> command(List<String> tools) {
        List<String> command = new ArrayList<>(
                List.of("npx", "-y", "skills", "add", SOURCE, "--skill", "wikijs", "-g"));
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
