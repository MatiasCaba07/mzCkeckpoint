package com.mzcheckpoint.forest;

import java.util.HashSet;
import java.util.Set;

/** Which chunks already got their forest (pure, bounded). Text form {@code ZCF1}; lenient reading, never throws. */
public final class ForestDone {
    public static final int MAX = 20_000;
    private final Set<Long> done = new HashSet<>();
    private boolean dirty;

    public static long key(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }
    public boolean has(int cx, int cz) { return done.contains(key(cx, cz)); }
    public void mark(int cx, int cz) { if (done.size() < MAX && done.add(key(cx, cz))) dirty = true; }
    public int size() { return done.size(); }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    public String write() {
        StringBuilder sb = new StringBuilder("ZCF1\n");
        for (long k : done) sb.append((int) (k >> 32)).append(' ').append((int) k).append('\n');
        return sb.toString();
    }

    /** @return null when the text is not a ZCF1 file. */
    public static ForestDone read(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals("ZCF1")) return null;
        ForestDone f = new ForestDone();
        for (int i = 1; i < lines.length && f.done.size() < MAX; i++) {
            try {
                String[] p = lines[i].trim().split(" ");
                f.done.add(key(Integer.parseInt(p[0]), Integer.parseInt(p[1])));
            } catch (RuntimeException ignored) { }
        }
        return f;
    }
}
