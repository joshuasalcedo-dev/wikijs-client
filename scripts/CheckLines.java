import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Fails if a line of Java is longer than 120 characters. Leaves out the generated API classes, and text blocks, whose
 * lines are text for somebody. Needs only a JDK; run it from the project root:
 *
 *   java scripts/CheckLines.java
 */
public class CheckLines {

    private static final int MOST = 120;

    static void main() throws IOException {
        List<String> found = new ArrayList<>();
        try (var files = Files.walk(Path.of(""))) {
            for (Path file : files.filter(CheckLines::isOurs).sorted().toList()) {
                boolean text = false;
                int number = 0;
                for (String line : Files.readAllLines(file)) {
                    number++;
                    boolean wasText = text;
                    for (int at = line.indexOf("\"\"\""); at >= 0; at = line.indexOf("\"\"\"", at + 3)) {
                        text = !text;
                    }
                    int length = line.codePointCount(0, line.length());
                    if (!wasText && length > MOST && !line.strip().startsWith("import ")) {
                        found.add(file + ":" + number + ": " + length + " characters");
                    }
                }
            }
        }
        if (!found.isEmpty()) {
            found.forEach(System.err::println);
            System.err.println(found.size() + " lines have more than " + MOST + " characters. Break them.");
            System.exit(1);
        }
        System.out.println("No line has more than " + MOST + " characters.");
    }

    private static boolean isOurs(Path file) {
        String name = file.toString().replace('\\', '/');
        return name.endsWith(".java") && !name.matches("(.*/)?(target|\\.git|Home)/.*")
                && !name.contains("src/main/java/io/joshuasalcedo/wikijs/api/");
    }
}
