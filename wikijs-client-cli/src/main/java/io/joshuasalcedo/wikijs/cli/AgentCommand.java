package io.joshuasalcedo.wikijs.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** One .yml file for each agent, and from it what each AI tool reads, which is different for all of them. */
@Command(name = "agent", mixinStandardHelpOptions = true,
        description = "Agents for the wiki that do one job each, such as discussing or building the glossary.",
        footer = {"",
                "They are the .yml files in .wikijs/agents in your home directory. Change them, or add your own. The"
                + " AGENTS.md there has rules for all of them."})
final class AgentCommand {

    private static final List<String> DEFAULTS = List.of("wiki-discovery", "wiki-discussion",
            "wiki-definitions-builder",
            "wiki-srs-builder", "wiki-conventions-builder", "wiki-code-builder", "wiki-ui-builder",
            "wiki-schema-builder", "wiki-repository", "wiki-memory-sync", "wiki-resume", "wiki-pattern-builder",
            "wiki-reference-builder", "wiki-migration-builder", "wiki-roadmap-builder",
            "wiki-project-manager", "wiki-architect",
            "wiki-agent-builder", "wiki-skill-builder",
            "wiki-plugin-builder", "wiki-improver", "wiki-llmstxt-builder");
    private static final String MARK = "# Made by \"wikijs agent install\". Change the .yml file instead: ";
    private static final JsonMapper JSON = new JsonMapper();

    /**
     * @param tools "wiki" or "wiki/NAME" for those of the MCP server, "read", "write", "shell" and "skill"; null for
     * everything
     * @param model may be null
     */
    record Agent(String name, String description, String model, List<String> tools, String instructions) {
    }

    private final WikiJsCli cli;
    private final PrintStream out;

    AgentCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "list", mixinStandardHelpOptions = true, description = "Show the agents, and check their files.")
    void list() throws IOException {
        Path directory = directory();
        for (Agent agent : agents(directory)) {
            out.println(agent.name() + "\n    " + agent.description().strip().replaceAll("\\s+", " "));
        }
        out.println("\nThey are in " + directory);
    }

    @Command(name = "learn", mixinStandardHelpOptions = true,
            description = "Teach an agent something after a mistake. The AI tools that have it get it right away.",
            footer = {"", "For example: wikijs agent learn wiki-discussion \"Answer in the language of the page.\"",
                    "The lessons are in .wikijs/agents/lessons, where you can change or remove them."})
    void learn(
            @Parameters(index = "0", paramLabel = "AGENT", description = "Its name, or \"all\".") String name,
            @Parameters(index = "1", paramLabel = "LESSON", description = "What to do the next time, in one sentence.")
            String lesson) throws IOException {
        Path directory = directory();
        List<Agent> agents = agents(directory);
        if (!name.equals("all") && agents.stream().noneMatch(agent -> agent.name().equals(name))) {
            throw new CliException("There is no agent " + name + ". \"wikijs agent list\" shows them");
        }
        String line = "- " + lesson.strip().replaceAll("\\s+", " ");
        if (line.length() < 5) {
            throw new CliException("The lesson is empty");
        }
        Path file = directory.resolve("lessons/" + name + ".md");
        String current = read(file);
        if (current.lines().anyMatch(line::equals)) {
            out.println("It knows that already.");
            return;
        }
        TextFiles.write(file, current.isEmpty() ? line + "\n" : current.stripTrailing() + "\n" + line + "\n");
        out.println("Saved in " + file);
        for (AiTool tool : AiTool.values()) {
            int updated = 0;
            for (Agent agent : tool == AiTool.WINDSURF ? List.<Agent>of() : agents) {
                Path target = target(tool, agent);
                if ((name.equals("all") || name.equals(agent.name())) && Files.exists(target)
                        && Files.readString(target).contains(MARK)) {
                    write(tool, agent, target, directory);
                    updated++;
                }
            }
            if (updated > 0) {
                out.println(tool + ": updated " + updated + (updated == 1 ? " agent" : " agents"));
            }
        }
        if (PluginCommand.refresh(cli)) {
            out.println("plugins: built again");
        }
    }

    /** Empty if there is none. */
    private static String read(Path file) throws IOException {
        return Files.exists(file) ? Files.readString(file).replace("\r\n", "\n").strip() : "";
    }

    private static void write(AiTool tool, Agent agent, Path target, Path directory) throws IOException {
        TextFiles.write(target, render(tool, agent, directory));
    }

    /** What the tool reads, with the rules and lessons. */
    static String render(AiTool tool, Agent agent, Path directory) throws IOException {
        // Without the part that is for the user.
        String rules = read(directory.resolve("AGENTS.md"))
                .replaceFirst("(?sm)\\A# Rules for all agents\n.*?(?=^- )", "");
        String lessons = (read(directory.resolve("lessons/all.md")) + "\n"
                + read(directory.resolve("lessons/" + agent.name() + ".md"))).strip();
        String instructions = agent.instructions().strip()
                + (rules.isBlank() ? "" : "\n\n## Rules for all agents\n\n" + rules.strip())
                + (lessons.isEmpty() ? "" : "\n\n## Lessons from earlier mistakes\n\nThese go before the rest.\n\n"
                + lessons)
                + "\n\n## If you are corrected\n\nEnd your answer with `Lesson:` and one sentence that would have "
                + "prevented the"
                + " mistake. Only if the user agrees, it is saved with:\n\n    wikijs agent learn " + agent.name()
                + " \"the sentence\"\n";
        Agent complete = new Agent(agent.name(), agent.description(), agent.model(), agent.tools(), instructions);
        return tool == AiTool.CODEX ? toml(complete) : markdown(tool, complete);
    }

    @Command(name = "install", mixinStandardHelpOptions = true,
            description = "Give the agents to AI tools, for all your projects. Run it again after a change.",
            footer = {"", "Without a TOOL, it finds the tools on this computer and lets you choose.",
                    "They need the MCP server as well: wikijs mcp install"})
    void install(
            @Parameters(paramLabel = "TOOL", arity = "0..*",
                    description = "claude, codex, copilot, cursor, gemini or antigravity.") List<String> names,
            @Option(names = "--force", description = "Replace other agents with the same name.") boolean force)
            throws IOException {
        Path directory = directory();
        List<Agent> agents = agents(directory);
        List<AiTool> tools = names == null || names.isEmpty() ? McpCommand.choose(cli, out, "agent")
                : names.stream().map(AiTool::of).distinct().toList();
        List<String> problems = new ArrayList<>();
        for (AiTool tool : tools) {
            Set<String> inPlugin = tool == AiTool.CLAUDE ? PluginCommand.inClaude(cli) : Set.of();
            if (!inPlugin.isEmpty()) {
                PluginCommand.refresh(cli);
                out.println(tool + ": " + inPlugin.size() + " agents in its plugin");
                if (agents.stream().allMatch(agent -> inPlugin.contains(agent.name()))) {
                    continue;
                }
            }
            if (tool == AiTool.WINDSURF) {
                problems.add(tool + ": it has no agents of this kind");
                continue;
            }
            int installed = 0;
            for (Agent agent : agents) {
                if (inPlugin.contains(agent.name())) {
                    continue;
                }
                Path target = target(tool, agent);
                if (Files.exists(target) && !force && !Files.readString(target).contains(MARK)) {
                    problems.add(tool + ": " + target + " is not from here, so it stays. Use --force to replace it");
                    continue;
                }
                write(tool, agent, target, directory);
                installed++;
            }
            out.println(tool + ": " + installed + " agents in " + target(tool, agents.getFirst()).getParent());
        }
        if (!problems.isEmpty()) {
            throw new CliException(String.join("\n", problems));
        }
        out.println("Restart the tools that are open.");
    }

    /** Those that "agent install" made, and no others. Returns how many. */
    static int removeFromClaude(List<Agent> agents) throws IOException {
        int removed = 0;
        for (Agent agent : agents) {
            Path target = target(AiTool.CLAUDE, agent);
            if (Files.exists(target) && Files.readString(target).contains(MARK)) {
                Files.delete(target);
                removed++;
            }
        }
        return removed;
    }

    private Path directory() {
        return (cli.credentials() == null ? Credentials.Store.inHome() : cli.credentials()).file().toAbsolutePath()
                .resolveSibling("agents");
    }

    private static String resource(String name) throws IOException {
        try (InputStream in = AgentCommand.class.getResourceAsStream("agents/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    static List<Agent> defaults() throws IOException {
        List<Agent> agents = new ArrayList<>();
        for (String name : DEFAULTS) {
            agents.add(parse(resource(name + ".yml"), name));
        }
        return agents;
    }

    /** Adds the default ones that are missing, and never changes one that is there. */
    static List<Agent> agents(Path directory) throws IOException {
        for (String name : Stream.concat(Stream.of("AGENTS.md"), DEFAULTS.stream().map(name -> name + ".yml"))
                .toList()) {
            Path file = directory.resolve(name);
            if (!Files.exists(file)) {
                TextFiles.write(file, resource(name));
            }
        }
        List<Agent> agents = new ArrayList<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(file -> file.toString().matches(".*\\.ya?ml")).sorted().toList()) {
                try {
                    agents.add(parse(Files.readString(file), file.getFileName().toString()
                            .replaceAll("\\.ya?ml$", "")));
                } catch (CliException e) {
                    throw new CliException(file + ": " + e.getMessage());
                }
            }
        }
        return agents;
    }

    private static Agent parse(String text, String fileName) {
        Agent agent;
        try {
            agent = new YAMLMapper().readValue(text, Agent.class);
        } catch (JacksonException e) {
            throw new CliException("This is not an agent: " + e.getOriginalMessage());
        }
        if (agent == null || !fileName.equals(agent.name()) || !fileName.matches("[a-z0-9]+(-[a-z0-9]+)*")) {
            throw new CliException("\"name\" must be the name of the file, in lowercase letters, digits and hyphens");
        }
        if (agent.description() == null || agent.description().isBlank()
                || agent.instructions() == null || agent.instructions().isBlank()) {
            throw new CliException("\"description\" and \"instructions\" are needed");
        }
        for (String tool : agent.tools() == null ? List.<String>of() : agent.tools()) {
            if (tool == null || !tool.matches("read|write|shell|skill|wiki(/[a-z_]+)?")) {
                throw new CliException("Unknown tool \"" + tool
                        + "\". There are: wiki, wiki/NAME, read, write, shell and skill");
            }
        }
        return agent;
    }

    private static Path target(AiTool tool, Agent agent) {
        String file = switch (tool) {
            case CLAUDE -> ".claude/agents/%s.md";
            case CODEX -> ".codex/agents/%s.toml";
            case COPILOT -> ".copilot/agents/%s.agent.md";
            case CURSOR -> ".cursor/agents/%s.md";
            case GEMINI -> ".gemini/agents/%s.md";
            case ANTIGRAVITY -> ".gemini/config/agents/%s.md";
            case WINDSURF -> throw new IllegalArgumentException();
        };
        return Path.of(System.getProperty("user.home")).resolve(file.formatted(agent.name()));
    }

    /** A string in JSON is also one in YAML and in TOML. */
    private static String quoted(String text) {
        return JSON.writeValueAsString(text.strip().replaceAll("\\s+", " "));
    }

    private static String markdown(AiTool tool, Agent agent) {
        StringBuilder text = new StringBuilder("---\nname: " + agent.name() + "\ndescription: "
                + quoted(agent.description())
                + "\n" + MARK + agent.name() + ".yml\n");
        if (agent.model() != null) {
            text.append("model: ").append(quoted(agent.model())).append('\n');
        }
        // The others call their tools differently, and a wrong name can stop an agent. There, it may use what you may.
        if (tool == AiTool.CLAUDE && agent.tools() != null) {
            text.append("tools: ").append(JSON.writeValueAsString(agent.tools().stream().flatMap(name -> switch (name) {
                case "read" -> Stream.of("Read", "Glob", "Grep");
                case "write" -> Stream.of("Write", "Edit");
                case "shell" -> Stream.of("Bash");
                case "skill" -> Stream.of("Skill");
                case "wiki" -> Stream.of("mcp__wiki__*");
                default -> Stream.of("mcp__wiki__" + name.substring(5));
            }).distinct().toList())).append('\n');
        }
        return text + "---\n\n" + agent.instructions().strip() + "\n";
    }

    private static String toml(Agent agent) {
        boolean readsOnly = agent.tools() != null && !agent.tools().contains("write") && !agent.tools()
                .contains("shell");
        return MARK + agent.name() + ".yml\nname = " + quoted(agent.name()) + "\ndescription = "
                + quoted(agent.description()) + "\n" + (agent.model() == null ? "" : "model = " + quoted(agent.model())
                + "\n")
                + (readsOnly ? "sandbox_mode = \"read-only\"\n" : "")
                + "developer_instructions = " + JSON.writeValueAsString(agent.instructions().strip() + "\n") + "\n";
    }
}
