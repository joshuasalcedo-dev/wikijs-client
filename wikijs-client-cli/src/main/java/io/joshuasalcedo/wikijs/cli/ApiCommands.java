package io.joshuasalcedo.wikijs.cli;

import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.ResponseHandler;
import io.joshuasalcedo.wikijs.client.Upload;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsForbiddenException;
import org.asynchttpclient.Response;
import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Model.OptionSpec;
import picocli.CommandLine.ParameterException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * Makes a command of every method of {@link WikiJsApi}, so that none has to be written or updated by hand:
 * {@code api.pages().getPagesSearch(siteId, options, null)} becomes {@code wikijs pages get-search --query=x}.
 */
final class ApiCommands {

    private static final JsonMapper JSON = JsonMapper.builder()
            .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(NON_NULL))
            .enable(SerializationFeature.INDENT_OUTPUT).build();
    private static final Set<Class<?>> SIMPLE = Set.of(
            String.class, Boolean.class, Long.class, Double.class, UUID.class, OffsetDateTime.class);
    private static final Set<String> TAKEN = Set.of("--host", "--site", "--help", "--version", "--output", "--file");
    /** Text that is usually in a file. */
    private static final Set<String> FROM_FILE = Set.of("body", "content", "render");

    /** What the generator knows about a method, and reflection does not. */
    private record Operation(String summary, Set<String> required) {
    }

    /** An option that fills a field of a parameter, or the whole parameter if the field is null. */
    private record Target(int parameter, String field, OptionSpec option) {
    }

    private final WikiJsCli cli;
    private final PrintStream out;
    private final Map<String, Operation> operations = readOperations();

    ApiCommands(WikiJsCli cli, PrintStream out) {
        this.cli = cli;
        this.out = out;
    }

    private static Map<String, Operation> readOperations() {
        Map<String, Operation> result = new HashMap<>();
        try (BufferedReader lines = new BufferedReader(new InputStreamReader(
                WikiJsApi.class.getResourceAsStream("operations.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = lines.readLine()) != null; ) {
                String[] columns = line.split("\t", -1);
                result.put(columns[0], new Operation(columns[1], Set.of(columns[2].split(","))));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return result;
    }

    void addTo(CommandLine root) {
        for (Method accessor : publicMethods(WikiJsApi.class)) {
            CommandSpec group = CommandSpec.create().mixinStandardHelpOptions(true);
            group.usageMessage().description("Commands for " + String.join(" ", words(accessor.getName())) + ".");
            CommandLine groupCommand = new CommandLine(group);
            for (Method method : publicMethods(accessor.getReturnType())) {
                groupCommand.addSubcommand(commandName(accessor, method), command(accessor, method));
            }
            root.addSubcommand(String.join("-", words(accessor.getName())), groupCommand);
        }
    }

    private static List<Method> publicMethods(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()) && !method.isSynthetic())
                .sorted((a, b) -> a.getName().compareTo(b.getName())).toList();
    }

    /** "getPagesSearch" in "pages" becomes "get-search". */
    static String commandName(Method accessor, Method method) {
        List<String> words = new ArrayList<>(words(method.getName()));
        List<String> group = words(accessor.getName());
        if (words.size() > group.size() && words.subList(1, group.size() + 1).equals(group)) {
            words.subList(1, group.size() + 1).clear();
        }
        return String.join("-", words);
    }

    private static List<String> words(String camelCase) {
        return List.of(camelCase.replace("_", "").replaceAll("(?<=[a-z0-9])(?=[A-Z])", " ").toLowerCase().split(" "));
    }

    private static String optionName(String camelCase) {
        return "--" + String.join("-", words(camelCase));
    }

    private CommandSpec command(Method accessor, Method method) {
        Operation operation = operations.get(accessor.getName() + "." + method.getName());
        Map<String, Target> targets = new LinkedHashMap<>();
        Parameter[] parameters = method.getParameters();
        boolean canDefault = canDefault(accessor, method);
        for (int i = 0; i < parameters.length; i++) {
            addOptions(targets, parameters[i], i, operation, canDefault);
        }
        OptionSpec output = OptionSpec.builder("-o", "--output").type(Path.class).paramLabel("FILE")
                .description("Write the answer to this file.").build();
        // The action needs its own spec, to report wrong options.
        AtomicReference<CommandSpec> self = new AtomicReference<>();
        Callable<Integer> action = () -> {
            run(self.get(), accessor, method, targets.values(), output.getValue());
            return 0;
        };
        CommandSpec spec = CommandSpec.wrapWithoutInspection(action).mixinStandardHelpOptions(true);
        self.set(spec);
        spec.usageMessage().description(operation.summary().replace("%", "%%"));
        targets.values().forEach(target -> spec.addOption(target.option));
        spec.addOption(output);
        return spec;
    }

    /** Leaving out the site must not change or delete the current one by accident. */
    private static boolean canDefault(Method accessor, Method method) {
        return !accessor.getName().equals("sites") || method.getName().startsWith("get");
    }

    // ---- Options ----

    private static void addOptions(Map<String, Target> targets, Parameter parameter, int index, Operation operation,
                                   boolean canDefault) {
        Class<?> type = parameter.getType();
        String name = parameter.getName();
        if (type == ResponseHandler.class) {
            return;
        }
        if (type == Upload.class) {
            add(targets, "--file", index, null, option("--file", String.class, "The file to upload.", true));
            return;
        }
        if (isSimple(parameter.getParameterizedType())) {
            boolean site = name.equals("siteId");
            boolean required = operation.required.contains(name) && !site;
            add(targets, optionName(name), index, null, option(optionName(name), parameter.getParameterizedType(),
                    !site ? "" : canDefault ? "Instead of --site." : "This or --site is required.", required));
            return;
        }
        if (type.isRecord()) {
            for (RecordComponent component : type.getRecordComponents()) {
                if (isSimple(component.getGenericType())) {
                    String option = optionName(component.getName());
                    if (targets.containsKey(option) || TAKEN.contains(option)) {
                        option = "--new-" + option.substring(2); // Such as the new path of the page at a path.
                    }
                    String note = operation.required.contains("body." + component.getName()) ? "Required." : "";
                    add(targets, option, index, component.getName(),
                            option(option, component.getGenericType(), note, false));
                }
            }
        }
        if (!name.equals("options")) {
            String option = optionName(name);
            add(targets, option, index, null, option(option, String.class,
                    "The whole input as JSON, or @FILE, or @- to read it. Other options change fields in it.", false));
        }
    }

    private static void add(Map<String, Target> targets, String name, int parameter, String field, OptionSpec option) {
        if (targets.put(name, new Target(parameter, field, option)) != null) {
            throw new IllegalStateException("Two options " + name);
        }
    }

    private static boolean isSimple(Type type) {
        return type instanceof Class<?> simple ? SIMPLE.contains(simple) || simple.isEnum()
                : type instanceof ParameterizedType list && list.getRawType() == List.class
                && list.getActualTypeArguments()[0] instanceof Class<?> item && isSimple(item);
    }

    private static OptionSpec option(String name, Type type, String description, boolean required) {
        boolean list = type instanceof ParameterizedType;
        Class<?> item = (Class<?>) (list ? ((ParameterizedType) type).getActualTypeArguments()[0] : type);
        if (item.isEnum()) {
            description += " One of: " + Arrays.stream(item.getEnumConstants())
                    .map(value -> JSON.valueToTree(value).asString()).collect(Collectors.joining(", ")) + ".";
        }
        if (FROM_FILE.contains(name.substring(2)) && item == String.class && !name.equals("--body")) {
            description += " Text, or @FILE, or @- to read it.";
        }
        if (list) {
            description += " Separate several with commas.";
        }
        OptionSpec.Builder option = OptionSpec.builder(name).type(String.class).required(required)
                .description(description.strip().replace("%", "%%"))
                .paramLabel(item == UUID.class ? "ID" : item == Long.class || item == Double.class ? "N"
                        : item == OffsetDateTime.class ? "TIME" : name.equals("--file") ? "FILE" : "TEXT");
        if (item == Boolean.class && !list) {
            option.arity("0..1").fallbackValue("true").paramLabel("true|false");
        }
        return option.build();
    }

    // ---- Running ----

    private void run(CommandSpec spec, Method accessor, Method method, Iterable<Target> targets, Path output)
            throws Exception {
        Parameter[] parameters = method.getParameters();
        Object[] arguments = new Object[parameters.length];
        Map<Integer, ObjectNode> records = new HashMap<>();
        // The whole input first, then the fields that change it.
        for (boolean fields : new boolean[]{false, true}) {
            for (Target target : targets) {
                String value = target.option.getValue();
                if (value == null || fields != (target.field != null)) {
                    continue;
                }
                Parameter parameter = parameters[target.parameter];
                String name = target.option.longestName();
                try {
                    if (target.field != null) {
                        Type type = Arrays.stream(parameter.getType().getRecordComponents())
                                .filter(component -> component.getName().equals(target.field)).findFirst().orElseThrow()
                                .getGenericType();
                        records.computeIfAbsent(target.parameter, _ -> JSON.createObjectNode())
                                .set(target.field, node(read(target.field, value), type));
                    } else if (parameter.getType() == Upload.class) {
                        arguments[target.parameter] = upload(value);
                    } else if (isSimple(parameter.getParameterizedType())) {
                        arguments[target.parameter] = JSON.convertValue(
                                node(value, parameter.getParameterizedType()),
                                JSON.constructType(parameter.getParameterizedType()));
                    } else {
                        JsonNode input = JSON.readTree(read("body", value));
                        if (input instanceof ObjectNode object && parameter.getType().isRecord()) {
                            records.put(target.parameter, object);
                        } else {
                            arguments[target.parameter] = JSON.convertValue(
                                    input, JSON.constructType(parameter.getParameterizedType()));
                        }
                    }
                } catch (JacksonException | IllegalArgumentException e) {
                    String reason = e instanceof JacksonException json ? json.getOriginalMessage() : e.getMessage();
                    throw new ParameterException(spec.commandLine(), "Invalid value for " + name + ": " + reason);
                }
            }
        }
        for (Map.Entry<Integer, ObjectNode> entry : records.entrySet()) {
            try {
                arguments[entry.getKey()] = JSON.convertValue(entry.getValue(), parameters[entry.getKey()].getType());
            } catch (JacksonException e) {
                throw new ParameterException(spec.commandLine(), "Invalid input: " + e.getOriginalMessage());
            }
        }

        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].getName().equals("siteId") && arguments[i] == null && !cli.hasSite()
                    && !canDefault(accessor, method)) {
                throw new ParameterException(spec.commandLine(), "Missing required option: '--site' or '--site-id'");
            }
        }
        Object answer;
        try (WikiJsClient client = cli.client()) {
            answer = call(client, accessor, method, arguments);
        } catch (CompletionException e) {
            // Wiki.js says this before it does anything, so nothing happens twice.
            if (!(e.getCause() instanceof WikiJsForbiddenException refusal) || refusal.serverMessage() == null
                    || !refusal.serverMessage().contains("cannot be used with a personal access token")) {
                throw e;
            }
            try (WikiJsClient client = cli.administrationClient()) {
                if (client == null) {
                    throw e;
                }
                answer = call(client, accessor, method, arguments);
            }
        }
        print(answer, output);
    }

    private Object call(WikiJsClient client, Method accessor, Method method, Object[] arguments) throws Exception {
        Parameter[] parameters = method.getParameters();
        try {
            WikiJsApi api = new WikiJsApi(client);
            for (int i = 0; i < parameters.length; i++) {
                if (parameters[i].getName().equals("siteId") && arguments[i] == null) {
                    arguments[i] = cli.siteId(api);
                }
            }
            return ((CompletableFuture<?>) method.invoke(accessor.invoke(api), arguments)).join();
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof Exception cause ? cause : e;
        }
    }

    private static String read(String name, String value) throws IOException {
        if (!FROM_FILE.contains(name) || !value.startsWith("@")) {
            return value;
        }
        if (value.equals("@-")) {
            return new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        }
        return Files.readString(existing(value.substring(1)));
    }

    private static Path existing(String file) {
        Path path = Path.of(file);
        if (!Files.isRegularFile(path)) {
            throw new CliException("There is no file " + file);
        }
        return path;
    }

    private static Upload upload(String file) throws IOException {
        Path path = existing(file);
        String type = Files.probeContentType(path);
        if (type == null) {
            type = URLConnection.guessContentTypeFromName(path.getFileName().toString());
        }
        return Upload.of(path, type == null ? "application/octet-stream" : type);
    }

    private static JsonNode node(String value, Type type) {
        if (type instanceof ParameterizedType list) {
            var result = JSON.createArrayNode();
            for (String item : value.split(",")) {
                if (!item.isBlank()) {
                    result.add(node(item.strip(), list.getActualTypeArguments()[0]));
                }
            }
            return result;
        }
        // Reads numbers and so on, and fails if the text does not fit.
        return JSON.valueToTree(JSON.convertValue(value, (Class<?>) type));
    }

    private void print(Object result, Path output) throws IOException {
        byte[] bytes = switch (result) {
            case null -> new byte[0];
            case byte[] raw -> raw;
            case String text -> text.getBytes(StandardCharsets.UTF_8);
            case Response response -> ("HTTP " + response.getStatusCode()
                    + (response.getHeader("Location") == null ? "" : " " + response.getHeader("Location"))
                    + System.lineSeparator() + response.getResponseBody()).getBytes(StandardCharsets.UTF_8);
            default -> JSON.writeValueAsBytes(result);
        };
        if (output != null) {
            Files.write(output, bytes);
            return;
        }
        out.write(bytes);
        if (bytes.length > 0 && !(result instanceof byte[])) {
            out.println();
        }
        out.flush();
    }
}
