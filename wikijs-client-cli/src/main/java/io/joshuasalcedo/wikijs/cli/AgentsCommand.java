package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.client.McpSetup;
import picocli.CommandLine.Command;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Command(name = "agents", mixinStandardHelpOptions = true,
        description = "Instructions about the wiki in the AGENTS.md of a project. For agents, see \"agent\".")
final class AgentsCommand {

    private static final String START = "<!-- wikijs: written by \"wikijs agents install\" -->\n";
    private static final String END = "<!-- /wikijs -->\n";

    private final WikiJsCli cli;
    private final PrintStream out;

    AgentsCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    private String section() {
        return new McpSetup(cli.host() + "/_mcp").agentsMd();
    }

    @Command(name = "show", mixinStandardHelpOptions = true, description = "Print the instructions.")
    void show() {
        out.print(section());
    }

    @Command(name = "install", mixinStandardHelpOptions = true,
            description = "Add the instructions to AGENTS.md in this directory, or update them. The rest stays.")
    void install() throws IOException {
        Path target = Path.of("AGENTS.md").toAbsolutePath();
        String current = Files.exists(target) ? Files.readString(target).replace("\r\n", "\n") : "";
        String section = START + section() + END;
        int start = current.indexOf(START);
        int end = current.indexOf(END, Math.max(start, 0));
        if (start >= 0 && end < 0) {
            throw new CliException(target + " has the start of the section about the wiki, but not its end \""
                    + END.strip() + "\", so it was not changed");
        }
        String changed = start >= 0 ? current.substring(0, start) + section + current.substring(end + END.length())
                : current.isBlank() ? section : current.stripTrailing() + "\n\n" + section;
        if (changed.equals(current)) {
            out.println("Already installed in " + target);
            return;
        }
        TextFiles.write(target, changed);
        out.println("Installed in " + target);
    }
}
