package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.PageInput;
import io.joshuasalcedo.wikijs.client.PageHash;
import io.joshuasalcedo.wikijs.client.WikiJsApiException;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

import java.io.PrintStream;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Command(name = "add", mixinStandardHelpOptions = true,
        description = "Make a page of a file, or update the page if there is one at the path.",
        footer = {"",
                "Markdown (.md), AsciiDoc (.adoc) and HTML (.html). HTML becomes a Markdown page, which may contain"
                + " HTML. For images and other files, see \"wikijs assets post\"."})
final class AddCommand implements Callable<Integer> {

    private enum Format {
        MARKDOWN("markdown", "(?m)^#\\s+(.+?)\\s*#*\\s*$"),
        ASCIIDOC("asciidoc", "(?m)^=\\s+(.+?)\\s*$"),
        HTML("markdown", "(?is)<title[^>]*>(.+?)</title>|<h1[^>]*>(.+?)</h1>");

        private final String editor;
        private final Pattern title;

        Format(String editor, String title) {
            this.editor = editor;
            this.title = Pattern.compile(title);
        }

        static Format of(String fileName) {
            return switch (fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase()) {
                case "md", "markdown" -> MARKDOWN;
                case "adoc", "asciidoc", "asc" -> ASCIIDOC;
                case "html", "htm" -> HTML;
                default -> throw new CliException("Cannot make a page of " + fileName + ", only of .md, .adoc and"
                        + " .html. To upload it as a file: wikijs assets post --file ... --file-name ...");
            };
        }
    }

    private static final Pattern BODY = Pattern.compile("(?is)<body[^>]*>(.*)</body>");

    private final WikiJsCli cli;
    private final PrintStream out;

    @Spec
    private CommandSpec spec;
    @Parameters(paramLabel = "FILE", description = "The file, in UTF-8.")
    private Path file;
    @Option(names = "--path", paramLabel = "PATH", required = true,
            description = "Where the page goes, such as guides/install.")
    private String path;
    @Option(names = "--title", description = "Default: the first heading, or the name of the file."
            + " An existing page keeps its title.")
    private String title;
    @Option(names = "--locale", description = "Default: the main language of the site.")
    private String locale;
    @Option(names = "--tags", split = ",", description = "Separate several with commas.")
    private List<String> tags;
    @Option(names = "--site-id", paramLabel = "ID", description = "Instead of --site.")
    private UUID siteId;

    AddCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Override
    public Integer call() throws Exception {
        if (!Files.isRegularFile(file)) {
            throw new CliException("There is no file " + file);
        }
        String fileName = file.getFileName().toString();
        Format format = Format.of(fileName);
        String text;
        try {
            text = Files.readString(file);
        } catch (CharacterCodingException e) {
            throw new CliException(file + " is not in UTF-8");
        }
        text = text.startsWith("\uFEFF") ? text.substring(1) : text;
        String heading = heading(format, text, fileName);
        String content = format == Format.HTML ? body(text) : text;

        try (WikiJsClient client = cli.client()) {
            WikiJsApi api = new WikiJsApi(client);
            UUID site = siteId != null ? siteId : cli.siteId(api);
            String target = newPath(path);
            Page page = find(api, site, target);
            if (page == null) {
                page = find(api, site, path); // From before Wiki.js replaced underscores.
            }
            String done;
            if (page == null) {
                page = api.pages().postPages(site, PagesApi.PostPagesRequest.builder().path(target)
                        .title(title != null ? title : heading).editor(format.editor).content(content)
                        .render(format == Format.HTML ? content : null).locale(locale).tags(tags).build(), null)
                        .join().page();
                done = "Created ";
            } else {
                if (!format.editor.equals(page.editor())) {
                    throw new CliException("The page at " + target + " is written in " + page.editor()
                            + ", so it was not changed");
                }
                api.pages().patchPagesByPageId(site, page.id(), PageInput.builder().title(title).content(content)
                        .render(format == Format.HTML ? content : null).tags(tags).build(), null).join();
                done = "Updated ";
            }
            out.println(done + page.path() + " (" + page.id() + ")");
            if (format != Format.HTML) {
                render(api, site, page.id());
            }
        }
        return 0;
    }

    /** As normalizeNewPagePath in Wiki.js does, or the page would not be found the next time. */
    static String newPath(String path) {
        return path.strip().replaceAll("(?U)[\\s_-]+", "-").replaceAll("(?<=^|/)-+|-+(?=/|$)", "")
                .replaceAll("^/+|/+$", "").toLowerCase(Locale.ROOT);
    }

    private Page find(WikiJsApi api, UUID site, String target) {
        try {
            return api.pages().getPagesByPageIdOrHash(site, PageHash.of(target),
                    new PagesApi.GetPagesByPageIdOrHashOptions(null, locale, null), null).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                return null;
            }
            throw e;
        }
    }

    /** Wiki.js makes the visible page in the editor, in a browser. Without one, it has to be asked to. */
    private void render(WikiJsApi api, UUID site, UUID page) {
        try {
            api.pages().postPagesRender(site, page, null).join();
            out.println("The wiki is rendering it, which can take a moment.");
        } catch (CompletionException e) {
            if (!(e.getCause() instanceof WikiJsApiException refusal)) {
                throw e;
            }
            spec.commandLine().getErr().println("The content is saved, but the wiki cannot show it yet: "
                    + refusal.serverMessage() + "\nOpen the page in the editor and save it, or install the Puppeteer"
                    + " extension in the administration area.");
        }
    }

    /** Of a page in Markdown. */
    static String heading(String text, String otherwise) {
        return heading(Format.MARKDOWN, text, otherwise + ".md");
    }

    private static String heading(Format format, String text, String fileName) {
        // A comment in a code block looks like a heading.
        String searched = format == Format.HTML ? text : text.replaceAll("(?ms)^(```|~~~|----).*?^\\1", "");
        Matcher matcher = format.title.matcher(searched);
        if (!matcher.find()) {
            return fileName.substring(0, fileName.lastIndexOf('.'));
        }
        String found = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
        return format != Format.HTML ? found : found.replaceAll("<[^>]+>", "").replaceAll("\\s+", " ").strip()
                .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&amp;", "&");
    }

    private static String body(String html) {
        Matcher matcher = BODY.matcher(html);
        return (matcher.find() ? matcher.group(1) : html).strip();
    }
}
