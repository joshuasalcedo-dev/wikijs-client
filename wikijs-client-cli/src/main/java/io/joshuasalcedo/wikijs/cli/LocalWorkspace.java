package io.joshuasalcedo.wikijs.cli;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.toml.TomlMapper;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Shared local instance paths, directory workspace configuration ({@code .wikijs/workspace.toml}),
 * environment tool detection, and secret scrubbing helpers for {@code install}, {@code init}, and {@code listen}.
 */
final class LocalWorkspace {

    static final String WORKSPACE_FILE = ".wikijs/workspace.toml";
    static final String LISTENER_STATE_FILE = ".wikijs/listener-state.json";
    private static final TomlMapper TOML = new TomlMapper();
    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    private static final List<Pattern> SECRET_PATTERNS = List.of(
            Pattern.compile("(?s)-----BEGIN [A-Z ]*PRIVATE KEY-----.*?(-----END [A-Z ]*PRIVATE KEY-----|\\z)"),
            Pattern.compile("eyJ[\\w-]{10,}(\\.[\\w-]+)*"),
            Pattern.compile("\\b(gh[pousr]_|github_pat_|glpat-|sk-|xox[a-z]-|AKIA|AIza)[\\w-]{10,}"),
            Pattern.compile("(?i)(?<=\\bbearer )[\\w.~+/-]{12,}"),
            Pattern.compile("(?i)(?<=(password|passphrase|passwd|secret|token|api[_ -]?key)\\s{0,2}[=:]\\s{0,2})"
                    + "[\"'`]?[^\\s\"'`,;]{6,}"),
            Pattern.compile("(?i)(?<=://)[^\\s/:@]+:[^\\s/@]+(?=@)")
    );

    private LocalWorkspace() {}

    /** Configuration saved inside a project directory at {@code .wikijs/workspace.toml}. */
    record WorkspaceConfig(
            String host,
            UUID siteId,
            UUID rootPageId,
            String rootPath,
            String projectName,
            List<AssistantConfig> assistants
    ) {
        WorkspaceConfig {
            assistants = assistants == null ? List.of() : List.copyOf(assistants);
        }

        AssistantConfig findAssistant(String handle) {
            if (handle == null) return null;
            for (AssistantConfig a : assistants) {
                if (a.handle().equalsIgnoreCase(handle)) {
                    return a;
                }
            }
            return null;
        }
    }

    /** A configured local AI assistant linked to its own Wiki.js user account. */
    record AssistantConfig(
            String handle,
            String name,
            String role,
            String cli,
            List<String> command,
            UUID userId,
            String avatar
    ) {
        AssistantConfig {
            command = command == null ? List.of() : List.copyOf(command);
        }
    }

    /** Metadata for a local Docker Wiki.js instance under {@code ~/.wikijs/local/}. */
    record InstanceInfo(
            String url,
            int port,
            String image,
            String adminEmail,
            String composeFile,
            String credentialsFile
    ) {
    }

    /** Result of scanning PATH for a local command-line tool. */
    record DetectedTool(String name, String executable, boolean found, String path) {
    }

    static Path localDir() {
        return Path.of(System.getProperty("user.home"), ".wikijs", "local");
    }

    static Credentials.Store localCredentialsStore() {
        return new Credentials.Store(localDir().resolve("credentials.json"));
    }

    static Path localInstanceFile(Path dir) {
        return dir.resolve("instance.json");
    }

    static Path workspaceFile(Path projectDir) {
        return projectDir.toAbsolutePath().normalize().resolve(WORKSPACE_FILE);
    }

    static Path listenerStateFile(Path projectDir) {
        return projectDir.toAbsolutePath().normalize().resolve(LISTENER_STATE_FILE);
    }

    static void writeWorkspace(Path projectDir, WorkspaceConfig config) throws IOException {
        TextFiles.write(workspaceFile(projectDir), TOML.writeValueAsString(config));
    }

    static WorkspaceConfig readWorkspace(Path projectDir) {
        Path file = workspaceFile(projectDir);
        if (!Files.isRegularFile(file)) {
            throw new CliException("No workspace found at " + file + ". Run \"wikijs init\" in this directory first.");
        }
        try {
            return TOML.readValue(Files.readString(file), WorkspaceConfig.class);
        } catch (IOException | JacksonException e) {
            throw new CliException("Cannot read " + file + ": " + e.getMessage());
        }
    }

    static void writeInstance(Path dir, InstanceInfo info) throws IOException {
        TextFiles.write(localInstanceFile(dir), JSON.writeValueAsString(info) + "\n");
    }

    static InstanceInfo readInstance(Path dir) {
        Path file = localInstanceFile(dir);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            return JSON.readValue(Files.readString(file), InstanceInfo.class);
        } catch (IOException | JacksonException e) {
            return null;
        }
    }

    static Credentials.Store resolveCredentialsStore(WikiJsCli cli, boolean preferLocal) {
        Credentials.Store local = localCredentialsStore();
        Credentials localCreds = local.read();
        Credentials defaultCreds = cli.credentials().read();
        if (preferLocal && localCreds != null) {
            return local;
        }
        if (defaultCreds == null && localCreds != null) {
            return local;
        }
        return cli.credentials();
    }

    static List<DetectedTool> detectTools(Map<String, String> env) {
        List<String[]> specs = List.of(
                new String[]{"docker", "docker"},
                new String[]{"claude", "claude"},
                new String[]{"codex", "codex"},
                new String[]{"agy", "agy"},
                new String[]{"gemini", "gemini"},
                new String[]{"node", "node"},
                new String[]{"java", "java"}
        );
        List<DetectedTool> results = new ArrayList<>();
        for (String[] spec : specs) {
            String found = findExecutable(spec[1], env);
            results.add(new DetectedTool(spec[0], spec[1], found != null, found));
        }
        return results;
    }

    static Map<String, DetectedTool> detectToolsMap(Map<String, String> env) {
        Map<String, DetectedTool> map = new LinkedHashMap<>();
        for (DetectedTool t : detectTools(env)) {
            map.put(t.name(), t);
        }
        return map;
    }

    static String findExecutable(String name, Map<String, String> env) {
        String pathEnv = env.getOrDefault("PATH", env.getOrDefault("Path", ""));
        if (pathEnv.isBlank()) {
            return null;
        }
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        List<String> extensions = new ArrayList<>();
        extensions.add("");
        if (windows) {
            String pathExt = env.getOrDefault("PATHEXT", ".COM;.EXE;.BAT;.CMD");
            for (String ext : pathExt.split(";")) {
                if (!ext.isBlank()) {
                    extensions.add(ext.strip().toLowerCase(Locale.ROOT));
                }
            }
        }
        String sep = System.getProperty("path.separator");
        for (String dirStr : pathEnv.split(Pattern.quote(sep))) {
            if (dirStr.isBlank()) continue;
            Path dir;
            try {
                dir = Path.of(dirStr.strip());
            } catch (Exception e) {
                continue;
            }
            if (!Files.isDirectory(dir)) continue;
            for (String ext : extensions) {
                Path candidate = dir.resolve(name + ext);
                if (Files.isRegularFile(candidate) && (windows || Files.isExecutable(candidate))) {
                    return candidate.toAbsolutePath().toString();
                }
            }
        }
        return null;
    }

    static boolean isPortAvailable(int port) {
        try (ServerSocket socket = new ServerSocket(port, 1, InetAddress.getByName("127.0.0.1"))) {
            socket.setReuseAddress(true);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    static int findFreePort(int preferred) {
        if (isPortAvailable(preferred)) {
            return preferred;
        }
        for (int p = preferred + 1; p < preferred + 20; p++) {
            if (isPortAvailable(p)) {
                return p;
            }
        }
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        } catch (IOException e) {
            return preferred;
        }
    }

    static List<String> defaultCommandForCli(String cli) {
        return switch (cli.toLowerCase(Locale.ROOT)) {
            case "claude" -> List.of("claude", "-p");
            case "codex" -> List.of("codex", "exec", "-");
            case "agy" -> List.of("agy", "-p");
            case "gemini" -> List.of("gemini", "-p");
            default -> List.of(cli);
        };
    }

    static String defaultDisplayName(String cli) {
        return switch (cli.toLowerCase(Locale.ROOT)) {
            case "claude" -> "Claude";
            case "codex" -> "Codex";
            case "agy" -> "AGY";
            case "gemini" -> "Gemini";
            default -> cli.substring(0, 1).toUpperCase(Locale.ROOT) + cli.substring(1);
        };
    }

    static String defaultRole(String cli) {
        return switch (cli.toLowerCase(Locale.ROOT)) {
            case "claude" -> "Architect & Reviewer";
            case "codex" -> "Implementation Reviewer";
            case "agy" -> "Systems Engineer";
            case "gemini" -> "Research & Verification";
            default -> "AI Assistant";
        };
    }

    static AiTool toAiTool(String cli) {
        return switch (cli.toLowerCase(Locale.ROOT)) {
            case "claude" -> AiTool.CLAUDE;
            case "codex" -> AiTool.CODEX;
            case "agy", "antigravity" -> AiTool.ANTIGRAVITY;
            case "gemini" -> AiTool.GEMINI;
            default -> null;
        };
    }

    static String scrubSecrets(String text) {
        if (text == null || text.isEmpty()) return "";
        String cleaned = text;
        for (Pattern pattern : SECRET_PATTERNS) {
            cleaned = pattern.matcher(cleaned).replaceAll("[redacted]");
        }
        return cleaned;
    }

    static String slugify(String name) {
        String s = name == null ? "" : name.strip().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return s.isEmpty() ? "workspace" : s;
    }
}
