package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

@Command(name = "wikijs", mixinStandardHelpOptions = true, versionProvider = WikiJsCli.Version.class,
        description = "Command line client for Wiki.js 3.",
        footer = {"", "Run \"wikijs auth\" once to sign in. Instead, the environment variable WIKIJS_PAT can have a"
                + " personal access token, or an API key for the administration area."})
public final class WikiJsCli implements Runnable {

    @Option(names = "--host", scope = CommandLine.ScopeType.INHERIT, paramLabel = "URL",
            description = "Address of the wiki. Default: WIKIJS_HOST, or what \"wikijs auth\" saved.")
    private String host;

    @Option(names = "--site", scope = CommandLine.ScopeType.INHERIT, paramLabel = "HOSTNAME",
            description = "Which site of the wiki. Default: the one at the address of the wiki.")
    private String site;

    @Spec
    private CommandSpec spec;

    private final Map<String, String> environment;
    private final Credentials.Store credentials;
    private final Supplier<AuthCommand.Prompt> prompt;

    static final class Version implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            String version = WikiJsCli.class.getPackage().getImplementationVersion();
            return new String[]{"wikijs " + (version == null ? "(development)" : version)};
        }
    }

    private WikiJsCli(
            Map<String, String> environment, Credentials.Store credentials, Supplier<AuthCommand.Prompt> prompt) {
        this.environment = environment;
        this.credentials = credentials;
        this.prompt = prompt;
    }

    public static void main(String[] args) {
        // The console of Windows would otherwise garble most languages.
        PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        // A hook of Claude Code runs often and has to be quick. It needs none of the hundreds of commands of the API.
        boolean quick = args.length > 1 && args[0].equals("talk") && args[1].equals("hook");
        int status = commandLine(System.getenv(), out, Credentials.Store.inHome(), AuthCommand.Prompt::console, !quick)
                .execute(args);
        out.flush();
        System.exit(status);
    }

    static CommandLine commandLine(Map<String, String> environment, PrintStream out, Credentials.Store credentials,
                                   Supplier<AuthCommand.Prompt> prompt) {
        return commandLine(environment, out, credentials, prompt, true);
    }

    private static CommandLine commandLine(Map<String, String> environment, PrintStream out,
                                           Credentials.Store credentials, Supplier<AuthCommand.Prompt> prompt,
                                           boolean api) {
        WikiJsCli cli = new WikiJsCli(environment, credentials, prompt);
        CommandLine commandLine = new CommandLine(cli);
        commandLine.addSubcommand(new AuthCommand(cli, out));
        commandLine.addSubcommand(new SiteCommand(cli, out, environment));
        commandLine.addSubcommand(new ViewCommand(cli, out));
        commandLine.addSubcommand(new AddCommand(cli, out));
        commandLine.addSubcommand(new McpCommand(cli, out));
        commandLine.addSubcommand(new SkillCommand(cli, out));
        commandLine.addSubcommand(new AgentCommand(cli, out));
        commandLine.addSubcommand(new PluginCommand(cli, out));
        commandLine.addSubcommand(new GraphCommand(cli, out));
        commandLine.addSubcommand(new SchemaCommand(cli, out));
        commandLine.addSubcommand(new RepoCommand(cli, out));
        commandLine.addSubcommand(new TalkCommand(cli, out));
        commandLine.addSubcommand(new WikiCommand(cli, out, environment));
        commandLine.addSubcommand(new AgentsCommand(cli, out));
        if (api) {
            new ApiCommands(cli, out).addTo(commandLine);
        }
        // A value such as @page.md is read by the commands themselves.
        commandLine.setExpandAtFiles(false);
        commandLine.setCaseInsensitiveEnumValuesAllowed(true);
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

    AuthCommand.Prompt prompt() {
        return prompt.get();
    }

    Credentials.Store credentials() {
        return credentials;
    }

    /** From the option or the environment, or null. */
    String givenHost() {
        String address = host != null ? host : environment.get("WIKIJS_HOST");
        return address == null || address.isBlank() ? null : address;
    }

    /** Address of the wiki, without a slash at the end. */
    String host() {
        String address = givenHost();
        if (address == null) {
            Credentials saved = credentials.read();
            if (saved == null) {
                throw new CliException("Run \"wikijs auth\" first, or set WIKIJS_HOST to the address of the wiki");
            }
            address = saved.host();
        }
        address = address.strip().replaceAll("/+$", "");
        return address.contains("://") ? address : "https://" + address;
    }

    /** Only what was given as an option, or null. */
    String hostOption() {
        return host;
    }

    /** From the environment, or else what "wikijs auth" saved. */
    Credentials login() {
        String address = host();
        String token = environment.get("WIKIJS_PAT");
        if (token == null || token.isBlank()) {
            Credentials saved = credentials.read();
            if (saved == null) {
                throw new CliException("Run \"wikijs auth\" first, or set WIKIJS_PAT to a token");
            }
            // Another wiki must not get to see it.
            if (!saved.host().equalsIgnoreCase(address)) {
                throw new CliException("The saved token is for " + saved.host() + ", not for " + address
                        + ". Run \"wikijs auth\" for that wiki, or set WIKIJS_PAT");
            }
            token = saved.token();
        }
        return new Credentials(address, token.strip());
    }

    /** The account of an AI tool. Never the one of the user instead, or its name would be on what the AI writes. */
    Credentials login(AiTool tool) {
        Credentials saved = credentials.read();
        String token = saved == null ? null : saved.assistants().get(tool.toString());
        if (token == null || !saved.host().equalsIgnoreCase(host())) {
            throw new CliException("There is no account for " + tool + " on " + host() + ". Run \"wikijs mcp install "
                    + tool + "\"");
        }
        return new Credentials(saved.host(), token);
    }

    boolean hasSite() {
        return site != null;
    }

    /** What was given as an option, or null. */
    String site() {
        return site == null ? null : site.strip().toLowerCase();
    }

    UUID siteId(WikiJsApi api) {
        try {
            // Strict, or a typing mistake would lead to the main site.
            return api.sites().getSitesBySiteIdorHostname(site == null ? "current" : site.strip().toLowerCase(),
                    site == null ? null : true, null).join().id();
        } catch (CompletionException e) {
            if (site != null && e.getCause() instanceof WikiJsNotFoundException) {
                throw new CliException("There is no site " + site + ". \"wikijs sites get\" lists them");
            }
            throw e;
        }
    }

    /** For what Wiki.js refuses to a personal access token. Null if the token is not the saved one. */
    WikiJsClient administrationClient() {
        String key = environment.get("WIKIJS_API_KEY");
        if (key != null && !key.isBlank()) {
            return WikiJsClient.create(new ClientConfiguration(host(), key.strip()));
        }
        String token = environment.get("WIKIJS_PAT");
        if (token != null && !token.isBlank()) {
            return null;
        }
        Credentials saved = credentials.read();
        if (saved == null || !saved.host().equalsIgnoreCase(host())) {
            return null;
        }
        if (saved.apiKey() == null) {
            throw new CliException("Wiki.js refuses personal access tokens for this, also those of administrators."
                    + " Run \"wikijs auth\" to add an API key");
        }
        return WikiJsClient.create(new ClientConfiguration(saved.host(), saved.apiKey()));
    }

    WikiJsClient client() {
        Credentials login = login();
        return WikiJsClient.create(new ClientConfiguration(login.host(), login.token()));
    }

    @Override
    public void run() {
        spec.commandLine().usage(spec.commandLine().getOut());
    }
}
