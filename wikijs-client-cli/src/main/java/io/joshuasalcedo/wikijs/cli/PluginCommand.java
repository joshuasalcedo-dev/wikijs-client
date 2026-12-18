package io.joshuasalcedo.wikijs.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Packs agents and skills as plugins, so that they belong together, such as wikijs:schema-model in Claude Code. What it
 * builds
 * is a directory of plugins ("marketplace") that Claude Code and Codex both read.
 */
@Command(name = "plugin", mixinStandardHelpOptions = true,
        description = "Pack agents and skills as a plugin for Claude Code and Codex.",
        footer = {"",
                "Each plugin is a .yml file in .wikijs/plugins in your home directory. The one that is there, wikijs, "
                + "has"
                + " all agents of \"wikijs agent list\". Add your own next to it."})
final class PluginCommand {

    /** What comes after the @ in the AI tools. */
    private static final String MARKETPLACE = "wikijs-local";
    private static final String MADE = "Made by \"wikijs plugin build\"";
    /** The skills in the program. One with the same name in .wikijs/skills goes first. */
    private static final Map<String, List<String>> SKILLS = Map.of("wikijs", List.of("SKILL.md"),
            "schema-model", List.of("SKILL.md"), "value-object", List.of("SKILL.md"),
            "mermaid", List.of("SKILL.md"),
            "design-patterns", List.of("SKILL.md", "references/principles.md"));
    private static final String NAME = "[a-z0-9]+(-[a-z0-9]+)*";
    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    /**
     * @param version may be null
     * @param author  may be null
     * @param agents  names, or "*" for all
     * @param skills  names, or directories with a SKILL.md
     */
    record Plugin(String name, String description, String version, String author, List<String> agents,
            List<String> skills) {
    }

    private final WikiJsCli cli;
    private final PrintStream out;

    PluginCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "list", mixinStandardHelpOptions = true, description = "Show the plugins and what is in them.")
    void list() throws IOException {
        Path home = home(cli);
        List<AgentCommand.Agent> agents = AgentCommand.agents(home.resolve("agents"));
        for (Plugin plugin : plugins(home)) {
            out.println(plugin.name() + "\n    " + plugin.description().strip().replaceAll("\\s+", " "));
            agentsOf(plugin, agents).forEach(agent -> out.println("    agent  " + plugin.name() + ":" + agent.name()));
            for (String skill : skills(plugin)) {
                out.println("    skill  " + plugin.name() + ":" + Path.of(skill).getFileName());
            }
        }
        out.println("\nThey are in " + home.resolve("plugins"));
    }

    @Command(name = "build", mixinStandardHelpOptions = true,
            description = "Build all plugins, or only the ones you name.",
            footer = {"", "To publish them, build them with --to into a repository on GitHub. Others add it with:",
                    "  claude plugin marketplace add OWNER/REPOSITORY"})
    void build(@Parameters(paramLabel = "PLUGIN", arity = "0..*") List<String> names,
               @Option(names = "--to", paramLabel = "DIRECTORY",
                       description =
                               "Default: .wikijs/plugins/build, which \"wikijs plugin install\" uses.") Path directory)
            throws IOException {
        Path home = home(cli);
        Path target = directory == null ? built(home) : directory.toAbsolutePath().normalize();
        for (Plugin plugin : build(home, target, names == null ? List.of() : names)) {
            out.println("Built " + plugin.name() + " in " + target.resolve("plugins").resolve(plugin.name()));
        }
    }

    @Command(name = "install", mixinStandardHelpOptions = true,
            description = "Build the plugins and add them to Claude Code and Codex.",
            footer = {"",
                    "Without a TOOL, it uses those that are on this computer. They need the MCP server as well: wikijs "
                    + "mcp"
                    + " install",
                    "In Codex, a plugin only has skills. The agents come from: wikijs agent install codex"})
    void install(@Parameters(paramLabel = "TOOL", arity = "0..*", description = "claude or codex.") List<String> names)
            throws IOException, InterruptedException {
        List<AiTool> able = List.of(AiTool.CLAUDE, AiTool.CODEX);
        List<AiTool> tools = names == null || names.isEmpty() ? able.stream().filter(AiTool::isFound).toList()
                : names.stream().map(AiTool::of).distinct().toList();
        if (tools.isEmpty()) {
            throw new CliException("Neither Claude Code nor Codex is on this computer");
        }
        for (AiTool tool : tools) {
            if (!able.contains(tool)) {
                throw new CliException(tool + " has no plugins of this kind. Use \"wikijs agent install " + tool
                        + "\"");
            }
        }
        Path home = home(cli);
        Path target = built(home);
        List<Plugin> plugins = build(home, target, List.of());
        for (AiTool tool : tools) {
            run(List.of(tool.toString(), "plugin", "marketplace", "add", target.toString()));
            for (Plugin plugin : plugins) {
                run(List.of(tool.toString(), "plugin", tool == AiTool.CLAUDE ? "install" : "add",
                        plugin.name() + "@" + MARKETPLACE));
            }
        }
        if (tools.contains(AiTool.CLAUDE)) {
            List<AgentCommand.Agent> agents = AgentCommand.agents(home.resolve("agents"));
            int removed = 0;
            for (Plugin plugin : plugins) {
                removed += AgentCommand.removeFromClaude(agentsOf(plugin, agents));
            }
            if (removed > 0) {
                out.println("Removed the " + removed
                        + " agents that \"wikijs agent install\" had added to Claude Code, because"
                        + " the plugin has them.");
            }
        }
        out.println("Restart the tools that are open.");
    }

    private static void run(List<String> command) throws InterruptedException, IOException {
        List<String> started = new ArrayList<>(command);
        if (System.getProperty("os.name").startsWith("Windows")) {
            started.addAll(0, List.of("cmd.exe", "/c")); // There, it can be a script.
        }
        if (new ProcessBuilder(started).inheritIO().start().waitFor() != 0) {
            throw new CliException("This did not work: " + String.join(" ", command));
        }
    }

    // What others need

    static Path home(WikiJsCli cli) {
        return (cli.credentials() == null ? Credentials.Store.inHome() : cli.credentials()).file().toAbsolutePath()
                .getParent();
    }

    private static Path built(Path home) {
        return home.resolve("plugins/build");
    }

    /**
     * After an agent has changed. Claude Code reads the plugins where they are built. True if there was something to
     * build.
     */
    static boolean refresh(WikiJsCli cli) throws IOException {
        Path home = home(cli);
        if (!Files.exists(built(home).resolve(".claude-plugin/marketplace.json"))) {
            return false;
        }
        build(home, built(home), List.of());
        return true;
    }

    /** The agents that Claude Code has from a plugin, so that it does not get them twice. */
    static Set<String> inClaude(WikiJsCli cli) throws IOException {
        Path settings = Path.of(System.getProperty("user.home"), ".claude", "settings.json");
        Set<String> found = new LinkedHashSet<>();
        if (!Files.exists(settings)) {
            return found;
        }
        JsonNode enabled;
        try {
            enabled = JSON.readTree(Files.readString(settings)).path("enabledPlugins");
        } catch (JacksonException e) {
            return found;
        }
        Path home = home(cli);
        List<AgentCommand.Agent> agents = null;
        for (Plugin plugin : plugins(home)) {
            if (enabled.path(plugin.name() + "@" + MARKETPLACE).asBoolean(false)) {
                agents = agents == null ? AgentCommand.agents(home.resolve("agents")) : agents;
                agentsOf(plugin, agents).forEach(agent -> found.add(agent.name()));
            }
        }
        return found;
    }

    // The .yml files

    private static List<Plugin> plugins(Path home) throws IOException {
        Path directory = home.resolve("plugins");
        Path file = directory.resolve("wikijs.yml");
        if (!Files.exists(file)) {
            try (InputStream in = PluginCommand.class.getResourceAsStream("plugin.yml")) {
                TextFiles.write(file, new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        List<Plugin> plugins = new ArrayList<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path each : files.filter(each -> each.toString().matches(".*\\.ya?ml")).sorted().toList()) {
                plugins.add(read(each));
            }
        }
        return plugins;
    }

    private static Plugin read(Path file) throws IOException {
        Plugin plugin;
        try {
            plugin = YAMLMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build()
                    .readValue(Files.readString(file), Plugin.class);
        } catch (JacksonException e) {
            throw new CliException(file + " is not a plugin: " + e.getOriginalMessage());
        }
        if (plugin == null || plugin.name() == null || !plugin.name().matches(NAME)
                || !file.getFileName().toString().replaceAll("\\.ya?ml$", "").equals(plugin.name())) {
            throw new CliException(file
                    + ": \"name\" must be the name of the file, in lowercase letters, digits and hyphens");
        }
        if (plugin.description() == null || plugin.description().isBlank()) {
            throw new CliException(file + ": \"description\" is needed");
        }
        return plugin;
    }

    private static List<AgentCommand.Agent> agentsOf(Plugin plugin, List<AgentCommand.Agent> all) {
        List<String> wanted = plugin.agents() == null ? List.of() : plugin.agents();
        for (String name : wanted) {
            if (!name.equals("*") && all.stream().noneMatch(agent -> agent.name().equals(name))) {
                throw new CliException(plugin.name() + ": there is no agent " + name
                        + ". \"wikijs agent list\" shows them");
            }
        }
        return all.stream().filter(agent -> wanted.contains("*") || wanted.contains(agent.name())).toList();
    }

    private static List<String> skills(Plugin plugin) {
        return plugin.skills() == null ? List.of() : plugin.skills();
    }

    /** What is in a skill, by path. */
    private static Map<String, byte[]> skill(Path home, String name) throws IOException {
        Path user = Path.of(System.getProperty("user.home"));
        List<Path> places = name.matches(NAME) ? List.of(home.resolve("skills").resolve(name),
                user.resolve(".agents/skills").resolve(name), user.resolve(".claude/skills").resolve(name))
                : List.of(home.resolve("plugins").resolve(name).normalize());
        // The one of the program goes before others with the same name, but not before the one the user has changed.
        for (Path place : SKILLS.containsKey(name) ? places.subList(0, 1) : places) {
            if (Files.exists(place.resolve("SKILL.md"))) {
                Map<String, byte[]> found = new LinkedHashMap<>();
                try (Stream<Path> files = Files.walk(place)) {
                    for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                        String path = place.relativize(file).toString().replace('\\', '/');
                        if (!path.matches("(.*/)?(\\.git|node_modules)/.*|(.*/)?\\.env")) {
                            found.put(path, Files.readAllBytes(file));
                        }
                    }
                }
                return found;
            }
        }
        if (SKILLS.containsKey(name)) {
            Map<String, byte[]> found = new LinkedHashMap<>();
            for (String file : SKILLS.get(name)) {
                try (InputStream in = PluginCommand.class.getResourceAsStream("skills/" + name + "/" + file)) {
                    found.put(file, in.readAllBytes());
                }
            }
            return found;
        }
        throw new CliException("There is no skill " + name + ". Looked in " + places.stream().map(Path::toString)
                .collect(java.util.stream.Collectors.joining(", ")));
    }

    // Building

    /** @param only their names, or empty for all */
    private static List<Plugin> build(Path home, Path target, List<String> only) throws IOException {
        List<Plugin> plugins = plugins(home);
        for (String name : only) {
            if (plugins.stream().noneMatch(plugin -> plugin.name().equals(name))) {
                throw new CliException("There is no plugin " + name + ". \"wikijs plugin list\" shows them");
            }
        }
        List<Plugin> chosen = plugins.stream().filter(plugin -> only.isEmpty() || only.contains(plugin.name()))
                .toList();
        List<AgentCommand.Agent> agents = AgentCommand.agents(home.resolve("agents"));
        Path catalog = target.resolve(".claude-plugin/marketplace.json");
        boolean local = target.equals(built(home));
        if (Files.exists(catalog) && !Files.readString(catalog).contains(JSON.writeValueAsString(MADE))) {
            throw new CliException(catalog + " is not from here. Choose another directory");
        }

        // All of them first, so that a mistake in one changes nothing.
        Map<Plugin, Map<String, byte[]>> contents = new LinkedHashMap<>();
        for (Plugin plugin : chosen) {
            contents.put(plugin, contents(home, plugin, agentsOf(plugin, agents)));
            Path manifest = target.resolve("plugins").resolve(plugin.name()).resolve(".claude-plugin/plugin.json");
            if (Files.exists(manifest.getParent().getParent())
                    && (!Files.exists(manifest) || !Files.readString(manifest)
                    .contains(JSON.writeValueAsString(MADE)))) {
                throw new CliException(manifest.getParent().getParent()
                        + " is not from here. Choose another directory");
            }
        }
        for (var entry : contents.entrySet()) {
            write(target.resolve("plugins").resolve(entry.getKey().name()), entry.getValue());
        }

        List<Plugin> there = plugins.stream().filter(plugin -> chosen.contains(plugin)
                || Files.exists(target.resolve("plugins").resolve(plugin.name()).resolve(".claude-plugin/plugin.json")))
                .toList();
        String name = local ? MARKETPLACE : target.getFileName().toString().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        TextFiles.write(catalog, catalog(name, there, false));
        TextFiles.write(target.resolve(".agents/plugins/marketplace.json"), catalog(name, there, true));
        return chosen;
    }

    private static String catalog(String name, List<Plugin> plugins, boolean codex) {
        ObjectNode catalog = JSON.createObjectNode().put("name", name);
        if (!codex) {
            catalog.putObject("owner").put("name", name);
            catalog.putObject("metadata").put("description", MADE);
        }
        ArrayNode list = catalog.putArray("plugins");
        for (Plugin plugin : plugins) {
            ObjectNode entry = list.addObject().put("name", plugin.name());
            if (codex) {
                entry.putObject("source").put("source", "local").put("path", "./plugins/" + plugin.name());
                entry.putObject("policy").put("installation", "AVAILABLE").put("authentication", "ON_INSTALL");
                entry.put("category", "Productivity");
            } else {
                entry.put("source", "./plugins/" + plugin.name()).put("description", text(plugin.description()));
            }
        }
        return JSON.writeValueAsString(catalog) + "\n";
    }

    private static String text(String description) {
        return description.strip().replaceAll("\\s+", " ");
    }

    private static Map<String, byte[]> contents(Path home, Plugin plugin, List<AgentCommand.Agent> agents)
            throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>();
        ObjectNode manifest = JSON.createObjectNode().put("name", plugin.name())
                .put("description", text(plugin.description()));
        if (plugin.version() != null) {
            manifest.put("version", plugin.version());
        }
        if (plugin.author() != null) {
            manifest.putObject("author").put("name", plugin.author());
        }
        ObjectNode forCodex = manifest.deepCopy();
        manifest.putObject("metadata").put("from", MADE);
        files.put(".claude-plugin/plugin.json", bytes(JSON.writeValueAsString(manifest) + "\n"));
        if (plugin.version() == null) {
            forCodex.put("version", "1.0.0"); // It needs one.
        }
        if (!skills(plugin).isEmpty()) {
            forCodex.put("skills", "./skills/");
        }
        files.put(".codex-plugin/plugin.json", bytes(JSON.writeValueAsString(forCodex) + "\n"));
        for (AgentCommand.Agent agent : agents) {
            files.put("agents/" + agent.name() + ".md",
                    bytes(AgentCommand.render(AiTool.CLAUDE, agent, home.resolve("agents"))));
        }
        for (String skill : skills(plugin)) {
            String name = Path.of(skill).getFileName().toString();
            skill(home, skill).forEach((path, content) -> files.put("skills/" + name + "/" + path, content));
        }
        return files;
    }

    private static byte[] bytes(String text) {
        return text.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Makes the directory have exactly these. Only for one that was built here before. */
    private static void write(Path directory, Map<String, byte[]> files) throws IOException {
        for (var entry : files.entrySet()) {
            Path file = directory.resolve(entry.getKey());
            if (!Files.exists(file) || !Arrays.equals(Files.readAllBytes(file), entry.getValue())) {
                Files.createDirectories(file.getParent());
                Files.write(file, entry.getValue());
            }
        }
        for (String part : List.of("agents", "skills")) {
            if (Files.isDirectory(directory.resolve(part))) {
                try (Stream<Path> old = Files.walk(directory.resolve(part))) {
                    for (Path file : old.filter(Files::isRegularFile).toList()) {
                        if (!files.containsKey(directory.relativize(file).toString().replace('\\', '/'))) {
                            Files.delete(file);
                        }
                    }
                }
            }
        }
    }
}
