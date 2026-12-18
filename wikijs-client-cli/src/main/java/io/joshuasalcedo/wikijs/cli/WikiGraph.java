package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.GlossaryTermSummary;
import io.joshuasalcedo.wikijs.api.model.Page;
import io.joshuasalcedo.wikijs.api.model.TreeGraph;
import io.joshuasalcedo.wikijs.client.WikiJsConnectionException;
import io.joshuasalcedo.wikijs.client.WikiJsForbiddenException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A copy of a site in SQLite, as a graph: pages, folders, tags, glossary terms and files are nodes. It only has what
 * one account may read, because that account made it. The text is kept in sections, so a search finds the passage.
 */
final class WikiGraph implements AutoCloseable {

    private static final JsonMapper JSON = new JsonMapper();
    private static final String VERSION = "1";
    /**
     * How far apart an edge puts its ends. Two pages in a folder have less to do with each other than two with a link.
     */
    private static final Map<String, Integer> DISTANCE = Map.of("link", 1, "relation", 1, "redirect", 1, "mentions", 2,
            "tagged", 3, "shows", 3, "contains", 4);
    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.+?)\\s*#*\\s*$");
    private static final Pattern LINK = Pattern.compile("https?://([^/:?#]+)(?::\\d+)?([^?#]*).*");
    private static final Pattern FILE = Pattern.compile("/_files/[^\\s)\"'<>#?]+");

    private final Connection connection;
    private final String address;

    /** @param address of the site, such as https://docs.example.com */
    WikiGraph(Path file, String address) throws IOException, SQLException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        this.address = address;
        SQLiteConfig config = new SQLiteConfig();
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setBusyTimeout(20_000); // Every AI tool that is open has a process of its own.
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        SQLiteDataSource source = new SQLiteDataSource(config);
        source.setUrl("jdbc:sqlite:" + file.toAbsolutePath());
        connection = source.getConnection();
        try {
            create();
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }

    private void create() throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS meta(name TEXT PRIMARY KEY, value TEXT)");
        }
        if (VERSION.equals(meta("version"))) {
            return;
        }
        transaction(() -> {
            if (VERSION.equals(meta("version"))) {
                return; // Another process was faster.
            }
            try (var statement = connection.createStatement()) {
                for (String table : List.of("node", "edge", "page", "section")) {
                    statement.execute("DROP TABLE IF EXISTS " + table); // It can always be made again.
                }
                statement.execute("CREATE TABLE node(id TEXT PRIMARY KEY, kind TEXT, title TEXT, detail TEXT)");
                statement.execute("CREATE TABLE edge(source TEXT, target TEXT, kind TEXT, weight INTEGER)");
                statement.execute("CREATE TABLE page(path TEXT PRIMARY KEY, updated TEXT, text TEXT)");
                statement.execute("CREATE VIRTUAL TABLE section USING fts5(path UNINDEXED, title, heading, text,"
                        + " tokenize = 'unicode61 remove_diacritics 2')");
                statement.execute("DELETE FROM meta");
            }
            meta("version", VERSION);
        });
    }

    private interface Work {
        void run() throws SQLException;
    }

    private void transaction(Work work) throws SQLException {
        connection.setAutoCommit(false);
        try {
            work.run();
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private String meta(String name) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("SELECT value FROM meta WHERE name = ?")) {
            query.setString(1, name);
            ResultSet rows = query.executeQuery();
            return rows.next() ? rows.getString(1) : null;
        }
    }

    private void meta(String name, String value) throws SQLException {
        update("INSERT OR REPLACE INTO meta VALUES(?, ?)", name, value);
    }

    private void update(String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    // From the wiki

    private record Listed(String description, List<String> tags, String updated) {
    }

    /**
     * Brings the copy up to date, if it is older than that. Only pages that changed are read again.
     *
     * @return null, or why the copy could be old
     */
    String refresh(WikiJsApi api, UUID site, long seconds) throws SQLException {
        String last = meta("refreshed");
        if (last != null && Instant.parse(last).plusSeconds(seconds).isAfter(Instant.now())) {
            return null;
        }
        TreeGraph graph = api.tree().getTreeGraph(site, null, null).join();
        Map<String, Listed> listed = listed(api, site, graph.locale());
        Map<String, String> known = new HashMap<>();
        try (var statement = connection.createStatement()) {
            ResultSet rows = statement.executeQuery("SELECT path, updated FROM page");
            while (rows.next()) {
                known.put(rows.getString(1), rows.getString(2));
            }
        }
        List<TreeGraph.PagesItem> changed = graph.pages().stream().filter(page -> graph.locale().equals(page.locale()))
                .filter(page -> !known.containsKey(page.path()) || !listed.containsKey(page.path())
                        || !known.get(page.path()).equals(listed.get(page.path()).updated())).toList();
        Map<String, Page> read = new HashMap<>();
        for (int start = 0; start < changed.size(); start += 8) {
            Map<String, CompletableFuture<Page>> requests = new LinkedHashMap<>();
            for (var page : changed.subList(start, Math.min(start + 8, changed.size()))) {
                requests.put(page.path(), api.pages().getPagesByPageIdOrHash(site, page.id().toString(),
                        new PagesApi.GetPagesByPageIdOrHashOptions(true, page.locale(), null), null));
            }
            for (var request : requests.entrySet()) {
                Page page = allowed(request.getValue(), null);
                if (page != null) {
                    read.put(request.getKey(), page);
                }
            }
        }
        List<GlossaryTermSummary> terms = allowed(api.glossary().getGlossary(site, graph.locale(), null), List.of());
        store(graph, listed, read, changed, terms);
        return null;
    }

    /**
     * When the copy was made, if the wiki cannot be reached now. Null if there is none, or if something else is wrong.
     */
    String since(CompletionException e) throws SQLException {
        return e.getCause() instanceof WikiJsConnectionException ? meta("refreshed") : null;
    }

    /** What is hidden from this account is simply not in its graph. */
    private static <T> T allowed(CompletableFuture<T> request, T otherwise) {
        try {
            T answer = request.join();
            return answer == null ? otherwise : answer;
        } catch (CompletionException e) {
            if (e.getCause() instanceof WikiJsForbiddenException || e.getCause() instanceof WikiJsNotFoundException) {
                return otherwise;
            }
            throw e;
        }
    }

    private static Map<String, Listed> listed(WikiJsApi api, UUID site, String locale) {
        Map<String, Listed> found = new HashMap<>();
        for (long offset = 0; ; offset += 100) {
            var results = api.pages().getPagesSearch(site, PagesApi.GetPagesSearchOptions.builder().locales(locale)
                    .orderBy(PagesApi.GetPagesSearchOptions.OrderBy.PATH).offset(offset).limit(100L).build(), null)
                    .join()
                    .results();
            if (results == null || results.isEmpty()) {
                return found;
            }
            results.forEach(page -> found.put(page.path(), new Listed(page.description(),
                    page.tags() == null ? List.of() : page.tags(), String.valueOf(page.updatedAt()))));
        }
    }

    private void store(TreeGraph graph, Map<String, Listed> listed, Map<String, Page> read,
                       List<TreeGraph.PagesItem> changed, List<GlossaryTermSummary> terms) throws SQLException {
        transaction(() -> {
            try (var statement = connection.createStatement()) {
                statement.execute("DELETE FROM node");
                statement.execute("DELETE FROM edge");
            }
            for (var item : changed) {
                String path = item.path();
                Page page = read.get(path);
                String text = page == null || page.content() == null ? "" : page.content().replace("\r\n", "\n");
                update("DELETE FROM section WHERE path = ?", path);
                update("INSERT OR REPLACE INTO page VALUES(?, ?, ?)", path,
                        listed.containsKey(path) ? listed.get(path).updated() : "", text);
                for (String[] section : sections(text)) {
                    update("INSERT INTO section VALUES(?, ?, ?, ?)", path, item.title(), section[0], section[1]);
                }
            }
            Set<String> paths = new HashSet<>();
            for (var page : graph.pages()) {
                if (graph.locale().equals(page.locale())) {
                    paths.add(page.path());
                    Listed more = listed.get(page.path());
                    node("page:" + page.path(), "page", page.title(), more == null ? null : more.description());
                    for (String tag : more == null ? List.<String>of() : more.tags()) {
                        node("tag:" + tag, "tag", tag, null);
                        edge("page:" + page.path(), "tag:" + tag, "tagged", 1);
                    }
                }
            }
            Map<String, String> texts = new HashMap<>();
            List<String> gone = new ArrayList<>();
            try (var statement = connection.createStatement()) {
                ResultSet rows = statement.executeQuery("SELECT path, text FROM page");
                while (rows.next()) {
                    if (paths.contains(rows.getString(1))) {
                        texts.put(rows.getString(1), rows.getString(2));
                    } else {
                        gone.add(rows.getString(1)); // Deleted, or no longer for this account.
                    }
                }
            }
            for (String path : gone) {
                update("DELETE FROM page WHERE path = ?", path);
                update("DELETE FROM section WHERE path = ?", path);
            }
            Set<String> folders = new HashSet<>();
            for (var folder : graph.folders()) {
                folders.add(folder.path());
                node("folder:" + folder.path(), "folder", folder.title(), null);
            }
            for (var entry : List.of(Map.entry("folder:", folders), Map.entry("page:", paths))) {
                for (String path : entry.getValue()) {
                    int slash = path.lastIndexOf('/');
                    if (slash > 0 && folders.contains(path.substring(0, slash))) {
                        edge("folder:" + path.substring(0, slash), entry.getKey() + path, "contains", 1);
                    }
                }
            }
            for (var link : graph.links()) {
                var from = graph.pages().get(link.source().intValue());
                var to = graph.pages().get(link.target().intValue());
                if (graph.locale().equals(from.locale()) && graph.locale().equals(to.locale())) {
                    edge("page:" + from.path(), "page:" + to.path(), link.kind().value(),
                            link.weight() == null ? 1 : link.weight());
                }
            }
            for (var term : terms) {
                node("term:" + term.term(), "term", term.term(), term.expansion());
                Pattern pattern = pattern(term);
                for (var page : texts.entrySet()) {
                    long count = pattern == null ? 0 : pattern.matcher(page.getValue()).results().count();
                    if (count > 0) {
                        edge("page:" + page.getKey(), "term:" + term.term(), "mentions", count);
                    }
                }
            }
            for (var page : texts.entrySet()) {
                for (String file : FILE.matcher(page.getValue()).results().map(MatchResult::group).distinct()
                        .toList()) {
                    node("file:" + file, "file", file.substring(file.lastIndexOf('/') + 1), null);
                    edge("page:" + page.getKey(), "file:" + file, "shows", 1);
                }
            }
            meta("refreshed", Instant.now().toString());
        });
    }

    private static Pattern pattern(GlossaryTermSummary term) {
        List<String> names = new ArrayList<>(term.aliases() == null ? List.of() : term.aliases());
        names.add(term.term());
        String words = names.stream().filter(name -> name != null && name.strip().length() > 1).map(Pattern::quote)
                .collect(Collectors.joining("|"));
        return words.isEmpty() ? null : Pattern.compile("(?<![\\p{L}\\p{N}])(?:" + words + ")(?![\\p{L}\\p{N}])",
                Boolean.TRUE.equals(term.caseSensitive()) ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private void node(String id, String kind, String title, String detail) throws SQLException {
        update("INSERT OR IGNORE INTO node VALUES(?, ?, ?, ?)", id, kind, title, detail);
    }

    private void edge(String source, String target, String kind, long weight) throws SQLException {
        update("INSERT INTO edge VALUES(?, ?, ?, ?)", source, target, kind, weight);
    }

    /** Heading and text of each part. A comment in a code block is not a heading. */
    static List<String[]> sections(String text) {
        List<String[]> found = new ArrayList<>();
        String heading = "";
        StringBuilder current = new StringBuilder();
        String fence = null;
        for (String line : text.split("\n", -1)) {
            String start = line.strip();
            if (fence != null) {
                fence = start.startsWith(fence) ? null : fence;
            } else if (start.startsWith("```") || start.startsWith("~~~")) {
                fence = start.substring(0, 3);
            } else {
                Matcher matcher = HEADING.matcher(line);
                if (matcher.matches()) {
                    add(found, heading, current);
                    heading = matcher.group(2);
                    continue;
                }
            }
            current.append(line).append('\n');
        }
        add(found, heading, current);
        return found;
    }

    private static void add(List<String[]> found, String heading, StringBuilder text) {
        if (!heading.isEmpty() || !text.toString().isBlank()) {
            found.add(new String[]{heading, text.toString().strip()});
        }
        text.setLength(0);
    }

    // Questions

    /** The passages that fit best. First those with all words, and if there are none, those with any. */
    ObjectNode search(String question, int limit) throws SQLException {
        List<String> words = Pattern.compile("[\\p{L}\\p{N}]+").matcher(question).results()
                .map(word -> "\"" + word.group() + "\"" + (word.group().length() > 2 ? "*" : "")).distinct().toList();
        ObjectNode answer = JSON.createObjectNode();
        ArrayNode results = answer.putArray("results");
        for (String between : List.of(" AND ", " OR ")) {
            if (words.isEmpty() || !results.isEmpty()) {
                break;
            }
            try (PreparedStatement query = connection.prepareStatement("SELECT path, title, heading,"
                    + " CASE WHEN length(text) <= 700 THEN text ELSE snippet(section, 3, '', '', ' ... ', 60) END"
                    + " FROM section WHERE section MATCH ? ORDER BY bm25(section, 0, 8, 4, 1) LIMIT ?")) {
                query.setString(1, String.join(between, words));
                query.setInt(2, limit);
                ResultSet rows = query.executeQuery();
                while (rows.next()) {
                    ObjectNode result = results.addObject().put("path", rows.getString(1))
                            .put("title", rows.getString(2));
                    if (!rows.getString(3).isEmpty()) {
                        result.put("heading", rows.getString(3));
                    }
                    result.put("text", rows.getString(4)).put("url", url(rows.getString(1)));
                }
            }
        }
        return answer;
    }

    private String url(String path) {
        return address + (path.equals("home") ? "/" : "/" + path);
    }

    private record Node(String id, String kind, String title, String detail) {
    }

    private record Edge(String source, String target, String kind, long weight) {
        String other(String id) {
            return source.equals(id) ? target : source;
        }

        int distance() {
            return DISTANCE.getOrDefault(kind, 4);
        }
    }

    /** The graph in memory. That of a wiki is small. */
    private final class Loaded {
        final Map<String, Node> nodes = new TreeMap<>();
        final Map<String, List<Edge>> edges = new HashMap<>();

        Loaded() throws SQLException {
            try (var statement = connection.createStatement()) {
                ResultSet rows = statement.executeQuery("SELECT * FROM node");
                while (rows.next()) {
                    nodes.put(rows.getString(1),
                            new Node(rows.getString(1), rows.getString(2), rows.getString(3), rows.getString(4)));
                }
                rows = statement.executeQuery("SELECT * FROM edge ORDER BY source, target, kind");
                while (rows.next()) {
                    Edge edge = new Edge(rows.getString(1), rows.getString(2), rows.getString(3), rows.getLong(4));
                    edges.computeIfAbsent(edge.source, _ -> new ArrayList<>()).add(edge);
                    if (!edge.source.equals(edge.target)) {
                        edges.computeIfAbsent(edge.target, _ -> new ArrayList<>()).add(edge);
                    }
                }
            }
        }

        List<Edge> of(String id) {
            return edges.getOrDefault(id, List.of());
        }

        /** By ID, path, address, name or title. */
        Node find(String name) {
            String wanted = name.strip();
            Matcher link = LINK.matcher(wanted);
            if (link.matches() && link.group(1).equalsIgnoreCase(URI.create(address).getHost())) {
                String path = link.group(2).replaceAll("^/+|/+$", "");
                wanted = path.isEmpty() ? "home" : path;
            }
            String path = wanted.replaceAll("^/+|/+$", "");
            for (String id : List.of(wanted, "page:" + path, "folder:" + path, "term:" + wanted, "tag:" + wanted)) {
                if (nodes.containsKey(id)) {
                    return nodes.get(id);
                }
            }
            String title = wanted;
            List<String> order = List.of("page", "term", "tag", "folder", "file");
            return nodes.values().stream().filter(node -> title.equalsIgnoreCase(node.title))
                    .min(Comparator.comparingInt(node -> order.indexOf(node.kind)))
                    .orElseThrow(() -> new CliException("There is no \"" + name
                    + "\" in the graph. A search finds pages by"
                            + " their text"));
        }

        ObjectNode json(Node node) {
            ObjectNode json = JSON.createObjectNode().put("id", node.id).put("title", node.title);
            if (node.detail != null && !node.detail.isBlank()) {
                json.put("detail", node.detail);
            }
            if (node.kind.equals("page")) {
                json.put("url", url(node.id.substring(5)));
            }
            return json;
        }
    }

    /** What is around a node, the nearest first. */
    ObjectNode neighbors(String name, int depth, int limit) throws SQLException {
        Loaded graph = new Loaded();
        Node start = graph.find(name);
        ObjectNode answer = graph.json(start);
        if (start.kind.equals("page")) {
            ArrayNode sections = answer.putArray("sections");
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT heading FROM section WHERE path = ? AND heading <> '' ORDER BY rowid")) {
                query.setString(1, start.id.substring(5));
                ResultSet rows = query.executeQuery();
                while (rows.next()) {
                    sections.add(rows.getString(1));
                }
            }
        }
        ArrayNode around = answer.putArray("neighbors");
        Map<String, Integer> seen = new HashMap<>(Map.of(start.id, 0));
        var waiting = new ArrayDeque<>(List.of(start.id));
        int more = 0;
        while (!waiting.isEmpty()) {
            String id = waiting.poll();
            if (seen.get(id) == depth) {
                continue;
            }
            for (Edge edge : graph.of(id).stream().sorted(Comparator.comparingInt(Edge::distance)
                    .thenComparing(Edge::weight, Comparator.reverseOrder())).toList()) {
                Node other = graph.nodes.get(edge.other(id));
                if (other == null || seen.putIfAbsent(other.id, seen.get(id) + 1) != null) {
                    continue;
                }
                waiting.add(other.id);
                if (around.size() >= limit) {
                    more++;
                    continue;
                }
                ObjectNode json = graph.json(other).put("edge", edge.kind)
                        .put("direction", edge.source.equals(id) ? "to" : "from");
                if (depth > 1) {
                    json.put("distance", seen.get(other.id)).put("through", id);
                }
                around.add(json);
            }
        }
        return more == 0 ? answer : answer.put("leftOut", more);
    }

    private record Step(String id, int distance) {
    }

    /** The closest connection of two nodes, whichever way the links go. */
    ObjectNode path(String from, String to) throws SQLException {
        Loaded graph = new Loaded();
        Node start = graph.find(from);
        Node end = graph.find(to);
        Map<String, Integer> best = new HashMap<>(Map.of(start.id, 0));
        Map<String, Edge> came = new HashMap<>();
        var waiting = new PriorityQueue<>(Comparator.comparingInt(Step::distance).thenComparing(Step::id));
        waiting.add(new Step(start.id, 0));
        while (!waiting.isEmpty()) {
            Step step = waiting.poll();
            if (step.id.equals(end.id)) {
                break;
            }
            if (step.distance > best.get(step.id)) {
                continue;
            }
            for (Edge edge : graph.of(step.id)) {
                String other = edge.other(step.id);
                int distance = step.distance + edge.distance();
                if (graph.nodes.containsKey(other) && distance < best.getOrDefault(other, Integer.MAX_VALUE)) {
                    best.put(other, distance);
                    came.put(other, edge);
                    waiting.add(new Step(other, distance));
                }
            }
        }
        ObjectNode answer = JSON.createObjectNode().put("connected", best.containsKey(end.id));
        if (!best.containsKey(end.id)) {
            return answer;
        }
        List<ObjectNode> steps = new ArrayList<>();
        String id = end.id;
        while (id != null) {
            ObjectNode json = graph.json(graph.nodes.get(id));
            steps.addFirst(json);
            Edge edge = came.get(id);
            if (edge != null) {
                json.put("edge", edge.kind).put("direction", edge.target.equals(id) ? "to" : "from");
            }
            id = edge == null ? null : edge.other(id);
        }
        ArrayNode path = answer.putArray("path");
        steps.forEach(path::add);
        return answer;
    }

    /** What is central, what belongs together, and what nobody links to. */
    ObjectNode overview() throws SQLException {
        Loaded graph = new Loaded();
        ObjectNode answer = JSON.createObjectNode().put("refreshed", meta("refreshed"));
        for (String table : List.of("node", "edge")) {
            ObjectNode counts = answer.putObject(table + "s");
            try (var statement = connection.createStatement()) {
                ResultSet rows = statement.executeQuery("SELECT kind, count(*) FROM " + table
                        + " GROUP BY kind ORDER BY kind");
                while (rows.next()) {
                    counts.put(rows.getString(1), rows.getLong(2));
                }
            }
        }
        List<Node> pages = graph.nodes.values().stream().filter(node -> node.kind.equals("page")).toList();
        Map<String, Long> links = new HashMap<>();
        for (Node page : pages) {
            links.put(page.id, graph.of(page.id).stream().filter(edge -> edge.distance() == 1)
                    .map(edge -> edge.other(page.id)).filter(other -> !other.equals(page.id)).distinct().count());
        }
        Comparator<Node> central = Comparator.comparing((Node page) -> links.get(page.id)).reversed()
                .thenComparing(Node::id);
        ArrayNode hubs = answer.putArray("mostLinked");
        pages.stream().filter(page -> links.get(page.id) > 0).sorted(central).limit(10)
                .forEach(page -> hubs.add(graph.json(page).put("linkedPages", links.get(page.id))));

        ArrayNode clusters = answer.putArray("clusters");
        List<List<Node>> groups = clusters(graph).stream().map(ids -> ids.stream().filter(id -> id.startsWith("page:"))
                        .map(graph.nodes::get).sorted(central).toList()).filter(members -> members.size() > 1)
                .sorted(Comparator.comparing((List<Node> members) -> -members.size())
                        .thenComparing(members -> members.getFirst().id)).limit(15).toList();
        for (List<Node> members : groups) {
            ArrayNode examples = clusters.addObject().put("around", members.getFirst().title)
                    .put("pages", members.size())
                    .putArray("examples");
            members.stream().limit(8).forEach(page -> examples.add(page.id.substring(5)));
        }

        List<Node> alone = pages.stream().filter(page -> links.get(page.id) == 0).toList();
        ArrayNode examples = answer.put("pagesWithoutLinks", alone.size()).putArray("examplesWithoutLinks");
        alone.stream().limit(30).forEach(page -> examples.add(page.id.substring(5)));
        return answer;
    }

    /** Each node takes the group most of its neighbors are in, until nothing moves. */
    private static Collection<List<String>> clusters(Loaded graph) {
        Map<String, String> group = new TreeMap<>();
        graph.nodes.keySet().forEach(id -> group.put(id, id));
        boolean moved = true;
        for (int round = 0; moved && round < 30; round++) {
            moved = false;
            for (String id : graph.nodes.keySet()) {
                Map<String, Double> votes = new TreeMap<>();
                for (Edge edge : graph.of(id)) {
                    String other = edge.other(id);
                    if (group.containsKey(other) && !other.equals(id)) {
                        // A tag or term that is on every page says nothing about where one belongs.
                        votes.merge(group.get(other), 1 / (edge.distance() * Math.sqrt(graph.of(other).size())),
                                Double::sum);
                    }
                }
                String best = group.get(id);
                for (var vote : votes.entrySet()) {
                    if (vote.getValue() > votes.getOrDefault(best, 0.0) + 1e-9) {
                        best = vote.getKey();
                    }
                }
                if (!best.equals(group.get(id))) {
                    group.put(id, best);
                    moved = true;
                }
            }
        }
        Map<String, List<String>> members = new TreeMap<>();
        group.forEach((id, name) -> members.computeIfAbsent(name, _ -> new ArrayList<>()).add(id));
        return members.values();
    }
}
