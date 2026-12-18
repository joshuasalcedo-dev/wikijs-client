package io.joshuasalcedo.wikijs.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class TextFiles {

    private TextFiles() {
    }

    /** Replaces the file in one step, so that a failure cannot leave half of it. */
    static void write(Path file, String text) throws IOException {
        Path target = Files.exists(file) ? file.toRealPath() : file.toAbsolutePath(); // Keeps a symbolic link.
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), ".wikijs", ".tmp");
        try {
            Files.writeString(temporary, text);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
