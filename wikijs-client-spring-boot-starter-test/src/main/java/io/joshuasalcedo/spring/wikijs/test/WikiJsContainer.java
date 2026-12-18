package io.joshuasalcedo.spring.wikijs.test;

import io.joshuasalcedo.wikijs.test.TestWiki;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.Map;

/** A throwaway Wiki.js with a database of its own. */
public class WikiJsContainer extends GenericContainer<WikiJsContainer> {

    /** The version of Wiki.js this version of the client is made for. */
    public static final String DEFAULT_IMAGE = "requarks/wiki:3.10.1";

    private static final int PORT = 3000;
    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = "Throwaway-Passw0rd";

    private final Network network = Network.newNetwork();
    private final GenericContainer<?> database = new GenericContainer<>(DockerImageName.parse("postgres:17-alpine"))
            .withNetwork(network)
            .withNetworkAliases("database")
            .withTmpFs(Map.of("/var/lib/postgresql/data", "rw"))
            .withEnv(Map.of("POSTGRES_USER", "wiki", "POSTGRES_PASSWORD", "wiki", "POSTGRES_DB", "wiki"))
            // The server restarts once while it sets itself up.
            .waitingFor(Wait.forLogMessage(".*database system is ready to accept connections.*", 2));
    private TestWiki wiki;

    public WikiJsContainer() {
        this(DEFAULT_IMAGE);
    }

    public WikiJsContainer(String image) {
        super(DockerImageName.parse(image));
        withNetwork(network);
        dependsOn(database);
        withExposedPorts(PORT);
        withEnv(Map.of("DB_HOST", "database", "DB_USER", "wiki", "DB_PASS", "wiki", "DB_NAME", "wiki",
                "ADMIN_EMAIL", EMAIL, "ADMIN_PASS", PASSWORD));
        waitingFor(Wait.forHttp("/_api/sites/current").forStatusCode(200)
                .withStartupTimeout(Duration.ofMinutes(2)));
    }

    /** The running wiki, with its address and tokens. */
    public synchronized TestWiki wiki() {
        if (wiki == null) {
            wiki = TestWiki.prepare("http://" + getHost() + ":" + getMappedPort(PORT), EMAIL, PASSWORD);
        }
        return wiki;
    }

    @Override
    public void stop() {
        super.stop();
        database.stop();
        network.close();
    }
}
