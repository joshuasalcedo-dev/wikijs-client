package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.client.McpSetup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Command(name = "skill", mixinStandardHelpOptions = true,
        description = "Teach AI tools how to work with the wiki. Install the MCP server as well.")
final class SkillCommand {

    enum Tool {
        CLAUDE_CODE(".claude"), CODEX(".agents");

        private final String directory;

        Tool(String directory) {
            this.directory = directory;
        }

        @Override
        public String toString() {
            return name().toLowerCase().replace('_', '-');
        }
    }

    private final WikiJsCli cli;
    private final PrintStream out;

    SkillCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "show", mixinStandardHelpOptions = true, description = "Print the SKILL.md.")
    void show() {
        out.print(new McpSetup(cli.host() + "/_mcp").skill());
    }

    @Command(name = "install", mixinStandardHelpOptions = true, description = "Write the SKILL.md.")
    void install(
            @Parameters(paramLabel = "TOOL", description = "${COMPLETION-CANDIDATES}") Tool tool,
            @Option(names = "--user", description = "For all projects, in the home directory, instead of this one.")
            boolean user,
            @Option(names = "--force", description = "Replace a SKILL.md that is different.") boolean force)
            throws IOException {
        Path target = Path.of(user ? System.getProperty("user.home") : "")
                .resolve(tool.directory).resolve("skills/wikijs/SKILL.md").toAbsolutePath();
        String skill = new McpSetup(cli.host() + "/_mcp").skill();
        if (Files.exists(target)) {
            if (Files.readString(target).replace("\r\n", "\n").equals(skill)) {
                out.println("Already installed in " + target);
                return;
            }
            if (!force) {
                throw new CliException(target + " is different. Use --force to replace it");
            }
        }
        TextFiles.write(target, skill);
        out.println("Installed in " + target);
    }
}
