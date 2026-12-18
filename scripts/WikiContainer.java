import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * A throwaway Wiki.js with an empty database. Its containers share one network namespace without outside access, so
 * it cannot reach anything. Requests to {@link #url} go into the container through {@code docker exec}.
 */
final class WikiContainer implements AutoCloseable {

    static final String ADMIN_EMAIL = "admin@example.com";
    static final String ADMIN_PASSWORD = "Throwaway-Passw0rd";

    /** Runs in the container and connects its standard input and output to Wiki.js. */
    private static final String PIPE = "const s = require('net').connect(3000, '127.0.0.1');"
            + "process.stdin.pipe(s); s.pipe(process.stdout);"
            + "s.on('error', () => {}); s.on('close', () => process.stdin.destroy());";

    private final String database = "wikijs-script-db-" + ProcessHandle.current().pid();
    private final String wiki = "wikijs-script-" + ProcessHandle.current().pid();
    private final Thread cleanup = new Thread(this::removeContainers);
    private final ServerSocket server;
    private String spec;

    private WikiContainer() throws IOException {
        server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    }

    static WikiContainer start(String version) throws Exception {
        WikiContainer container = new WikiContainer();
        Runtime.getRuntime().addShutdownHook(container.cleanup); // Also when interrupted with Ctrl+C.
        try {
            container.run(version);
            return container;
        } catch (Exception e) {
            container.close();
            throw e;
        }
    }

    private void run(String version) throws Exception {
        docker(900, "pull", "-q", "postgres:17-alpine");
        docker(900, "pull", "-q", "requarks/wiki:" + version);
        docker(60, "run", "-d", "--name", database, "--network", "none", "--tmpfs", "/var/lib/postgresql/data",
                "-e", "POSTGRES_USER=wiki", "-e", "POSTGRES_PASSWORD=wiki", "-e", "POSTGRES_DB=wiki",
                "postgres:17-alpine");
        await("the database", () -> docker(10, "exec", database, "pg_isready", "-h", "127.0.0.1", "-U", "wiki"));
        docker(60, "run", "-d", "--name", wiki, "--network", "container:" + database,
                "-e", "DB_HOST=127.0.0.1", "-e", "DB_USER=wiki", "-e", "DB_PASS=wiki", "-e", "DB_NAME=wiki",
                "-e", "ADMIN_EMAIL=" + ADMIN_EMAIL, "-e", "ADMIN_PASS=" + ADMIN_PASSWORD,
                "requarks/wiki:" + version);
        Thread.ofVirtual().start(this::accept);
        spec = await("Wiki.js", this::fetchSpec);
        if (Json.parse(spec).path("paths").isEmpty()) {
            throw new IllegalStateException("Wiki.js " + version + " returned a spec without paths");
        }
    }

    /** Address of Wiki.js, without a slash at the end. */
    String url() {
        return "http://" + server.getInetAddress().getHostAddress() + ":" + server.getLocalPort();
    }

    /** The OpenAPI spec. */
    String spec() {
        return spec;
    }

    /** The source code of the Wiki.js backend, as one text. */
    String source() throws Exception {
        return docker(60, "exec", wiki, "find", "/wiki/backend", "-name", "node_modules", "-prune",
                "-o", "-name", "*.ts", "-exec", "cat", "{}", "+");
    }

    private String fetchSpec() throws Exception {
        try (HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(url() + "/_api/json"))
                    .timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("HTTP " + response.statusCode());
            }
            return response.body();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- Connections ----

    private void accept() {
        while (!server.isClosed()) {
            try {
                Socket socket = server.accept();
                Thread.ofVirtual().start(() -> connect(socket));
            } catch (IOException e) {
                return; // Closed.
            }
        }
    }

    private void connect(Socket socket) {
        Process process = null;
        try (socket) {
            process = new ProcessBuilder("docker", "exec", "-i", wiki, "node", "-e", PIPE)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            OutputStream toWiki = process.getOutputStream();
            Thread.ofPlatform().daemon().start(() -> {
                try (toWiki) {
                    copy(socket.getInputStream(), toWiki);
                } catch (IOException e) {
                    // Either side closed the connection.
                }
            });
            copy(process.getInputStream(), socket.getOutputStream());
        } catch (IOException e) {
            // Either side closed the connection.
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    /** Like transferTo, but flushes, because the streams of a process are buffered. */
    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[16384];
        for (int count; (count = in.read(buffer)) >= 0; ) {
            out.write(buffer, 0, count);
            out.flush();
        }
    }

    // ---- Docker ----

    @Override
    public void close() throws IOException {
        server.close();
        removeContainers();
        try {
            Runtime.getRuntime().removeShutdownHook(cleanup);
        } catch (IllegalStateException e) {
            // Already shutting down.
        }
    }

    private void removeContainers() {
        for (String name : List.of(wiki, database)) {
            try {
                docker(60, "rm", "-f", "-v", name);
            } catch (Exception e) {
                System.err.println("Could not remove container " + name + ": " + e.getMessage());
            }
        }
    }

    private interface Attempt {
        String run() throws Exception;
    }

    private static String await(String what, Attempt attempt) throws Exception {
        System.out.println("Waiting for " + what);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
        while (true) {
            try {
                return attempt.run();
            } catch (IllegalStateException e) {
                if (System.nanoTime() > deadline) {
                    throw new IllegalStateException("Gave up waiting for " + what, e);
                }
                Thread.sleep(1000);
            }
        }
    }

    private static String docker(int timeoutSeconds, String... arguments) throws Exception {
        List<String> command = new ArrayList<>(List.of("docker"));
        command.addAll(List.of(arguments));
        // A file instead of a pipe, so that a large answer cannot block the process.
        Path output = Files.createTempFile("docker", ".out");
        Path errors = Files.createTempFile("docker", ".err");
        try {
            Process process = new ProcessBuilder(command)
                    .redirectOutput(output.toFile()).redirectError(errors.toFile()).start();
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly().waitFor();
                throw new IllegalStateException("docker " + arguments[0] + " did not finish in "
                        + timeoutSeconds + " seconds");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("docker " + arguments[0] + ": " + Files.readString(errors).strip());
            }
            return Files.readString(output);
        } finally {
            Files.deleteIfExists(output);
            Files.deleteIfExists(errors);
        }
    }
}
