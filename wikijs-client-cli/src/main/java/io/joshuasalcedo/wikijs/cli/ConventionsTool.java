package io.joshuasalcedo.wikijs.cli;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

/**
 * A tool for AI that checks the fixed rules of a project, which are in its conventions.yml. The file can only describe
 * what to look for, and not run anything, so it is safe to check a project of somebody else.
 */
final class ConventionsTool {

    static final String NAME = "conventions_check";
    static final String FILE = "conventions.yml";
    private static final JsonMapper JSON = new JsonMapper();
    private static final YAMLMapper YAML = YAMLMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
    private static final int MOST = 100;

    private ConventionsTool() {
    }

    private record Conventions(List<String> philosophy, List<Rule> rules) {
    }

    /** With at least one of the last four. */
    private record Rule(String rule, String why, String files, List<String> except, String forbid, String require,
                        Integer mostLines, Integer mostCharacters) {

        private boolean applies(Path file) {
            return matches(files, file) && (except == null || except.stream().noneMatch(each -> matches(each, file)));
        }

        private static boolean matches(String glob, Path file) {
            PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + glob);
            // For Java, "**/*.java" would leave out the files at the top.
            return matcher.matches(file) || glob.startsWith("**/") && matches(glob.substring(3), file);
        }
    }

    static JsonNode tool() {
        try (InputStream in = ConventionsTool.class.getResourceAsStream("conventions-tool.json")) {
            return JSON.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static ObjectNode call(JsonNode arguments) {
        try {
            return AiCommands.result(JSON.writeValueAsString(check(Path.of(arguments.path("directory").asString("")),
                    arguments.path("all").asBoolean(false))), false);
        } catch (CliException e) {
            return AiCommands.result(e.getMessage(), true);
        } catch (IOException e) {
            return AiCommands.result("Could not read the project: " + e.getMessage(), true);
        }
    }

    private static ObjectNode check(Path project, boolean all) throws IOException {
        if (!project.isAbsolute() || !Files.isRegularFile(project.resolve(FILE))) {
            throw new CliException("There is no " + FILE + " in \"" + project
                    + "\". Give the whole path of the project."
                    + " Without that file, there are no fixed rules to check.");
        }
        Conventions conventions = read(project.resolve(FILE));
        ObjectNode result = JSON.createObjectNode();
        ArrayNode philosophy = result.putArray("philosophy");
        if (conventions.philosophy() != null) {
            conventions.philosophy().forEach(philosophy::add);
        }
        ArrayNode broken = result.putArray("broken");
        int files = 0;
        int more = 0;
        for (Path file : files(project, all)) {
            List<Rule> rules = conventions.rules().stream().filter(rule -> rule.applies(file)).toList();
            if (rules.isEmpty() || !Files.isRegularFile(project.resolve(file))) {
                continue;
            }
            files++;
            String text = new String(Files.readAllBytes(project.resolve(file)), StandardCharsets.UTF_8);
            for (Rule rule : rules) {
                for (Found found : find(rule, text)) {
                    if (broken.size() == MOST) {
                        more++;
                        continue;
                    }
                    ObjectNode entry = broken.addObject().put("rule", rule.rule());
                    if (rule.why() != null) {
                        entry.put("why", rule.why());
                    }
                    entry.put("file", file.toString().replace('\\', '/')).put("line", found.line())
                            .put("found", found.what());
                }
            }
        }
        result.put("more", more).put("files", files).put("rules", conventions.rules().size());
        result.put("checked", all ? "the whole project" : "only files with uncommitted changes");
        return result;
    }

    private static Conventions read(Path file) throws IOException {
        Conventions conventions;
        try {
            conventions = YAML.readValue(Files.readString(file), Conventions.class);
        } catch (JacksonException e) {
            throw new CliException(FILE + ": " + e.getOriginalMessage());
        }
        if (conventions == null || conventions.rules() == null || conventions.rules().isEmpty()) {
            throw new CliException(FILE + " has no rules");
        }
        for (Rule rule : conventions.rules()) {
            if (rule.rule() == null || rule.files() == null || rule.forbid() == null && rule.require() == null
                    && rule.mostLines() == null && rule.mostCharacters() == null) {
                throw new CliException(FILE + ": each rule needs rule, files, and one of forbid, require, mostLines and"
                        + " mostCharacters. Not so: " + rule.rule());
            }
            try {
                Pattern.compile(rule.forbid() == null ? "" : rule.forbid());
                Pattern.compile(rule.require() == null ? "" : rule.require());
                rule.applies(Path.of("a"));
            } catch (PatternSyntaxException e) {
                throw new CliException(FILE + ": \"" + rule.rule() + "\": " + e.getMessage());
            }
        }
        return conventions;
    }

    private record Found(int line, String what) {
    }

    private static List<Found> find(Rule rule, String text) {
        List<Found> found = new ArrayList<>();
        List<String> lines = text.lines().toList();
        Pattern forbidden = rule.forbid() == null ? null : Pattern.compile(rule.forbid());
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int length = line.codePointCount(0, line.length());
            if (forbidden != null && forbidden.matcher(line).find()) {
                found.add(new Found(i + 1, line.strip().substring(0, Math.min(160, line.strip().length()))));
            }
            if (rule.mostCharacters() != null && length > rule.mostCharacters()) {
                found.add(new Found(i + 1, length + " characters"));
            }
        }
        if (rule.mostLines() != null && lines.size() > rule.mostLines()) {
            found.add(new Found(1, lines.size() + " lines"));
        }
        if (rule.require() != null && !Pattern.compile(rule.require(), Pattern.MULTILINE).matcher(text).find()) {
            found.add(new Found(1, "Missing: " + rule.require()));
        }
        return found;
    }

    /** Git knows best what belongs to the project, and leaves out what is ignored, such as .env. */
    private static List<Path> files(Path project, boolean all) throws IOException {
        Stream<String> names = all ? git(project, "ls-files", "-z", "--others", "--exclude-standard", "--cached")
                : Stream.concat(git(project, "ls-files", "-z", "--others", "--exclude-standard", "--modified"),
                        git(project, "diff", "--cached", "--name-only", "--relative", "-z"));
        return names.distinct().sorted().map(Path::of).toList();
    }

    private static Stream<String> git(Path project, String... arguments) throws IOException {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(arguments));
        Process git;
        try {
            git = new ProcessBuilder(command).directory(project.toFile())
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException e) {
            throw new CliException("This needs Git");
        }
        String names = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            if (git.waitFor() != 0) {
                throw new CliException(project + " is not a Git repository");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CliException("Interrupted");
        }
        return Pattern.compile("\0").splitAsStream(names).filter(name -> !name.isEmpty());
    }
}
