package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsForbiddenException;
import io.joshuasalcedo.wikijs.client.WikiJsUnauthorizedException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.Console;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;

@Command(name = "auth", mixinStandardHelpOptions = true,
        description = "Ask for the address of your wiki and a token, and save them for all other commands.",
        footer = {"", "The environment variables WIKIJS_HOST and WIKIJS_PAT go before what is saved."})
final class AuthCommand implements Callable<Integer> {

    /** Asks the user. */
    interface Prompt {

        String line(String question);

        String secret(String question);

        /** The positions of the chosen ones, or null if this can only ask questions. */
        default java.util.List<Integer> pick(String title, java.util.List<Picker.Choice> choices) {
            return null;
        }

        /** The position of the chosen one, or null if this can only ask questions. */
        default Integer one(String title, java.util.List<Picker.Choice> choices) {
            return null;
        }

        static Prompt console() {
            Console console = System.console();
            if (console == null || !console.isTerminal()) {
                throw new CliException("This command asks questions, so it needs a terminal");
            }
            return new Prompt() {
                @Override
                public String line(String question) {
                    return console.readLine("%s", question);
                }

                @Override
                public String secret(String question) {
                    char[] secret = console.readPassword("%s", question);
                    return secret == null ? null : new String(secret);
                }

                @Override
                public java.util.List<Integer> pick(String title, java.util.List<Picker.Choice> choices) {
                    return Picker.pick(title, choices);
                }

                @Override
                public Integer one(String title, java.util.List<Picker.Choice> choices) {
                    return Picker.one(title, choices);
                }
            };
        }
    }

    private final WikiJsCli cli;
    private final PrintStream out;

    AuthCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Override
    public Integer call() throws Exception {
        Prompt prompt = cli.prompt();
        Credentials saved = cli.credentials().read();
        String address = cli.givenHost();
        if (address == null) {
            address = answer(prompt.line("Address of the wiki" + (saved == null ? "" : " [" + saved.host() + "]")
                    + ": "), saved == null ? null : saved.host());
        }
        String host = origin(address);
        out.println("Found \"" + title(host) + "\".");
        out.println("Create a token here: " + host + "/_profile/tokens");
        Credentials old = saved != null && saved.host().equals(host) ? saved : null;
        String token = answer(prompt.secret("Token (stays hidden" + (old == null ? "" : ", Enter keeps the saved one")
                + "): "), old == null ? null : old.token());
        String name = check(host, token);
        var assistants = old == null ? null : old.assistants();
        String oldKey = old == null ? null : old.apiKey();
        cli.credentials().write(new Credentials(host, token, oldKey, assistants));
        out.println("Signed in" + (name == null ? "" : " as " + name) + ". Saved in " + cli.credentials().file());

        out.println("To also manage sites, users and settings, create an API key here: " + host + "/_admin/api");
        String key = prompt.secret("API key (stays hidden, Enter "
                + (oldKey == null ? "skips this" : "keeps the saved one")
                + "): ");
        if (key != null && !key.isBlank()) {
            checkKey(host, key.strip());
            cli.credentials().write(new Credentials(host, token, key.strip(), assistants));
            out.println("The API key is saved as well. Only commands that need it use it.");
        }
        return 0;
    }

    private static String answer(String answer, String otherwise) {
        String result = answer == null || answer.isBlank() ? otherwise : answer.strip();
        if (result == null) {
            throw new CliException("Nothing was entered, so nothing was saved");
        }
        return result;
    }

    /** Also takes the address of a page, as copied from a browser. */
    private static String origin(String address) {
        try {
            URI uri = URI.create(address.contains("://") ? address : "https://" + address);
            if (uri.getHost() != null && uri.getUserInfo() == null && uri.getScheme().matches("(?i)https?")) {
                return uri.getScheme().toLowerCase() + "://" + uri.getHost().toLowerCase()
                        + (uri.getPort() < 0 ? "" : ":" + uri.getPort());
            }
        } catch (IllegalArgumentException e) {
            // Reported below.
        }
        throw new CliException("Not the address of a website: " + address);
    }

    /** Before asking for a token, so that it is not sent to something that is not a wiki. */
    private static String title(String host) throws InterruptedException {
        // Wiki.js refuses the offer of HTTP/2 that Java makes otherwise.
        try (HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10)).build()) {
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                            URI.create(host + "/_api/sites/current")).timeout(Duration.ofSeconds(20)).build(),
                    HttpResponse.BodyHandlers.ofString());
            String location = response.headers().firstValue("Location").orElse(null);
            if (response.statusCode() / 100 == 3 && location != null) {
                throw new CliException(host + " leads to " + URI.create(host).resolve(location).getAuthority()
                        + ". Use the address the wiki itself has");
            }
            JsonNode site = response.statusCode() == 200 ? new JsonMapper().readTree(response.body()) : null;
            if (site != null && site.has("id") && site.has("title")) {
                return site.path("title").asString();
            }
        } catch (IOException e) {
            throw new CliException("Cannot reach " + host + (e.getMessage() == null ? "" : ": " + e.getMessage()));
        } catch (JacksonException e) {
            // Reported below.
        }
        throw new CliException("There is no Wiki.js 3 at " + host);
    }

    private static void checkKey(String host, String key) throws IOException {
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(host, key))) {
            new WikiJsApi(client).sites().getSites(null).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsUnauthorizedException refusal) {
                throw new CliException("The wiki does not accept this API key, so it was not saved: "
                        + refusal.serverMessage());
            }
            if (!(e.getCause() instanceof WikiJsForbiddenException refusal)) {
                throw e;
            }
            if (String.valueOf(refusal.serverMessage()).contains("personal access token")) {
                throw new CliException("This is a personal access token, not an API key, so it was not saved");
            }
            // A key for something else than sites.
        }
    }

    /** @return the name of the user, or null if the token may not tell */
    private static String check(String host, String token) throws IOException {
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(host, token))) {
            JsonNode user = new WikiJsApi(client).users().getUsersWhoami(null).join();
            return user == null ? null : user.path("name").asString(null);
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsForbiddenException) {
                return null; // The token works, but without the scope for this.
            }
            if (e.getCause() instanceof WikiJsUnauthorizedException refusal) {
                throw new CliException("The wiki does not accept this token, so nothing was saved: "
                        + refusal.serverMessage());
            }
            throw e;
        }
    }
}
