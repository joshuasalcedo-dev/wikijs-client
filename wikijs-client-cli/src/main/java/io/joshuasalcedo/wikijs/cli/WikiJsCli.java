package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Spec;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletionException;

@Command(name = "wikijs", mixinStandardHelpOptions = true, versionProvider = WikiJsCli.Version.class,
        description = "Command line client for Wiki.js 3.",
        footer = {"", "The token comes from the environment variable WIKIJS_PAT: a personal access token, or an API key"
                + " for the administration area."})
public final class WikiJsCli implements Runnable {

    @Option(names = "--host", scope = CommandLine.ScopeType.INHERIT, paramLabel = "URL",
            description = "Address of the wiki. Default: the environment variable WIKIJS_HOST.")
    private String host;

    @Spec
    private CommandSpec spec;

    private final Map<String, String> environment;

    static final class Version implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            String version = WikiJsCli.class.getPackage().getImplementationVersion();
            return new String[]{"wikijs " + (version == null ? "(development)" : version)};
        }
    }

    WikiJsCli(Map<String, String> environment) {
        this.environment = environment;
    }

    public static void main(String[] args) {
        // The console of Windows would otherwise garble most languages.
        PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        int status = commandLine(System.getenv(), out).execute(args);
        out.flush();
        System.exit(status);
    }

    static CommandLine commandLine(Map<String, String> environment, PrintStream out) {
        WikiJsCli cli = new WikiJsCli(environment);
        CommandLine commandLine = new CommandLine(cli);
        commandLine.addSubcommand(new AddCommand(cli, out));
        commandLine.addSubcommand(new McpCommand(cli, out));
        commandLine.addSubcommand(new SkillCommand(cli, out));
        commandLine.addSubcommand(new AgentsCommand(cli, out));
        new ApiCommands(cli, out).addTo(commandLine);
        // A value such as @page.md is read by the commands themselves.
        commandLine.setExpandAtFiles(false);
        // Picocli takes a pipe for a terminal since Java 22, and would put color codes in files.
        boolean colors = System.console() != null && System.console().isTerminal()
                && !environment.containsKey("NO_COLOR");
        commandLine.setColorScheme(CommandLine.Help.defaultColorScheme(
                colors ? CommandLine.Help.Ansi.ON : CommandLine.Help.Ansi.OFF));
        commandLine.setExecutionExceptionHandler((exception, command, _) -> {
            Throwable cause = exception instanceof CompletionException && exception.getCause() != null
                    ? exception.getCause() : exception;
            if (cause instanceof WikiJsException || cause instanceof CliException) {
                command.getErr().println(cause.getMessage());
                return 1;
            }
            throw exception;
        });
        return commandLine;
    }

    /** Address of the wiki, without a slash at the end. */
    String host() {
        String address = host != null ? host : environment.get("WIKIJS_HOST");
        if (address == null || address.isBlank()) {
            throw new ParameterException(spec.commandLine(), "Set WIKIJS_HOST or --host to the address of the wiki");
        }
        address = address.strip().replaceAll("/+$", "");
        return address.contains("://") ? address : "https://" + address;
    }

    WikiJsClient client() {
        String address = host();
        String token = environment.get("WIKIJS_PAT");
        if (token == null || token.isBlank()) {
            throw new ParameterException(spec.commandLine(), "Set WIKIJS_PAT to a personal access token or API key");
        }
        return WikiJsClient.create(new ClientConfiguration(address, token));
    }

    @Override
    public void run() {
        spec.commandLine().usage(spec.commandLine().getOut());
    }
}
