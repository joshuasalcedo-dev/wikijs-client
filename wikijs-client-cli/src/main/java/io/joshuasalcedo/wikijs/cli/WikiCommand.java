package io.joshuasalcedo.wikijs.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Makes other forms of a site from its folder. It needs no wiki and no login, so it also works in a build. */
@Command(name = "wiki", mixinStandardHelpOptions = true, description = "Make a GitHub wiki from the folder of a site.")
final class WikiCommand {

    private static final Pattern GITHUB = Pattern.compile("(?i)(?:git@github\\.com:|ssh://git@github\\.com/"
            + "|https://(?:[^@/]+@)?github\\.com/)(?<name>[^/]+/[^/]+?)(?:\\.git)?/?");
    /** In the footer. Says that the files come from here, and may be replaced. */
    private static final String MARK = "<!-- Made by \"wikijs wiki build\" -->";
    private static final String FOOTER = "_Footer.md";
    private static final String SUBJECT = "Update from ";

    private final WikiJsCli cli;
    private final PrintStream out;
    private final Map<String, String> environment;

    WikiCommand(WikiJsCli cli, PrintStream out, Map<String, String> environment) {
        this.cli = cli;
        this.out = out;
        this.environment = environment;
    }

    /** @param remote where its wiki is in git */
    private record Repository(String name, String remote) {
        String address() {
            return "https://github.com/" + name + "/wiki";
        }
    }

    @Command(name = "build", mixinStandardHelpOptions = true,
            description =
                    "Make the files of a GitHub wiki from the folder of a site, with a sidebar and working links.",
            footer = {"",
                    "It copies in one direction: change the pages in the site, not on GitHub. Run \"wikijs site sync\" "
                    + "first"
                    + " to have the newest ones. Paths in \"ignore\" of .site/site.toml stay out.",
                    "Everyone who can see the repository can then read the pages, also if the site needs a login."})
    int build(
            @Parameters(paramLabel = "DIRECTORY", arity = "0..1",
                    description =
                            "The folder of the site. Default: the one in this repository, or of "
                            + "--site.") Path directory,
            @Option(names = "--github", required = true,
            description = "For the wiki of a repository on GitHub.") boolean github,
            @Option(names = "--repo", paramLabel = "OWNER/NAME",
                    description = "Default: the repository that the folder is in.") String name,
            @Option(names = "--to", paramLabel = "DIRECTORY",
            description = "Where to put the files. Default: in .wikijs/github.")
            Path to,
            @Option(names = "--push", description = "Also send them to GitHub.") boolean push,
            @Option(names = "--force",
                    description = "With --push: also replace what was written on GitHub.") boolean force)
            throws IOException, InterruptedException {
        Path folder = folder(cli, directory);
        Repository repository = repository(folder, name);
        Path home = PluginCommand.home(cli);
        Path target = (to != null ? to : home.resolve("github").resolve(repository.name)).toAbsolutePath().normalize();
        if (target.startsWith(folder)) {
            throw new CliException("The files cannot go into the folder of the site, or they would become pages of it");
        }
        SiteSync site = new SiteSync(null, out, folder, SiteSync.toml(home.resolve("config.toml")),
                new SiteSync.Options(true, null, null));
        Map<String, byte[]> files = files(site, folder, repository);
        if (Files.exists(target) && !isEmpty(target) && !isMine(target)) {
            throw new CliException(target + " has other files in it. Choose another directory with --to");
        }
        replace(target, files);
        long pages = files.keySet().stream().filter(file -> !file.contains("/") && file.endsWith(".md")
                && !file.startsWith("_")).count();
        out.println("Built " + pages + (pages == 1 ? " page" : " pages") + " in " + target);
        if (site.problems() > 0) {
            if (push) {
                out.println("Nothing was sent to GitHub, because of the problems above.");
            }
            return 1;
        }
        if (push) {
            push(repository, files, site.hostname(), force);
        } else {
            out.println("Nothing was sent to GitHub. --push does that, to " + repository.address());
        }
        return 0;
    }

    // Where it comes from, and goes to

    static Path folder(WikiJsCli cli, Path directory) throws IOException {
        if (directory != null) {
            Path folder = directory.toAbsolutePath().normalize();
            if (!isSite(folder)) {
                throw new CliException(folder + " is not the folder of a site. \"wikijs site init\" makes it one");
            }
            return folder;
        }
        List<Path> found = new ArrayList<>();
        if (!cli.hasSite()) {
            for (Path each = Path.of("").toAbsolutePath(); each != null; each = each.getParent()) {
                if (isSite(each)) {
                    return each;
                }
                try (var children = Files.list(each)) {
                    children.filter(WikiCommand::isSite).sorted().forEach(found::add);
                }
                if (!found.isEmpty() || Files.exists(each.resolve(".git"))) {
                    break;
                }
            }
        }
        if (found.isEmpty()) {
            found.addAll(SiteCommand.folders(cli));
            found.removeIf(folder -> cli.hasSite() && !SiteCommand.hostname(folder).equalsIgnoreCase(cli.site()));
        }
        if (found.isEmpty()) {
            throw new CliException("There is no folder of " + (cli.hasSite() ? cli.site() : "a site")
                    + " here. \"wikijs site init\" makes one");
        }
        if (found.size() > 1) {
            throw new CliException("Which site? Add one of these:\n  " + String.join("\n  ",
                    found.stream().map(Path::toString).toList()));
        }
        return found.getFirst();
    }

    private static boolean isSite(Path folder) {
        return Files.exists(folder.resolve(SiteSync.SETTINGS));
    }

    private Repository repository(Path folder, String name) throws IOException, InterruptedException {
        // Not "git remote get-url", which answers with replacements from the settings of git.
        Result origin = git(folder, "config", "--get", "remote.origin.url");
        Matcher matcher = GITHUB.matcher(origin.status == 0 ? origin.text : "");
        boolean found = matcher.matches();
        if (name == null && !found) {
            throw new CliException(folder
                    + " is not in a repository from GitHub. Say which one it is for with --repo OWNER/NAME");
        }
        if (name != null && !name.matches("[\\w-]+/[\\w.-]+")) {
            throw new CliException("\"" + name + "\" is not a repository. It looks like OWNER/NAME");
        }
        if (found && (name == null || name.equalsIgnoreCase(matcher.group("name")))) {
            return new Repository(matcher.group("name"), origin.text.replaceFirst("(\\.git)?/?$", ".wiki.git"));
        }
        return new Repository(name, "https://github.com/" + name + ".wiki.git");
    }

    // The files

    private Map<String, byte[]> files(SiteSync site, Path folder, Repository repository) throws IOException {
        Map<String, Path> pages = site.local();
        if (pages.isEmpty()) {
            throw new CliException("There are no pages in " + folder);
        }
        JsonNode sitemap = SiteSync.object(folder.resolve(SiteSync.SITEMAP));
        Map<String, Path> uploads = new HashMap<>();
        sitemap.path("files").properties().forEach(entry -> uploads.put(entry.getValue().path("url").asString(""),
                folder.resolve(entry.getKey()).normalize()));
        Map<String, String> names = names(pages.keySet());
        Map<String, Path> attached = new TreeMap<>();
        String host = site.hostname();

        Map<String, byte[]> files = new TreeMap<>();
        Map<String, String> titles = new TreeMap<>();
        for (var page : pages.entrySet()) {
            String path = page.getKey();
            String text = SiteSync.read(page.getValue());
            String heading = SiteSync.heading(path, text);
            JsonNode last = sitemap.path("pages").path(path);
            String title = last.path("title").asString("");
            titles.put(path, title.isEmpty() || title.equals(last.path("heading").asString("")) ? heading : title);
            // First addresses of the wiki, then files in the folder.
            text = References.replace(text, reference -> {
                String local = reference.replaceFirst("(?i)^https?://" + Pattern.quote(host) + "(?=[/?#]|$)", "");
                if (local.equals(reference) && (!reference.startsWith("/") || reference.startsWith("//"))) {
                    return reference;
                }
                int end = local.replaceAll("[?#].*$", "").length();
                String address = local.substring(0, end);
                Path file = uploads.get(address);
                if (file != null && Files.isRegularFile(file) && file.startsWith(folder)) {
                    return file(file, folder, repository, attached);
                }
                String target = AddCommand.newPath(address);
                target = target.isEmpty() ? "home" : target;
                String known = names.get(target);
                if (known == null) { // The address can start with the language.
                    known = names.get(target.replaceFirst("^[a-z]{2}(-[a-z]+)?/", ""));
                }
                return known == null ? "https://" + host + (local.startsWith("/") ? "" : "/") + local
                        : repository.address() + "/" + References.encode(known) + local.substring(end)
                        .replaceFirst("^\\?[^#]*", "");
            });
            text = References.toWiki(text, page.getValue(), folder, target -> {
                String relative = relative(folder, target);
                if (relative.endsWith(".md")) {
                    String known = names.get(SiteSync.path(relative));
                    return known == null ? "https://" + host + "/" + References.encode(SiteSync.path(relative))
                            : repository.address() + "/" + References.encode(known);
                }
                if (relative.matches("(.*/)?\\..*")) {
                    site.problem(path, "links to " + relative + ", which is not meant for others");
                    return null;
                }
                return file(target, folder, repository, attached);
            }, reference -> site.problem(path, "leads nowhere: " + reference));
            files.put(names.get(path) + ".md", text.getBytes(StandardCharsets.UTF_8));
        }
        for (var file : attached.entrySet()) {
            files.put(file.getKey(), Files.readAllBytes(file.getValue()));
        }
        files.put("_Sidebar.md", sidebar(titles, names, repository).getBytes(StandardCharsets.UTF_8));
        files.put(FOOTER, (MARK + "\nThis is a copy of https://" + host + ". Changes made here get lost.\n")
                .getBytes(StandardCharsets.UTF_8));
        return files;
    }

    private static String relative(Path folder, Path file) {
        return folder.relativize(file).toString().replace('\\', '/');
    }

    private static String file(Path file, Path folder, Repository repository, Map<String, Path> attached) {
        String name = relative(folder, file).replaceAll("[\\[\\]]", "");
        while (attached.containsKey(name) && !attached.get(name).equals(file)) {
            name = "other/" + name;
        }
        attached.put(name, file);
        return repository.address() + "/" + References.encode(name);
    }

    /** GitHub has no folders in the address of a page, and two names must not only differ in upper case. */
    private static Map<String, String> names(Iterable<String> paths) {
        Map<String, String> names = new HashMap<>();
        TreeSet<String> used = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        used.add("home");
        for (String path : paths) {
            if (path.equals("home")) {
                names.put(path, "Home");
                continue;
            }
            String name = path.replaceAll("[/\\\\:*?\"<>|]+", "-").replaceFirst("^[_.-]+", "");
            name = name.isEmpty() ? "page" : name;
            String free = name;
            for (int i = 2; !used.add(free); i++) {
                free = name + "-" + i;
            }
            names.put(path, free);
        }
        return names;
    }

    private static String sidebar(Map<String, String> titles, Map<String, String> names, Repository repository) {
        // Also folders that have no page themselves. A "/" sorts before all letters, so that what is below comes next.
        TreeSet<String> entries = new TreeSet<>(Comparator.comparing((String path) -> path.replace('/', '\0')));
        for (String path : titles.keySet()) {
            for (int end = path.indexOf('/'); end >= 0; end = path.indexOf('/', end + 1)) {
                entries.add(path.substring(0, end));
            }
            entries.add(path);
        }
        entries.remove("home");
        List<String> order = new ArrayList<>(entries);
        if (titles.containsKey("home")) {
            order.addFirst("home");
        }
        StringBuilder text = new StringBuilder();
        for (String path : order) {
            long depth = path.chars().filter(c -> c == '/').count();
            String title = titles.getOrDefault(path, path.substring(path.lastIndexOf('/') + 1))
                    .replaceAll("([\\\\\\[\\]*_`<>])", "\\\\$1");
            text.append("  ".repeat((int) depth)).append("- ").append(!titles.containsKey(path) ? title
                    : "[" + title + "](" + repository.address() + "/" + References.encode(names.get(path)) + ")")
                    .append('\n');
        }
        return text.toString();
    }

    private static boolean isEmpty(Path directory) throws IOException {
        try (var all = Files.list(directory)) {
            return all.findAny().isEmpty();
        }
    }

    private static boolean isMine(Path directory) throws IOException {
        Path footer = directory.resolve(FOOTER);
        return Files.isRegularFile(footer) && Files.readString(footer).startsWith(MARK);
    }

    /** Everything in the directory, but not what git has about it. */
    private static void replace(Path directory, Map<String, byte[]> files) throws IOException {
        Files.createDirectories(directory);
        delete(directory, false);
        for (var file : files.entrySet()) {
            Path target = directory.resolve(file.getKey());
            Files.createDirectories(target.getParent());
            Files.write(target, file.getValue());
        }
    }

    private static void delete(Path directory, boolean all) throws IOException {
        Path git = directory.resolve(".git");
        try (var found = Files.walk(directory)) {
            for (Path each : found.sorted(Comparator.reverseOrder()).toList()) {
                if (all || !each.equals(directory) && !each.startsWith(git)) {
                    each.toFile().setWritable(true); // Files of git are read-only, which Windows does not delete.
                    Files.delete(each);
                }
            }
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    // GitHub

    private void push(Repository repository, Map<String, byte[]> files, String host, boolean force)
            throws IOException, InterruptedException {
        Path copy = Files.createTempDirectory("wikijs-github");
        try {
            Result cloned = git(copy, "clone", "--quiet", "--depth=1", "--config", "core.autocrlf=false",
                    repository.remote, ".");
            if (cloned.status != 0) {
                throw new CliException("Cannot open the wiki of " + repository.name
                        + ". GitHub only makes it with the first page:"
                        + " if there is none, open " + repository.address()
                        + ", choose \"Create the first page\" and save it as it"
                        + " is. Then run this again.\n" + cloned.text);
            }
            Result last = git(copy, "log", "-1", "--format=%s");
            boolean ours = last.status == 0 && last.text.startsWith(SUBJECT) && isMine(copy);
            if (!ours && !force && !onlyFirstPage(copy)) {
                throw new CliException("Somebody wrote in the wiki on GitHub: "
                        + (last.text.isEmpty() ? "?" : last.text)
                        + "\nTake over what you need into the site first, see " + repository.address()
                        + "/_history. Then use --force to replace it. It stays in the history there.");
            }
            replace(copy, files);
            must(git(copy, "add", "--all", "--force"));
            if (git(copy, "diff", "--cached", "--quiet").status == 0) {
                out.println("GitHub has the same already: " + repository.address());
                return;
            }
            List<String> commit = new ArrayList<>();
            if (git(copy, "config", "user.email").status != 0) { // Such as in a build.
                commit.addAll(List.of("-c", "user.name=wikijs", "-c", "user.email=wikijs@localhost"));
            }
            commit.addAll(List.of("commit", "--quiet", "--message", SUBJECT + "https://" + host));
            must(git(copy, commit.toArray(String[]::new)));
            must(git(copy, "push", "--quiet", "origin", "HEAD"));
            out.println("Sent to " + repository.address());
        } finally {
            try {
                delete(copy, true);
            } catch (IOException e) {
                // It is in the directory for temporary files.
            }
        }
    }

    private static boolean onlyFirstPage(Path copy) throws IOException {
        try (var all = Files.list(copy)) {
            return all.map(file -> file.getFileName().toString().toLowerCase(Locale.ROOT))
                    .allMatch(name -> name.equals(".git") || name.startsWith("home."));
        }
    }

    private record Result(int status, String text) {
    }

    private static void must(Result result) {
        if (result.status != 0) {
            throw new CliException("git says: " + result.text);
        }
    }

    private Result git(Path directory, String... arguments) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(arguments));
        ProcessBuilder builder = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true);
        environment.forEach((name, value) -> {
            if (name.startsWith("GIT_")) {
                builder.environment().put(name, value);
            }
        });
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new CliException("This needs git, see https://git-scm.com");
        }
        process.getOutputStream().close();
        String text = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        return new Result(process.waitFor(), text);
    }
}
