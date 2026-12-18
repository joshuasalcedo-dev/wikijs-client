package io.joshuasalcedo.wikijs.cli;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * What "wikijs auth" saves. The token and the key are only for this host.
 *
 * @param apiKey for the administration, where Wiki.js refuses personal access tokens; may be null
 */
record Credentials(String host, String token, String apiKey) {

    Credentials(String host, String token) {
        this(host, token, null);
    }

    @Override
    public String toString() {
        return "Credentials[host=" + host + "]";
    }

    /** The file they are in. */
    record Store(Path file) {

        static Store inHome() {
            return new Store(Path.of(System.getProperty("user.home"), ".wikijs", "credentials.json"));
        }

        /** Null if there are none. */
        Credentials read() {
            if (!Files.exists(file)) {
                return null;
            }
            try {
                Credentials credentials = new JsonMapper().readValue(Files.readString(file), Credentials.class);
                if (credentials != null && credentials.host != null && credentials.token != null) {
                    return credentials;
                }
            } catch (IOException | JacksonException e) {
                // Without its text, which may have the token in it.
            }
            throw new CliException("Cannot read " + file + ". Delete it and run \"wikijs auth\" again");
        }

        void write(Credentials credentials) throws IOException {
            // Only the user can read it: a temporary file is made that way on Linux and macOS, and on Windows
            // the home directory is.
            TextFiles.write(file, new JsonMapper().writeValueAsString(credentials) + "\n");
        }
    }
}
