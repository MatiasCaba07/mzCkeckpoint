package com.mzcheckpoint.lifaus;

/**
 * Arena of the Great Tree (pure): ruins, standing stones and a worn paving ring around the trunk. Every column is a function of
 * (seed, dx, dz) so it can be dressed chunk by chunk, once, without ever depending on neighbours. Nothing inside {@value #INNER} blocks
 * of the axis (roots reach 36, canopy shadow area stays open for the boss), no ruin or stone inside the fall corridor, nothing beyond {@value #RADIUS}.
 *
 * Column = {@code int[HMAX + 1]}: [0] = replacement of the ground block (paving, 0 none), [1 + dy] = block at dy above the ground.
 * Kinds: BRICK, MOSSY, CRACKED, CHISELED, SLAB, WALL, LANTERN, RUBBLE (mapped to vanilla blocks by the service).
 * Features: paving ring (r 38-41, with gaps), 8 standing stones (r 56, 6 high, lantern on top, 22.5 deg off the axes), 6 ruined wall
 * segments with broken end pillars (r 64-92), rubble scattered around them.
 */
public final class LifausArena {
    private LifausArena() {}

    public static final int RADIUS = 100, INNER = 37, HMAX = 8;
    public static final int BRICK = 1, MOSSY = 2, CRACKED = 3, CHISELED = 4, SLAB = 5, WALL = 6, LANTERN = 7, RUBBLE = 8;
    public static final int STONES = 8, RUINS = 6;
    private static final double STONE_R = 56;

    private static long cacheSeed = Long.MIN_VALUE; private static int cacheQ = -1; private static double[][] cacheRuins;

    private static int h(long seed, int a, int b, int c) { return GreatTreeModel.h(seed, a, b, c); }

    /** Ruin centres {x, z, tangent angle} avoiding the fall corridor (|lateral| >= 16 on the fall side). */
    static synchronized double[][] ruins(long seed, int fx, int fz) {
        int q = fx * 2 + fz;
        if (cacheRuins != null && cacheSeed == seed && cacheQ == q) return cacheRuins;
        double[][] out = new double[RUINS][];
        int n = 0, i = 0;
        while (n < RUINS && i < 200) {
            int hh = h(seed, i, 41, 3); i++;
            double ang = (hh % 3600) / 10.0 * Math.PI / 180.0, rad = 64 + (h(seed, i, 42, 5) % 29);
            double x = Math.cos(ang) * rad, z = Math.sin(ang) * rad;
            double s = x * fx + z * fz, lat = Math.abs(-x * fz + z * fx);
            if (s > 0 && lat < 20) continue;                     // corridor + margin for the 4-long half wall
            boolean ok = true;
            for (int k = 0; k < n; k++) if (Math.hypot(out[k][0] - x, out[k][1] - z) < 26) ok = false;
            if (!ok) continue;
            out[n++] = new double[] {x, z, ang + Math.PI / 2};
        }
        for (; n < RUINS; n++) out[n] = new double[] {9999, 9999, 0};   // not enough room: ruin simply absent
        cacheSeed = seed; cacheQ = q; cacheRuins = out;
        return out;
    }

    /** Centres of the standing stones (relative to the axis, rounded to blocks). */
    public static int[][] stones(int fx, int fz) {
        int[][] s = new int[STONES][];
        double base = Math.atan2(fz, fx) + Math.PI / 8;
        for (int k = 0; k < STONES; k++) s[k] = new int[] {(int) Math.round(Math.cos(base + k * Math.PI / 4) * STONE_R), (int) Math.round(Math.sin(base + k * Math.PI / 4) * STONE_R)};
        return s;
    }

    /** @return null when the column holds nothing. */
    public static int[] column(long seed, int dx, int dz, int fx, int fz) {
        double d = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (d < INNER || d > RADIUS) return null;
        int[] c = null;
        if (d >= 38 && d < 41.5 && h(seed, dx, dz, 43) % 100 >= 20) {            // paving ring with gaps
            c = new int[HMAX + 1];
            int r = h(seed, dx, dz, 44) % 100;
            c[0] = r < 50 ? BRICK : r < 78 ? MOSSY : CRACKED;
        }
        if (d >= 53 && d <= 59) for (int[] s : stones(fx, fz)) {                   // standing stones
            int ox = dx - s[0], oz = dz - s[1];
            if (Math.abs(ox) > 1 || Math.abs(oz) > 1) continue;
            c = new int[HMAX + 1];
            if (ox == 0 && oz == 0) {
                for (int y = 0; y < 5; y++) c[1 + y] = (y == 2) ? CHISELED : (y % 2 == 0 ? MOSSY : BRICK);
                c[1 + 5] = LANTERN;
            } else {
                c[1] = ((ox + oz) & 1) == 0 ? SLAB : RUBBLE;
            }
            return c;
        }
        if (d >= 56) {
            double[][] rs = ruins(seed, fx, fz);
            for (int k = 0; k < RUINS; k++) {
                double rx = dx - rs[k][0], rz = dz - rs[k][1];
                if (Math.abs(rx) > 12 || Math.abs(rz) > 12) continue;
                double ca = Math.cos(rs[k][2]), sa = Math.sin(rs[k][2]);
                double u = rx * ca + rz * sa, v = -rx * sa + rz * ca;            // u along the wall, v across it
                int hv = h(seed, dx, dz, 45 + k);
                if (Math.abs(v) < 1.0 && Math.abs(u) <= 4.5) {                    // the wall
                    int ht = 1 + h(seed, (int) Math.floor(u / 1.5), k, 46) % 4;
                    if (h(seed, dx, dz, 47) % 100 < 12) ht = Math.max(0, ht - 2);
                    if (ht > 0) {
                        c = new int[HMAX + 1];
                        for (int y = 0; y < ht; y++) { int r = h(seed, dx, y, 48 + k) % 100; c[1 + y] = r < 40 ? MOSSY : r < 75 ? BRICK : CRACKED; }
                        if (ht >= 2 && hv % 3 == 0) c[1 + ht - 1] = SLAB;
                        return c;
                    }
                } else if (Math.abs(v) < 1.6 && Math.abs(Math.abs(u) - 5.8) < 0.7) {   // broken end pillars (1x1, 3-5 high)
                    c = new int[HMAX + 1];
                    int ht = 3 + h(seed, k, (int) Math.signum(u), 49) % 3;
                    for (int y = 0; y < ht; y++) c[1 + y] = y == 1 ? CHISELED : (y % 2 == 0 ? MOSSY : CRACKED);
                    return c;
                } else if (Math.hypot(u, v) < 8 && hv % 9 == 0) {                          // rubble
                    c = new int[HMAX + 1]; c[1] = RUBBLE; return c;
                }
            }
        }
        return c;
    }
}
