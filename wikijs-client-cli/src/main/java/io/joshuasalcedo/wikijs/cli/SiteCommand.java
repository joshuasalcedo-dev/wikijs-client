package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.valueobject.exception.ValueObjectException;
import io.joshuasalcedo.valueobject.network.DomainName;
import io.joshuasalcedo.wikijs.api.SitesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.api.model.TreeGraph;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;

@Command(name = "site", mixinStandardHelpOptions = true,
        description = "Set up a site of the wiki, with a folder for its pages. For single settings, see \"sites\".")
final class SiteCommand {

    private static final JsonMapper JSON = new JsonMapper();

    private final WikiJsCli cli;
    private final PrintStream out;
    private final Map<String, String> environment;
    @Spec
    private CommandSpec spec;

    SiteCommand(WikiJsCli cli, PrintStream out, Map<String, String> environment) {
        this.cli = cli;
        this.out = out;
        this.environment = environment;
    }

    @Command(name = "init", mixinStandardHelpOptions = true,
            description =
                    "Create a site: in the wiki, at Cloudflare, and as a folder. Or choose one that exists, to get it"
                    + " as a folder or to add a page. Asks before it changes anything.",
            footer = {"", "What is there already stays, so it can be run again.",
                    "The Cloudflare token is not saved. It can also be in CLOUDFLARE_API_TOKEN."})
    void init(
            @Parameters(paramLabel = "DIRECTORY", arity = "0..1", description = "The folder. Asked for if left out.")
            Path directory,
            @Option(names = "--hostname", description = "Such as docs.example.com. Asked for if left out.")
            String givenHostname,
            @Option(names = "--title", description = "Asked for if left out.") String givenTitle,
            @Option(names = "--no-cloudflare", description = "Leave Cloudflare as it is.") boolean noCloudflare,
            @Option(names = {"-y", "--yes"}, description =
                    "Do it without asking. What was left out gets its default, and"
                    + " Cloudflare is only used with CLOUDFLARE_API_TOKEN.") boolean yes)
            throws IOException, InterruptedException {
        String wiki = cli.login().host(); // Says so if there is none.
        if (yes && givenHostname == null) {
            throw new CliException("--yes needs --hostname");
        }
        AuthCommand.Prompt prompt = yes ? null : cli.prompt();

        Known existing = givenHostname != null ? null : existing(prompt);
        if (existing != null) {
            int action = one(prompt, "What do you want to do with " + existing.hostname() + "?", List.of(
                    new Picker.Choice("Migrate it to a folder", existing.folder() != null ? "it is in "
                    + existing.folder()
                            + ", and gets synced" : "copies its pages to this computer, and keeps both the same",
                            false),
                    new Picker.Choice("Add a page", "also below a page that is there", false)));
            if (action == 1) {
                addPage(prompt, existing);
                return;
            }
            if (existing.folder() != null && directory == null) {
                directory = existing.folder();
            }
        }
        String hostname = existing != null ? existing.hostname() : hostname(givenHostname != null ? givenHostname
                : prompt.line("Hostname of the site, such as docs.example.com: "));
        Site site = find(hostname);
        if (site != null) {
            out.println("The wiki already has this site: \"" + site.title() + "\"");
        }
        String title = site != null ? site.title() : givenTitle != null ? givenTitle : yes ? hostname
                : answer(prompt.line("Title [" + hostname + "]: "), hostname);
        Path usual = sites().resolve(hostname);
        Path folder = (directory != null ? directory : yes ? usual
                : Path.of(answer(prompt.line("Folder [" + usual + "]: "), usual.toString())))
                .toAbsolutePath().normalize();
        if (Files.exists(folder) && !Files.isDirectory(folder)) {
            throw new CliException(folder + " is a file");
        }

        // An existing site that was chosen already has an address.
        noCloudflare |= existing != null;
        String token = noCloudflare ? null : environment.get("CLOUDFLARE_API_TOKEN");
        if (!yes && !noCloudflare && (token == null || token.isBlank())) {
            out.println("Create a Cloudflare token here: " + Cloudflare.TOKEN_PAGE);
            out.println("It needs: " + Cloudflare.PERMISSIONS);
            token = prompt.secret("Cloudflare token (stays hidden and is not saved, Enter skips Cloudflare): ");
        }
        boolean usesCloudflare = token != null && !token.isBlank();
        try (Cloudflare cloudflare = new Cloudflare(
                environment.getOrDefault("WIKIJS_CLOUDFLARE_API", Cloudflare.API),
                usesCloudflare ? token.strip() : "")) {
            if (site == null && environment.containsKey(AiCommands.NO_NEW_SITES)) {
                throw new CliException(environment.get(AiCommands.NO_NEW_SITES));
            }
            Cloudflare.Plan plan = usesCloudflare ? cloudflare.plan(hostname, URI.create(wiki).getHost()) : null;
            Map<Path, String> files = files(folder, wiki, hostname, title, site == null);

            List<String> steps = new ArrayList<>();
            if (site == null) {
                steps.add("Wiki: create the site \"" + title + "\" at " + hostname);
            }
            if (plan != null) {
                steps.addAll(plan.steps());
            }
            files.keySet().stream().filter(file -> !Files.exists(file)).map(file -> "File: " + file)
                    .forEach(steps::add);
            if (steps.isEmpty()) {
                out.println("Everything is there already.");
            } else {
                out.println("This will be done:");
                steps.forEach(step -> out.println("  - " + step));
                String go = yes ? "y" : prompt.line("Go on? [y/N]: ");
                if (go == null || !go.strip().toLowerCase().matches("y|yes")) {
                    throw new CliException("Nothing was changed");
                }
                if (site == null) {
                    create(hostname, title);
                    out.println("The wiki has the site.");
                }
                if (plan != null) {
                    cloudflare.apply(plan);
                    out.println("Cloudflare leads " + hostname + " to the wiki.");
                }
                write(files);
                out.println("The folder is " + folder);
            }
            if (plan != null && plan.inFile()) {
                out.println("The tunnel is configured in a file on its server. Add this there, above the last rule,"
                        + " with the same service as " + URI.create(wiki).getHost() + ", and restart cloudflared:\n"
                        + "  - hostname: " + hostname + "\n    service: ...");
            }
        }
        remember(folder);
        out.println("The site is at https://" + hostname + (usesCloudflare ? ". The first time, this can take a few"
                + " minutes." : existing != null ? "." : " once that address leads to the wiki."));
        try {
            sync(folder, new SiteSync.Options(false, null, null));
            out.println("From now on, \"wikijs site sync\" keeps the folder and the site the same.");
        } catch (CliException | CompletionException e) {
            Throwable cause = e instanceof CompletionException ? e.getCause() : e;
            if (!(cause instanceof CliException || cause instanceof WikiJsException)) {
                throw e;
            }
            out.println("The pages are not synced yet: " + cause.getMessage()
                    + "\nTry again with \"wikijs site sync\".");
        }
    }

    /** The one that was chosen, or null for a new one. */
    private Known existing(AuthCommand.Prompt prompt) throws IOException {
        List<Known> sites = known(cli, cli.login(), true).stream().filter(Known::wiki).toList();
        if (sites.isEmpty()) {
            return null;
        }
        List<Picker.Choice> choices = new ArrayList<>(List.of(new Picker.Choice("A new site", "", false)));
        sites.forEach(site -> choices.add(new Picker.Choice(site.hostname(), site.title(), false)));
        int chosen = one(prompt, "Which site?", choices);
        return chosen == 0 ? null : sites.get(chosen - 1);
    }

    private int one(AuthCommand.Prompt prompt, String title, List<Picker.Choice> choices) {
        Integer chosen = prompt.one(title, choices);
        if (chosen != null) {
            return chosen;
        }
        out.println(title);
        for (int i = 0; i < choices.size(); i++) {
            out.println("  " + (i + 1) + ". " + choices.get(i).name()
                    + (choices.get(i).about().isEmpty() ? "" : "  (" + choices.get(i).about() + ")"));
        }
        String answer = answer(prompt.line("Number [1]: "), "1");
        if (!answer.matches("[0-9]{1,6}") || Integer.parseInt(answer) < 1
                || Integer.parseInt(answer) > choices.size()) {
            throw new CliException("Not one of the numbers: " + answer);
        }
        return Integer.parseInt(answer) - 1;
    }

    /** Asks where it goes, what it is called and what is in it. Never changes a page that is there. */
    private void addPage(AuthCommand.Prompt prompt, Known site) throws IOException {
        List<TreeGraph.PagesItem> pages;
        try (WikiJsClient client = cli.client()) {
            WikiJsApi api = new WikiJsApi(client);
            TreeGraph graph = api.tree().getTreeGraph(find(site.hostname()).id(), null, null).join();
            pages = graph.pages().stream().filter(page -> graph.locale().equals(page.locale()))
                    .sorted(java.util.Comparator.comparing(TreeGraph.PagesItem::path)).toList();
        }
        List<Picker.Choice> places = new ArrayList<>(List.of(new Picker.Choice("At the top", "", false)));
        pages.forEach(page -> places.add(new Picker.Choice(
                "  ".repeat((int) page.path().chars().filter(letter -> letter == '/').count()) + page.title(),
                page.path(), false)));
        int place = one(prompt, "Where? Below which page?", places);
        String title = answer(prompt.line("Title of the page: "), "");
        if (title.isEmpty()) {
            throw new CliException("A page needs a title. Nothing was changed");
        }
        String usual = AddCommand.newPath((place == 0 ? "" : pages.get(place - 1).path() + "/")
                + title.replaceAll("[^\\p{L}\\p{N}]+", "-"));
        String path = AddCommand.newPath(answer(prompt.line("Path [" + usual + "]: "), usual));
        if (path.isEmpty()) {
            throw new CliException("A page needs a path. Nothing was changed");
        }
        if (pages.stream().anyMatch(page -> page.path().equalsIgnoreCase(path))) {
            throw new CliException("There is a page at " + path + " already. Nothing was changed");
        }
        String given = answer(prompt.line("File with the text (.md, .adoc or .html) [empty page]: "), "");
        Path made = given.isEmpty() ? Files.createTempFile("wikijs", ".md") : null;
        try {
            if (made != null) {
                Files.writeString(made, "# " + title + "\n");
            }
            Path file = made != null ? made : Path.of(given.replaceAll("^\"|\"$", "")); // As Windows copies a path.
            List<String> command = new ArrayList<>(List.of("--site=" + site.hostname(), "add", file.toString(),
                    "--path=" + path, "--title=" + title));
            if (cli.givenHost() != null) {
                command.addFirst("--host=" + cli.givenHost());
            }
            if (spec.root().commandLine().execute(command.toArray(String[]::new)) != 0) {
                throw new CliException("The page was not added");
            }
        } finally {
            if (made != null) {
                Files.delete(made);
            }
        }
        out.println("The page is at https://" + site.hostname() + "/" + path);
        if (site.folder() != null) {
            sync(site.folder(), new SiteSync.Options(false, null, null));
        }
    }

    /** The directory that has the saved login as well. Only what is in "sites" there goes to the wiki. */
    private Path home() {
        return (cli.credentials() == null ? Credentials.Store.inHome() : cli.credentials()).file().toAbsolutePath()
                .getParent();
    }

    private Path sites() {
        return home().resolve("sites");
    }

    /** @param wiki null if the wiki does not have it, or cannot be reached. @param folder null if there is none */
    private record Known(String hostname, String title, boolean wiki, Path folder) {
    }

    /** @param all also those without a folder, which the wiki only tells with an API key */
    private static List<Known> known(WikiJsCli cli, Credentials login, boolean all) throws IOException {
        Map<String, Known> found = new java.util.TreeMap<>();
        WikiJsClient administration = null;
        boolean noKey = false;
        try {
            administration = all ? cli.administrationClient() : null;
        } catch (CliException e) {
            noKey = true; // So only those with a folder are known.
        }
        try (WikiJsClient client = administration != null ? administration
                : WikiJsClient.create(new ClientConfiguration(login.host(), login.token()))) {
            for (Site site : !all ? List.<Site>of() : new WikiJsApi(client).sites().getSites(null).join()) {
                // "*" is the one for all other addresses.
                String hostname = "*".equals(site.hostname()) ? URI.create(login.host()).getHost() : site.hostname();
                found.put(hostname, new Known(hostname, site.title(), true, null));
            }
        } catch (CompletionException e) {
            if (!(e.getCause() instanceof WikiJsException)) {
                throw e;
            }
        }
        for (Path folder : folders(cli)) {
            JsonNode settings = SiteSync.toml(folder.resolve(SiteSync.SETTINGS));
            String hostname = hostname(folder);
            Known site = found.get(hostname);
            found.put(hostname, new Known(hostname, site != null ? site.title()
                    : settings.path("title").asString(hostname), site != null || !all || noKey, folder));
        }
        return List.copyOf(found.values());
    }

    static String hostname(Path folder) {
        return SiteSync.toml(folder.resolve(SiteSync.SETTINGS)).path("hostname")
                .asString(folder.getFileName().toString());
    }

    /** Those in "sites", and those elsewhere that "site init" or "site sync" have noted. */
    static List<Path> folders(WikiJsCli cli) throws IOException {
        Path home = PluginCommand.home(cli);
        List<Path> found = new ArrayList<>();
        if (Files.isDirectory(home.resolve("sites"))) {
            try (var all = Files.list(home.resolve("sites"))) {
                all.sorted().forEach(found::add);
            }
        }
        SiteSync.toml(configuration(home)).path("folders").forEach(folder -> found.add(Path.of(folder.asString())));
        return found.stream().filter(folder -> Files.exists(folder.resolve(SiteSync.SETTINGS))).distinct().toList();
    }

    /** So that the folder is found from everywhere, also by AI tools. */
    private void remember(Path folder) throws IOException {
        Path file = configuration(home());
        if (folder.startsWith(sites())) {
            return;
        }
        List<String> folders = new ArrayList<>();
        SiteSync.toml(file).path("folders").forEach(other -> folders.add(other.asString()));
        if (!folders.contains(folder.toString())) {
            folders.add(folder.toString());
            setting(file, "folders", folders,
                    "Folders of sites that are not in \"sites\". \"wikijs site init\" and \"sync\" add them.");
        }
    }

    /** Changes one list in config.toml, and leaves the rest as it is, with all comments. */
    static void setting(Path file, String key, List<String> values, String comment) throws IOException {
        String current = Files.readString(file);
        // A string in JSON is also one in TOML.
        String line = key + " = [" + values.stream().map(JSON::writeValueAsString)
                .collect(java.util.stream.Collectors.joining(", ")) + "]";
        var matcher = java.util.regex.Pattern.compile("(?ms)^" + key + "\\s*=\\s*\\[.*?]").matcher(current);
        // At the top, because below a [table] it would belong to that.
        TextFiles.write(file, matcher.find() ? matcher.replaceFirst(java.util.regex.Matcher.quoteReplacement(line))
                : "# " + comment + "\n" + line + "\n\n" + current);
    }

    @Command(name = "list", mixinStandardHelpOptions = true,
            description = "Show the sites of the wiki, and their folders.")
    void list() throws IOException {
        for (Known site : known(cli, cli.login(), true)) {
            out.println(site.hostname() + "  \"" + site.title() + "\""
                    + (site.wiki() ? "" : "  (not found in the wiki)")
                    + "\n    " + (site.folder() == null ? "no folder yet" : site.folder()));
        }
        Credentials saved = cli.credentials() == null ? null : cli.credentials().read();
        if (saved != null && saved.apiKey() == null) {
            out.println("Only sites with a folder are shown. To see all of them, add an API key with \"wikijs auth\".");
        }
    }

    /**
     * So that an AI tool knows the sites in every directory. Empty if something is wrong, because it is only a help.
     */
    static String forAi(WikiJsCli cli, Credentials login) {
        try {
            List<Known> sites = known(cli, login, AiCommands.isAdministrator(login));
            if (sites.isEmpty()) {
                return "";
            }
            String own = cli.hasSite() ? cli.site() : URI.create(login.host()).getHost();
            StringBuilder text = new StringBuilder("\n\nSites of the person, whatever directory you are in:");
            for (Known site : sites) {
                text.append("\n- https://").append(site.hostname()).append(" (").append(site.title()).append(")")
                        .append(site.folder() == null ? "" : ", folder " + site.folder());
            }
            return text.append("\nThe tools of this server work on ").append(own)
                    .append(". For another site, use wikijs_command")
                    .append(" with --site=HOSTNAME, such as [\"graph\", \"search\", \"WORDS\", \"--site=HOSTNAME\"]. "
                    + "If it is not clear")
                    .append(" which site the person means, ask.").toString();
        } catch (IOException | RuntimeException e) {
            return "";
        }
    }

    @Command(name = "sync", mixinStandardHelpOptions = true,
            description =
                    "Make the folders in .wikijs/sites and their sites the same: pages both ways, files to the wiki.",
            footer = {"", "Links to files in the folder become links to the uploaded ones. sitemap.json lists what is"
                    + " where. Paths in \"ignore\" of .site/site.toml, or of .wikijs/config.toml for all sites, stay"
                    + " out of it."})
    int sync(
            @Parameters(paramLabel = "DIRECTORY", arity = "0..1",
                    description = "Only this folder. Default: all of them, or the one of --site.") Path directory,
            @Option(names = "--watch", description = "Go on until Ctrl+C: sync when a file is saved, and"
                    + " look for changes in the wiki every few seconds.") boolean watch,
            @Option(names = "--dry-run", description = "Only show what would be done.") boolean dryRun,
            @Option(names = "--keep", paramLabel = "SIDE", description = "If a page was changed on both sides: mine or"
                    + " wiki. Otherwise it is left as it is.") SiteSync.Side keep,
            @Option(names = "--delete",
            description = "Delete pages that were deleted on the other side. Asks for each.")
            boolean delete) throws IOException, InterruptedException {
        if (watch && (delete || keep != null)) {
            throw new CliException("--watch does not go with --delete or --keep");
        }
        JsonNode configuration = configuration();
        AuthCommand.Prompt prompt = delete && !dryRun ? cli.prompt() : null;
        var options = new SiteSync.Options(dryRun, keep, !delete ? null : action -> {
            String answer = prompt == null ? "" : prompt.line("  " + action + "? [y/N]: ");
            return answer != null && answer.strip().matches("(?i)y(es)?");
        });
        List<Path> folders = folders(directory);
        long seconds = Math.max(5, configuration.path("watchSeconds").asLong(20));
        boolean first = true;
        while (true) {
            // First, so that nothing saved meanwhile is missed.
            Map<Path, String> before = watch ? saved(folders) : null;
            int problems = 0;
            for (Path folder : folders) {
                try {
                    problems += first || !watch ? sync(folder, options) : syncQuietly(folder, options);
                } catch (CliException | CompletionException e) {
                    Throwable cause = e instanceof CompletionException ? e.getCause() : e;
                    if (!(cause instanceof CliException || cause instanceof WikiJsException)) {
                        throw e;
                    }
                    problems++; // The other sites still get their turn.
                    out.println(folder.getFileName() + ": " + cause.getMessage());
                }
            }
            if (!watch) {
                return problems == 0 ? 0 : 1;
            }
            if (first) {
                out.println("Watching the files, and the wiki every " + seconds + " seconds. Ctrl+C stops it.");
            }
            first = false;
            for (long waited = 0; waited < seconds; waited++) {
                Thread.sleep(1000);
                Map<Path, String> now = saved(folders);
                if (!now.equals(before)) {
                    Thread.sleep(500); // An editor may still be writing.
                    if (saved(folders).equals(now)) {
                        break;
                    }
                }
            }
        }
    }

    /** When each file was saved. The folders are small, and this also works on network drives. */
    private static Map<Path, String> saved(List<Path> folders) throws IOException {
        Map<Path, String> found = new java.util.HashMap<>();
        for (Path folder : folders) {
            Files.walkFileTree(folder, new java.nio.file.SimpleFileVisitor<>() {
                @Override
                public java.nio.file.FileVisitResult preVisitDirectory(
                        Path directory, java.nio.file.attribute.BasicFileAttributes attributes) {
                    String name = directory.getFileName().toString();
                    return !directory.equals(folder) && (name.startsWith(".") && !name.equals(".site")
                            || name.equals("node_modules")) ? java.nio.file.FileVisitResult.SKIP_SUBTREE
                            : java.nio.file.FileVisitResult.CONTINUE;
                }

                @Override
                public java.nio.file.FileVisitResult visitFile(
                        Path file, java.nio.file.attribute.BasicFileAttributes attributes) {
                    String name = file.getFileName().toString();
                    // Not what the sync itself writes each time.
                    if (!name.equals(SiteSync.SITEMAP) && !name.equals("catalog.json") && !name.equals("sync.lock")
                            && !name.endsWith(".tmp")) {
                        found.put(file, attributes.lastModifiedTime() + " " + attributes.size());
                    }
                    return java.nio.file.FileVisitResult.CONTINUE;
                }

                @Override
                public java.nio.file.FileVisitResult visitFileFailed(Path file, IOException e) {
                    return java.nio.file.FileVisitResult.CONTINUE; // Deleted just now.
                }
            });
        }
        return found;
    }

    @Command(name = "skill", mixinStandardHelpOptions = true,
            description = "Make a skill of a site, so that AI tools know what it documents and how to behave there.",
            footer = {"",
                    "It has the title of the site, what you wrote in its AGENTS.md, and the list of its pages. Run it"
                    + " again after larger changes. It only stays on this computer."})
    void skill(
            @Parameters(paramLabel = "DIRECTORY", arity = "0..1",
                    description = "Only this folder. Default: all of them, or the one of --site.") Path directory,
            @Option(names = "--install", arity = "0..1", split = ",", fallbackValue = "", paramLabel = "TOOL",
                    description = "Also install it for all your projects, with \"npx skills\". Asks for which tools, or"
                            + " name them: --install=claude,codex.") List<String> tools)
            throws IOException, InterruptedException {
        for (Path folder : folders(directory)) {
            SiteSkill skill = SiteSkill.of(folder);
            Path target = skill.write(folder);
            out.println("Made the skill \"" + skill.name() + "\": " + target.resolve("SKILL.md"));
            if (tools != null) {
                SkillCommand.install("./", skill.name(), tools.stream().filter(tool -> !tool.isBlank()).toList(),
                        target);
            }
        }
    }

    private List<Path> folders(Path directory) throws IOException {
        if (directory != null) {
            Path folder = directory.toAbsolutePath().normalize();
            if (!Files.exists(folder.resolve(SiteSync.SETTINGS))) {
                throw new CliException(folder + " is not the folder of a site. \"wikijs site init\" makes it one");
            }
            remember(folder);
            return List.of(folder);
        }
        List<Path> found = new ArrayList<>(folders(cli));
        if (cli.hasSite()) {
            found.removeIf(folder -> !hostname(folder).equalsIgnoreCase(cli.site()));
        }
        if (found.isEmpty()) {
            throw new CliException("There is no folder of " + (cli.hasSite() ? cli.site() : "a site")
                    + " yet. \"wikijs site init\" adds one");
        }
        return found;
    }

    private int sync(Path folder, SiteSync.Options options) throws IOException {
        out.println(folder + ":");
        return sync(folder, options, out);
    }

    /** Says nothing if there was nothing to do, or only what it said before. */
    private int syncQuietly(Path folder, SiteSync.Options options) throws IOException {
        var text = new java.io.ByteArrayOutputStream();
        int problems = sync(folder, options, new PrintStream(text, true, StandardCharsets.UTF_8));
        String said = text.toString(StandardCharsets.UTF_8);
        if (!said.equals(lastSaid.put(folder, said)) && !said.startsWith("  Nothing")) {
            out.print(folder + ":\n" + said);
        }
        return problems;
    }

    private final Map<Path, String> lastSaid = new java.util.HashMap<>();

    private int sync(Path folder, SiteSync.Options options, PrintStream output) throws IOException {
        try (WikiJsClient client = cli.client()) {
            SiteSync sync = new SiteSync(new WikiJsApi(client), output, folder, configuration(), options);
            String wiki = cli.login().host();
            if (!wiki.equalsIgnoreCase(sync.wiki())) { // Or it could end up in the wrong one.
                throw new CliException("This folder is for " + sync.wiki() + ", but you are signed in to " + wiki);
            }
            int problems = sync.run();
            if (problems == 0 && sync.changes() == 0) {
                output.println("  Nothing to do, both are the same.");
            }
            return problems;
        }
    }

    /** What counts for all sites. Made with the defaults if it is not there. */
    private JsonNode configuration() throws IOException {
        return SiteSync.toml(configuration(home()));
    }

    static Path configuration(Path home) throws IOException {
        Path file = home.resolve("config.toml");
        if (!Files.exists(file)) {
            TextFiles.write(file, """
                    # For all sites in the "sites" folder here. Each one has its own settings in .site/site.toml.

                    # How often "wikijs site sync --watch" looks for changes in the wiki.
                    watchSeconds = 20

                    # Paths that are never synced, with everything below them, such as ["drafts", "internal/talks"].
                    ignore = []
                    """);
        }
        return file;
    }

    private static String answer(String answer, String otherwise) {
        if (answer == null) {
            throw new CliException("Nothing was changed");
        }
        return answer.isBlank() ? otherwise : answer.strip();
    }

    /** Also takes the address of a page, as copied from a browser. */
    private static String hostname(String answer) {
        String name = answer == null ? "" : answer.strip().toLowerCase().replaceAll("^https?://", "")
                .replaceAll("[/?#].*$", "");
        try {
            return DomainName.parse(name).value();
        } catch (ValueObjectException e) {
            throw new CliException("Not a hostname: " + answer + ". " + e.getMessage());
        }
    }

    private Site find(String hostname) {
        try (WikiJsClient client = cli.client()) {
            return new WikiJsApi(client).sites().getSitesBySiteIdorHostname(hostname, true, null).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                return null;
            }
            throw e;
        } catch (IOException e) {
            throw new CliException("Cannot reach the wiki: " + e.getMessage());
        }
    }

    private void create(String hostname, String title) throws IOException {
        WikiJsClient administration = cli.administrationClient();
        // Null if the token is from the environment, where it can be an API key.
        try (WikiJsClient client = administration != null ? administration : cli.client()) {
            new WikiJsApi(client).sites().postSites(new SitesApi.PostSitesRequest(hostname, title), null).join();
        }
    }

    private static Map<Path, String> files(Path folder, String wiki, String hostname, String title,
                                           boolean isNew) throws IOException {
        String script;
        try (InputStream in = SiteCommand.class.getResourceAsStream("InitializeFilePath.java")) {
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Map<Path, String> files = new java.util.LinkedHashMap<>();
        if (isNew) { // Otherwise the one of the wiki is the right one.
            files.put(folder.resolve("index/index.md"), "# " + title + "\n\nWelcome to " + title + ".\n");
        }
        files.put(folder.resolve(SiteSkill.INSTRUCTIONS), """
                # Instructions for AI tools

                This is the folder of the wiki "%s", at https://%s. A page is a directory with an `index.md`, and files go in
                `[files]`. After a change, run `wikijs site sync`.

                A discussion, question or proposal is a comment on the page it is about, not a new page.

                ## For this wiki

                Write here how AI tools should behave: who the readers are, which words to use, what never to write.
                """.formatted(title, hostname));
        files.put(folder.resolve("CLAUDE.md"), "@AGENTS.md\n"); // Claude Code reads only this one.
        files.put(folder.resolve("[files]/catalog.json"), "[]\n");
        files.put(folder.resolve("[scripts]/InitializeFilePath.java"), script);
        // A string in JSON is also one in TOML.
        files.put(folder.resolve(SiteSync.SETTINGS), """
                # Which site this folder is the copy of.
                wiki = %s
                hostname = %s
                title = %s

                # Paths that are never synced, with everything below them, such as ["drafts", "internal/talks"].
                ignore = []
                """.formatted(JSON.writeValueAsString(wiki), JSON.writeValueAsString(hostname),
                JSON.writeValueAsString(title)));
        files.put(folder.resolve(".gitignore"), ".idea/\n.env\n.site/sync.lock\n.site/skill/\n");
        return files;
    }

    private static void write(Map<Path, String> files) throws IOException {
        for (var file : files.entrySet()) {
            if (!Files.exists(file.getKey())) {
                TextFiles.write(file.getKey(), file.getValue());
            }
        }
    }
}
