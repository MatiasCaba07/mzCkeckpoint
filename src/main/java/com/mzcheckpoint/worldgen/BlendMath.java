package com.mzcheckpoint.worldgen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.LongPredicate;

/** Pure logic of RegionBlending (no Minecraft classes): noise, distances, surface-class decisions, leaf reach. Everything is a function of (seed, x, z): same input, same output. */
final class BlendMath {
    private BlendMath() {}

    // surface classes
    static final int SAND = 0, RED_SAND = 1, GRASS = 2, GRAVEL = 3, STONE = 4, OTHER = 5, CLASSES = 6;
    static final int KEEP = 0, TO_CLASS = 1, INTERMEDIATE = 2;
    record Decision(int kind, int cls) {}

    // ---- noise
    static long mix(long h) {
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33;
        return h;
    }
    /** White noise in [0,1). */
    static double hash01(long seed, int x, int z, int salt) {
        return (mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L)) >>> 11) * 0x1.0p-53;
    }
    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    /** Smooth value noise in [0,1) with the given lattice scale. */
    static double value(long seed, double x, double z, int scale, int salt) {
        double fx = x / scale, fz = z / scale;
        int x0 = (int) Math.floor(fx), z0 = (int) Math.floor(fz);
        double tx = smooth(fx - x0), tz = smooth(fz - z0);
        double a = hash01(seed, x0, z0, salt), b = hash01(seed, x0 + 1, z0, salt), c = hash01(seed, x0, z0 + 1, salt), d = hash01(seed, x0 + 1, z0 + 1, salt);
        return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz;
    }
    /** Three octaves (scales 4, 9, 21: no common period), in [0,1). */
    static double fbm(long seed, int x, int z, int salt) {
        return 0.5 * value(seed, x, z, 4, salt) + 0.3 * value(seed, x, z, 9, salt + 1) + 0.2 * value(seed, x, z, 21, salt + 2);
    }

    // ---- distances
    /** Approximate Euclidean distance (chamfer 1 / 1.41) to the nearest true cell; 0 on true cells; large where none exists. */
    static float[][] distance(boolean[][] mask) {
        int w = mask.length, h = mask[0].length;
        float[][] d = new float[w][h];
        final float INF = 1e6f, D = 1.4142f;
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) d[i][j] = mask[i][j] ? 0 : INF;
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) {
            float v = d[i][j];
            if (i > 0) v = Math.min(v, d[i - 1][j] + 1);
            if (j > 0) v = Math.min(v, d[i][j - 1] + 1);
            if (i > 0 && j > 0) v = Math.min(v, d[i - 1][j - 1] + D);
            if (i > 0 && j < h - 1) v = Math.min(v, d[i - 1][j + 1] + D);
            d[i][j] = v;
        }
        for (int i = w - 1; i >= 0; i--) for (int j = h - 1; j >= 0; j--) {
            float v = d[i][j];
            if (i < w - 1) v = Math.min(v, d[i + 1][j] + 1);
            if (j < h - 1) v = Math.min(v, d[i][j + 1] + 1);
            if (i < w - 1 && j < h - 1) v = Math.min(v, d[i + 1][j + 1] + D);
            if (i < w - 1 && j > 0) v = Math.min(v, d[i + 1][j - 1] + D);
            d[i][j] = v;
        }
        return d;
    }

    /** 1 inside the footprint (d = 0), falling smoothly to 0 at the edge of the zone. */
    static double strength(double dist, int zone) { return 1 - smooth(dist / zone); }

    // ---- surface classes
    static boolean compatible(int a, int b) {
        if (a == b || a == OTHER || b == OTHER || a == STONE || b == STONE) return false;
        return true;   // sand, red sand, grass/dirt and gravel blend with each other
    }
    private static boolean earth(int a) { return a == GRASS; }

    /**
     * What a column of class own becomes, given the class counts of its neighbours (radius 6 samples) and independent noise values in [0,1).
     * Probability grows with the share of the other class and with strength; low-frequency noise makes it clump; the middle of a sand/grass border gets patches of dirt.
     */
    static Decision decide(int own, int[] counts, int total, double strength, double white, double low, double white2) {
        if (own == OTHER || own == STONE || total <= 0 || strength <= 0) return new Decision(KEEP, own);
        int best = -1;
        for (int c = 0; c < CLASSES; c++) if (c != own && compatible(own, c) && counts[c] > 0 && (best < 0 || counts[c] > counts[best])) best = c;
        if (best < 0) return new Decision(KEEP, own);
        double fb = (double) counts[best] / total;
        if ((earth(own) != earth(best)) && fb >= 0.2 && fb <= 0.8 && white2 < 0.18 * strength) return new Decision(INTERMEDIATE, best);
        double p = Math.max(0, Math.min(0.85, fb * 1.1 * strength * (0.6 + 0.8 * low)));
        return white < p ? new Decision(TO_CLASS, best) : new Decision(KEEP, own);
    }

    /** A one-block mound is allowed only where it sits on a lip: every horizontal neighbour is at the same height or higher, and the ground is not water. */
    static boolean moundOk(int h, int n, int s, int e, int w) { return n >= h && s >= h && e >= h && w >= h && h > 0; }

    // ---- leaves
    static long pack(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFFL); }
    static int ux(long p) { return (int) (p >> 38); }
    static int uy(long p) { return (int) (p << 52 >> 52); }
    static int uz(long p) { return (int) (p << 26 >> 38); }

    private static final int[][] DIRS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /**
     * Vanilla leaf decay rule: positions reachable from the sources in at most maxDepth steps through cells accepted by passable. Sources are not returned.
     * Used to decide which cut leaves of a surviving tree may come back (same criterion RegionCleanup uses to remove orphans).
     */
    static Set<Long> reach(Set<Long> sources, LongPredicate passable, int maxDepth) {
        Set<Long> seen = new HashSet<>(sources), out = new HashSet<>();
        List<Long> cur = new ArrayList<>(sources), next = new ArrayList<>();
        for (int depth = 1; depth <= maxDepth && !cur.isEmpty(); depth++) {
            for (long p : cur) for (int[] d : DIRS) {
                long n = pack(ux(p) + d[0], uy(p) + d[1], uz(p) + d[2]);
                if (seen.contains(n) || !passable.test(n)) continue;
                seen.add(n); out.add(n); next.add(n);
            }
            List<Long> t = cur; cur = next; next = t; next.clear();
        }
        return out;
    }
}
