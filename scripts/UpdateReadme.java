import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes the dependencies in README.md from the poms, so that their versions are never out of date. It fills every
 * block between {@code <!-- dependency: artifactId [scope] -->} and {@code <!-- /dependency -->}. Needs only a JDK;
 * run it from the project root after changing the version:
 *
 *   java scripts/UpdateReadme.java
 */
class UpdateReadme {

    private static final Path README = Path.of("README.md");
    private static final Pattern BLOCK = Pattern.compile(
            "(<!-- dependency: ([\\w-]+)(?: (\\w+))? -->\\n).*?(<!-- /dependency -->)", Pattern.DOTALL);

    static void main(String[] args) throws Exception {
        String parent = Files.readString(Path.of("pom.xml"));
        String groupId = find(parent, "<groupId>([^<]+)</groupId>");
        String version = find(parent, "<version>([^<]+)</version>");

        String readme = Files.readString(README).replace("\r\n", "\n");
        Matcher blocks = BLOCK.matcher(readme);
        StringBuilder result = new StringBuilder();
        int count = 0;
        while (blocks.find()) {
            String artifactId = blocks.group(2);
            if (!Files.exists(Path.of(artifactId, "pom.xml"))) {
                throw new IllegalStateException("README.md names a module that does not exist: " + artifactId);
            }
            String scope = blocks.group(3) == null ? "" : "    <scope>" + blocks.group(3) + "</scope>\n";
            blocks.appendReplacement(result, Matcher.quoteReplacement(blocks.group(1) + """
                    ```xml
                    <dependency>
                        <groupId>%s</groupId>
                        <artifactId>%s</artifactId>
                        <version>%s</version>
                    %s</dependency>
                    ```
                    """.formatted(groupId, artifactId, version, scope) + blocks.group(4)));
            count++;
        }
        blocks.appendTail(result);
        if (count == 0) {
            throw new IllegalStateException("README.md has no dependency blocks");
        }
        Files.writeString(README, result);
        System.out.println("Wrote " + count + " dependencies with version " + version);
    }

    /** The first match, which in the parent pom is the project itself. */
    private static String find(String text, String pattern) {
        Matcher matcher = Pattern.compile(pattern).matcher(text);
        if (!matcher.find()) {
            throw new IllegalStateException("pom.xml has no " + pattern);
        }
        return matcher.group(1);
    }
}
