package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;

/** Starts the program in wikijs-view, which stays open on its own. It gets no token: the user signs in there. */
@Command(name = "view", mixinStandardHelpOptions = true,
        description = "Open a site of the wiki in a window of its own.",
        footer = {"", "Sign in there once: the window keeps the session, and opens the last page the next time."})
final class ViewCommand implements Callable<Integer> {

    /** Starts a program without waiting for it. */
    interface Starter {

        void start(List<String> command) throws IOException;
    }

    private final WikiJsCli cli;
    private final PrintStream out;
    Starter starter = command -> new ProcessBuilder(command).redirectInput(nothing())
            .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();

    @Parameters(paramLabel = "HOSTNAME", arity = "0..1", description = "The site. Asked for if left out.")
    private String hostname;

    ViewCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    static ProcessBuilder.Redirect nothing() {
        return ProcessBuilder.Redirect.from(
                Path.of(System.getProperty("os.name").startsWith("Windows") ? "NUL" : "/dev/null").toFile());
    }

    @Override
    public Integer call() throws IOException {
        String wiki = cli.login().host();
        String name = hostname != null ? hostname : cli.site();
        String address = address(wiki, name != null ? name : choose(wiki));
        String program = program();
        Path directory = directory(address);
        // The same for all sites, so that signing in once is enough.
        Path browser = directory(wiki).resolve("browser");
        starter.start(List.of(program, address, directory.toString(), browser.toString()));
        out.println("Opened " + address + ". The windows of all sites keep your session in " + browser);
        return 0;
    }

    private static Path directory(String address) {
        return Path.of(System.getProperty("user.home"), ".wikijs", "view",
                URI.create(address).getAuthority().replace(':', '_'));
    }

    private String choose(String wiki) {
        List<Site> sites = sites();
        for (int i = 0; i < sites.size(); i++) {
            out.printf("  %d. %s  %s%n", i + 1, sites.get(i).hostname(), sites.get(i).title());
        }
        String answer = cli.prompt().line("Which site? " + (sites.isEmpty() ? "Hostname" : "Number or hostname")
                + ", or Enter for " + URI.create(wiki).getAuthority() + ": ");
        if (answer == null) {
            throw new CliException("Nothing was chosen");
        }
        answer = answer.strip();
        return answer.isEmpty() ? null : answer.matches("[1-9][0-9]?") && Integer.parseInt(answer) <= sites.size()
                ? sites.get(Integer.parseInt(answer) - 1).hostname() : answer;
    }

    /** Only an API key may list them, so there may be none. */
    private List<Site> sites() {
        try (WikiJsClient client = cli.administrationClient()) {
            return client == null ? List.of() : new WikiJsApi(client).sites().getSites(null).join();
        } catch (CliException | IOException e) {
            return List.of();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsException) {
                return List.of();
            }
            throw e;
        }
    }

    private String address(String wiki, String answer) throws IOException {
        if (answer == null) {
            return wiki;
        }
        String name = answer.strip().toLowerCase().replaceAll("^https?://", "").replaceAll("[:/?#].*$", "");
        URI uri = URI.create(wiki);
        if (name.equals("*") || name.equals(uri.getHost())) {
            return wiki;
        }
        try (WikiJsClient client = cli.client()) {
            if (!name.matches("[a-z0-9.-]+")) {
                throw new CliException("Not a hostname: " + answer);
            }
            new WikiJsApi(client).sites().getSitesBySiteIdorHostname(name, true, null).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                throw new CliException("There is no site " + name + ". \"wikijs site init\" creates one");
            }
            throw e;
        }
        return uri.getScheme() + "://" + name + (uri.getPort() < 0 ? "" : ":" + uri.getPort());
    }

    private static String program() {
        String name = System.getProperty("os.name").startsWith("Windows") ? "wikijs-view.exe" : "wikijs-view";
        String cli = System.getProperty("jpackage.app-path");
        Path program = cli == null ? null : Path.of(cli).resolveSibling(name);
        if (program == null || !Files.isRegularFile(program)) {
            throw new CliException("This needs " + name + " next to the wikijs program");
        }
        return program.toString();
    }
}
