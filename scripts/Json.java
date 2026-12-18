import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** A JSON value: a Map, List, String, Double, Boolean, or null. A missing value has the value MISSING. */
record Json(Object value) implements Iterable<Json> {

    private static final Object ABSENT = new Object();
    private static final Json MISSING = new Json(ABSENT);

    static Json object() {
        return new Json(new LinkedHashMap<String, Json>());
    }

    static Json parse(String text) {
        Parser parser = new Parser(text);
        Json result = parser.value();
        parser.end();
        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Json> map() {
        return isObject() ? (Map<String, Json>) value : Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<Json> items() {
        return value instanceof List ? (List<Json>) value : List.of();
    }

    boolean isObject() {
        return value instanceof Map;
    }

    boolean isString() {
        return value instanceof String;
    }

    boolean isNull() {
        return value == null;
    }

    boolean isMissingNode() {
        return value == ABSENT;
    }

    boolean isEmpty() {
        return map().isEmpty() && items().isEmpty();
    }

    boolean has(String name) {
        return map().containsKey(name);
    }

    Json path(String name) {
        return map().getOrDefault(name, MISSING);
    }

    Json path(int index) {
        return index < items().size() ? items().get(index) : MISSING;
    }

    /** Follows a JSON pointer such as /components/schemas/x. */
    Json at(String pointer) {
        Json node = this;
        for (String part : pointer.substring(1).split("/")) {
            node = node.path(part.replace("~1", "/").replace("~0", "~"));
        }
        return node;
    }

    String asString() {
        return String.valueOf(value);
    }

    boolean asBoolean(boolean fallback) {
        return value instanceof Boolean bool ? bool : fallback;
    }

    Set<Map.Entry<String, Json>> properties() {
        return map().entrySet();
    }

    @Override
    public Iterator<Json> iterator() {
        return (isObject() ? map().values() : items()).iterator();
    }

    Json copy() {
        return new Json(new LinkedHashMap<>(map()));
    }

    void set(String name, Json child) {
        map().put(name, child);
    }

    Json put(String name, String text) {
        set(name, new Json(text));
        return this;
    }

    Json putObject(String name) {
        Json child = object();
        set(name, child);
        return child;
    }

    Json putArray(String name) {
        Json child = new Json(new ArrayList<Json>());
        set(name, child);
        return child;
    }

    void add(Json item) {
        items().add(item);
    }

    void add(String text) {
        add(new Json(text));
    }

    /** The value as JSON, indented by two spaces. */
    @Override
    public String toString() {
        return write("\n");
    }

    private String write(String newline) {
        String inner = newline + "  ";
        if (isObject()) {
            return isEmpty() ? "{}" : map().entrySet().stream()
                    .map(entry -> quote(entry.getKey()) + ": " + entry.getValue().write(inner))
                    .collect(Collectors.joining("," + inner, "{" + inner, newline + "}"));
        }
        if (value instanceof List) {
            return isEmpty() ? "[]" : items().stream().map(item -> item.write(inner))
                    .collect(Collectors.joining("," + inner, "[" + inner, newline + "]"));
        }
        if (value instanceof Double number && number == Math.rint(number) && Math.abs(number) < 1e15) {
            return String.valueOf(number.longValue());
        }
        return isString() ? quote(asString()) : asString();
    }

    private static String quote(String text) {
        StringBuilder result = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') {
                result.append('\\').append(c);
            } else if (c < 0x20) {
                result.append(String.format("\\u%04x", (int) c));
            } else {
                result.append(c);
            }
        }
        return result.append('"').toString();
    }

    private static final class Parser {
        private final String text;
        private int position;

        Parser(String text) {
            this.text = text;
        }

        Json value() {
            char next = peek();
            return switch (next) {
                case '{' -> object();
                case '[' -> array();
                case '"' -> new Json(string());
                default -> literal();
            };
        }

        void end() {
            while (position < text.length()) {
                if (!Character.isWhitespace(text.charAt(position++))) {
                    throw error();
                }
            }
        }

        private Json object() {
            Map<String, Json> members = new LinkedHashMap<>();
            position++;
            if (!skip('}')) {
                do {
                    peek();
                    String name = string();
                    expect(':');
                    members.put(name, value());
                } while (skip(','));
                expect('}');
            }
            return new Json(members);
        }

        private Json array() {
            List<Json> items = new ArrayList<>();
            position++;
            if (!skip(']')) {
                do {
                    items.add(value());
                } while (skip(','));
                expect(']');
            }
            return new Json(items);
        }

        private String string() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (true) {
                char c = read();
                if (c == '"') {
                    return result.toString();
                }
                if (c != '\\') {
                    result.append(c);
                    continue;
                }
                char escape = read();
                switch (escape) {
                    case 'b' -> result.append('\b');
                    case 'f' -> result.append('\f');
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'u' -> {
                        result.append((char) Integer.parseInt(text, position, position + 4, 16));
                        position += 4;
                    }
                    default -> result.append(escape);
                }
            }
        }

        private Json literal() {
            int start = position;
            while (position < text.length() && ",]} \t\r\n".indexOf(text.charAt(position)) < 0) {
                position++;
            }
            String literal = text.substring(start, position);
            return new Json(switch (literal) {
                case "true" -> true;
                case "false" -> false;
                case "null" -> null;
                default -> Double.valueOf(literal);
            });
        }

        private char read() {
            if (position >= text.length()) {
                throw error();
            }
            return text.charAt(position++);
        }

        private char peek() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
            if (position >= text.length()) {
                throw error();
            }
            return text.charAt(position);
        }

        private boolean skip(char expected) {
            if (peek() != expected) {
                return false;
            }
            position++;
            return true;
        }

        private void expect(char expected) {
            if (!skip(expected)) {
                throw error();
            }
        }

        private IllegalStateException error() {
            return new IllegalStateException("Invalid JSON at position " + position);
        }
    }
}
