import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.spi.ToolProvider;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Packs the command line client with its own Java, for the system this runs on: wikijs.exe on Windows. Run it in the
 * root of the project after {@code mvn package}. The result is in wikijs-client-cli/target/dist.
 */
final class PackageCli {

    private static final Path TARGET = Path.of("wikijs-client-cli/target");
    /** Only what the client needs, which makes the result much smaller than a whole Java. */
    private static final String MODULES = "java.base,java.compiler,java.desktop,java.logging,java.management,"
            + "java.naming,java.net.http,java.security.jgss,java.sql,jdk.unsupported,jdk.zipfs";

    static void main(String[] args) throws Exception {
        Matcher version = Pattern.compile("<version>(([0-9]+\\.[0-9]+\\.[0-9]+)[^<]*)</version>")
                .matcher(Files.readString(Path.of("pom.xml")));
        if (!version.find()) {
            throw new IllegalStateException("pom.xml has no version");
        }
        String jar = "wikijs-client-cli-" + version.group(1) + "-all.jar";
        if (!Files.exists(TARGET.resolve(jar))) {
            throw new IllegalStateException("Run mvn package first: there is no " + TARGET.resolve(jar));
        }
        Path dist = TARGET.resolve("dist");
        if (Files.exists(dist)) {
            try (var files = Files.walk(dist)) {
                for (Path file : files.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    file.toFile().setWritable(true);
                    Files.delete(file);
                }
            }
        }
        Path input = Files.createDirectories(dist.resolve("input"));
        Files.copy(TARGET.resolve(jar), input.resolve(jar));

        String system = System.getProperty("os.name").toLowerCase();
        boolean windows = system.contains("win") && !system.contains("darwin");
        List<String> arguments = new java.util.ArrayList<>(List.of("--type", "app-image", "--name", "wikijs",
                "--input", input.toString(), "--main-jar", jar, "--dest", dist.toString(),
                "--app-version", version.group(2), "--add-modules", MODULES,
                "--jlink-options", "--strip-debug --no-header-files --no-man-pages --compress zip-6",
                "--java-options", "--enable-native-access=ALL-UNNAMED",
                // Protobuf, for the rules in "wikijs schema check", would print a warning.
                "--java-options", "--sun-misc-unsafe-memory-access=allow"));
        if (windows) {
            arguments.add("--win-console");
        }
        int status = ToolProvider.findFirst("jpackage").orElseThrow()
                .run(System.out, System.err, arguments.toArray(String[]::new));
        if (status != 0) {
            throw new IllegalStateException("jpackage failed");
        }
        // The window of "wikijs view". Build it first with: cargo build --release
        Path view = Path.of("wikijs-view/target/release", windows ? "wikijs-view.exe" : "wikijs-view");
        if (Files.exists(view)) {
            Path programs = dist.resolve(windows ? "wikijs" : system.contains("mac") ? "wikijs.app/Contents/MacOS"
                    : "wikijs/bin");
            Files.copy(view, programs.resolve(view.getFileName()), java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
        } else {
            System.out.println("Without \"wikijs view\": there is no " + view);
        }
        if (windows) {
            // jpackage makes files read-only, and "mvn clean" cannot delete those on Windows.
            try (var files = Files.walk(dist)) {
                files.forEach(file -> file.toFile().setWritable(true));
            }
        }

        // The names have no version, so that the links in the README always lead to the latest release.
        String processor = System.getProperty("os.arch").equals("aarch64") ? "arm64" : "x64";
        Path result;
        if (windows) {
            result = dist.resolve("wikijs-windows-" + processor + ".zip");
            zip(dist.resolve("wikijs"), result);
        } else {
            boolean mac = system.contains("mac");
            result = dist.resolve("wikijs-" + (mac ? "macos-" : "linux-") + processor + ".tar.gz");
            // Unlike a zip made by Java, keeps the files executable.
            int tar = new ProcessBuilder("tar", "-czf", result.toString(), "-C", dist.toString(),
                    mac ? "wikijs.app" : "wikijs").inheritIO().start().waitFor();
            if (tar != 0) {
                throw new IllegalStateException("tar failed");
            }
        }
        System.out.println("Wrote " + result + " (" + Files.size(result) / 1_000_000 + " MB)");
    }

    private static void zip(Path directory, Path result) throws IOException {
        try (OutputStream file = Files.newOutputStream(result); ZipOutputStream zip = new ZipOutputStream(file);
             var files = Files.walk(directory)) {
            for (Path source : files.filter(Files::isRegularFile).toList()) {
                zip.putNextEntry(new ZipEntry(directory.getParent().relativize(source).toString().replace('\\', '/')));
                Files.copy(source, zip);
                zip.closeEntry();
            }
        }
    }
}
