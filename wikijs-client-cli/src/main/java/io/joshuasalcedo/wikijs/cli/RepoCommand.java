package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.client.PageHash;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pages of the wiki inside files of a project, between two comments that say where they come from. */
@Command(name = "repo", mixinStandardHelpOptions = true,
        description =
                "Put pages of the wiki into files of a project, such as README.md or AGENTS.md, and keep them up to "
                + "date.",
        footer = {"",
                "The page goes between two comments, and the rest of the file is yours. Change the page in the wiki, "
                + "not"
                + " here: what was changed here is never replaced without --force."})
final class RepoCommand {

    private static final Pattern BLOCK = Pattern.compile(
            "(?ms)^<!-- wiki: (?<host>[^\\s/]+)/(?<path>\\S+) (?<hash>[0-9a-f]{8}) -->\n(?<text>.*?)^<!-- /wiki -->[ "
            + "\t]*$");
    private static final Set<String> SKIPPED = Set.of("node_modules", "target", "build", "dist", "out", "vendor");

    private final WikiJsCli cli;
    private final PrintStream out;

    RepoCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "add", mixinStandardHelpOptions = true,
            description = "Add a page at the end of a file. Move it where you"
            + " like afterwards, with its two comments.",
            footer = {"", "For example: wikijs repo add conventions AGENTS.md --site=docs.example.com",
                    "Everyone who can read the file can then read the page, also if the wiki is private."})
    void add(@Parameters(index = "0", paramLabel = "PAGE", description = "Its path or address.") String page,
             @Parameters(index = "1", paramLabel = "FILE",
             description = "A Markdown file. Made if it is not there.") Path file)
            throws IOException {
        if (!file.toString().toLowerCase(Locale.ROOT).endsWith(".md")) {
            throw new CliException("Only Markdown files (.md) can have a page");
        }
        String host = cli.hasSite() ? cli.site() : URI.create(cli.login().host()).getHost();
        String path = page.strip();
        if (path.matches("(?i)https?://.*")) {
            URI address = URI.create(path.replaceAll("[?#].*$", ""));
            host = address.getHost().toLowerCase(Locale.ROOT);
            path = address.getPath();
        }
        path = AddCommand.newPath(path);
        String current = Files.exists(file) ? Files.readString(file).replace("\r\n", "\n") : "";
        Matcher blocks = BLOCK.matcher(current);
        while (blocks.find()) {
            if (blocks.group("host").equals(host) && blocks.group("path").equals(path)) {
                throw new CliException(file + " has this page already. \"wikijs repo sync\" updates it");
            }
        }
        try (WikiJsClient client = cli.client()) {
            String text = text(new WikiJsApi(client), host, path, current);
            String before = current.isBlank() ? "" : current.stripTrailing() + "\n\n";
            write(file, before + block(host, path, text) + "\n");
        }
        out.println("Added " + host + "/" + path + " to " + file);
    }

    @Command(name = "sync", mixinStandardHelpOptions = true,
            description = "Bring the pages in all Markdown files of a project up to date.")
    int sync(@Parameters(paramLabel = "DIRECTORY", arity = "0..1", defaultValue = ".",
    description = "Default: this one.")
             Path directory,
             @Option(names = "--check",
             description = "Change nothing, and fail if something is not up to date.") boolean check,
             @Option(names = "--force", description = "Also replace what was changed in the file.") boolean force)
            throws IOException {
        if (!Files.isDirectory(directory)) {
            throw new CliException("There is no directory " + directory);
        }
        int pages = 0;
        int outdated = 0;
        List<String> problems = new ArrayList<>();
        try (WikiJsClient client = cli.client()) {
            WikiJsApi api = new WikiJsApi(client);
            for (Path file : files(directory)) {
                String current;
                try {
                    current = Files.readString(file).replace("\r\n", "\n");
                } catch (MalformedInputException e) {
                    continue; // Not in UTF-8, so nothing from here is in it.
                }
                Matcher blocks = BLOCK.matcher(current);
                StringBuilder changed = new StringBuilder();
                while (blocks.find()) {
                    pages++;
                    String name = blocks.group("host") + "/" + blocks.group("path");
                    String old = blocks.group("text");
                    String replacement = blocks.group();
                    try {
                        String text = text(api, blocks.group("host"), blocks.group("path"), current);
                        if (!hash(old).equals(blocks.group("hash")) && !old.equals(text) && !force) {
                            problems.add(file + ": " + name
                                    + " was changed in the file. Put the change into the wiki first, or"
                                    + " use --force to lose it");
                        } else if (!replacement.equals(block(blocks.group("host"), blocks.group("path"), text))) {
                            replacement = block(blocks.group("host"), blocks.group("path"), text);
                            outdated++;
                            out.println((check ? "Not up to date: " : "Updated ") + name + " in " + file);
                        }
                    } catch (CliException e) {
                        problems.add(file + ": " + e.getMessage());
                    }
                    blocks.appendReplacement(changed, Matcher.quoteReplacement(replacement));
                }
                blocks.appendTail(changed);
                if (!check && !changed.toString().equals(current)) {
                    write(file, changed.toString());
                }
            }
        }
        if (!problems.isEmpty()) {
            throw new CliException(String.join("\n", problems));
        }
        if (pages == 0) {
            out.println("No file here has a page of the wiki. \"wikijs repo add PAGE FILE\" adds one.");
        } else if (outdated == 0) {
            out.println("Everything is up to date.");
        }
        return check && outdated > 0 ? 1 : 0;
    }

    private static Set<Path> files(Path directory) throws IOException {
        Set<Path> found = new TreeSet<>();
        Files.walkFileTree(directory, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path each, BasicFileAttributes attributes) {
                String name = each.toAbsolutePath().normalize().getFileName() == null ? ""
                        : each.toAbsolutePath().normalize().getFileName().toString();
                // The folder of a site is the wiki itself.
                return !each.equals(directory) && (SKIPPED.contains(name) || name.startsWith(".")
                        && !name.equals(".github"))
                        || Files.exists(each.resolve(SiteSync.SETTINGS)) ? FileVisitResult.SKIP_SUBTREE
                        : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (attributes.isRegularFile() && file.toString().toLowerCase(Locale.ROOT).endsWith(".md")) {
                    found.add(file);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException e) {
                return FileVisitResult.CONTINUE;
            }
        });
        return found;
    }

    /** Keeps the line ends of the file. */
    private static void write(Path file, String text) throws IOException {
        boolean windows = Files.exists(file) && Files.readString(file).contains("\r\n");
        TextFiles.write(file, windows ? text.replace("\n", "\r\n") : text);
    }

    private static String block(String host, String path, String text) {
        return "<!-- wiki: " + host + "/" + path + " " + hash(text) + " -->\n" + text + "<!-- /wiki -->";
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8)), 0, 4);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String text(WikiJsApi api, String host, String path, String file) {
        Page page;
        try {
            Site site = api.sites().getSitesBySiteIdorHostname(host, true, null).join();
            page = api.pages().getPagesByPageIdOrHash(site.id(), PageHash.of(path),
                    new PagesApi.GetPagesByPageIdOrHashOptions(true, null, null), null).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                throw new CliException("There is no page " + host + "/" + path);
            }
            if (e.getCause() instanceof WikiJsException) {
                throw new CliException(host + "/" + path + ": " + e.getCause().getMessage());
            }
            throw e;
        }
        if (!"markdown".equals(page.editor()) || page.content() == null) {
            throw new CliException(host + "/" + path + " is not written in Markdown");
        }
        String text = page.content().replace("\r\n", "\n").strip() + "\n";
        if (text.contains("<!-- /wiki -->") || text.contains("<!-- wiki: ")) {
            throw new CliException(host + "/" + path + " has the comments of this command in it");
        }
        boolean below = outside(BLOCK.matcher(file).replaceAll("")).lines().anyMatch(line -> line.startsWith("# "));
        return fit(text, "https://" + host, below);
    }

    private static String outside(String markdown) {
        return markdown.replaceAll("(?ms)^(```|~~~).*?^\\1", "");
    }

    /** Links work outside of the wiki, and the headings go below the one of the file. Not in code. */
    static String fit(String markdown, String site, boolean below) {
        StringBuilder text = new StringBuilder();
        String fence = null;
        for (String line : markdown.split("\n", -1)) {
            String start = line.strip();
            if (fence != null ? start.startsWith(fence) : start.startsWith("```") || start.startsWith("~~~")) {
                fence = fence != null ? null : start.substring(0, 3);
            } else if (fence == null) {
                line = line.replaceAll("\\]\\(/(?!/)", "](" + Matcher.quoteReplacement(site) + "/");
                if (below && line.matches("#{1,5} .*")) {
                    line = "#" + line;
                }
            }
            text.append(line).append('\n');
        }
        text.setLength(text.length() - 1);
        return text.toString();
    }
}
