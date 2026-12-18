package io.joshuasalcedo.wikijs.cli;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** The tools "wikijs mcp install" knows, and the file in the home directory each reads its servers from. */
enum AiTool {
    CLAUDE("claude-code", ".claude", ".claude.json"),
    CODEX("codex", ".codex", ".codex/config.toml"),
    COPILOT("github-copilot", ".copilot", ".copilot/mcp-config.json"),
    CURSOR("cursor", ".cursor", ".cursor/mcp.json"),
    GEMINI("gemini-cli", ".gemini", ".gemini/settings.json"),
    WINDSURF("windsurf", ".codeium/windsurf", ".codeium/windsurf/mcp_config.json"),
    /** Shares its directory with the Gemini CLI, but not its file. */
    ANTIGRAVITY("antigravity", ".gemini/antigravity", ".gemini/config/mcp_config.json");

    /** What "npx skills" calls it. */
    final String skillsName;
    private final String directory;
    private final String file;

    AiTool(String skillsName, String directory, String file) {
        this.skillsName = skillsName;
        this.directory = directory;
        this.file = file;
    }

    private static Path home() {
        return Path.of(System.getProperty("user.home"));
    }

    String title() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }

    boolean isFound() {
        return Files.isDirectory(home().resolve(directory)) || Files.exists(file());
    }

    Path file() {
        return home().resolve(file);
    }

    /** Null if there is no such tool. */
    static AiTool find(String name) {
        return Arrays.stream(values())
                .filter(tool -> tool.toString().equalsIgnoreCase(name) || tool.skillsName.equalsIgnoreCase(name))
                .findFirst().orElse(null);
    }

    static AiTool of(String name) {
        AiTool tool = find(name);
        if (tool == null) {
            throw new CliException("Unknown tool \"" + name + "\". There are: " + names(List.of(values())));
        }
        return tool;
    }

    static String names(List<AiTool> tools) {
        return tools.stream().map(AiTool::toString).collect(Collectors.joining(", "));
    }

    @Override
    public String toString() {
        return name().toLowerCase();
    }
}
