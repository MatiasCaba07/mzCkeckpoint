package com.mzcheckpoint.sanctuary;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import com.mzcheckpoint.sanctuary.RegistryBook.Row;
import com.mzcheckpoint.sanctuary.RegistryBook.Style;

/**
 * Lays {@link RegistryBook} rows out on book pages (pure Java). The only thing it needs from the game is the width of a
 * string in pixels, so the client passes {@code font::width} and the tests pass a fixed-width function.
 *
 * Rules: text is word-wrapped; a section heading never ends a page alone; no page starts with a blank line; a TITLE
 * (2 lines) stays whole; rows that sit on the temporal spine are indented by {@link #SPINE_INDENT}.
 */
public final class RegistryPager {
    private RegistryPager() {}

    public static final int SPINE_INDENT = 12;

    /** One visual line. {@code part} is 0 for the first line of a row. */
    public record VLine(Style style, String text, boolean spine, int tag, int part) {}

    public static List<List<VLine>> paginate(List<Row> rows, int linesPerPage, int pageWidth, ToIntFunction<String> width) {
        int cap = Math.max(2, linesPerPage);
        List<List<VLine>> pages = new ArrayList<>();
        List<VLine> cur = new ArrayList<>();
        if (rows != null) {
            for (Row row : rows) {
                if (row == null) continue;
                List<VLine> v = expand(row, Math.max(16, pageWidth), width);
                boolean keepTogether = row.style() == Style.TITLE;
                boolean headLike = row.style() == Style.HEAD || row.style() == Style.CYCLE;
                int need = keepTogether ? v.size() : headLike ? Math.min(v.size() + 1, cap) : 1;
                if (!cur.isEmpty() && cur.size() + need > cap) { pages.add(cur); cur = new ArrayList<>(); }
                for (VLine l : v) {
                    if (cur.size() >= cap) { pages.add(cur); cur = new ArrayList<>(); }
                    if (cur.isEmpty() && l.style() == Style.GAP) continue;
                    cur.add(l);
                }
            }
        }
        if (!cur.isEmpty() || pages.isEmpty()) pages.add(cur);
        return pages;
    }

    static List<VLine> expand(Row row, int pageWidth, ToIntFunction<String> width) {
        List<VLine> out = new ArrayList<>();
        switch (row.style()) {
            case TITLE -> {
                out.add(new VLine(Style.TITLE, row.text().toUpperCase(java.util.Locale.ROOT), false, 0, 0));
                out.add(new VLine(Style.TITLE, "", false, 0, 1));
            }
            case GAP, GRID, METER -> out.add(new VLine(row.style(), row.text(), row.spine(), row.tag(), 0));
            default -> {
                int w = pageWidth - (row.spine() ? SPINE_INDENT : 0);
                if (row.style() == Style.EPIGRAPH) w = pageWidth;
                List<String> parts = wrap(row.text(), w, width);
                for (int i = 0; i < parts.size(); i++) out.add(new VLine(row.style(), parts.get(i), row.spine(), row.tag(), i));
            }
        }
        return out;
    }

    /** Word wrap; a word wider than the line is cut. Never returns an empty list. */
    public static List<String> wrap(String text, int maxWidth, ToIntFunction<String> width) {
        List<String> out = new ArrayList<>();
        int max = Math.max(8, maxWidth);
        if (text == null || text.isEmpty()) { out.add(""); return out; }
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) continue;
            while (word.length() > 1 && width.applyAsInt(word) > max) {
                if (line.length() > 0) { out.add(line.toString()); line.setLength(0); }
                int n = fit(word, max, width);
                out.add(word.substring(0, n));
                word = word.substring(n);
            }
            if (line.length() == 0) line.append(word);
            else if (width.applyAsInt(line + " " + word) > max) { out.add(line.toString()); line.setLength(0); line.append(word); }
            else line.append(' ').append(word);
        }
        if (line.length() > 0 || out.isEmpty()) out.add(line.toString());
        return out;
    }

    private static int fit(String word, int max, ToIntFunction<String> width) {
        int n = 1;
        while (n < word.length() && width.applyAsInt(word.substring(0, n + 1)) <= max) n++;
        return n;
    }
}
