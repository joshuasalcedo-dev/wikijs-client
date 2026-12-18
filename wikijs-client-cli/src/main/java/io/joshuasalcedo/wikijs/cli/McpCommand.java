package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.client.McpSetup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

@Command(name = "mcp", mixinStandardHelpOptions = true,
        description = "Connect AI tools to the MCP server of the wiki.")
final class McpCommand {

    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
    private static final String NAME = "wiki";

    /** The tools, and where each reads its servers from: in the project if possible, or else in the home directory. */
    enum Tool {
        CLAUDE_CODE(".mcp.json", false, McpSetup::claudeCode),
        CURSOR(".cursor/mcp.json", false, McpSetup::cursor),
        VS_CODE(".vscode/mcp.json", false, McpSetup::vsCode),
        GEMINI(".gemini/settings.json", false, McpSetup::gemini),
        CODEX(".codex/config.toml", true, McpSetup::codex),
        WINDSURF(".codeium/windsurf/mcp_config.json", true, McpSetup::windsurf);

        private final String file;
        private final boolean inHome;
        private final Function<McpSetup, String> configuration;

        Tool(String file, boolean inHome, Function<McpSetup, String> configuration) {
            this.file = file;
            this.inHome = inHome;
            this.configuration = configuration;
        }

        @Override
        public String toString() {
            return name().toLowerCase().replace('_', '-');
        }
    }

    private final WikiJsCli cli;
    private final PrintStream out;

    McpCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    private String configuration(Tool tool) {
        return tool.configuration.apply(new McpSetup(cli.host() + "/_mcp"));
    }

    @Command(name = "show", mixinStandardHelpOptions = true, description = "Print the configuration for a tool.")
    void show(@Parameters(paramLabel = "TOOL", description = "${COMPLETION-CANDIDATES}") Tool tool) {
        out.print(configuration(tool));
    }

    @Command(name = "install", mixinStandardHelpOptions = true,
            description = "Add the server to the configuration of a tool. Other servers in the file stay as they are.")
    void install(
            @Parameters(paramLabel = "TOOL", description = "${COMPLETION-CANDIDATES}") Tool tool,
            @Option(names = "--file", description = "Default: the usual file of the tool, in this directory"
                    + " or for codex and windsurf in the home directory.") Path file,
            @Option(names = "--force", description = "Replace a different server named \"wiki\".") boolean force)
            throws IOException {
        Path target = file != null ? file
                : Path.of(tool.inHome ? System.getProperty("user.home") : "").resolve(tool.file).toAbsolutePath();
        String current = Files.exists(target) ? Files.readString(target) : "";
        String changed = tool == Tool.CODEX ? addToml(current, configuration(tool), target)
                : addJson(current, configuration(tool), target, force);
        if (changed.equals(current)) {
            out.println("Already installed in " + target);
            return;
        }
        TextFiles.write(target, changed);
        out.println("Installed in " + target);
        out.println(tool == Tool.VS_CODE ? "VS Code asks for the token when it first uses the server."
                : "The tool reads the token from the environment variable WIKIJS_PAT.");
    }

    private static String addJson(String current, String configuration, Path target, boolean force) {
        ObjectNode root;
        try {
            JsonNode parsed = current.isBlank() ? JSON.createObjectNode() : JSON.readTree(current);
            if (!(parsed instanceof ObjectNode object)) {
                throw new CliException(target + " is not a JSON object, so it was not changed");
            }
            root = object;
        } catch (JacksonException e) {
            // Such as comments, which would be lost.
            throw new CliException(target + " is not plain JSON, so it was not changed. Add this to it:\n\n"
                    + configuration);
        }
        boolean changed = false;
        ObjectNode addition = (ObjectNode) JSON.readTree(configuration);
        for (var entry : addition.properties()) {
            JsonNode existing = root.get(entry.getKey());
            if (entry.getValue() instanceof ArrayNode inputs) { // Only the inputs of VS Code.
                ArrayNode list = existing instanceof ArrayNode array ? array : root.putArray(entry.getKey());
                JsonNode input = inputs.get(0);
                if (list.valueStream().noneMatch(item -> item.path("id").equals(input.path("id")))) {
                    list.add(input);
                    changed = true;
                }
                continue;
            }
            if (existing != null && !existing.isObject()) {
                throw new CliException("\"" + entry.getKey() + "\" in " + target + " is not an object, so it was not"
                        + " changed");
            }
            ObjectNode servers = existing == null ? root.putObject(entry.getKey()) : (ObjectNode) existing;
            JsonNode server = entry.getValue().get(NAME);
            if (server.equals(servers.get(NAME))) {
                continue;
            }
            if (servers.has(NAME) && !force) {
                throw new CliException(target + " already has a different server named \"" + NAME
                        + "\". Use --force to replace it");
            }
            servers.set(NAME, server);
            changed = true;
        }
        return changed ? JSON.writeValueAsString(root) + "\n" : current;
    }

    private static String addToml(String current, String configuration, Path target) {
        if (current.replace("\r\n", "\n").contains(configuration.strip())) {
            return current;
        }
        if (current.contains("mcp_servers." + NAME) || current.contains("mcp_servers.\"" + NAME)) {
            throw new CliException(target + " already has a different server named \"" + NAME
                    + "\". Replace it with this:\n\n" + configuration);
        }
        return current.isBlank() ? configuration : current.stripTrailing() + "\n\n" + configuration;
    }
}
