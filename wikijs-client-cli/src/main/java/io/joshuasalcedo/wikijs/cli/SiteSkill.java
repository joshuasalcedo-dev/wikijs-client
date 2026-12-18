package io.joshuasalcedo.wikijs.cli;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Makes a skill of the folder of a site: what it is about, how to behave there, and which pages it has. */
record SiteSkill(String name, String text) {

    /** For the AI tools that work in the folder, and for the skill. Never a page. */
    static final String INSTRUCTIONS = "AGENTS.md";
    private static final int PAGES = 300;

    static SiteSkill of(Path folder) throws IOException {
        JsonNode settings = SiteSync.toml(folder.resolve(SiteSync.SETTINGS));
        JsonNode pages = SiteSync.object(folder.resolve(SiteSync.SITEMAP)).path("pages");
        if (pages.isEmpty()) {
            throw new CliException(folder + " has no pages that are synced. Run \"wikijs site sync\" first");
        }
        String hostname = settings.path("hostname").asString("");
        String title = settings.path("title").asString(hostname).replaceAll("\\s+", " ").strip();
        String name = hostname.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        name = name.substring(0, Math.min(name.length(), 64)).replaceAll("-+$", "");

        List<String> list = new ArrayList<>();
        List<String> topics = new ArrayList<>();
        pages.properties().forEach(page -> {
            String pageTitle = page.getValue().path("title").asString(page.getKey()).replaceAll("\\s+", " ").strip();
            list.add("- [" + pageTitle.replace("[", "\\[").replace("]", "\\]") + "](https://" + hostname
                    + page.getValue().path("url").asString("/" + page.getKey()) + ")");
            if (!page.getKey().contains("/") && !page.getKey().equals("home")) {
                topics.add(pageTitle);
            }
        });
        String description = "What the wiki \"" + title + "\" at " + hostname
                + " documents. Use when the user asks about "
                + title + (topics.isEmpty() ? "" : ", or about " + String.join(", ", topics)) + ".";
        if (description.length() > 1000) {
            description = description.substring(0, 1000).replaceAll("[^,]*$", "") + " and more.";
        }
        Path file = folder.resolve(INSTRUCTIONS);
        // Without its own heading, as the skill has one.
        String instructions = Files.exists(file)
                ? Files.readString(file).replace("\r\n", "\n").replaceFirst("\\A\\uFEFF?\\s*#\\s[^\\n]*\\n", "").strip()
                : "";

        return new SiteSkill(name, """
                ---
                name: %s
                description: %s
                ---

                # %s

                Answer from the pages of https://%s, not from memory. Open a page with the `get_page` tool of the `wiki` MCP
                server, by its `url`, and link the pages you used. The list below can be out of date, so also use
                `search_pages`. If that finds nothing, the server may be connected to another site: the user can connect it
                to this one with `wikijs mcp install --site=%s`.

                %s## Pages

                %s
                """.formatted(name, new JsonMapper().writeValueAsString(description), title, hostname, hostname,
                instructions.isEmpty() ? "" : "## Instructions\n\n" + instructions.replaceAll("(?m)^(#{1,5}) ", "#$1 ")
                + "\n\n",
                String.join("\n", list.subList(0, Math.min(list.size(), PAGES)))
                        + (list.size() > PAGES ? "\n- And " + (list.size() - PAGES) + " more: search for them" : "")));
    }

    /** @return the directory with the skill */
    Path write(Path folder) throws IOException {
        Path directory = folder.resolve(".site/skill").resolve(name);
        TextFiles.write(directory.resolve("SKILL.md"), text);
        return directory;
    }
}
