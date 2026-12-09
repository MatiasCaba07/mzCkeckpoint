package com.mzcheckpoint.lifaus;

import com.mzcheckpoint.barrier.SiteRules;

/**
 * Where the Great Tree stands (pure). One site per world, derived from the seed and checked against the terrain the world generator would
 * make (no chunks are loaded). RULES v3: NO natural Plains is searched any more. The site is any dry, moderately even 400 x 400 area (no water, nothing under the sea,
 * relief within the constants); {@link LifausTerrain} levels it and the service creates the exclusive biome there, no important zone (Sanctuary, crystal-protected villages, cult sites) and no village nearby.
 * A candidate that fails is DISCARDED and the next one is tried; the terrain is never altered and there is no "least bad" fallback:
 * if no candidate fits, nothing is built (the search simply continues, see {@link #search}).
 * Candidates are 600..6000 blocks from the origin (deterministic per seed, golden-angle spread).
 */
public final class LifausSite {
    private LifausSite() {}

    /** Version of the selection rules; stored in the data file. Sites saved under older rules and still unbuilt are chosen again. */
    public static final int RULES = 5;
    /** The site is searched on a ring ~5000 blocks from (0,0): distance RING_MIN..RING_MIN+RING_SPAN. */
    public static final int RING_MIN = 4800, RING_SPAN = 400;
    public static final int MIN_DIST = 600, SPAN_DIST = 5400, MAX_CANDIDATES = 1500;
    public static final int HALF = 200;                 // area = (2*HALF)^2 = 400 x 400
    public static final int GRID = 25;                  // sample spacing over the area (17 x 17 samples)
    public static final int TREE_RADIUS = 44;
    public static final int INNER_RADIUS = 24, INNER_MAX_RANGE = 12;
    public static final int AREA_MAX_RANGE = 30, STEP_MAX = 10;   // max height range over the whole area; max difference between neighbouring samples
    public static final double MAX_WET = 0.02;
    public static final int MAX_BASE = 150;
    public static final int CORRIDOR_START = 24, CORRIDOR_LEN = 168, CORRIDOR_HALF = 32;
    public static final int VILLAGE_CLEAR = 300;        // no village (found by the world generator's structure placement) within this distance of the centre

    /** Terrain as the world generator would make it, plus its biome. Implemented over the real generator in LifausService. */
    public interface Land extends SiteRules.Terrain {
        /** Unused since rules v3 (the biome is created, not searched); kept so older callers still compile. */
        default int biome(int x, int z) { return 2; }
        /** True when the natural biome at the point is a Plains. Default true (tests). */
        default boolean plains(int x, int z) { return true; }
        /** True when a village (or similar must-avoid structure) is within {@code radius} of the point. Called last, only for candidates that passed every cheap check. */
        default boolean structureNear(int x, int z, int radius) { return false; }
    }

    /** Places that must stay clear (Sanctuary, spawn, protected villages, cult sites...). Supplied by the service, which knows the live world. */
    public interface Avoid { boolean blocked(int x, int z); }
    /** Every sample of the whole area (plus a margin) must be free of important zones. */
    public static final int CLEAR_RADIUS = HALF + 24;

    static String blockedPoint(Avoid a, int cx, int cz) {
        if (a == null) return null;
        for (int dx = -CLEAR_RADIUS; dx <= CLEAR_RADIUS; dx += 40)
            for (int dz = -CLEAR_RADIUS; dz <= CLEAR_RADIUS; dz += 40)
                if ( a.blocked(cx + dx, cz + dz)) return (cx + dx) + "," + (cz + dz);
        return null;
    }

    public record Verdict(boolean ok, int penalty, String reason, int baseY, int fallQuarter) {}
    public record Choice(int cx, int cz, int attempt, int penalty, boolean fit, String reason, int baseY, int fallQuarter) {}

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** The i-th candidate centre {x, z}: golden-angle spread on the ring about 5000 blocks from the origin (aligned to 16). */
    public static int[] candidate(long seed, int i) {
        int n = Math.max(0, i);
        long h = mix(seed ^ 0x4C49464155535F31L);
        double ang = (h >>> 11) * (1.0 / (1L << 53)) * 2.0 * Math.PI + n * 2.399963229728653;
        long h2 = mix(h + 0x9E3779B97F4A7C15L * (n + 1));
        double dist = RING_MIN + Math.floorMod(h2, (long) RING_SPAN);
        return new int[] {(int) Math.round(Math.cos(ang) * dist / 16.0) * 16, (int) Math.round(Math.sin(ang) * dist / 16.0) * 16};
    }

    /** Quarter -> unit vector {fx, fz}: 0=+X (east), 1=+Z (south), 2=-X (west), 3=-Z (north). */
    public static int[] dir(int quarter) {
        return switch (Math.floorMod(quarter, 4)) { case 0 -> new int[] {1, 0}; case 1 -> new int[] {0, 1}; case 2 -> new int[] {-1, 0}; default -> new int[] {0, -1}; };
    }

    public static String dirName(int quarter) {
        return switch (Math.floorMod(quarter, 4)) { case 0 -> "este"; case 1 -> "sur"; case 2 -> "oeste"; default -> "norte"; };
    }

    /** Cost of the fall corridor in one direction (0 = clear dry ground at about the same height). */
    public static int corridorPenalty(SiteRules.Terrain t, int cx, int cz, int quarter, int baseY) {
        int[] d = dir(quarter);
        int pen = 0;
        for (int s = CORRIDOR_START; s <= CORRIDOR_START + CORRIDOR_LEN; s += 16)
            for (int l = -CORRIDOR_HALF; l <= CORRIDOR_HALF; l += 16) {
                int x = cx + d[0] * s - d[1] * l, z = cz + d[1] * s + d[0] * l;
                int f = t.floor(x, z), sf = t.surface(x, z);
                if (sf > f) pen += 8;
                if (f < t.seaLevel()) pen += 4;
                if (Math.abs(f - baseY) > 24) pen += 3;
                if (f > baseY + 40) pen += 6;
            }
        return pen;
    }

    public static Verdict evaluate(long seed, Land t, int cx, int cz) { return evaluate(seed, t, cx, cz, null); }

    public static Verdict evaluate(long seed, Land t, int cx, int cz, Avoid avoid) {
        // The old 400 x 400 suitability rules (dry, level, no water...) are gone: the area is only used to clear trees.
        // Requirements: natural Plains at the centre, no important zone, no village.
        if (!t.plains(cx, cz)) return new Verdict(false, 60000, "no es Plains en " + cx + "," + cz, 64, 0);
        String bp = blockedPoint(avoid, cx, cz);
        if (bp != null) return new Verdict(false, 100000, "zona importante cerca (" + bp + ")", 64, 0);
        if (t.structureNear(cx, cz, VILLAGE_CLEAR)) return new Verdict(false, 300, "aldea cercana", 64, 0);
        int base = Math.max(t.seaLevel() + 1, t.floor(cx, cz));
        return new Verdict(true, 0, "ok (Plains, suelo y=" + base + ")", base, 0);
    }

    /** Result of a (possibly partial) search: {@code found} is null when nothing fitted in the candidates examined; {@code next} is where to continue. */
    public record Search(Choice found, int next, int tested, String lastReason) {}

    /**
     * Examines candidates {@code start..} until one fits, {@code maxTries} were examined or the deadline passed (at least one is always examined).
     * Never returns an unfit site. Deterministic: the same seed and terrain always give the same first fitting candidate.
     */
    public static Search search(long seed, Land t, Avoid avoid, int start, int maxTries, long deadlineNanos) {
        int i = Math.max(0, start), tested = 0; String last = "";
        while (i < MAX_CANDIDATES && tested < Math.max(1, maxTries)) {
            if (tested > 0 && deadlineNanos != 0 && System.nanoTime() > deadlineNanos) break;
            int[] c = candidate(seed, i);
            Verdict v;
            try { v = evaluate(seed, t, c[0], c[1], avoid); }
            catch (RuntimeException e) { v = new Verdict(false, 100000, "error: " + e, 64, 0); }
            tested++; last = c[0] + "," + c[1] + ": " + v.reason();
            if (v.ok()) return new Search(new Choice(c[0], c[1], i, v.penalty(), true, v.reason(), v.baseY(), v.fallQuarter()), i + 1, tested, last);
            i++;
        }
        return new Search(null, i, tested, last);
    }

    /** Convenience for tests: the first fitting candidate among {@code tries} (null if none; never an unfit site). */
    public static Choice choose(long seed, Land t, int tries, Avoid avoid, int start) { return search(seed, t, avoid, start, tries, 0).found(); }
    public static Choice choose(long seed, Land t, int tries) { return choose(seed, t, tries, null, 0); }
}
