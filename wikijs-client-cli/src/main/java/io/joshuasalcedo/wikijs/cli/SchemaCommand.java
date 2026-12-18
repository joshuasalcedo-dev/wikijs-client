package io.joshuasalcedo.wikijs.cli;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.joshuasalcedo.schema.Field;
import io.joshuasalcedo.schema.FieldType;
import io.joshuasalcedo.schema.Lifecycle;
import io.joshuasalcedo.schema.Model;
import io.joshuasalcedo.schema.Schema;
import io.joshuasalcedo.schema.Vocabulary;
import io.joshuasalcedo.schema.generator.Generator;
import io.joshuasalcedo.schema.schemaorg.template.SchemaOrgTemplate;
import io.joshuasalcedo.schema.schemaorg.template.SchemaOrgType;
import io.joshuasalcedo.schema.schemaorg.template.SchemaOrgTypes;
import io.joshuasalcedo.schema.schemaorg.template.TemplateProperty;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.api.model.GlossaryTerm;
import io.joshuasalcedo.wikijs.api.model.GlossaryTermSummary;
import io.joshuasalcedo.wikijs.api.model.Site;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsException;
import io.joshuasalcedo.wikijs.property.ClientConfiguration;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Data models in the words of the glossary, with the types of schema.org as examples. Also for AI tools. */
@Command(name = "schema", mixinStandardHelpOptions = true,
        description = "Design data models with the types of schema.org and the glossary of the wiki.",
        footer = {"", "AI tools that are connected with \"wikijs mcp install\" have the same, and the agent"
                + " wiki-schema-builder uses it."})
final class SchemaCommand {

    static final String PREFIX = "schema_";
    private static final JsonMapper JSON = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES).build();
    /** Words that fit everything. */
    private static final Set<String> COMMON = Set.of("a", "an", "and", "or", "the", "of", "for", "to", "in", "on",
            "with",
            "is", "are", "has", "have", "that", "this", "by", "from", "as", "it", "we", "our", "my", "which", "can",
            "be");
    private static final int DEFINITIONS = 8;

    private final WikiJsCli cli;
    private final PrintStream out;

    SchemaCommand(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    @Command(name = "search", mixinStandardHelpOptions = true,
            description = "Find the types of schema.org and the terms of the glossary that fit.")
    void search(@Parameters(paramLabel = "WORDS", arity = "1..*") String[] words,
                @Option(names = "--limit", defaultValue = "8", description = "Default: 8.") int limit) {
        out.println(JSON.writeValueAsString(ask(cli, null, "search",
                JSON.createObjectNode().put("query", String.join(" ", words)).put("limit", limit))));
    }

    @Command(name = "type", mixinStandardHelpOptions = true, description = "Show what a type of schema.org has.")
    void type(@Parameters(index = "0", paramLabel = "TYPE", description = "Such as Person.") String type,
              @Parameters(index = "1..*", paramLabel = "WORDS", description = "Only what fits these.", arity = "0..*")
              String[] words) {
        out.println(JSON.writeValueAsString(ask(cli, null, "type", JSON.createObjectNode().put("type", type)
                .put("words", words == null ? "" : String.join(" ", words)))));
    }

    @Command(name = "check", mixinStandardHelpOptions = true,
            description = "Check a design in a .yml or .json file, and write code from it.")
    void check(@Parameters(paramLabel = "FILE") Path file,
               @Option(names = "--write", paramLabel = "FORMAT",
               description = "java or sql (PostgreSQL).") String format,
               @Option(names = "--package", defaultValue = "model",
                       description = "For java. Default: model.") String name,
               @Option(names = "--to", paramLabel = "DIRECTORY", description = "Where to write. Default: here.",
                       defaultValue = ".") Path directory) throws IOException {
        ObjectNode question = JSON.createObjectNode().put("package", name);
        try {
            question.set("design", JSON.valueToTree(new YAMLMapper().readValue(Files.readString(file), Object.class)));
        } catch (JacksonException e) {
            throw new CliException(file + " cannot be read: " + e.getOriginalMessage());
        }
        if (format != null) {
            question.put("write", format);
        }
        ObjectNode answer = ask(cli, null, "check", question);
        JsonNode files = answer.remove("files");
        out.println(JSON.writeValueAsString(answer));
        if (!answer.path("problems").isEmpty()) {
            throw new CliException("The design has problems");
        }
        if (files != null) {
            Map<Path, String> texts = new LinkedHashMap<>();
            files.forEachEntry((path, text) -> texts.put(directory.resolve(path), text.asString()));
            for (Path target : texts.keySet()) {
                if (Files.exists(target)) {
                    throw new CliException(target + " exists already. Nothing was written");
                }
            }
            for (var entry : texts.entrySet()) {
                TextFiles.write(entry.getKey(), entry.getValue());
                out.println("Wrote " + entry.getKey());
            }
        }
    }

    // The glossary

    /** @param note what is wrong with it, or null */
    private record Glossary(List<GlossaryTermSummary> terms, Map<String, String> definitions, String note) {

        /** The term with this name, whatever way it is written, or null. */
        GlossaryTermSummary find(String name) {
            String wanted = plain(name);
            return terms.stream().filter(term -> names(term).anyMatch(other -> plain(other).equals(wanted)))
                    .min(Comparator.comparing(term -> !plain(term.term()).equals(wanted))).orElse(null);
        }

        static Stream<String> names(GlossaryTermSummary term) {
            List<String> names = new ArrayList<>(term.aliases() == null ? List.of() : term.aliases());
            names.add(term.term());
            if (term.expansion() != null && !term.expansion().isBlank()) {
                names.add(term.expansion());
            }
            return names.stream();
        }
    }

    /** @param query whose terms get their definition, or null for none */
    private static Glossary glossary(WikiJsCli cli, AiTool tool, String query) {
        Credentials login;
        try {
            login = tool == null ? cli.login() : cli.login(tool);
        } catch (CliException e) {
            return new Glossary(List.of(), Map.of(), "The glossary was not used: " + e.getMessage());
        }
        try (WikiJsClient client = WikiJsClient.create(new ClientConfiguration(login.host(), login.token()))) {
            WikiJsApi api = new WikiJsApi(client);
            Site site = api.sites().getSitesBySiteIdorHostname(cli.siteId(api).toString(), null, null).join();
            List<GlossaryTermSummary> terms = api.glossary().getGlossary(site.id(), site.locales().primary(), null)
                    .join();
            Glossary all = new Glossary(terms, new HashMap<>(), terms.isEmpty()
                    ? "The glossary is empty. The agent wiki-definitions-builder can fill it" : null);
            if (query != null) {
                List<CompletableFuture<GlossaryTerm>> asked = matching(all, query).stream().limit(DEFINITIONS)
                        .map(term -> api.glossary().getGlossaryByTermId(site.id(), term.id(), null)).toList();
                for (CompletableFuture<GlossaryTerm> answer : asked) {
                    GlossaryTerm term = answer.join();
                    all.definitions().put(term.term(), term.definition() == null ? "" : term.definition().strip());
                }
            }
            return all;
        } catch (CompletionException e) {
            if (!(e.getCause() instanceof WikiJsException)) {
                throw e;
            }
            return new Glossary(List.of(), Map.of(), "The glossary could not be read: " + e.getCause().getMessage());
        } catch (IOException e) { // Only when it is closed.
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** The terms with a word in common, the closest first. */
    private static List<GlossaryTermSummary> matching(Glossary glossary, String query) {
        Set<String> words = words(query);
        Map<GlossaryTermSummary, Long> scores = new LinkedHashMap<>();
        for (GlossaryTermSummary term : glossary.terms()) {
            long score = Glossary.names(term).mapToLong(name ->
                    words(name).stream().filter(words::contains).count() * 10 - words(name).size()).max().orElse(0);
            if (score > 0) {
                scores.put(term, score);
            }
        }
        return scores.entrySet().stream().sorted(Map.Entry.<GlossaryTermSummary, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey).toList();
    }

    private static ObjectNode ask(WikiJsCli cli, AiTool tool, String question, JsonNode arguments) {
        return switch (question) {
            case "search" -> {
                String query = text(arguments, "query");
                yield find(glossary(cli, tool, query), query, Math.clamp(arguments.path("limit").asInt(8), 1, 30));
            }
            case "type" -> describe(glossary(cli, tool, null), text(arguments, "type"), arguments.path("words")
                    .asString(""));
            case "check" -> check(glossary(cli, tool, null), arguments);
            default -> throw new CliException("There is no tool " + PREFIX + question);
        };
    }

    private static String text(JsonNode arguments, String name) {
        String value = arguments.path(name).asString("").strip();
        if (value.isEmpty()) {
            throw new CliException("\"" + name + "\" is missing");
        }
        return value;
    }

    private static ObjectNode note(ObjectNode answer, Glossary glossary) {
        return glossary.note() == null ? answer : answer.put("note", glossary.note());
    }

    // Search

    private static ObjectNode find(Glossary glossary, String query, int limit) {
        ObjectNode answer = JSON.createObjectNode();
        List<GlossaryTermSummary> terms = matching(glossary, query).stream().limit(DEFINITIONS).toList();
        Set<String> asked = words(query);
        Set<String> more = new LinkedHashSet<>(); // What the user calls a client can be a customer in schema.org.
        ArrayNode found = answer.putArray("terms");
        for (GlossaryTermSummary term : terms) {
            Glossary.names(term).forEach(name -> more.addAll(words(name)));
            String definition = glossary.definitions().getOrDefault(term.term(), "");
            more.addAll(words(definition));
            ObjectNode node = found.addObject().put("term", term.term());
            if (term.expansion() != null && !term.expansion().isBlank()) {
                node.put("expansion", term.expansion());
            }
            if (term.aliases() != null && !term.aliases().isEmpty()) {
                node.set("aliases", JSON.valueToTree(term.aliases()));
            }
            node.put("definition", definition);
        }
        more.removeAll(asked);

        ArrayNode types = answer.putArray("types");
        scores(asked, more).entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey())).limit(limit).forEach(entry -> {
            Class<?> type = SchemaOrgTypes.ALL.get(entry.getKey());
            ObjectNode node = types.addObject().put("type", entry.getKey());
            parents(type, node);
            node.put("description", brief(type.getAnnotation(SchemaOrgType.class).description()));
        });
        ArrayNode others = answer.putArray("otherTerms");
        glossary.terms().stream().filter(term -> !terms.contains(term)).map(GlossaryTermSummary::term).limit(300)
                .forEach(others::add);
        return note(answer, glossary);
    }

    /** How well each type fits. Rare words count more than words that many types have. */
    private static Map<String, Double> scores(Set<String> asked, Set<String> more) {
        Map<String, Set<String>> names = new HashMap<>();
        Map<String, Set<String>> texts = new HashMap<>();
        Map<String, Integer> frequency = new HashMap<>();
        SchemaOrgTypes.ALL.forEach((name, type) -> {
            names.put(name, words(name));
            Set<String> text = words(type.getAnnotation(SchemaOrgType.class).description());
            text.addAll(names.get(name));
            texts.put(name, text);
            text.forEach(word -> frequency.merge(word, 1, Integer::sum));
        });
        Map<String, Double> scores = new HashMap<>();
        for (String name : SchemaOrgTypes.ALL.keySet()) {
            double score = score(asked, names.get(name), texts.get(name), frequency)
                    + 0.3 * score(more, names.get(name), texts.get(name), frequency);
            if (score > 0) {
                // Those are things that are done, and rarely what is stored.
                scores.put(name, name.endsWith("Action") && !asked.contains("action") ? score / 2 : score);
            }
        }
        return scores;
    }

    private static double score(Set<String> words, Set<String> name, Set<String> text, Map<String, Integer> frequency) {
        return words.stream().filter(text::contains).mapToDouble(word ->
                Math.log(1 + (double) SchemaOrgTypes.ALL.size() / frequency.get(word))
                        * (name.contains(word) ? 4.0 / name.size() : 0.5)).sum();
    }

    private static void parents(Class<?> type, ObjectNode node) {
        List<String> parents = Arrays.stream(type.getInterfaces())
                .map(parent -> parent.getAnnotation(SchemaOrgType.class))
                .filter(Objects::nonNull).map(SchemaOrgType::name).toList();
        if (!parents.isEmpty()) {
            node.put("isA", String.join(", ", parents));
        }
    }

    // One type

    private static ObjectNode describe(Glossary glossary, String name, String filter) {
        SchemaOrgTemplate template = template(name);
        Set<String> wanted = words(filter);
        ObjectNode answer = JSON.createObjectNode().put("type", template.typeName());
        parents(SchemaOrgTypes.ALL.get(template.typeName()), answer);
        answer.put("description", brief(template.description()));
        answer.put("page", "https://schema.org/" + template.typeName());
        ArrayNode properties = answer.putArray("properties");
        for (TemplateProperty property : template.properties()) {
            Set<String> words = words(property.name());
            words.addAll(words(property.description()));
            if (!wanted.isEmpty() && wanted.stream().noneMatch(words::contains)) {
                continue;
            }
            ObjectNode node = properties.addObject().put("name", property.name())
                    .put("type", property.fieldType().name().toLowerCase(Locale.ROOT));
            if (property.target() != null) {
                SchemaOrgType target = property.target().getAnnotation(SchemaOrgType.class);
                node.put("of", target == null ? property.target().getSimpleName() : target.name());
            }
            if (!property.choices().isEmpty()) {
                node.set("choices", JSON.valueToTree(property.choices()));
            }
            GlossaryTermSummary term = glossary.find(property.name());
            if (term != null) {
                node.put("term", term.term());
            }
            node.put("description", brief(property.description()));
        }
        answer.put("shown", properties.size() + " of " + template.properties().size());
        return note(answer, glossary);
    }

    private static SchemaOrgTemplate template(String name) {
        return SchemaOrgTemplate.of(SchemaOrgTypes.ALL.containsKey(name) ? name : SchemaOrgTypes.ALL.keySet().stream()
                .filter(name::equalsIgnoreCase).findFirst()
                .orElseThrow(() -> new CliException("schema.org has no type " + name)));
    }

    // A design

    record Design(List<ModelDesign> models, List<LifecycleDesign> lifecycles) {
    }

    record ModelDesign(String name, String id, String kind, String schemaOrg, String term, String description,
                       List<FieldDesign> fields, List<Rule> rules) {
    }

    record FieldDesign(String name, String schemaOrg, String type, String term, String description, String model,
                       List<String> choices, String lifecycle, boolean identity, boolean required, boolean repeated,
                       boolean unique, boolean immutable, String pattern, String min, String max, Integer maxLength,
                       Integer scale, String requiredWhen, @JsonProperty("default") String initial, String computed) {
    }

    record Rule(String expression, String message) {
    }

    record LifecycleDesign(String id, String name, List<State> states, List<Transition> transitions) {

        record State(String code, String label, Lifecycle.Phase phase) {
        }

        record Transition(String code, String label, List<String> from, String to, List<String> requires,
                String emits) {
        }
    }

    private static Design read(JsonNode given) {
        try {
            // Some AI tools send an object as text.
            Design design = given.isString() ? JSON.readValue(given.asString(), Design.class)
                    : JSON.treeToValue(given, Design.class);
            if (design == null || orEmpty(design.models()).isEmpty()) {
                throw new CliException("The design has no models");
            }
            return design;
        } catch (JacksonException e) {
            String at = e.getPath().stream().map(part -> part.getPropertyName() != null ? "." + part.getPropertyName()
                    : "[" + part.getIndex() + "]").collect(Collectors.joining()).replaceFirst("^\\.", "");
            throw new CliException("The design cannot be read" + (at.isEmpty() ? "" : " at " + at) + ": "
                    + e.getOriginalMessage());
        }
    }

    private static ObjectNode check(Glossary glossary, JsonNode arguments) {
        String format = arguments.path("write").asString(null);
        if (format != null && !List.of("java", "sql").contains(format)) {
            throw new CliException("It writes java or sql, not " + format);
        }
        String packageName = arguments.path("package").asString("model");
        if (!packageName.matches("[a-zA-Z_]\\w*(\\.[a-zA-Z_]\\w*)*")) { // It becomes a path.
            throw new CliException("Not a package: " + packageName);
        }
        Design design = read(arguments.path("design"));
        Set<String> problems = new LinkedHashSet<>();
        Set<String> hints = new LinkedHashSet<>();
        Schema.Builder builder = Schema.builder().vocabulary(glossary.terms().isEmpty() ? Vocabulary.open()
                : Vocabulary.of(glossary.terms().stream().map(GlossaryTermSummary::term).toList()));
        for (LifecycleDesign lifecycle : orEmpty(design.lifecycles())) {
            attempt(problems, "lifecycle " + lifecycle.id(), () -> builder.lifecycle(lifecycle(lifecycle)));
        }
        for (ModelDesign model : design.models()) {
            attempt(problems, String.valueOf(model.name()), () ->
                    builder.model(model(model, glossary, problems, hints)));
        }
        Schema schema = builder.buildUnchecked();
        schema.validate().forEach(problem -> problems.add(problem.path() + ": " + problem.message()));
        schema.analyze().forEach(finding -> hints.add(finding.displayName() + ": " + finding.message()));

        ObjectNode answer = JSON.createObjectNode().put("ok", problems.isEmpty());
        answer.set("problems", JSON.valueToTree(problems));
        answer.set("hints", JSON.valueToTree(hints));
        ArrayNode models = answer.putArray("models");
        for (Model model : schema.declaredModels()) {
            ObjectNode node = models.addObject().put("id", model.id()).put("name", model.displayName())
                    .put("kind", model.isEntity() ? "entity" : "value").put("term", model.term());
            ArrayNode fields = node.putArray("fields");
            model.fields().forEach(field -> fields.add(field.name() + ": " + field.type().name()
                    .toLowerCase(Locale.ROOT)
                    + (field.type() == FieldType.MODEL ? " " + field.model() : "")
                    + (field.required() ? ", required" : "")));
        }
        if (format != null && problems.isEmpty()) {
            try {
                answer.set("files", JSON.valueToTree(Generator.writer(format, packageName).write(schema, List.of())));
            } catch (RuntimeException e) {
                throw new CliException("The design is fine, but " + format + " cannot be written from it: "
                        + e.getMessage());
            }
        }
        return note(answer, glossary);
    }

    /** The library refuses some things at once. All problems are shown together instead. */
    private static void attempt(Set<String> problems, String place, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException e) {
            problems.add(place + ": " + e.getMessage());
        }
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static Lifecycle lifecycle(LifecycleDesign design) {
        Lifecycle.Builder builder = Lifecycle.named(design.name()).id(design.id());
        boolean first = true;
        for (LifecycleDesign.State state : orEmpty(design.states())) {
            Lifecycle.State made = Lifecycle.State.of(state.code(), state.label() == null ? state.code()
                    : state.label(),
                    state.phase());
            builder.state(first ? made.asInitial() : made);
            first = false;
        }
        for (LifecycleDesign.Transition transition : orEmpty(design.transitions())) {
            Lifecycle.Transition made = Lifecycle.Transition.of(transition.code(),
                    transition.label() == null ? transition.code() : transition.label(), transition.to(),
                    orEmpty(transition.from()).toArray(String[]::new));
            if (!orEmpty(transition.requires()).isEmpty()) {
                made = made.requires(transition.requires().toArray(String[]::new));
            }
            builder.transition(transition.emits() == null ? made : made.emits(transition.emits()));
        }
        return builder.build();
    }

    private static Model model(ModelDesign design, Glossary glossary, Set<String> problems, Set<String> hints) {
        if (design.name() == null || design.name().isBlank()) {
            throw new CliException("a model has no name");
        }
        if (design.kind() != null && !design.kind().matches("entity|value")) {
            throw new CliException("kind is entity or value, not " + design.kind());
        }
        SchemaOrgTemplate template = design.schemaOrg() == null ? null : template(design.schemaOrg());
        boolean value = design.kind() != null ? design.kind().equals("value")
                : template != null && template.build().isValueObject();
        Model.Builder model = value ? Model.valueObject(design.name()) : Model.entity(design.name());
        if (design.id() != null) {
            model.id(design.id());
        }
        String term = term(design.term(), design.name(), design.name(), glossary, hints);
        if (term != null) {
            model.term(term);
        }
        if (template != null) {
            model.description(brief(template.description()))
                    .relatedArticle("https://schema.org/" + template.typeName());
        }
        if (design.description() != null) {
            model.description(design.description());
        }
        for (FieldDesign field : orEmpty(design.fields())) {
            attempt(problems, design.name() + "." + field.name(),
                    () -> model.field(field(field, template, design.name(), glossary, hints)));
        }
        for (Rule rule : orEmpty(design.rules())) {
            model.invariant(rule.expression(), rule.message());
        }
        return model.build();
    }

    private static Field field(FieldDesign design, SchemaOrgTemplate template, String owner, Glossary glossary,
                               Set<String> hints) {
        if (design.name() == null || design.name().isBlank()) {
            throw new CliException("a field has no name");
        }
        if (design.schemaOrg() != null && template == null) {
            throw new CliException(
                    "schemaOrg of a field is a property of the type of its model, and the model has none");
        }
        TemplateProperty like = design.schemaOrg() == null ? null : template.property(design.schemaOrg());
        Field.Builder field = design.lifecycle() != null ? Field.state(design.name(), design.lifecycle())
                : start(design, like);
        String term = term(design.term(), design.name(), owner + "." + design.name(), glossary, hints);
        if (term != null) {
            field.term(term);
        }
        if (design.description() != null || like != null) {
            field.description(design.description() != null ? design.description() : brief(like.description()));
        }
        field.required(design.required()).repeated(design.repeated()).identity(design.identity());
        if (design.unique()) {
            field.unique();
        }
        if (design.immutable()) {
            field.immutable();
        }
        if (design.pattern() != null) {
            field.pattern(design.pattern());
        }
        if (design.min() != null) {
            field.min(design.min());
        }
        if (design.max() != null) {
            field.max(design.max());
        }
        if (design.maxLength() != null) {
            field.maxLength(design.maxLength());
        }
        if (design.scale() != null) {
            field.scale(design.scale());
        }
        if (design.requiredWhen() != null) {
            field.requiredWhen(design.requiredWhen());
        }
        if (design.initial() != null) {
            field.defaultValue(design.initial());
        }
        if (design.computed() != null) {
            field.computed(design.computed());
        }
        return field.build();
    }

    private static Field.Builder start(FieldDesign design, TemplateProperty like) {
        if (design.type() == null && like == null) {
            throw new CliException("it needs a type, a lifecycle or schemaOrg");
        }
        FieldType type;
        try {
            type = design.type() == null ? like.fieldType() : FieldType.valueOf(design.type().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new CliException("there is no type " + design.type());
        }
        if (type == FieldType.CHOICE) {
            List<String> choices = design.choices() != null ? design.choices() : like == null ? List.of()
                    : like.choices();
            return Field.choice(design.name(), choices.toArray(String[]::new));
        }
        if (type == FieldType.MODEL) {
            if (design.model() == null && (like == null || like.target() == null)) {
                throw new CliException("\"model\" is missing, the id of the model it holds");
            }
            return Field.model(design.name(), design.model() != null ? design.model()
                    : SchemaOrgTemplate.defaultId(like.target()));
        }
        return Field.of(design.name(), type);
    }

    /** The term that was given, or that has this name. Says so if the user has another word for it. */
    private static String term(String given, String name, String place, Glossary glossary, Set<String> hints) {
        GlossaryTermSummary term = glossary.find(given != null ? given : name);
        if (term == null) {
            return given; // Then it is a problem, unless there is no glossary.
        }
        if (!plain(term.term()).equals(plain(name))
                && Glossary.names(term).anyMatch(other -> plain(other).equals(plain(name)))) {
            hints.add(place + ": the glossary calls this \"" + term.term() + "\"");
        }
        return term.term();
    }

    // Words

    /** In lowercase, without what differs between "orderItem" and "Order items". */
    private static Set<String> words(String text) {
        return text == null ? new LinkedHashSet<>()
                : Arrays.stream(text.replaceAll("(?<=[\\p{Ll}0-9])(?=\\p{Lu})|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})", " ")
                        .toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(word -> word.length() > 1 && !COMMON.contains(word))
                .map(word -> word.length() > 4 && word.endsWith("ies") ? word.substring(0, word.length() - 3) + "y"
                        : word.length() > 3 && word.endsWith("s") && !word.matches(".*(ss|us|is)")
                        ? word.substring(0, word.length() - 1) : word)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String plain(String name) {
        return String.join(" ", words(name));
    }

    /** The first sentence, without links. */
    private static String brief(String description) {
        String text = description == null ? "" : description.replaceAll("\\[\\[([^]]+)]]", "$1")
                .replaceAll("\\[([^]]+)]\\([^)]+\\)", "$1").replace("\\n", " ").replace("&#x2014;", " - ")
                .replace("&amp;", "&").replaceAll("<[^>]+>", "")
                .replaceAll("\\s+", " ").strip();
        int end = text.indexOf(". ");
        text = end > 0 ? text.substring(0, end + 1) : text;
        return text.length() > 220 ? text.substring(0, 217) + "..." : text;
    }

    // For AI tools

    static ArrayNode tools() {
        try (InputStream in = SchemaCommand.class.getResourceAsStream("schema-tools.json")) {
            return (ArrayNode) JSON.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static ObjectNode call(WikiJsCli cli, AiTool tool, String name, JsonNode arguments) {
        try {
            return AiCommands.result(new JsonMapper().writeValueAsString(
                    ask(cli, tool, name.substring(PREFIX.length()), arguments)), false);
        } catch (CliException e) {
            return AiCommands.result(e.getMessage(), true);
        }
    }
}
