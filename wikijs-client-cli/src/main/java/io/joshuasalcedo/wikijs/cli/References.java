package io.joshuasalcedo.wikijs.cli;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The links and images in a Markdown page: files in its folder here, addresses in the wiki there. */
final class References {

    /** Code comes first, because what looks like a link in it is none. */
    private static final Pattern REFERENCE = Pattern.compile("(?ms)"
            + "^ {0,3}(?<fence>`{3,}|~{3,}).*?(?:^ {0,3}\\k<fence>|\\z)"
            + "|(?<!`)(?<ticks>`+)(?!`)[^\\n]+?(?<!`)\\k<ticks>(?!`)"
            + "|(?<=\\]\\()(?<s1>\\s*<)(?<angle>[^>\\n]+)(?=>)"
            + "|(?<=\\]\\()(?<s2>\\s*)(?<inline>(?:\\([^()\\n]*\\)|[^\\s()<>])+)"
            + "|^(?<s3> {0,3}\\[[^\\]\\n]+\\]:[ \\t]*<?)(?<definition>[^\\s>]+)"
            + "|(?<s4><[a-zA-Z][^<>]*?\\s(?:src|href)\\s*=\\s*[\"'])(?<attribute>[^\"'\\n]+)");
    private static final String[][] GROUPS = {{"s1", "angle"}, {"s2", "inline"}, {"s3", "definition"},
            {"s4", "attribute"}};

    private References() {
    }

    /**
     * @param address the address in the wiki of a file in the folder, or null to leave the reference
     * @param broken  gets references to files that do not exist
     */
    static String toWiki(String text, Path page, Path folder, Function<Path, String> address, Consumer<String> broken) {
        return replace(text, reference -> {
            if (reference.matches("(?i)[a-z][a-z0-9+.-]+:.*|//.*|#.*|\\?.*|/_files/.*")
                    && !reference.matches("(?i)file:.*")) {
                return reference; // A website, or a place on the same page.
            }
            Path target = find(reference, page, folder);
            if (target == null) {
                if (reference.matches("(?i)file:.*|[a-z]:[/\\\\].*") || reference.contains("[files]")) {
                    broken.accept(reference);
                }
                return reference;
            }
            String found = address.apply(target);
            int anchor = reference.indexOf('#');
            return found == null ? reference : found + (anchor < 0 ? "" : reference.substring(anchor));
        });
    }

    /** The other way around, for files. Links to pages stay, because the wiki has them like this. */
    static String toFolder(String text, Path page, Map<String, Path> files) {
        return replace(text, reference -> {
            int end = reference.indexOf('#');
            Path file = files.get(end < 0 ? reference : reference.substring(0, end));
            return file == null ? reference : encode(page.getParent().relativize(file).toString().replace('\\', '/'))
                    + (end < 0 ? "" : reference.substring(end));
        });
    }

    static String replace(String text, UnaryOperator<String> change) {
        return REFERENCE.matcher(text).replaceAll(found -> {
            for (String[] group : GROUPS) {
                if (found.group(group[1]) != null) {
                    return Matcher.quoteReplacement(found.group(group[0]) + change.apply(found.group(group[1])));
                }
            }
            return Matcher.quoteReplacement(found.group());
        });
    }

    /** What would end the address in Markdown. */
    static String encode(String path) {
        return path.replace("%", "%25").replace(" ", "%20").replace("(", "%28").replace(")", "%29").replace("#", "%23")
                .replace("?", "%3F");
    }

    /** Null if it is not in the folder of the site. */
    private static Path find(String reference, Path page, Path folder) {
        String name = reference.replaceAll("[?#].*$", "").replace('\\', '/');
        if (name.matches("(?i)file:.*")) {
            name = name.replaceFirst("(?i)^file:/*", "");
            name = name.matches("(?i)[a-z]:/.*") ? name : "/" + name;
        }
        Path found = existing(name, page, folder);
        return found != null || !name.contains("%") ? found : existing(decode(name), page, folder);
    }

    private static String decode(String name) {
        try {
            return URLDecoder.decode(name.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return name;
        }
    }

    private static Path existing(String name, Path page, Path folder) {
        int files = name.indexOf("[files]/");
        Path found = in(folder, page.getParent(), name);
        if (found == null) {
            found = in(folder, folder, name);
        }
        // Also if the folder was somewhere else when the page was written.
        return found != null || files < 0 ? found : in(folder, folder, name.substring(files));
    }

    private static Path in(Path folder, Path from, String name) {
        try {
            Path path = from.resolve(name).normalize();
            if (Files.isDirectory(path)) {
                path = path.resolve("index.md");
            }
            // Not through a symbolic link to something outside either, as it would be published.
            return path.startsWith(folder) && Files.isRegularFile(path)
                    && path.toRealPath().startsWith(folder.toRealPath()) ? path : null;
        } catch (InvalidPathException | IOException e) {
            return null;
        }
    }

    /** Whether the catalog means this file. It has paths from the top of the folder, and full ones. */
    static boolean isSame(String listed, Path file, Path folder) {
        return !listed.isEmpty() && file.equals(existing(listed.replace('\\', '/'), folder.resolve("x"), folder));
    }
}
