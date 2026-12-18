package io.joshuasalcedo.wikijs.client;

import java.nio.file.Path;
import java.util.Objects;

/** A raw file body, held in memory or streamed from disk. */
public final class Upload {

    final String contentType;
    final byte[] bytes;
    final Path file;

    private Upload(String contentType, byte[] bytes, Path file) {
        this.contentType = Objects.requireNonNull(contentType, "contentType");
        this.bytes = bytes;
        this.file = file;
    }

    public static Upload of(byte[] bytes, String contentType) {
        return new Upload(contentType, Objects.requireNonNull(bytes, "bytes"), null);
    }

    public static Upload of(Path file, String contentType) {
        return new Upload(contentType, null, Objects.requireNonNull(file, "file"));
    }
}
