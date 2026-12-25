package rotationrush;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * The booth leaderboard, kept in a plain text file next to the user's home
 * directory. Local on purpose: the queue at the stand plays against the people
 * who played just before them, which is what makes a booth game a draw.
 */
public final class Scores {

    public record Entry(String name, long score) {}

    private static final Path FILE =
            Paths.get(System.getProperty("user.home"), ".rotation-rush-scores");
    private static final int KEEP = 10;

    private Scores() {}

    public static List<Entry> load() {
        List<Entry> out = new ArrayList<>();
        try {
            if (!Files.exists(FILE)) return out;
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                int tab = line.lastIndexOf('\t');
                if (tab <= 0) continue;
                try {
                    out.add(new Entry(line.substring(0, tab), Long.parseLong(line.substring(tab + 1).trim())));
                } catch (NumberFormatException ignored) {
                    // A hand-edited or truncated line should not stop the booth.
                }
            }
        } catch (IOException e) {
            return out;
        }
        out.sort((a, b) -> Long.compare(b.score(), a.score()));
        return out.size() > KEEP ? out.subList(0, KEEP) : out;
    }

    public static List<Entry> save(String rawName, long score) {
        String name = clean(rawName);
        List<Entry> all = new ArrayList<>(load());
        all.add(new Entry(name, score));
        all.sort((a, b) -> Long.compare(b.score(), a.score()));
        List<Entry> keep = all.size() > KEEP ? new ArrayList<>(all.subList(0, KEEP)) : all;
        StringBuilder sb = new StringBuilder();
        for (Entry e : keep) sb.append(e.name()).append('\t').append(e.score()).append('\n');
        try {
            Files.writeString(FILE, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // A read-only home directory must not cost the player their game.
        }
        return keep;
    }

    static String clean(String raw) {
        if (raw == null) return "ANON";
        StringBuilder sb = new StringBuilder();
        for (char c : raw.toUpperCase(Locale.ROOT).toCharArray()) {
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == ' ') sb.append(c);
            if (sb.length() == 10) break;
        }
        String s = sb.toString().trim();
        return s.isEmpty() ? "ANON" : s;
    }
}
