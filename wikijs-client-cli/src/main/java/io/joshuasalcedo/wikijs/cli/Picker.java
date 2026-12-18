package io.joshuasalcedo.wikijs.cli;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;
import org.jline.utils.Display;
import org.jline.utils.NonBlockingReader;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;

/** Lists with arrow keys: one with checkmarks, and one to choose a single line, which can be searched by typing. */
final class Picker {

    /** @param on marked at first */
    record Choice(String name, String about, boolean on) {
    }

    private static final int ESCAPE = 27;
    private static final int CONTROL_C = 3;
    private static final int UP = -10;
    private static final int DOWN = -11;
    private static final int OTHER = -12;

    private Picker() {
    }

    private interface Question<T> {
        T ask(Terminal terminal, Display display, NonBlockingReader keys) throws IOException;
    }

    /** Null if this is no terminal that can do it. */
    private static <T> T inTerminal(Question<T> question) {
        Terminal terminal;
        try {
            terminal = TerminalBuilder.builder().system(true).dumb(false).build();
        } catch (IOException | RuntimeException e) {
            return null;
        }
        try (terminal) {
            return terminal.getType().startsWith(Terminal.TYPE_DUMB) ? null : raw(terminal, question);
        } catch (IOException e) {
            throw new CliException("Cannot use the terminal: " + e.getMessage());
        }
    }

    private static <T> T raw(Terminal terminal, Question<T> question) throws IOException {
        Attributes before = terminal.enterRawMode();
        Attributes raw = terminal.getAttributes();
        raw.setLocalFlag(Attributes.LocalFlag.ISIG, false); // Ctrl+C arrives as a key, so the terminal can be put back.
        terminal.setAttributes(raw);
        Display display = new Display(terminal, false);
        try {
            return question.ask(terminal, display, terminal.reader());
        } finally {
            display.update(List.of(), 0);
            terminal.setAttributes(before);
            terminal.flush();
        }
    }

    private static int key(NonBlockingReader keys) throws IOException {
        int key = keys.read();
        if (key == ESCAPE) {
            int next = keys.read(60L);
            if (next < 0) {
                throw cancelled();
            }
            return next != '[' && next != 'O' ? OTHER : switch (keys.read(60L)) {
                case 'A' -> UP;
                case 'B' -> DOWN;
                default -> OTHER;
            };
        }
        if (key == -1 || key == CONTROL_C) {
            throw cancelled();
        }
        return key;
    }

    /** @return the positions of the marked ones, or null if this is no terminal that can do it */
    static List<Integer> pick(String title, List<Choice> choices) {
        return inTerminal(marking(title, choices));
    }

    static List<Integer> pick(Terminal terminal, String title, List<Choice> choices) throws IOException {
        return raw(terminal, marking(title, choices));
    }

    private static Question<List<Integer>> marking(String title, List<Choice> choices) {
        return (terminal, display, keys) -> {
            BitSet marked = new BitSet();
            for (int i = 0; i < choices.size(); i++) {
                marked.set(i, choices.get(i).on());
            }
            int at = 0; // -1 is the line that marks all of them.
            while (true) {
                draw(terminal, display, title, choices, marked, at);
                int key = key(keys);
                switch (key) {
                    case UP, 'k' -> at = at < 0 ? choices.size() - 1 : at - 1;
                    case DOWN, 'j' -> at = at == choices.size() - 1 ? -1 : at + 1;
                    case ' ', 'a' -> {
                        if (key == ' ' && at >= 0) {
                            marked.flip(at);
                        } else {
                            marked.set(0, choices.size(), marked.cardinality() < choices.size());
                        }
                    }
                    case '\r', '\n' -> {
                        return marked.stream().boxed().toList();
                    }
                    case 'q' -> throw cancelled();
                    default -> {
                    }
                }
            }
        };
    }

    /** @return the position of the chosen one, or null if this is no terminal that can do it */
    static Integer one(String title, List<Choice> choices) {
        return inTerminal(choosing(title, choices));
    }

    static Integer one(Terminal terminal, String title, List<Choice> choices) throws IOException {
        return raw(terminal, choosing(title, choices));
    }

    private static Question<Integer> choosing(String title, List<Choice> choices) {
        return (terminal, display, keys) -> {
            StringBuilder typed = new StringBuilder();
            int at = 0;
            while (true) {
                List<Integer> shown = matching(choices, typed.toString());
                at = Math.clamp(at, 0, Math.max(0, shown.size() - 1));
                draw(terminal, display, title, choices, shown, typed.toString(), at);
                int key = key(keys);
                switch (key) {
                    case UP -> at = at == 0 ? shown.size() - 1 : at - 1;
                    case DOWN -> at = at >= shown.size() - 1 ? 0 : at + 1;
                    case '\r', '\n' -> {
                        if (!shown.isEmpty()) {
                            return shown.get(at);
                        }
                    }
                    case '\b', 127 -> typed.setLength(Math.max(0, typed.length() - 1));
                    default -> {
                        if (key >= ' ') {
                            typed.append((char) key);
                            at = 0;
                        }
                    }
                }
            }
        };
    }

    /** The positions of those that have all the words. */
    static List<Integer> matching(List<Choice> choices, String typed) {
        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            String text = (choices.get(i).name() + " " + choices.get(i).about()).toLowerCase(Locale.ROOT);
            if (Arrays.stream(typed.toLowerCase(Locale.ROOT).strip().split("\\s+")).allMatch(text::contains)) {
                found.add(i);
            }
        }
        return found;
    }

    private static CliException cancelled() {
        return new CliException("Cancelled, nothing was changed");
    }

    private static void draw(Terminal terminal, Display display, String title, List<Choice> choices,
            List<Integer> shown,
                             String typed, int at) {
        int width = terminal.getWidth() > 0 ? terminal.getWidth() : 80;
        int height = terminal.getHeight() > 0 ? terminal.getHeight() : 24;
        display.resize(height, width);
        int room = Math.max(1, Math.min(shown.size(), height - 6));
        int first = Math.clamp(at - room / 2, 0, Math.max(0, shown.size() - room));
        int longest = choices.stream().mapToInt(choice -> choice.name().length()).max().orElse(0);
        List<AttributedString> lines = new ArrayList<>();
        lines.add(new AttributedStringBuilder().styled(AttributedStyle.BOLD, title + " ").append(typed)
                .toAttributedString());
        for (int i = first; i < Math.min(shown.size(), first + room); i++) {
            Choice choice = choices.get(shown.get(i));
            lines.add(new AttributedStringBuilder()
                    .styled(i == at ? AttributedStyle.DEFAULT.foreground(AttributedStyle.CYAN)
                    : AttributedStyle.DEFAULT,
                            (i == at ? "> " : "  ") + choice.name())
                    .append(" ".repeat(longest - choice.name().length() + 2))
                    .styled(AttributedStyle.DEFAULT.faint(), choice.about()).toAttributedString());
        }
        if (shown.isEmpty()) {
            lines.add(new AttributedString("  Nothing has that. Backspace removes a letter."));
        }
        lines.add(new AttributedString((room < shown.size() ? "More above or below. " : "")
                + "Up/down: move, Enter: choose, type to search, Esc: cancel", AttributedStyle.DEFAULT.faint()));
        display.update(lines.stream().map(line -> line.columnSubSequence(0, width - 1)).toList(), -1);
    }

    private static void draw(Terminal terminal, Display display, String title, List<Choice> choices, BitSet marked,
            int at) {
        int width = terminal.getWidth() > 0 ? terminal.getWidth() : 80;
        int height = terminal.getHeight() > 0 ? terminal.getHeight() : 24;
        display.resize(height, width);
        int room = Math.max(1, Math.min(choices.size(), height - 6));
        int first = Math.clamp(at - room / 2, 0, choices.size() - room);
        int longest = choices.stream().mapToInt(choice -> choice.name().length()).max().orElse(0);
        List<AttributedString> lines = new ArrayList<>();
        lines.add(new AttributedString(title, AttributedStyle.BOLD));
        boolean all = marked.cardinality() == choices.size();
        lines.add(new AttributedString((at < 0 ? "> " : "  ") + (all ? "[x]" : marked.isEmpty() ? "[ ]" : "[-]")
                + " Select all ("
                + marked.cardinality() + " of " + choices.size() + ")",
                at < 0 ? AttributedStyle.BOLD.foreground(AttributedStyle.CYAN) : AttributedStyle.BOLD));
        for (int i = first; i < first + room; i++) {
            Choice choice = choices.get(i);
            AttributedStyle style = i == at ? AttributedStyle.DEFAULT.foreground(AttributedStyle.CYAN)
                    : AttributedStyle.DEFAULT;
            lines.add(new AttributedStringBuilder()
                    .styled(style, (i == at ? "> " : "  ") + (marked.get(i) ? "[x] " : "[ ] ") + choice.name())
                    .append(" ".repeat(longest - choice.name().length() + 2))
                    .styled(AttributedStyle.DEFAULT.faint(), choice.about()).toAttributedString());
        }
        lines.add(new AttributedString((room < choices.size() ? "More above or below. " : "")
                + "Up/down: move, space: mark, a: all, Enter: done, Esc: cancel", AttributedStyle.DEFAULT.faint()));
        display.update(lines.stream().map(line -> line.columnSubSequence(0, width - 1)).toList(), -1);
    }
}
