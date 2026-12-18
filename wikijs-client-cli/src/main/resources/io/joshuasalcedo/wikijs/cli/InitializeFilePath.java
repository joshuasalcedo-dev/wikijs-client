//DEPS tools.jackson.core:jackson-databind:3.3.1

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

class InitializeFilePath {

    static void main() throws IOException, InterruptedException {
        Process process = new ProcessBuilder("git", "rev-parse", "--show-toplevel")
                .redirectErrorStream(true)
                .start();

        String rootDirectory = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (process.waitFor() != 0) {
            throw new IllegalStateException("Git command failed: " + rootDirectory);
        }

        ObjectMapper mapper = new ObjectMapper();
        Path baseDir = Path.of(rootDirectory, "[files]");
        Path catalogPath = baseDir.resolve("catalog.json");

        ArrayNode catalog = (Files.exists(catalogPath) && Files.size(catalogPath) > 0)
                ? (ArrayNode) mapper.readTree(catalogPath)
                : mapper.createArrayNode();

        List<Path> allFiles;
        try (Stream<Path> walk = Files.walk(baseDir)) {
            allFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> !p.equals(catalogPath))
                    .toList();
        }

        for (Path file : allFiles) {
            String fileName = file.getFileName().toString();
            String currentAbsolutePath = file.toAbsolutePath().normalize().toString();

            // Find existing entry by "name"
            ObjectNode entry = null;
            for (JsonNode node : catalog) {
                if (node.isObject() && fileName.equals(node.path("name").asText())) {
                    entry = (ObjectNode) node;
                    break;
                }
            }

            if (entry == null) {
                entry = catalog.addObject();
                entry.put("name", fileName);
            }

            // Always refresh "path" to the current absolute file path
            entry.put("path", currentAbsolutePath);

            // Add "url": "" only if "url" is missing (keeps existing values intact)
            if (!entry.has("url")) {
                entry.put("url", "");
            }

            System.out.println(fileName + " -> " + currentAbsolutePath);
        }

        mapper.writerWithDefaultPrettyPrinter().writeValue(catalogPath, catalog);
    }
}
