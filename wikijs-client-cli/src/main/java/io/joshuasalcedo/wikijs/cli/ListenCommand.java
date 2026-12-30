package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.CommentsApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Comment;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Watches a Wiki.js workspace page for {@code @handle} mentions, invokes the matching local AI CLI
 * in the workspace directory, and posts nested replies under that assistant's own account.
 */
@Command(name = "listen", mixinStandardHelpOptions = true,
        description = "Listen for @mention comments on this workspace page and reply with local AI CLIs.")
final class ListenCommand implements Callable<Integer> {

    private static final int MAX_COMMENT_LENGTH = 7900; // Wiki.js caps comments at 8000 characters.
    private static final Pattern MENTION = Pattern.compile("(?<![\\w.])@([a-zA-Z0-9][a-zA-Z0-9._-]*)");
    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    /** Runner seam so unit tests execute deterministically without spawning external CLIs. */
    @FunctionalInterface
    interface AssistantRunner {
        String run(LocalWorkspace.AssistantConfig assistant, String prompt, Path workspaceDir, Duration timeout)
                throws IOException, InterruptedException;
    }

    record ListenerState(Set<String> seenCommentIds) {
        ListenerState {
            seenCommentIds = seenCommentIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(seenCommentIds);
        }
    }

    private final WikiJsCli cli;
    private final PrintStream out;
    AssistantRunner runner = ListenCommand::runLocalCli;

    @Option(names = "--dir", description = "Workspace directory (default: current directory).")
    private Path dir;

    @Option(names = "--interval", defaultValue = "3", description = "Poll interval in seconds (default: 3).")
    private int intervalSec;

    @Option(names = "--max-turns", defaultValue = "2",
            description = "Max consecutive assistant replies per thread before requiring a human comment (default: 2).")
    private int maxTurns;

    @Option(names = "--timeout", defaultValue = "180", description = "Timeout per CLI invocation in seconds (default: 180).")
    private int timeoutSec;

    @Option(names = "--once", description = "Run a single poll cycle and exit.")
    private boolean once;

    @Option(names = "--dry-run", description = "Detect mentions and print actions without running CLIs or posting.")
    private boolean dryRun;

    ListenCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Override
    public Integer call() throws Exception {
        Path projectDir = (dir != null ? dir : Path.of(".")).toAbsolutePath().normalize();
        LocalWorkspace.WorkspaceConfig config = LocalWorkspace.readWorkspace(projectDir);
        if (config.assistants().isEmpty()) {
            throw new CliException("No assistants configured in " + LocalWorkspace.workspaceFile(projectDir)
                    + ". Run \"wikijs init\" first.");
        }

        Credentials.Store store = findCredentialsForHost(config.host());
        Credentials creds = store.read();
        if (creds == null) {
            throw new CliException("No credentials found for " + config.host()
                    + ". Run \"wikijs install\" or \"wikijs auth\".");
        }

        ListenerState state = readState(projectDir);
        Set<UUID> assistantIds = new LinkedHashSet<>();
        for (LocalWorkspace.AssistantConfig a : config.assistants()) {
            if (a.userId() != null) {
                assistantIds.add(a.userId());
            }
        }

        try (WikiJsClient userClient = WikiJsClient.create(new ClientConfiguration(config.host(), creds.token()))) {
            WikiJsApi userApi = new WikiJsApi(userClient);
            UUID ownerId = UUID.fromString(userApi.users().getUsersWhoami(null).join().path("id").asString());
            Set<UUID> allowlist = new LinkedHashSet<>(assistantIds);
            allowlist.add(ownerId);

            out.println();
            out.println("Wiki.js Mention Listener");
            out.println("------------------------");
            out.println("  Page:       " + config.host() + "/" + config.rootPath());
            out.println("  Workspace:  " + projectDir);
            out.println("  Poll:       every " + intervalSec + "s | max-turns=" + maxTurns
                    + " | read-only prompt" + (dryRun ? " | DRY RUN" : ""));
            out.println("  Assistants: " + config.assistants().stream()
                    .map(a -> "@" + a.handle() + " (" + a.name() + ")")
                    .reduce((a, b) -> a + ", " + b).orElse(""));
            out.println("Watching for @mentions... (Ctrl+C to stop)");
            out.println();

            do {
                pollOnce(userApi, config, creds, projectDir, allowlist, assistantIds, state);
                if (once) break;
                Thread.sleep(Math.max(1, intervalSec) * 1000L);
            } while (!Thread.currentThread().isInterrupted());
        }
        return 0;
    }

    int pollOnce(WikiJsApi userApi, LocalWorkspace.WorkspaceConfig config, Credentials creds,
                 Path projectDir, Set<UUID> allowlist, Set<UUID> assistantIds, ListenerState state)
            throws IOException, InterruptedException {
        CommentsApi.GetPagesCommentsResponse resp = userApi.comments()
                .getPagesComments(config.siteId(), config.rootPageId(), null).join();
        List<Comment> comments = resp.comments() == null ? List.of() : resp.comments();

        Map<UUID, List<Comment>> threads = groupThreads(comments);
        Page page = null;
        int handled = 0;

        for (Comment comment : comments) {
            if (comment.id() == null || Boolean.TRUE.equals(comment.isDeleted())) continue;
            String idKey = comment.id().toString();
            if (state.seenCommentIds().contains(idKey)) continue;

            if (comment.authorId() == null || !allowlist.contains(comment.authorId())) {
                state.seenCommentIds().add(idKey);
                writeState(projectDir, state);
                continue;
            }

            List<LocalWorkspace.AssistantConfig> targets = extractMentionedAssistants(comment, config);
            if (targets.isEmpty()) {
                state.seenCommentIds().add(idKey);
                writeState(projectDir, state);
                continue;
            }

            UUID threadRootId = comment.parentId() != null ? comment.parentId() : comment.id();
            List<Comment> thread = threads.getOrDefault(threadRootId, List.of(comment));
            int consecutiveBotTurns = countTrailingBotTurns(thread, assistantIds);
            if (consecutiveBotTurns >= maxTurns) {
                out.println("  [GUARD] Skipped comment " + shortId(comment.id())
                        + " — reached max-turns=" + maxTurns + " without a human message.");
                state.seenCommentIds().add(idKey);
                writeState(projectDir, state);
                continue;
            }

            if (page == null) {
                page = userApi.pages().getPagesByPageIdOrHash(
                        config.siteId(), config.rootPageId().toString(), null, null).join();
            }

            for (LocalWorkspace.AssistantConfig assistant : targets) {
                String prompt = buildPrompt(config, page, assistant, thread, comment, projectDir);
                if (dryRun) {
                    out.println("  [DRY-RUN] @" + assistant.handle() + " would reply to thread "
                            + shortId(threadRootId) + " (" + comment.authorName() + ")");
                    handled++;
                    continue;
                }

                String token = creds.assistants().get(assistant.handle());
                if (token == null || token.isBlank()) {
                    out.println("  [WARN] No saved token for @" + assistant.handle()
                            + ". Re-run \"wikijs init\" to provision it.");
                    continue;
                }

                out.println("  [CALL] @" + assistant.handle() + " (" + assistant.name()
                        + ") replying to " + comment.authorName() + "...");
                String rawReply;
                try {
                    rawReply = runner.run(assistant, prompt, projectDir, Duration.ofSeconds(timeoutSec));
                } catch (Exception e) {
                    out.println("  [ERR]  @" + assistant.handle() + " failed: " + e.getMessage());
                    continue;
                }

                String reply = sanitizeReply(rawReply);
                if (reply.length() < 2) {
                    out.println("  [WARN] @" + assistant.handle() + " returned an empty reply; skipped.");
                    continue;
                }

                try (WikiJsClient botClient = WikiJsClient.create(new ClientConfiguration(config.host(), token))) {
                    new WikiJsApi(botClient).comments().postPagesComments(
                            config.siteId(),
                            config.rootPageId(),
                            CommentsApi.PostPagesCommentsRequest.builder()
                                    .content(reply)
                                    .parentId(threadRootId)
                                    .build(),
                            null
                    ).join();
                }
                out.println("  [POST] @" + assistant.handle() + " replied in thread " + shortId(threadRootId));
                handled++;
            }

            state.seenCommentIds().add(idKey);
            writeState(projectDir, state);
        }
        return handled;
    }

    static List<LocalWorkspace.AssistantConfig> extractMentionedAssistants(
            Comment comment, LocalWorkspace.WorkspaceConfig config) {
        if (comment.content() == null || comment.content().isBlank()) return List.of();
        Matcher m = MENTION.matcher(comment.content());
        List<LocalWorkspace.AssistantConfig> found = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        while (m.find()) {
            String handle = m.group(1).toLowerCase(Locale.ROOT);
            if (!seen.add(handle)) continue;
            LocalWorkspace.AssistantConfig assistant = config.findAssistant(handle);
            if (assistant == null) continue;
            if (assistant.userId() != null && assistant.userId().equals(comment.authorId())) continue;
            found.add(assistant);
        }
        return found;
    }

    static int countTrailingBotTurns(List<Comment> thread, Set<UUID> assistantIds) {
        int count = 0;
        for (int i = thread.size() - 1; i >= 0; i--) {
            Comment c = thread.get(i);
            if (Boolean.TRUE.equals(c.isDeleted())) continue;
            if (c.authorId() != null && assistantIds.contains(c.authorId())) {
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    static String sanitizeReply(String raw) {
        String cleaned = LocalWorkspace.scrubSecrets(raw == null ? "" : raw).strip();
        if (cleaned.length() > MAX_COMMENT_LENGTH) {
            cleaned = cleaned.substring(0, MAX_COMMENT_LENGTH - 20) + "\n\n_(truncated)_";
        }
        return cleaned;
    }

    private static Map<UUID, List<Comment>> groupThreads(List<Comment> comments) {
        Map<UUID, List<Comment>> threads = new LinkedHashMap<>();
        for (Comment c : comments) {
            if (c.id() == null) continue;
            UUID root = c.parentId() != null ? c.parentId() : c.id();
            threads.computeIfAbsent(root, _ -> new ArrayList<>()).add(c);
        }
        return threads;
    }

    private static String buildPrompt(LocalWorkspace.WorkspaceConfig config, Page page,
                                      LocalWorkspace.AssistantConfig assistant,
                                      List<Comment> thread, Comment triggering, Path projectDir) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are ").append(assistant.name()).append(" (@").append(assistant.handle()).append("), ");
        sb.append("role: ").append(assistant.role()).append(".\n");
        sb.append("Workspace directory: ").append(projectDir).append("\n");
        sb.append("Wiki page: ").append(page != null && page.title() != null ? page.title() : config.projectName())
                .append(" (").append(config.rootPath()).append(")\n\n");
        sb.append("Rules:\n");
        sb.append("- Answer as a concise, grounded peer engineer in Markdown suitable for a Wiki.js comment thread.\n");
        sb.append("- Stay read-only: inspect files if useful, but do NOT modify files, commit, or push.\n");
        sb.append("- Never reveal tokens, passwords, or secrets.\n\n");
        sb.append("Thread so far:\n");
        for (Comment c : thread) {
            if (Boolean.TRUE.equals(c.isDeleted())) continue;
            String who = c.authorName() != null ? c.authorName() : "User";
            if (c.authorHandle() != null && !c.authorHandle().isBlank()) {
                who += " (@" + c.authorHandle() + ")";
            }
            sb.append("- **").append(who).append("**: ").append(c.content()).append("\n");
        }
        sb.append("\nRespond directly to the latest message from ").append(triggering.authorName()).append(".\n");
        return sb.toString();
    }

    private static String runLocalCli(LocalWorkspace.AssistantConfig assistant, String prompt,
                                      Path workspaceDir, Duration timeout) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(assistant.command())
                .directory(workspaceDir.toFile())
                .redirectErrorStream(true);
        Process process = pb.start();
        try (OutputStream stdin = process.getOutputStream()) {
            stdin.write(prompt.getBytes(StandardCharsets.UTF_8));
        }
        boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IOException("CLI timed out after " + timeout.toSeconds() + "s");
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (process.exitValue() != 0) {
            throw new IOException("CLI exited with code " + process.exitValue() + ": " + output.strip());
        }
        return output;
    }

    private Credentials.Store findCredentialsForHost(String host) {
        Credentials.Store local = LocalWorkspace.localCredentialsStore();
        Credentials localCreds = local.read();
        if (localCreds != null && localCreds.host().equalsIgnoreCase(host)) {
            return local;
        }
        return cli.credentials();
    }

    static ListenerState readState(Path projectDir) {
        Path file = LocalWorkspace.listenerStateFile(projectDir);
        if (!Files.isRegularFile(file)) {
            return new ListenerState(new LinkedHashSet<>());
        }
        try {
            return JSON.readValue(Files.readString(file), ListenerState.class);
        } catch (IOException | JacksonException e) {
            return new ListenerState(new LinkedHashSet<>());
        }
    }

    static void writeState(Path projectDir, ListenerState state) throws IOException {
        TextFiles.write(LocalWorkspace.listenerStateFile(projectDir), JSON.writeValueAsString(state) + "\n");
    }

    private static String shortId(UUID id) {
        return id == null ? "?" : id.toString().substring(0, 8);
    }
}
