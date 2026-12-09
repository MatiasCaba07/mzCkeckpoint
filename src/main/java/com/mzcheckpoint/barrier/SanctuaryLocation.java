package com.mzcheckpoint.barrier;

import java.util.BitSet;

/**
 * The one Sanctuary of a world: centre computed from the seed (same for every player), plus which pillars were already
 * placed. Text form {@code ZCL1}; reading is lenient. Corrupt file -> recomputed from the seed (same place).
 */
public final class SanctuaryLocation {
    public static final int DEFAULT_RADIUS = 48, DEFAULT_SLOTS = 24;
    public static final int MIN_DIST = 1800, SPAN_DIST = 1200;
    private static final int LIMIT = 28_000_000;

    public final int cx, cz, radius, slots;
    private final BitSet placed = new BitSet();
    private boolean dirty;
    /** Terrain-checked (6.3). Old files (6.2) with pillars already placed count as validated: never move a built Sanctuary. */
    private boolean validated;
    private int attempt;
    private int penalty;

    public SanctuaryLocation(int cx, int cz, int radius, int slots) {
        this.cx = cx; this.cz = cz;
        this.radius = Math.max(8, Math.min(512, radius));
        this.slots = Math.max(4, Math.min(256, slots));
    }

    public BarrierGeometry geometry() { return new BarrierGeometry(cx, cz, radius, slots); }
    public boolean isPlaced(int i) { return placed.get(i); }
    public void markPlaced(int i) { if (i >= 0 && i < slots && !placed.get(i)) { placed.set(i); dirty = true; } }
    public int placedCount() { return placed.cardinality(); }
    public boolean isValidated() { return validated; }
    public int attempt() { return attempt; }
    public int penalty() { return penalty; }
    public void markValidated(int attempt, int penalty) { this.validated = true; this.attempt = attempt; this.penalty = penalty; dirty = true; }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    /** Same seed -> same place. Between 1800 and 3000 blocks from the origin (the usual spawn), aligned to 16. */
    public static SanctuaryLocation compute(long seed) {
        long h = mix(seed ^ 0x5A4E524F43484B50L);
        double ang = (h >>> 11) * (1.0 / (1L << 53)) * 2.0 * Math.PI;
        long h2 = mix(h + 0x9E3779B97F4A7C15L);
        double dist = MIN_DIST + Math.floorMod(h2, (long) SPAN_DIST);
        int x = (int) Math.round(Math.cos(ang) * dist / 16.0) * 16;
        int z = (int) Math.round(Math.sin(ang) * dist / 16.0) * 16;
        x = Math.max(-LIMIT, Math.min(LIMIT, x)); z = Math.max(-LIMIT, Math.min(LIMIT, z));
        return new SanctuaryLocation(x, z, DEFAULT_RADIUS, DEFAULT_SLOTS);
    }

    /**
     * The i-th candidate site for this seed (i = 0 is {@link #compute}). Deterministic, always 1800..3000 blocks from the
     * origin and aligned to 16; successive candidates are spread around the circle (golden angle), so a bad coast
     * or ocean at one never repeats at the next.
     */
    public static SanctuaryLocation candidate(long seed, int i) {
        if (i <= 0) return compute(seed);
        long h = mix(seed ^ 0x5A4E524F43484B50L);
        double ang = (h >>> 11) * (1.0 / (1L << 53)) * 2.0 * Math.PI + i * 2.399963229728653;
        long h2 = mix(h + 0x9E3779B97F4A7C15L * (i + 1));
        double dist = MIN_DIST + Math.floorMod(h2, (long) SPAN_DIST);
        int x = (int) Math.round(Math.cos(ang) * dist / 16.0) * 16;
        int z = (int) Math.round(Math.sin(ang) * dist / 16.0) * 16;
        return new SanctuaryLocation(x, z, DEFAULT_RADIUS, DEFAULT_SLOTS);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public String write() {
        StringBuilder sb = new StringBuilder("ZCL1\n");
        sb.append("c\t").append(cx).append('\t').append(cz).append('\t').append(radius).append('\t').append(slots).append('\n');
        if (validated) sb.append("v\t").append(attempt).append('\t').append(penalty).append('\n');
        sb.append("p");
        for (int i = placed.nextSetBit(0); i >= 0; i = placed.nextSetBit(i + 1)) sb.append('\t').append(i);
        return sb.append('\n').toString();
    }

    /** @return null when the text is not a valid ZCL1 file (caller recomputes from the seed). */
    public static SanctuaryLocation read(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals("ZCL1")) return null;
        SanctuaryLocation loc = null;
        String[] pl = null;
        int vAttempt = 0, vPenalty = 0; boolean hasV = false;
        for (int i = 1; i < lines.length; i++) {
            try {
                String[] f = lines[i].split("\t", -1);
                if (f[0].equals("c")) loc = new SanctuaryLocation(Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]));
                else if (f[0].equals("p")) pl = f;
                else if (f[0].equals("v")) { vAttempt = Math.max(0, Integer.parseInt(f[1])); vPenalty = Math.max(0, Integer.parseInt(f[2])); hasV = true; }
            } catch (RuntimeException ignored) { }
        }
        if (loc == null) return null;
        if (pl != null) for (int i = 1; i < pl.length; i++) {
            try { int s = Integer.parseInt(pl[i].trim()); if (s >= 0 && s < loc.slots) loc.placed.set(s); } catch (NumberFormatException ignored) { }
        }
        if (hasV) { loc.validated = true; loc.attempt = vAttempt; loc.penalty = vPenalty; }
        else if (loc.placed.cardinality() > 0) loc.validated = true;   // built by 6.2: keep it where it is
        return loc;
    }
}
