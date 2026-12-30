package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.PageInput;
import io.joshuasalcedo.wikijs.client.WikiJsApiException;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;

/**
 * Links a local project directory to a Wiki.js workspace page and interactively walks through
 * provisioning dedicated AI assistant accounts (display name, {@code @handle}, role, avatar).
 */
@Command(name = "init", mixinStandardHelpOptions = true,
        description = "Initialize this directory as a Wiki.js workspace with local AI assistant accounts.")
final class InitCommand implements Callable<Integer> {

    private final WikiJsCli cli;
    private final PrintStream out;
    private final Map<String, String> environment;

    @Option(names = "--dir", description = "Directory to initialize (default: current directory).")
    private Path dir;

    @Option(names = "--local", description = "Prefer the isolated local Wiki.js instance (~/.wikijs/local).")
    private boolean preferLocal;

    @Option(names = "--non-interactive", description = "Accept defaults for detected AI CLIs without prompting.")
    private boolean nonInteractive;

    @Option(names = "--path", description = "Wiki page path for this workspace (default: projects/<folder-slug>).")
    private String pagePath;

    @Option(names = "--name", description = "Workspace display name (default: folder name).")
    private String workspaceName;

    InitCommand(WikiJsCli cli, PrintStream out, Map<String, String> environment) {
        this.cli = cli;
        this.out = out;
        this.environment = environment;
    }

    @Override
    public Integer call() throws Exception {
        Path projectDir = (dir != null ? dir : Path.of(".")).toAbsolutePath().normalize();
        if (!Files.isDirectory(projectDir)) {
            throw new CliException("Directory not found: " + projectDir);
        }

        Credentials.Store store = LocalWorkspace.resolveCredentialsStore(cli, preferLocal);
        Credentials creds = store.read();
        if (creds == null) {
            throw new CliException("No Wiki.js credentials found.\n"
                    + "Run \"wikijs install\" for a local instance, or \"wikijs auth\" to connect an existing wiki.");
        }
        String host = cli.givenHost() != null ? cli.host() : creds.host();
        if (creds.apiKey() == null || creds.apiKey().isBlank()) {
            throw new CliException("Initializing AI assistant accounts requires an admin API key.\n"
                    + "Run \"wikijs install\" (local) or \"wikijs auth\" to add an API key.");
        }

        out.println();
        out.println("Wiki.js Workspace Init");
        out.println("----------------------");
        out.println("  Directory: " + projectDir);
        out.println("  Wiki host: " + host);

        String detectedSummary = inspectDirectory(projectDir);
        out.println("  Detected:  " + detectedSummary);

        String defaultName = projectDir.getFileName() != null ? projectDir.getFileName().toString() : "workspace";
        String name = workspaceName;
        if (name == null || name.isBlank()) {
            name = nonInteractive ? defaultName : ask(cli.prompt(), "Workspace name", defaultName);
        }

        String defaultPath = "projects/" + LocalWorkspace.slugify(name);
        String targetPath = pagePath;
        if (targetPath == null || targetPath.isBlank()) {
            targetPath = nonInteractive ? defaultPath : ask(cli.prompt(), "Wiki page path", defaultPath);
        }
        targetPath = AddCommand.newPath(targetPath);

        // Detect available AI CLIs
        Map<String, LocalWorkspace.DetectedTool> tools = LocalWorkspace.detectToolsMap(environment);
        List<String> availableClis = new ArrayList<>();
        for (String candidate : List.of("claude", "codex", "agy", "gemini")) {
            LocalWorkspace.DetectedTool t = tools.get(candidate);
            if (t != null && t.found()) {
                availableClis.add(candidate);
            }
        }

        List<String> selectedClis = selectAssistants(availableClis);
        List<AssistantDraft> drafts = new ArrayList<>();
        for (String cliName : selectedClis) {
            drafts.add(configureAssistant(cliName));
        }

        // Provision page & assistant accounts against Wiki.js
        UUID siteId;
        UUID rootPageId;
        List<LocalWorkspace.AssistantConfig> provisioned = new ArrayList<>();
        Credentials updatedCreds = creds;

        try (WikiJsClient userClient = WikiJsClient.create(new ClientConfiguration(host, creds.token()));
             WikiJsClient adminClient = WikiJsClient.create(new ClientConfiguration(host, creds.apiKey()))) {
            WikiJsApi userApi = new WikiJsApi(userClient);
            UUID ownerId = UUID.fromString(userApi.users().getUsersWhoami(null).join().path("id").asString());
            siteId = cli.siteId(userApi);

            String markdown = buildWorkspaceMarkdown(name, projectDir, detectedSummary, drafts);
            Page page = upsertWorkspacePage(userApi, siteId, targetPath, name, markdown);
            rootPageId = page.id();
            out.println();
            out.println("Workspace page ready: " + host + "/" + targetPath + " (" + rootPageId + ")");

            if (!drafts.isEmpty()) {
                out.println();
                out.println("Provisioning AI assistant accounts...");
                AiAccount aiAccount = new AiAccount(adminClient, host, cli.prompt(), out);
                for (AssistantDraft draft : drafts) {
                    AiAccount.ProvisionedAccount acct = aiAccount.provision(
                            draft.handle,
                            draft.displayName,
                            LocalWorkspace.toAiTool(draft.cli),
                            draft.avatarPath,
                            ownerId,
                            AiAccount.Rights.WRITE
                    );
                    updatedCreds = updatedCreds.withAssistant(draft.handle, acct.token());
                    provisioned.add(new LocalWorkspace.AssistantConfig(
                            draft.handle,
                            draft.displayName,
                            draft.role,
                            draft.cli,
                            draft.command,
                            acct.userId(),
                            draft.avatarPath != null ? draft.avatarPath.toString() : ""
                    ));
                }
                store.write(updatedCreds);
            }
        }

        LocalWorkspace.WorkspaceConfig config = new LocalWorkspace.WorkspaceConfig(
                host, siteId, rootPageId, targetPath, name, provisioned);
        LocalWorkspace.writeWorkspace(projectDir, config);

        out.println();
        out.println("Workspace initialized!");
        out.println("----------------------");
        out.println("  Config: " + LocalWorkspace.workspaceFile(projectDir));
        out.println("  Page:   " + host + "/" + targetPath);
        if (!provisioned.isEmpty()) {
            out.println("  Assistants:");
            for (LocalWorkspace.AssistantConfig a : provisioned) {
                out.printf("    @%-12s %-14s %-24s (%s)%n",
                        a.handle(), a.name(), a.role(), String.join(" ", a.command()));
            }
        }
        out.println();
        out.println("Next step — start the local mention listener and comment @handle on the page:");
        out.println("  wikijs listen");
        out.println();
        return 0;
    }

    private List<String> selectAssistants(List<String> availableClis) {
        if (nonInteractive) {
            return new ArrayList<>(availableClis);
        }
        List<Picker.Choice> choices = new ArrayList<>();
        for (String c : availableClis) {
            choices.add(new Picker.Choice(
                    LocalWorkspace.defaultDisplayName(c),
                    String.join(" ", LocalWorkspace.defaultCommandForCli(c)),
                    true
            ));
        }
        choices.add(new Picker.Choice("Custom CLI command", "Enter any local executable", false));

        List<Integer> picked = cli.prompt().pick(
                "Choose AI assistants for this workspace (Space to toggle, Enter to confirm)", choices);
        if (picked != null) {
            List<String> result = new ArrayList<>();
            for (int idx : picked) {
                if (idx >= 0 && idx < availableClis.size()) {
                    result.add(availableClis.get(idx));
                } else if (idx == availableClis.size()) {
                    String customCmd = cli.prompt().line("Custom CLI executable name (e.g. my-agent): ");
                    if (customCmd != null && !customCmd.isBlank()) {
                        result.add(customCmd.strip());
                    }
                }
            }
            return result;
        }

        out.println();
        out.println("AI Assistants detected on this machine:");
        if (availableClis.isEmpty()) {
            out.println("  (none found on PATH — you can add a custom CLI command)");
        } else {
            for (int i = 0; i < availableClis.size(); i++) {
                String c = availableClis.get(i);
                out.printf("  %d. %-8s (%s)%n", i + 1, LocalWorkspace.defaultDisplayName(c),
                        String.join(" ", LocalWorkspace.defaultCommandForCli(c)));
            }
        }
        out.printf("  %d. Custom CLI command%n", availableClis.size() + 1);

        String defaultSelection = availableClis.isEmpty() ? "" : rangeCsv(availableClis.size());
        String answer = cli.prompt().line(
                "Select assistants (comma-separated numbers, or blank for none) [" + defaultSelection + "]: ");
        String chosen = answer == null || answer.isBlank() ? defaultSelection : answer.strip();
        if (chosen.isEmpty() || chosen.equalsIgnoreCase("none")) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String token : chosen.split(",")) {
            String trimmed = token.strip();
            if (trimmed.isEmpty()) continue;
            int idx;
            try {
                idx = Integer.parseInt(trimmed);
            } catch (NumberFormatException e) {
                throw new CliException("Invalid selection \"" + trimmed + "\". Enter numbers separated by commas.");
            }
            if (idx >= 1 && idx <= availableClis.size()) {
                String name = availableClis.get(idx - 1);
                if (!result.contains(name)) result.add(name);
            } else if (idx == availableClis.size() + 1) {
                String customCmd = cli.prompt().line("Custom CLI executable name (e.g. my-agent): ");
                if (customCmd != null && !customCmd.isBlank()) {
                    result.add(customCmd.strip());
                }
            } else {
                throw new CliException("Selection out of range: " + idx);
            }
        }
        return result;
    }

    private AssistantDraft configureAssistant(String cliName) {
        String defName = LocalWorkspace.defaultDisplayName(cliName);
        String defHandle = AiAccount.normalizeHandle(cliName);
        String defRole = LocalWorkspace.defaultRole(cliName);
        List<String> defCmd = LocalWorkspace.defaultCommandForCli(cliName);

        if (nonInteractive) {
            return new AssistantDraft(cliName, defHandle, defName, defRole, defCmd, null);
        }

        out.println();
        out.println("Configure assistant: " + defName);
        String displayName = ask(cli.prompt(), "  Display name", defName);
        String handle = AiAccount.normalizeHandle(ask(cli.prompt(), "  @handle", defHandle));
        String role = ask(cli.prompt(), "  Role", defRole);
        Path avatarPath = null;
        Integer avatarChoice = cli.prompt().one(
                "Avatar for " + displayName,
                List.of(
                        new Picker.Choice("Built-in logo", "Use the bundled logo for " + defName, true),
                        new Picker.Choice("Custom photo file", "Upload a .png, .jpg, or .webp image", false),
                        new Picker.Choice("No avatar", "Keep the default initials badge", false)
                )
        );
        if (avatarChoice != null) {
            if (avatarChoice == 1) {
                String pathRaw = cli.prompt().line("  Photo path (.png/.jpg/.webp): ");
                avatarPath = validateAvatarPath(pathRaw);
            }
        } else {
            String avatarRaw = cli.prompt().line("  Avatar photo path (.png/.jpg/.webp, Enter for built-in logo): ");
            avatarPath = validateAvatarPath(avatarRaw);
        }
        return new AssistantDraft(cliName, handle, displayName, role, defCmd, avatarPath);
    }

    private static Path validateAvatarPath(String avatarRaw) {
        if (avatarRaw == null || avatarRaw.isBlank()) {
            return null;
        }
        Path candidate = Path.of(avatarRaw.strip().replace("\"", ""));
        if (!Files.isRegularFile(candidate)) {
            throw new CliException("Avatar file not found: " + candidate);
        }
        return candidate.toAbsolutePath().normalize();
    }

    private Page upsertWorkspacePage(WikiJsApi api, UUID siteId, String path, String title, String content) {
        Page existing = new Lookup(api).findPage(siteId, path, null);
        Page page;
        if (existing == null) {
            page = api.pages().postPages(siteId, PagesApi.PostPagesRequest.builder()
                    .path(path)
                    .title(title)
                    .editor("markdown")
                    .content(content)
                    .build(), null).join().page();
        } else {
            api.pages().patchPagesByPageId(siteId, existing.id(), PageInput.builder()
                    .title(title)
                    .content(content)
                    .build(), null).join();
            page = existing;
        }
        try {
            api.pages().postPagesRender(siteId, page.id(), null).join();
        } catch (CompletionException e) {
            if (!(e.getCause() instanceof WikiJsApiException)) {
                throw e;
            }
            // Local Docker images without Puppeteer still store markdown cleanly.
        }
        return page;
    }

    private static String buildWorkspaceMarkdown(String name, Path dir, String detected, List<AssistantDraft> drafts) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(name).append("\n\n");
        sb.append("Local workspace connected to `").append(dir).append("`.\n\n");
        sb.append("- **Detected:** ").append(detected).append("\n\n");
        sb.append("## AI Assistants\n\n");
        if (drafts.isEmpty()) {
            sb.append("_No AI assistants configured yet. Run `wikijs init` to add assistants._\n");
        } else {
            sb.append("| Mention | Name | Role | Runner |\n");
            sb.append("| --- | --- | --- | --- |\n");
            for (AssistantDraft d : drafts) {
                sb.append("| `@").append(d.handle).append("` | ")
                        .append(d.displayName).append(" | ")
                        .append(d.role).append(" | `")
                        .append(String.join(" ", d.command)).append("` |\n");
            }
            sb.append("\nComment below and mention an assistant (for example `@")
                    .append(drafts.getFirst().handle).append(" review this project`) while `wikijs listen` is running.\n");
        }
        return sb.toString();
    }

    private static String inspectDirectory(Path dir) {
        List<String> hints = new ArrayList<>();
        for (String marker : List.of("pom.xml", "build.gradle", "package.json", "Cargo.toml", "pyproject.toml", "README.md")) {
            if (Files.exists(dir.resolve(marker))) {
                hints.add(marker);
            }
        }
        return hints.isEmpty() ? "empty or custom folder" : String.join(", ", hints);
    }

    private static String ask(AuthCommand.Prompt prompt, String label, String defaultValue) {
        String ans = prompt.line(label + " [" + defaultValue + "]: ");
        return ans == null || ans.isBlank() ? defaultValue : ans.strip();
    }

    private static String rangeCsv(int count) {
        List<String> nums = new ArrayList<>();
        for (int i = 1; i <= count; i++) nums.add(String.valueOf(i));
        return String.join(",", nums);
    }

    private record AssistantDraft(
            String cli, String handle, String displayName, String role, List<String> command, Path avatarPath
    ) {
        AssistantDraft {
            command = List.copyOf(command);
        }
    }
}
