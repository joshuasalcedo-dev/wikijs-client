package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.AssetsApi;
import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Asset;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.PageInput;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.client.PageHash;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsApiException;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.toml.TomlMapper;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Predicate;

/**
 * Makes the folder of a site and the site the same. sitemap.json says what both had the last time, which tells on
 * which side a page was changed. If it was on both, neither is touched.
 */
final class SiteSync {

    static final String SETTINGS = ".site/site.toml";
    static final String SITEMAP = "sitemap.json";
    private static final String CATALOG = "[files]/catalog.json";
    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
    /** Windows cannot have these in the name of a file, or not at the end. */
    private static final String FILE_NAME =
            "(?U)[^\\p{Cntrl}<>:\"/\\\\|?*.\\[\\]][^\\p{Cntrl}<>:\"/\\\\|?*\\[\\]]*(?<![. ])";
    private static final String DEVICE = "(?i)(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?";

    enum Side {MINE, WIKI}

    /**
     * @param keep   which side counts if both were changed, or null
     * @param delete asked before pages or files are deleted; null leaves them
     */
    record Options(boolean dryRun, Side keep, Predicate<String> delete) {
    }

    private final WikiJsApi api;
    private final PrintStream out;
    private final Path folder;
    private final ObjectNode settings;
    private final Options options;
    private final List<String> ignored = new ArrayList<>();
    private boolean cannotRender;
    private int changes;
    private int problems;

    /** @param defaults what config.toml says for all sites */
    SiteSync(WikiJsApi api, PrintStream out, Path folder, JsonNode defaults, Options options) {
        this.api = api;
        this.out = out;
        this.folder = folder.toAbsolutePath().normalize();
        this.settings = toml(this.folder.resolve(SETTINGS));
        this.options = options;
        for (JsonNode list : List.of(defaults.path("ignore"), settings.path("ignore"))) {
            list.forEach(path -> ignored.add(AddCommand.newPath(path.asString(""))));
        }
        ignored.removeIf(String::isEmpty);
    }

    String hostname() {
        return settings.path("hostname").asString("");
    }

    String wiki() {
        return settings.path("wiki").asString("");
    }

    /** @return how many problems there were */
    int run() throws IOException {
        try (FileChannel channel = FileChannel.open(folder.resolve(".site/sync.lock"), StandardOpenOption.CREATE,
                StandardOpenOption.WRITE); FileLock lock = lock(channel)) {
            if (lock == null) {
                throw new CliException(folder + " is being synced already");
            }
            sync();
        }
        return problems;
    }

    int changes() {
        return changes;
    }

    int problems() {
        return problems;
    }

    private static FileLock lock(FileChannel channel) throws IOException {
        try {
            return channel.tryLock();
        } catch (OverlappingFileLockException e) {
            return null;
        }
    }

    private record Remote(UUID id, String updatedAt) {
    }

    private void sync() throws IOException {
        Site site;
        try {
            site = api.sites().getSitesBySiteIdorHostname(hostname(), true, null).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                throw new CliException("The wiki has no site " + hostname());
            }
            throw e;
        }
        String locale = site.locales() == null ? null : site.locales().primary();
        Map<String, Remote> remote = remote(site.id(), locale);
        Path sitemapFile = folder.resolve(SITEMAP);
        ObjectNode sitemap = object(sitemapFile);
        sitemap.put("site", "https://" + hostname());
        ObjectNode pages = sitemap.withObject("/pages");
        ObjectNode files = sitemap.withObject("/files");

        try {
            Map<String, Path> local = local();
            // First, because the pages need their addresses.
            upload(site.id(), locale, local, files);
            if (!options.dryRun) {
                writeCatalog(files);
            }
            var paths = new TreeSet<>(local.keySet());
            paths.addAll(remote.keySet());
            paths.addAll(pages.propertyNames());
            paths.removeIf(this::isIgnored);
            Map<String, Page> changed = fetch(site.id(), locale, paths, local, remote, pages);
            for (String path : paths) {
                attempt(path, () -> page(site.id(), locale, path, local.get(path), remote.get(path),
                        changed.get(path), pages, files));
            }
        } finally {
            if (!options.dryRun) { // Also after a failure, for what was done until then.
                String text = JSON.writeValueAsString(sitemap) + "\n";
                if (!Files.exists(sitemapFile) || !Files.readString(sitemapFile).equals(text)) {
                    TextFiles.write(sitemapFile, text);
                }
            }
        }
    }

    private interface Step {
        void run() throws IOException;
    }

    /** One page or file that does not work must not stop the others. */
    private void attempt(String what, Step step) throws IOException {
        try {
            step.run();
        } catch (CompletionException e) {
            if (!(e.getCause() instanceof WikiJsApiException refusal)) {
                throw e; // Such as no connection.
            }
            problem(what, refusal.serverMessage() == null ? refusal.getMessage() : refusal.serverMessage());
        }
    }

    void problem(String what, String text) {
        problems++;
        out.println("  ! " + what + ": " + text);
    }

    private void done(String text) {
        changes++;
        out.println("  " + (options.dryRun ? "would " : "") + text);
    }

    private boolean isIgnored(String path) {
        return ignored.stream().anyMatch(start -> path.equals(start) || path.startsWith(start + "/"));
    }

    // What is there

    /** The path of each page in the folder, and its file. */
    Map<String, Path> local() throws IOException {
        Map<String, Path> found = new TreeMap<>();
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                String name = directory.getFileName().toString();
                return !directory.equals(folder) && (name.startsWith(".") || name.startsWith("[")
                        || name.equals("node_modules")) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                String name = folder.relativize(file).toString().replace('\\', '/');
                if (!attributes.isRegularFile() || !name.endsWith(".md") || file.getFileName().toString()
                        .startsWith(".")) {
                    return FileVisitResult.CONTINUE;
                }
                if (name.equals(SiteSkill.INSTRUCTIONS) || name.equals("CLAUDE.md")) {
                    return FileVisitResult.CONTINUE; // For AI tools, not for readers.
                }
                String path = path(name);
                Path other = path.isEmpty() || isIgnored(path) ? null : found.putIfAbsent(path, file);
                if (other != null) {
                    problem(name, "this is the same page as " + folder.relativize(other) + ", so it was left out");
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return found;
    }

    /** guides/install/index.md and guides/install.md are the page guides/install, and index/index.md is home. */
    static String path(String file) {
        String name = file.substring(0, file.length() - 3);
        if (name.equals("index") || name.equals("index/index")) {
            return "home";
        }
        return AddCommand.newPath(name.endsWith("/index") ? name.substring(0, name.length() - 6) : name);
    }

    /** Wiki.js has a method that lists all pages, but it always answers with none. */
    private Map<String, Remote> remote(UUID site, String locale) {
        Map<String, Remote> found = new HashMap<>();
        for (long offset = 0; ; offset += 100) {
            var answer = api.pages().getPagesSearch(site, PagesApi.GetPagesSearchOptions.builder().locales(locale)
                    .orderBy(PagesApi.GetPagesSearchOptions.OrderBy.PATH).offset(offset).limit(100L).build(), null)
                    .join();
            if (answer.results() == null || answer.results().isEmpty()) {
                return found;
            }
            for (var page : answer.results()) {
                if (locale == null || locale.equals(page.locale())) {
                    found.put(page.path(), new Remote(page.id(), String.valueOf(page.updatedAt())));
                }
            }
        }
    }

    /** The pages of the wiki that have to be looked at, a few at a time. Those that do not exist are left out. */
    private Map<String, Page> fetch(UUID site, String locale, TreeSet<String> paths, Map<String, Path> local,
                                    Map<String, Remote> remote, ObjectNode pages) {
        Map<String, Page> found = new HashMap<>();
        List<String> needed = paths.stream().filter(path -> {
            Remote page = remote.get(path);
            // A page that is hidden from the search is not in the list, so being missing there says nothing.
            return page == null || !page.updatedAt.equals(pages.path(path).path("updatedAt").asString(""));
        }).toList();
        for (int start = 0; start < needed.size(); start += 8) {
            Map<String, CompletableFuture<Page>> requests = new TreeMap<>();
            for (String path : needed.subList(start, Math.min(start + 8, needed.size()))) {
                requests.put(path, get(site, locale, path));
            }
            requests.forEach((path, request) -> {
                try {
                    found.put(path, request.join());
                } catch (CompletionException e) {
                    if (!(e.getCause() instanceof WikiJsNotFoundException)) {
                        throw e;
                    }
                }
            });
        }
        return found;
    }

    private CompletableFuture<Page> get(UUID site, String locale, String path) {
        return api.pages().getPagesByPageIdOrHash(site, PageHash.of(path),
                new PagesApi.GetPagesByPageIdOrHashOptions(true, locale, null), null);
    }

    // Pages

    private void page(UUID site, String locale, String path, Path file, Remote listed, Page page, ObjectNode pages,
                      ObjectNode files) throws IOException {
        JsonNode last = pages.path(path);
        String before = last.path("hash").asString(null);
        if (page != null && (!"markdown".equals(page.editor()) || page.content() == null)) {
            if (file != null || before != null) {
                problem(path, page.content() == null ? "you may not read its source, so it was left out"
                        : "the wiki has it in " + page.editor() + " and not in Markdown, so it was left out");
            }
            return;
        }
        String mine = file == null ? null : References.toWiki(read(file), file, folder,
                target -> address(target, files), reference -> problem(path, "leads nowhere: " + reference));
        // Not fetched means that it has not changed.
        String theirs = page != null ? normal(page.content()) : listed != null ? null : "";
        boolean exists = page != null || listed != null;
        String myHash = mine == null ? null : hash(mine);
        String theirHash = !exists ? null : theirs == null ? before : hash(theirs);

        if (myHash == null && theirHash == null) {
            pages.remove(path); // Gone on both sides.
        } else if (myHash != null && myHash.equals(theirHash)) {
            if (page != null || !last.isObject()) {
                remember(pages, path, file, page, mine);
            }
        } else if (before == null ? myHash == null : myHash != null && myHash.equals(before) && theirHash != null) {
            pull(site, locale, path, file, page, pages, files);
        } else if (before == null ? theirHash == null : theirHash != null && theirHash.equals(before)
                && myHash != null) {
            push(site, locale, path, file, mine, page != null ? page.id() : listed != null ? listed.id : null, pages);
        } else if (before != null && myHash == null && theirHash.equals(before)) {
            gone(path, "is no longer in the folder", "delete " + path + " in the wiki", () -> {
                api.pages().deletePagesByPageId(site, page != null ? page.id() : listed.id, null).join();
                pages.remove(path);
            });
        } else if (before != null && theirHash == null && myHash.equals(before)) {
            gone(path, "is no longer in the wiki", "delete " + folder.relativize(file), () -> {
                Files.delete(file);
                pages.remove(path);
            });
        } else if (options.keep == Side.MINE && mine != null) {
            push(site, locale, path, file, mine, page != null ? page.id() : null, pages);
        } else if (options.keep == Side.WIKI && page != null) {
            pull(site, locale, path, file, page, pages, files);
        } else {
            problem(path, (myHash == null ? "deleted in the folder, but changed in the wiki"
                    : theirHash == null ? "deleted in the wiki, but changed in the folder"
                    : "changed in the folder and in the wiki") + ", so it was left as it is. Choose with --keep=mine or"
                    + " --keep=wiki");
        }
    }

    private void gone(String path, String what, String action, Step step) throws IOException {
        if (options.delete == null) {
            out.println("  - " + path + " " + what + ". To delete it on the other side as well, use --delete");
        } else if (options.dryRun) {
            done(action);
        } else if (options.delete.test(action)) {
            step.run();
            done(action);
        }
    }

    private void push(UUID site, String locale, String path, Path file, String text, UUID id, ObjectNode pages)
            throws IOException {
        String what = (id == null ? "create " : "update ") + path + " in the wiki";
        if (options.dryRun) {
            done(what);
            return;
        }
        if (id == null) {
            id = api.pages().postPages(site, PagesApi.PostPagesRequest.builder().path(path)
                    .title(heading(path, text)).editor("markdown").content(text).locale(locale).build(), null)
                    .join().page().id();
        } else {
            // The title follows the first heading, unless somebody gave the page another one.
            JsonNode last = pages.path(path);
            String heading = heading(path, text);
            String old = last.path("heading").asString("");
            boolean follows = !old.isEmpty() && old.equals(last.path("title").asString("")) && !old.equals(heading);
            api.pages().patchPagesByPageId(site, id, PageInput.builder().content(text).title(follows ? heading : null)
                    .build(), null).join();
        }
        done(what);
        remember(pages, path, file, get(site, locale, path).join(), text);
        if (!cannotRender) {
            try {
                api.pages().postPagesRender(site, id, null).join(); // The wiki itself only does this in its editor.
            } catch (CompletionException e) {
                if (!(e.getCause() instanceof WikiJsApiException refusal)) {
                    throw e;
                }
                cannotRender = true;
                problem(path, "saved, but the wiki cannot show it yet: " + refusal.serverMessage());
            }
        }
    }

    private void pull(UUID site, String locale, String path, Path file, Page page, ObjectNode pages, ObjectNode files)
            throws IOException {
        Path target = file != null ? file : folder.resolve(path.equals("home") ? "index/index.md" : path + "/index.md")
                .normalize();
        for (String name : path.split("/")) {
            if (!name.matches(FILE_NAME) || name.matches(DEVICE) || !target.startsWith(folder)) {
                problem(path, "this cannot be the name of a folder, so it was left out");
                return;
            }
        }
        if (!path(folder.relativize(target).toString().replace('\\', '/')).equals(path)) {
            problem(path, "a folder with this name would be another page, so it was left out");
            return;
        }
        Page current = page != null ? page : get(site, locale, path).join();
        done((file == null ? "add " : "update ") + folder.relativize(target) + " from the wiki");
        if (options.dryRun) {
            return;
        }
        String text = normal(current.content());
        Map<String, Path> addresses = new HashMap<>();
        files.properties().forEach(entry -> addresses.put(entry.getValue().path("url").asString(""),
                folder.resolve(entry.getKey())));
        TextFiles.write(target, References.toFolder(text, target, addresses));
        remember(pages, path, target, current, text);
    }

    private void remember(ObjectNode pages, String path, Path file, Page page, String text) {
        ObjectNode entry = JSON.createObjectNode().put("file", name(file))
                .put("url", path.equals("home") ? "/" : "/" + path);
        if (page != null) {
            entry.put("title", page.title()).put("id", String.valueOf(page.id()))
                    .put("updatedAt", String.valueOf(page.updatedAt()));
        }
        pages.set(path, entry.put("heading", heading(path, text)).put("hash", hash(text)));
    }

    static String heading(String path, String text) {
        return AddCommand.heading(text, path.substring(path.lastIndexOf('/') + 1));
    }

    /** Where a reference leads to: the address of a page or of an uploaded file. Null if it is neither. */
    private String address(Path target, ObjectNode files) {
        String name = name(target);
        if (name.endsWith(".md")) {
            String path = path(name);
            return path.equals("home") ? "/" : "/" + path;
        }
        String url = files.path(name).path("url").asString("");
        return url.isEmpty() ? null : url;
    }

    private String name(Path file) {
        return folder.relativize(file).toString().replace('\\', '/');
    }

    // Files

    private void upload(UUID site, String locale, Map<String, Path> pages, ObjectNode files) throws IOException {
        var found = new TreeSet<Path>();
        Path directory = folder.resolve("[files]");
        if (Files.isDirectory(directory)) {
            try (var all = Files.walk(directory)) {
                all.filter(Files::isRegularFile).filter(file -> !name(file).equals(CATALOG)).forEach(found::add);
            }
        }
        for (Path page : pages.values()) { // Files next to a page only count if a page shows them.
            References.toWiki(read(page), page, folder, target -> {
                found.add(target);
                return null;
            }, _ -> {
            });
        }
        for (Path file : found) {
            String name = name(file);
            if (name.endsWith(".md") || name.matches("(.*/)?\\..*") || name.equals(SITEMAP)) {
                continue;
            }
            byte[] bytes = Files.readAllBytes(file);
            String hash = hash(bytes);
            if (hash.equals(files.path(name).path("hash").asString(""))) {
                continue;
            }
            attempt(name, () -> {
                if (options.dryRun) {
                    done("upload " + name);
                    files.putObject(name).put("url", "/_files/" + name); // Only so that nothing seems to be missing.
                    return;
                }
                String parent = name.contains("/") ? name.substring(0, name.lastIndexOf('/')) : "";
                String type = Files.probeContentType(file);
                Asset asset = api.assets().postAssets(site, file.getFileName().toString(),
                        AssetsApi.PostAssetsOptions.builder()
                        .folderPath(AddCommand.newPath(parent.replaceAll("[\\[\\]]", "")))
                                .locale(locale).build(),
                        Upload.of(bytes, type == null ? "application/octet-stream" : type), null).join().asset();
                String address = asset.folderPath() == null || asset.folderPath().isEmpty() ? asset.fileName()
                        : asset.folderPath() + "/" + asset.fileName();
                files.putObject(name).put("url", "/_files/" + References.encode(address))
                        .put("id", String.valueOf(asset.id())).put("hash", hash);
                done("upload " + name);
            });
        }
    }

    /** As the script in [scripts] does, and with the address of each file. */
    private void writeCatalog(ObjectNode files) throws IOException {
        Path file = folder.resolve(CATALOG);
        ArrayNode catalog;
        try {
            JsonNode current = Files.exists(file) && Files.size(file) > 0 ? JSON.readTree(Files.readString(file))
                    : null;
            if (current != null && !current.isArray()) {
                problem(CATALOG, "this is not a list, so it was left as it is");
                return;
            }
            catalog = current == null ? JSON.createArrayNode() : (ArrayNode) current;
        } catch (JacksonException e) {
            problem(CATALOG, "this is not JSON, so it was left as it is");
            return;
        }
        String before = catalog.toString();
        for (var uploaded : files.properties()) {
            if (!uploaded.getKey().startsWith("[files]/")) {
                continue;
            }
            Path path = folder.resolve(uploaded.getKey());
            if (!Files.exists(path)) {
                continue;
            }
            boolean listed = false;
            for (JsonNode node : catalog) {
                if (node instanceof ObjectNode entry && References.isSame(entry.path("path").asString(""), path,
                        folder)) {
                    entry.set("url", uploaded.getValue().path("url"));
                    listed |= path.getFileName().toString().equals(entry.path("name").asString(""));
                }
            }
            if (!listed) {
                catalog.addObject().put("name", path.getFileName().toString()).put("path", path.toString())
                        .set("url", uploaded.getValue().path("url"));
            }
        }
        if (!catalog.toString().equals(before)) {
            TextFiles.write(file, JSON.writeValueAsString(catalog) + "\n");
        }
    }

    // Text

    static String read(Path file) throws IOException {
        try {
            return normal(Files.readString(file));
        } catch (java.nio.charset.CharacterCodingException e) {
            throw new CliException(file + " is not in UTF-8");
        }
    }

    private static String normal(String text) {
        return (text.startsWith("\uFEFF") ? text.substring(1) : text).replace("\r\n", "\n").stripTrailing() + "\n";
    }

    private static String hash(String text) {
        return hash(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static String hash(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What people edit, unlike the files in JSON. */
    static ObjectNode toml(Path file) {
        return object(file, new TomlMapper());
    }

    /** Empty if there is no such file. */
    static ObjectNode object(Path file) {
        return object(file, JSON);
    }

    private static ObjectNode object(Path file, ObjectMapper mapper) {
        try {
            if (!Files.exists(file)) {
                return JSON.createObjectNode();
            }
            if (mapper.readTree(Files.readString(file)) instanceof ObjectNode object) {
                return object;
            }
        } catch (JacksonException e) {
            throw new CliException("Cannot read " + file + ": " + e.getOriginalMessage()
                    + (e.getLocation() == null ? "" : ", in line " + e.getLocation().getLineNr()));
        } catch (IOException e) {
            // Reported below.
        }
        throw new CliException("Cannot read " + file);
    }
}
