package io.joshuasalcedo.wikijs.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

/**
 * Installs and manages a dedicated local Wiki.js 3 instance (PostgreSQL 17 + Wiki.js via Docker Compose),
 * isolated under {@code ~/.wikijs/local/}.
 */
@Command(name = "install", mixinStandardHelpOptions = true,
        description = "Install and start a dedicated local Wiki.js 3 instance using Docker.",
        subcommands = {InstallCommand.Status.class, InstallCommand.Start.class, InstallCommand.Stop.class})
final class InstallCommand implements Callable<Integer> {

    static final String DEFAULT_IMAGE = "requarks/wiki:3.10.1";
    static final String DEFAULT_EMAIL = "admin@local.wiki";
    static final String PROJECT_NAME = "wikijs-local";
    private static final JsonMapper JSON = new JsonMapper();

    /** Seams for testing without requiring Docker. */
    @FunctionalInterface
    interface CommandRunner {
        CommandResult run(List<String> command, Path workingDir) throws IOException, InterruptedException;
    }

    record CommandResult(int exitCode, String output) {
    }

    @FunctionalInterface
    interface BootstrapClient {
        Credentials bootstrap(String url, String email, String password) throws IOException, InterruptedException;
    }

    private final WikiJsCli cli;
    private final PrintStream out;
    private final Map<String, String> environment;
    CommandRunner runner = InstallCommand::exec;
    BootstrapClient bootstrapper = InstallCommand::bootstrapHttp;
    Duration readinessTimeout = Duration.ofMinutes(2);
    Duration pollInterval = Duration.ofSeconds(2);
    boolean autoPickPort = true;

    @Option(names = "--port", defaultValue = "3030", description = "Local port to bind (default: 3030).")
    private int port;

    @Option(names = "--email", defaultValue = DEFAULT_EMAIL, description = "Admin email (default: admin@local.wiki).")
    private String email;

    @Option(names = "--password", description = "Admin password (prompted or generated automatically if omitted).")
    private String password;

    @Option(names = "--image", defaultValue = DEFAULT_IMAGE, description = "Wiki.js Docker image (default: " + DEFAULT_IMAGE + ").")
    private String image;

    @Option(names = "--dir", description = "Directory for local compose files (default: ~/.wikijs/local).")
    private Path dir;

    @Option(names = "--yes", description = "Run non-interactively using defaults.")
    private boolean yes;

    @Option(names = "--no-default", description = "Do not update ~/.wikijs/credentials.json.")
    private boolean noDefault;

    InstallCommand(WikiJsCli cli, PrintStream out, Map<String, String> environment) {
        this.cli = cli;
        this.out = out;
        this.environment = environment;
    }

    @Override
    public Integer call() throws Exception {
        Path targetDir = dir != null ? dir.toAbsolutePath().normalize() : LocalWorkspace.localDir();
        Files.createDirectories(targetDir);

        out.println();
        out.println("Wiki.js Local Installer");
        out.println("-----------------------");
        out.println("Checking your environment...");

        Map<String, LocalWorkspace.DetectedTool> tools = LocalWorkspace.detectToolsMap(environment);
        printToolRow("docker", tools.get("docker"));
        printToolRow("node", tools.get("node"));
        printToolRow("java", tools.get("java"));
        out.println("AI CLIs:");
        for (String name : List.of("claude", "codex", "agy", "gemini")) {
            printToolRow("  " + name, tools.get(name));
        }

        LocalWorkspace.DetectedTool docker = tools.get("docker");
        if (docker == null || !docker.found()) {
            throw new CliException(
                    "Docker is required to install a standalone local Wiki.js 3 instance (PostgreSQL 17 is mandatory in v3).\n"
                            + "Install Docker Desktop (https://www.docker.com/products/docker-desktop/) and re-run \"wikijs install\".");
        }

        out.println("Checking Docker daemon...");
        CommandResult daemon = runner.run(List.of("docker", "info", "--format", "{{.ServerVersion}}"), targetDir);
        boolean daemonRunning = daemon.exitCode() == 0;
        if (!daemonRunning) {
            String reason = daemon.output() == null || daemon.output().isBlank()
                    ? "Docker daemon is not running or timed out."
                    : daemon.output().strip().lines().findFirst().orElse("Docker daemon is not running.");
            out.println("  [--]   docker daemon  " + reason);
            if (yes) {
                throw new CliException("Docker is installed, but the Docker daemon is not running.\n"
                        + "Start Docker Desktop and re-run \"wikijs install\".");
            }
            Integer choice = chooseOne(
                    "Docker daemon is not running. What would you like to do?",
                    List.of(
                            new Picker.Choice("Write docker-compose.yml now", "Prepare files so you can start Docker later", true),
                            new Picker.Choice("Cancel", "Exit without writing files", false)
                    ),
                    0
            );
            if (choice != 0) {
                out.println("Cancelled.");
                return 0;
            }
        } else {
            out.println("  [OK]   docker daemon  v" + daemon.output().strip());
        }

        int preferredPort = port;
        String adminEmail = email == null || email.isBlank() ? DEFAULT_EMAIL : email.strip();
        boolean updateDefault = false;

        if (!yes) {
            out.println();
            preferredPort = askPort(preferredPort);
            adminEmail = askText("Admin email", adminEmail);
        }

        int chosenPort = !autoPickPort || LocalWorkspace.isPortAvailable(preferredPort)
                ? preferredPort
                : LocalWorkspace.findFreePort(preferredPort);
        if (chosenPort != preferredPort) {
            out.println("  [INFO] port " + preferredPort + " is busy; using free port " + chosenPort);
        } else if (daemonRunning) {
            out.println("  [OK]   port " + chosenPort + " is available");
        }

        String adminPassword = resolvePassword();
        String url = "http://127.0.0.1:" + chosenPort;

        if (!noDefault) {
            Credentials existingDefault = cli.credentials().read();
            if (yes) {
                updateDefault = existingDefault == null;
            } else {
                String defaultLabel = existingDefault == null
                        ? "Also set as default (~/.wikijs/credentials.json)"
                        : "Replace default (" + existingDefault.host() + ")";
                Integer scopeChoice = chooseOne(
                        "Where should credentials be saved?",
                        List.of(
                                new Picker.Choice("Isolated local profile only", "~/.wikijs/local/credentials.json", true),
                                new Picker.Choice("Local profile + default", defaultLabel, false)
                        ),
                        0
                );
                updateDefault = scopeChoice == 1;
            }
        }

        if (!yes) {
            out.println();
            out.println("Install plan:");
            out.println("  URL:         " + url);
            out.println("  Image:       " + image);
            out.println("  Admin email: " + adminEmail);
            out.println("  Folder:      " + targetDir);
            out.println("  Profile:     " + (updateDefault ? "local + default" : "isolated local only"));
            out.println("  Start now:   " + (daemonRunning ? "yes (docker compose up -d)" : "no (write compose file only)"));
            String confirm = cli.prompt().line("Proceed? [Y/n]: ");
            if (confirm != null && confirm.strip().matches("(?i)n(o)?")) {
                out.println("Cancelled.");
                return 0;
            }
        }

        Path composeFile = targetDir.resolve("docker-compose.yml");
        TextFiles.write(composeFile, composeYaml(image, chosenPort, adminEmail, adminPassword));
        out.println();
        out.println("Wrote " + composeFile);

        if (!daemonRunning) {
            LocalWorkspace.writeInstance(targetDir, new LocalWorkspace.InstanceInfo(
                    url, chosenPort, image, adminEmail, composeFile.toString(),
                    targetDir.resolve("credentials.json").toString()));
            out.println();
            out.println("Compose file is ready!");
            out.println("Start Docker Desktop, then run:");
            out.println("  wikijs install --port " + chosenPort + " --yes");
            out.println("  wikijs init");
            out.println();
            return 0;
        }

        out.println("Starting Wiki.js 3 (" + image + ") + PostgreSQL 17...");

        CommandResult up = runner.run(List.of("docker", "compose", "-p", PROJECT_NAME,
                "-f", composeFile.toString(), "up", "-d"), targetDir);
        if (up.exitCode() != 0) {
            throw new CliException("docker compose up failed:\n" + up.output().strip());
        }

        out.println("Waiting for " + url + " to become ready...");
        waitUntilReady(url);

        out.println("Bootstrapping API access and admin tokens...");
        Credentials localCreds = bootstrapper.bootstrap(url, adminEmail, adminPassword);

        Credentials.Store localStore = new Credentials.Store(targetDir.resolve("credentials.json"));
        localStore.write(localCreds);
        LocalWorkspace.writeInstance(targetDir, new LocalWorkspace.InstanceInfo(
                url, chosenPort, image, adminEmail, composeFile.toString(), localStore.file().toString()));

        if (updateDefault) {
            cli.credentials().write(localCreds);
        }

        out.println();
        out.println("Local Wiki.js is ready!");
        out.println("-----------------------");
        out.println("  URL:         " + url);
        out.println("  Admin email: " + adminEmail);
        out.println("  Compose:     " + composeFile);
        out.println("  Credentials: " + localStore.file() + (updateDefault ? " (+ default updated)" : " (isolated)"));
        out.println();
        out.println("Next step — run this inside any project folder:");
        out.println("  wikijs init");
        out.println();
        return 0;
    }

    private int askPort(int defaultPort) {
        String raw = cli.prompt().line("Local port [" + defaultPort + "]: ");
        if (raw == null || raw.isBlank()) {
            return defaultPort;
        }
        try {
            int parsed = Integer.parseInt(raw.strip());
            if (parsed < 1 || parsed > 65535) {
                throw new CliException("Port must be between 1 and 65535.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new CliException("Invalid port: " + raw.strip());
        }
    }

    private String askText(String label, String defaultValue) {
        String raw = cli.prompt().line(label + " [" + defaultValue + "]: ");
        return raw == null || raw.isBlank() ? defaultValue : raw.strip();
    }

    private int chooseOne(String title, List<Picker.Choice> choices, int defaultIndex) {
        Integer picked = cli.prompt().one(title, choices);
        if (picked != null && picked >= 0 && picked < choices.size()) {
            return picked;
        }
        out.println();
        out.println(title);
        for (int i = 0; i < choices.size(); i++) {
            out.printf("  %d. %s — %s%n", i + 1, choices.get(i).name(), choices.get(i).about());
        }
        String raw = cli.prompt().line("Choose [1-" + choices.size() + "] [" + (defaultIndex + 1) + "]: ");
        if (raw == null || raw.isBlank()) {
            return defaultIndex;
        }
        try {
            int idx = Integer.parseInt(raw.strip()) - 1;
            if (idx >= 0 && idx < choices.size()) {
                return idx;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new CliException("Invalid choice: " + raw.strip());
    }

    private String resolvePassword() {
        if (password != null && !password.isBlank()) {
            return password;
        }
        if (!yes && System.console() != null && System.console().isTerminal()) {
            String entered = cli.prompt().secret("Admin password [Enter to generate a secure password]: ");
            if (entered != null && !entered.isBlank()) {
                return entered;
            }
        }
        byte[] random = new byte[18];
        new SecureRandom().nextBytes(random);
        return "Wiki-" + Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    private void printToolRow(String label, LocalWorkspace.DetectedTool tool) {
        if (tool != null && tool.found()) {
            out.printf("  [OK]   %-14s %s%n", label, tool.path());
        } else {
            out.printf("  [--]   %-14s not found%n", label);
        }
    }

    private void waitUntilReady(String url) throws InterruptedException {
        long deadline = System.nanoTime() + readinessTimeout.toNanos();
        try (HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build()) {
            HttpRequest probe = HttpRequest.newBuilder(URI.create(url + "/_api/sites/current"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            while (System.nanoTime() < deadline) {
                try {
                    HttpResponse<String> resp = http.send(probe, HttpResponse.BodyHandlers.ofString());
                    if (resp.statusCode() == 200) {
                        out.println("  [OK]   Wiki.js responded HTTP 200");
                        return;
                    }
                } catch (IOException ignored) {
                    // Still booting.
                }
                if (pollInterval.toMillis() > 0) {
                    Thread.sleep(pollInterval.toMillis());
                }
            }
        }
        throw new CliException("Timed out waiting for " + url + " to respond. Check logs with:\n"
                + "  docker compose -p " + PROJECT_NAME + " logs");
    }

    static String composeYaml(String image, int port, String adminEmail, String adminPassword) {
        return """
                services:
                  database:
                    image: postgres:17-alpine
                    restart: unless-stopped
                    environment:
                      POSTGRES_USER: wiki
                      POSTGRES_PASSWORD: wiki
                      POSTGRES_DB: wiki
                    volumes:
                      - wikijs_local_pgdata:/var/lib/postgresql/data
                    healthcheck:
                      test: ["CMD-SHELL", "pg_isready -U wiki -d wiki"]
                      interval: 5s
                      timeout: 3s
                      retries: 10

                  wiki:
                    image: %s
                    restart: unless-stopped
                    depends_on:
                      database:
                        condition: service_healthy
                    ports:
                      - "127.0.0.1:%d:3000"
                    environment:
                      DB_HOST: database
                      DB_USER: wiki
                      DB_PASS: wiki
                      DB_NAME: wiki
                      ADMIN_EMAIL: %s
                      ADMIN_PASS: %s

                volumes:
                  wikijs_local_pgdata:
                """.formatted(image, port, yamlQuote(adminEmail), yamlQuote(adminPassword));
    }

    private static String yamlQuote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    /** Bootstraps a fresh Wiki.js instance over HTTP/1.1 (mirrors {@code TestWiki.prepare}). */
    static Credentials bootstrapHttp(String url, String email, String password)
            throws IOException, InterruptedException {
        try (HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build()) {
            String apiBase = url + "/_api";
            String cookie = "";

            JsonNode currentSite = sendJson(http, "GET", apiBase + "/sites/current", cookie, null).body;
            String siteId = currentSite.path("id").asString("");
            JsonNode strategies = sendJson(http, "GET", apiBase + "/sites/" + siteId + "/auth/strategies", cookie, null).body;
            String strategyId = strategies.path(0).path("id").asString("");

            ApiResp login = sendJson(http, "PUT", apiBase + "/sites/" + siteId + "/auth/login", cookie,
                    Map.of("strategyId", strategyId, "username", email, "password", password));
            cookie = login.cookie;

            sendJson(http, "PUT", apiBase + "/system/api", cookie, Map.of("isEnabled", true));

            JsonNode groups = sendJson(http, "GET", apiBase + "/groups", cookie, null).body;
            ArrayNode admins = JSON.createArrayNode();
            for (JsonNode g : groups) {
                if ("Administrators".equals(g.path("name").asString(""))) {
                    admins.add(g.path("id"));
                }
            }
            String apiKey = sendJson(http, "POST", apiBase + "/api-keys", cookie,
                    Map.of("name", "wikijs-cli-local", "expiration", "1y", "groups", admins))
                    .body.path("key").asString("");

            JsonNode openapi = sendJson(http, "GET", apiBase + "/json", cookie, null).body;
            JsonNode scopes = openapi.at("/components/schemas").valueStream()
                    .filter(s -> "PersonalTokenScope".equals(s.path("title").asString("")))
                    .findFirst()
                    .map(s -> s.path("enum"))
                    .orElseThrow(() -> new CliException("Could not read PersonalTokenScope enum from " + url));

            String token = sendJson(http, "POST", apiBase + "/users/profile/tokens", cookie,
                    Map.of("name", "wikijs-cli-local", "expiration", "1y", "scopes", scopes))
                    .body.path("token").asString("");

            if (apiKey.isEmpty() || token.isEmpty()) {
                throw new CliException("Wiki.js did not return expected API key and user token.");
            }
            return new Credentials(url, token, apiKey);
        }
    }

    private record ApiResp(JsonNode body, String cookie) {}

    private static ApiResp sendJson(HttpClient http, String method, String uri, String cookie, Object payload)
            throws IOException, InterruptedException {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(uri))
                .timeout(Duration.ofSeconds(30))
                .method(method, payload == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(payload), StandardCharsets.UTF_8));
        if (payload != null) {
            req.header("Content-Type", "application/json");
        }
        if (cookie != null && !cookie.isEmpty()) {
            req.header("Cookie", cookie);
        }
        HttpResponse<String> resp = http.send(req.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() >= 300) {
            throw new CliException("Wiki.js bootstrap failed at " + method + " " + uri
                    + " (HTTP " + resp.statusCode() + "): " + resp.body());
        }
        String newCookie = resp.headers().allValues("set-cookie").stream()
                .map(v -> v.split(";")[0])
                .reduce((a, b) -> a + "; " + b)
                .orElse(cookie);
        JsonNode json = resp.body() == null || resp.body().isBlank()
                ? JSON.createObjectNode()
                : JSON.readTree(resp.body());
        return new ApiResp(json, newCookie);
    }

    static CommandResult exec(List<String> command, Path workingDir) throws IOException, InterruptedException {
        boolean isInfo = command.size() >= 2 && "docker".equals(command.get(0)) && "info".equals(command.get(1));
        return exec(command, workingDir, isInfo ? Duration.ofSeconds(5) : Duration.ofSeconds(120));
    }

    static CommandResult exec(List<String> command, Path workingDir, Duration timeout)
            throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command)
                .directory(workingDir.toFile())
                .redirectErrorStream(true);
        Process process = pb.start();
        boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            return new CommandResult(124, "Timed out after " + timeout.toSeconds() + "s");
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new CommandResult(process.exitValue(), output);
    }

    @Command(name = "status", mixinStandardHelpOptions = true, description = "Show status of the local Wiki.js instance.")
    static final class Status implements Callable<Integer> {
        private final InstallCommand parent;

        Status() {
            this.parent = null;
        }

        @picocli.CommandLine.ParentCommand
        private InstallCommand owner;

        @Override
        public Integer call() throws Exception {
            InstallCommand cmd = owner != null ? owner : parent;
            Path targetDir = cmd.dir != null ? cmd.dir.toAbsolutePath().normalize() : LocalWorkspace.localDir();
            LocalWorkspace.InstanceInfo info = LocalWorkspace.readInstance(targetDir);
            if (info == null) {
                cmd.out.println("No local Wiki.js instance found in " + targetDir + ". Run \"wikijs install\".");
                return 1;
            }
            cmd.out.println("Local Wiki.js: " + info.url());
            cmd.out.println("  Image:       " + info.image());
            cmd.out.println("  Compose:     " + info.composeFile());
            cmd.out.println("  Credentials: " + info.credentialsFile());
            CommandResult ps = cmd.runner.run(List.of("docker", "compose", "-p", PROJECT_NAME,
                    "-f", info.composeFile(), "ps"), targetDir);
            if (!ps.output().isBlank()) {
                cmd.out.println();
                cmd.out.println(ps.output().strip());
            }
            return ps.exitCode();
        }
    }

    @Command(name = "start", mixinStandardHelpOptions = true, description = "Start the local Wiki.js instance.")
    static final class Start implements Callable<Integer> {
        @picocli.CommandLine.ParentCommand
        private InstallCommand owner;

        @Override
        public Integer call() throws Exception {
            Path targetDir = owner.dir != null ? owner.dir.toAbsolutePath().normalize() : LocalWorkspace.localDir();
            Path compose = targetDir.resolve("docker-compose.yml");
            if (!Files.isRegularFile(compose)) {
                throw new CliException("No compose file at " + compose + ". Run \"wikijs install\" first.");
            }
            CommandResult res = owner.runner.run(List.of("docker", "compose", "-p", PROJECT_NAME,
                    "-f", compose.toString(), "start"), targetDir);
            owner.out.println(res.output().strip());
            return res.exitCode();
        }
    }

    @Command(name = "stop", mixinStandardHelpOptions = true, description = "Stop the local Wiki.js instance.")
    static final class Stop implements Callable<Integer> {
        @picocli.CommandLine.ParentCommand
        private InstallCommand owner;

        @Override
        public Integer call() throws Exception {
            Path targetDir = owner.dir != null ? owner.dir.toAbsolutePath().normalize() : LocalWorkspace.localDir();
            Path compose = targetDir.resolve("docker-compose.yml");
            if (!Files.isRegularFile(compose)) {
                throw new CliException("No compose file at " + compose + ". Run \"wikijs install\" first.");
            }
            CommandResult res = owner.runner.run(List.of("docker", "compose", "-p", PROJECT_NAME,
                    "-f", compose.toString(), "stop"), targetDir);
            owner.out.println(res.output().strip());
            return res.exitCode();
        }
    }
}
