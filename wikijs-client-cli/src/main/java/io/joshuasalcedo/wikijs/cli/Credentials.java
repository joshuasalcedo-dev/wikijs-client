package io.joshuasalcedo.wikijs.cli;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * What "wikijs auth" saves. The token and the key are only for this host.
 *
 * @param apiKey for the administration, where Wiki.js refuses personal access tokens; may be null
 * @param assistants the tokens of the accounts that AI tools have, by the name of the tool
 */
record Credentials(String host, String token, String apiKey, Map<String, String> assistants) {

    Credentials {
        assistants = assistants == null ? Map.of() : Map.copyOf(assistants);
    }

    Credentials(String host, String token, String apiKey) {
        this(host, token, apiKey, null);
    }

    Credentials(String host, String token) {
        this(host, token, null);
    }

    Credentials withAssistant(String tool, String assistantToken) {
        Map<String, String> changed = new TreeMap<>(assistants);
        changed.put(tool, assistantToken);
        return new Credentials(host, token, apiKey, changed);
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
