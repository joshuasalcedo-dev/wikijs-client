package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.CommentsApi;
import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.PageHash;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.regex.Pattern;

/**
 * Keeps conversations with Claude Code as discussions in the wiki. Its hooks run this program: what the person writes
 * is posted with their account, and the answers with the one of Claude.
 */
@Command(name = "talk", mixinStandardHelpOptions = true,
        description = "Keep your conversations with Claude Code as discussions in the wiki.",
        footer = {"",
        "What you write is posted with your account, and the answers with the one of Claude. Both go to the"
                + " page that you talk about. Start a message with \"private:\" to keep it and its answer out.",
                "Passwords, tokens and email addresses that are recognized are left out. Do not rely on it."})
final class TalkCommand {

    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();
    private static final List<String> EVENTS = List.of("SessionStart", "UserPromptSubmit", "Stop");
    private static final int MOST = 7900; // The wiki takes 8000 characters.
    /** Claude Code also runs the hook for these, but nobody typed them. */
    private static final Pattern AUTOMATIC = Pattern.compile("(?s).*(<task-notification|<agent-message|"
            + "\\[SYSTEM NOTIFICATION|Another Claude session sent|<local-command|<command-name>).*");
    private static final Pattern PRIVATE = Pattern.compile("(?is)\\s*private:.*");
    private static final List<Pattern> SECRETS = List.of(
            Pattern.compile("(?s)-----BEGIN [A-Z ]*PRIVATE KEY-----.*?(-----END [A-Z ]*PRIVATE KEY-----|\\z)"),
            Pattern.compile("eyJ[\\w-]{10,}(\\.[\\w-]+)*"),
            Pattern.compile("\\b(gh[pousr]_|github_pat_|glpat-|sk-|xox[a-z]-|AKIA|AIza)[\\w-]{10,}"),
            Pattern.compile("(?i)(?<=\\bbearer )[\\w.~+/-]{12,}"),
            Pattern.compile("(?i)(?<=(password|passphrase|passwd|secret|token|api[_ -]?key)\\s{0,2}[=:]\\s{0,2})"
                    + "[\"'`]?[^\\s\"'`,;]{6,}"),
            Pattern.compile("(?i)(?<=://)[^\\s/:@]+:[^\\s/@]+(?=@)"),
            Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+"));

    private final WikiJsCli cli;
    private final PrintStream out;
    /** Starts what posts in the background, and goes on when Claude Code is closed. */
    ViewCommand.Starter starter = command -> new ProcessBuilder(command).directory(directory().toFile())
            .redirectInput(ViewCommand.nothing()).redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD).start();

    TalkCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    // For the person

    @Command(name = "on", mixinStandardHelpOptions = true, description = "Start it for the project in this directory.",
            footer = {"", "Everyone who can read the site can read the discussions. It adds hooks to"
                    + " .claude/settings.local.json of the project, which is only for you and not for Git."})
    void on(@Option(names = "--page", defaultValue = "discussions", description = "Where a conversation goes that is"
            + " about no page. Made if it is not there. Default: ${DEFAULT-VALUE}.") String page) throws IOException {
        Path project = project();
        String host = cli.hasSite() ? cli.site() : SiteCommand.hostname(WikiCommand.folder(cli, null));
        String path = AddCommand.newPath(page);
        try (WikiJsClient client = cli.client()) {
            WikiJsApi api = new WikiJsApi(client);
            UUID site = site(api, host);
            if (page(api, site, path) == null) {
                UUID created = api.pages().postPages(site, PagesApi.PostPagesRequest.builder().path(path)
                        .title("Discussions").editor("markdown").content("# Discussions\n\nConversations about this"
                                + " project that belong to no other page. They are in the comments of this page.\n")
                        .build(), null).join().page().id();
                try {
                    api.pages().postPagesRender(site, created, null).join();
                } catch (CompletionException e) {
                    out.println("The wiki cannot show the text of the page " + path + " yet. Its comments work.");
                }
            }
        }
        Path file = settings(project);
        ObjectNode settings = SiteSync.object(file);
        remove(settings);
        for (String event : EVENTS) {
            List<String> command = McpCommand.command();
            ObjectNode hook = settings.withObject("/hooks").withArray(event).addObject().putArray("hooks").addObject()
                    .put("type", "command").put("command", command.getFirst());
            ArrayNode arguments = hook.putArray("args");
            command.stream().skip(1).forEach(arguments::add);
            arguments.add("talk").add("hook").add("--site=" + host).add("--page=" + path);
            hook.put("timeout", 20);
        }
        TextFiles.write(file, JSON.writeValueAsString(settings) + "\n");
        hide(project);
        out.println("From now on, conversations in " + project + " are kept at https://" + host + "/"
                + path
                + ", or on the page they are about.\nEveryone who can read that site can read them. Start a message "
                + "with"
                + " \"private:\" to keep it out, and stop it with \"wikijs talk off\".");
    }

    @Command(name = "off", mixinStandardHelpOptions = true,
            description = "Stop it for the project in this directory. What is in the wiki stays.")
    void off() throws IOException {
        Path file = settings(project());
        ObjectNode settings = SiteSync.object(file);
        if (!remove(settings)) {
            out.println("It is not on in " + project());
            return;
        }
        TextFiles.write(file, JSON.writeValueAsString(settings) + "\n");
        out.println("Conversations in " + project() + " are no longer kept.");
    }

    private static Path project() {
        Path here = Path.of("").toAbsolutePath();
        for (Path each = here; each != null; each = each.getParent()) {
            if (Files.exists(each.resolve(".git"))) {
                return each;
            }
        }
        return here;
    }

    private static Path settings(Path project) {
        return project.resolve(".claude/settings.local.json");
    }

    /** Only those of this command. Others stay. */
    static boolean remove(ObjectNode settings) {
        boolean found = false;
        if (!(settings.path("hooks") instanceof ObjectNode hooks)) {
            return false;
        }
        for (String event : List.copyOf(hooks.propertyNames())) {
            if (!(hooks.path(event) instanceof ArrayNode groups)) {
                continue;
            }
            for (int i = groups.size() - 1; i >= 0; i--) {
                if (!(groups.get(i).path("hooks") instanceof ArrayNode list)) {
                    continue;
                }
                boolean changed = false;
                for (int j = list.size() - 1; j >= 0; j--) {
                    if (list.get(j).path("args").toString().contains("\"talk\",\"hook\"")) {
                        list.remove(j);
                        changed = true;
                    }
                }
                found |= changed;
                if (changed && list.isEmpty()) {
                    groups.remove(i);
                }
            }
            if (groups.isEmpty()) {
                hooks.remove(event);
            }
        }
        if (hooks.isEmpty()) {
            settings.remove("hooks");
        }
        return found;
    }

    /** The file has paths of this computer, so it must not get into Git. This list is only for this computer too. */
    private static void hide(Path project) throws IOException {
        if (!Files.isDirectory(project.resolve(".git"))) {
            return;
        }
        Path file = project.resolve(".git/info/exclude");
        String line = ".claude/settings.local.json";
        String text = Files.exists(file) ? Files.readString(file) : "";
        if (text.lines().noneMatch(line::equals)) {
            TextFiles.write(file, text + (text.isEmpty() || text.endsWith("\n") ? "" : "\n") + line + "\n");
        }
    }

    // For the AI

    @Command(name = "about", mixinStandardHelpOptions = true,
            description = "Say which page a conversation is about. For the AI, which gets the ID of the session.")
    void about(@Parameters(paramLabel = "PAGE", description = "Its path.") String page,
               @Option(names = "--session", required = true, paramLabel = "ID", description = "The ID of the session.")
               String session) throws IOException {
        String path = AddCommand.newPath(page);
        try (Talk talk = new Talk(session)) {
            String host = talk.state.path("site").asString("");
            if (host.isEmpty()) {
                throw new CliException("This session is not kept in the wiki");
            }
            try (WikiJsClient client = cli.client()) {
                WikiJsApi api = new WikiJsApi(client);
                if (page(api, site(api, host), path) == null) {
                    throw new CliException("There is no page " + path + " on " + host);
                }
            }
            talk.state.put("page", path);
            talk.save();
            out.println("The conversation goes to https://" + host + "/" + path);
        }
    }

    // For Claude Code

    /**
     * Only writes down what was said, because Claude Code waits for it. A problem must not disturb the conversation.
     */
    @Command(name = "hook", hidden = true, description = "What Claude Code runs.")
    void hook(@Option(names = "--page", required = true) String page) throws IOException {
        JsonNode event = JSON.readTree(new String(System.in.readAllBytes(), StandardCharsets.UTF_8));
        String session = event.path("session_id").asString("");
        boolean send = false;
        try (Talk talk = new Talk(session)) {
            ObjectNode state = talk.state;
            state.put("site", cli.site());
            if (!state.has("page")) {
                state.put("page", page);
            }
            Path project = Path.of(event.path("cwd").asString(""));
            switch (event.path("hook_event_name").asString("")) {
                case "SessionStart" -> {
                    forgetOld();
                    Path transcript = Path.of(event.path("transcript_path").asString(""));
                    out.println(instructions(session, cli.site(), state.path("page").asString(),
                            transcript.resolveSibling("memory").toString()));
                    // After "resume" and "compact", the AI still knows it.
                    if (List.of("startup", "clear").contains(event.path("source").asString(""))) {
                        out.println(
                                "- This is a new session. With the first message, unless it is about something else,"
                                + " start the agent wiki-resume (wikijs:wiki-resume in the plugin) in the background "
                                + "with"
                                + " the site " + cli.site()
                                + " and the directory of the project. Go on with the message"
                                + " meanwhile, and tell the person in a few lines what is new when it answers.");
                    }
                    send = true; // What could not be posted before.
                }
                case "UserPromptSubmit" -> heard(state, event.path("prompt").asString(""), project);
                case "Stop" -> send = answered(state, event.path("last_assistant_message").asString(""), project);
                default -> {
                }
            }
            talk.save();
        } catch (CliException | IOException e) {
            problem(e);
        }
        if (send) {
            List<String> command = new ArrayList<>(McpCommand.command());
            command.addAll(List.of("talk", "send"));
            starter.start(command);
        }
    }

    private void problem(Throwable e) throws IOException {
        Files.writeString(directory().resolve("problems.log"), Instant.now() + " " + e.getMessage() + "\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    static String instructions(String session, String host, String page, String memory) {
        return """
                This conversation is kept as a discussion in the wiki at https://%s. After each of your turns, a hook \
                posts what the person wrote with their account, and your final answer with yours. Do not post it yourself.
                - It goes to the page "%s" now. If it is about another page that exists, run wikijs_command with \
                ["talk", "about", "PATH", "--session=%s"] before you answer, and again when the topic moves on.
                - What earlier conversations were worth is on the page "memory" of this site, if there is one. Read it when \
                the task could depend on it.
                - If something is decided, corrected or explained that should still be known later, start the agent \
                wiki-memory-sync (wikijs:wiki-memory-sync in the plugin) in the background at the end of your work. It cannot \
                see this conversation, so give it: what was said and decided, when, the site %s, the page of this \
                conversation, and the directory of your own memory, %s. Say in your answer which pages it changed.
                - The other tools of the wiki may work on another site. For this one, use wikijs_command with --site=%s.
                - Others can read your answers there. Never put passwords, tokens or private details in them, or anything \
                from another wiki or site, not even its page names."""
                .formatted(host, page, session, host, memory, host);
    }

    /** It is not posted before the answer is there, because only then it is known which page it is about. */
    private void heard(ObjectNode state, String prompt, Path project) throws IOException {
        if (prompt.isBlank() || AUTOMATIC.matcher(prompt).matches()) {
            return;
        }
        boolean isPrivate = PRIVATE.matcher(prompt).matches();
        state.put("private", isPrivate);
        if (!isPrivate && !prompt.strip().matches("/[\\w:-]+")) {
            state.withArray("waiting").addObject().put("by", "person").put("at", now())
                    .put("text", clean(prompt, secrets(project)));
        }
    }

    /** @return whether there is something to post */
    private boolean answered(ObjectNode state, String answer, Path project) throws IOException {
        ArrayNode waiting = state.withArray("waiting");
        String page = state.path("page").asString();
        boolean known = !waiting.isEmpty() || state.path("threads").has(page);
        if (known && !answer.isBlank() && !state.path("private").asBoolean(false)) {
            String text = clean(answer, secrets(project));
            if (!text.equals(state.path("last").asString(""))) {
                waiting.addObject().put("by", "claude").put("at", now()).put("text", text);
                state.put("last", text);
            }
        }
        for (JsonNode each : waiting) {
            if (!each.has("page")) {
                ((ObjectNode) each).put("page", page);
            }
        }
        return !waiting.isEmpty();
    }

    /** The wiki only knows when a comment was posted, which can be much later. */
    private static String now() {
        return DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm xxx").format(ZonedDateTime.now());
    }

    @Command(name = "send", hidden = true, description = "Post what the hooks have written down.")
    void send() throws IOException {
        Files.createDirectories(directory());
        List<String> sessions;
        try (var all = Files.list(directory())) {
            sessions = all.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - 5)).sorted().toList();
        }
        // Only one at a time. The next one takes what came in the meantime.
        try (FileChannel channel = FileChannel.open(directory().resolve("send.lock"), StandardOpenOption.CREATE,
                StandardOpenOption.WRITE)) {
            channel.lock();
            for (String session : sessions) {
                try {
                    while (sendNext(session)) {
                        // Until there is none.
                    }
                } catch (CliException | CompletionException e) {
                    problem(e instanceof CompletionException && e.getCause() != null ? e.getCause() : e);
                }
            }
        }
    }

    private boolean sendNext(String session) throws IOException {
        JsonNode next;
        String host;
        String thread;
        try (Talk talk = new Talk(session)) { // Not while posting, or the hooks would have to wait for the wiki.
            next = talk.state.path("waiting").path(0);
            host = talk.state.path("site").asString("");
            thread = talk.state.path("threads").path(next.path("page").asString("")).asString(null);
        }
        if (!next.has("page")) {
            return false;
        }
        String path = next.path("page").asString();
        Credentials own = next.path("by").asString().equals("claude") ? own() : null;
        String text = "*" + next.path("at").asString("") + "*\n\n" + next.path("text").asString();
        UUID comment;
        try (WikiJsClient client = cli.client()) {
            WikiJsApi api = new WikiJsApi(client);
            UUID site = site(api, host);
            UUID page = page(api, site, path);
            if (page == null) {
                throw new CliException("There is no page " + path + " on " + host);
            }
            if (own != null) {
                try (WikiJsClient claude = WikiJsClient.create(new ClientConfiguration(own.host(), own.token()))) {
                    comment = comment(new WikiJsApi(claude), site, page, thread, text);
                }
            } else {
                comment = comment(api, site, page, thread,
                        (next.path("by").asString().equals("claude") ? "**Claude:** " : "") + text);
            }
        }
        try (Talk talk = new Talk(session)) {
            talk.state.withArray("waiting").remove(0);
            if (thread == null) {
                talk.state.withObject("/threads").put(path, comment.toString());
            }
            talk.save();
        }
        return true;
    }

    /** Null if Claude has no account of its own. */
    private Credentials own() {
        try {
            return cli.login(AiTool.CLAUDE);
        } catch (CliException e) {
            return null;
        }
    }

    private static UUID comment(WikiJsApi api, UUID site, UUID page, String thread, String text) {
        String content = text.length() > MOST ? text.substring(0, MOST).stripTrailing() + "\n\n(shortened)" : text;
        return api.comments().postPagesComments(site, page, CommentsApi.PostPagesCommentsRequest.builder()
                .content(content.length() < 2 ? content + "." : content)
                .parentId(thread == null ? null : UUID.fromString(thread)).build(), null).join().id();
    }

    private List<String> secrets(Path project) throws IOException {
        List<String> found = new ArrayList<>();
        Credentials saved = cli.credentials() == null ? null : cli.credentials().read();
        if (saved != null) {
            found.add(saved.token());
            if (saved.apiKey() != null) {
                found.add(saved.apiKey());
            }
            found.addAll(saved.assistants().values());
        }
        Path file = project.resolve(".env");
        if (Files.isRegularFile(file)) {
            for (String line : new String(Files.readAllBytes(file), StandardCharsets.UTF_8).split("\\R")) {
                String value = line.replaceFirst("^[^=]*=?", "").strip().replaceAll("^[\"']|[\"']$", "");
                if (value.length() >= 8) {
                    found.add(value);
                }
            }
        }
        found.sort(Comparator.comparing(String::length).reversed());
        return found;
    }

    static String clean(String text, List<String> secrets) {
        String cleaned = text.replace("\r\n", "\n")
                .replaceAll("(?s)<system-reminder.*?</system-reminder[^>]*>", "")
                .replaceAll("(?s)<pasted_content.*?</pasted_content[^>]*>", "(pasted text)");
        for (String secret : secrets) {
            cleaned = cleaned.replace(secret, "(left out)");
        }
        for (Pattern secret : SECRETS) {
            cleaned = secret.matcher(cleaned).replaceAll("(left out)");
        }
        // The name of the person is in the path of the home directory.
        cleaned = cleaned.replaceAll("(?i)\\b[a-z]:[\\\\/]+Users[\\\\/]+[^\\\\/\\s\"'`]+", "~")
                .replaceAll("(?<![\\w.])/(home|Users)/[^/\\s\"'`]+", "~");
        return cleaned.isBlank() ? "(nothing to show)" : cleaned.strip();
    }

    private static UUID site(WikiJsApi api, String host) {
        try {
            return api.sites().getSitesBySiteIdorHostname(host, true, null).join().id();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                throw new CliException("The wiki has no site " + host);
            }
            throw e;
        }
    }

    /** Null if there is none. */
    private static UUID page(WikiJsApi api, UUID site, String path) {
        try {
            return api.pages().getPagesByPageIdOrHash(site, PageHash.of(path), null, null).join().id();
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsNotFoundException) {
                return null;
            }
            if (e.getCause() instanceof WikiJsException) {
                throw new CliException(path + ": " + e.getCause().getMessage());
            }
            throw e;
        }
    }

    // What is remembered about a session

    private Path directory() {
        return PluginCommand.home(cli).resolve("talk");
    }

    private void forgetOld() throws IOException {
        Instant oldest = Instant.now().minus(Duration.ofDays(60));
        try (var all = Files.list(directory())) {
            for (Path file : all.filter(each -> each.toString().endsWith(".json")).toList()) {
                if (Files.getLastModifiedTime(file).toInstant().isBefore(oldest)) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    /** Claude Code can run several hooks at the same time, so one waits for the other. */
    private final class Talk implements AutoCloseable {
        private final FileChannel channel;
        private final Path file;
        private final ObjectNode state;

        private Talk(String session) throws IOException {
            if (!session.matches("[\\w-]{1,100}")) {
                throw new CliException("\"" + session + "\" is not the ID of a session");
            }
            Files.createDirectories(directory());
            file = directory().resolve(session + ".json");
            channel = FileChannel.open(directory().resolve("lock"), StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE);
            channel.lock();
            try {
                state = SiteSync.object(file);
            } catch (RuntimeException e) {
                channel.close();
                throw e;
            }
        }

        private void save() throws IOException {
            TextFiles.write(file, JSON.writeValueAsString(state) + "\n");
        }

        @Override
        public void close() throws IOException {
            channel.close(); // Also gives up the lock.
        }
    }
}
