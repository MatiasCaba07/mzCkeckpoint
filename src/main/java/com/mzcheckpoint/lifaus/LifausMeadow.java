package com.mzcheckpoint.lifaus;

/**
 * Dressing of the Plains of Lifaus around the Great Tree (pure): what each ground column of the meadow gets. The service only
 * applies it to ordinary natural ground with free air above, once per chunk, so it never touches anything built by a player
 * and never cuts a tree. Everything is a deterministic function of (seed, x, z), so a lost progress file repeats the same result.
 *
 * Layers: rooted dirt and a little moss under the canopy (d < 42), a winding worn path that leads to the resonance plate
 * (along the fall direction), wildflower clusters (one colour per 8x8 cell, a few strays), short grass and ferns, and rare
 * boulders. Nothing within {@value #CLEAR} blocks of the axis (the trunk flare).
 * Cell code: {@code ground | plant << 4}.
 */
public final class LifausMeadow {
    private LifausMeadow() {}

    public static final int RADIUS = 110, CLEAR = 13;
    public static final int G_NONE = 0, G_ROOTED = 1, G_PATH = 2, G_MOSS = 3;
    public static final int P_NONE = 0, P_DANDELION = 1, P_OXEYE = 2, P_BLUET = 3, P_WHITE_TULIP = 4, P_CORNFLOWER = 5, P_LILY = 6, P_GRASS = 7, P_FERN = 8, P_BOULDER = 9;
    public static final int FLOWER_TYPES = 6;

    public static int ground(int cell) { return cell & 15; }
    public static int plant(int cell) { return cell >> 4; }

    private static int h(long seed, int a, int b, int c) { return GreatTreeModel.h(seed, a, b, c); }

    /** Lateral offset of the winding path from the straight axis at distance s along it (blocks). */
    public static double pathWind(double s) { return 1.8 * Math.sin(s * 0.07) + 0.9 * Math.sin(s * 0.19 + 1.3); }

    public static boolean onPath(long seed, int x, int z, int cx, int cz, int fx, int fz) {
        int rx = x - cx, rz = z - cz;
        double s = rx * fx + rz * fz;
        if (s < CLEAR - 1 || s > RADIUS - 8) return false;
        double lat = Math.abs(-rx * fz + rz * fx - pathWind(s));
        return lat < 1.5 + (h(seed, x, z, 21) % 60) / 100.0;
    }

    public static int cell(long seed, int x, int z, int cx, int cz, int fx, int fz) {
        int rx = x - cx, rz = z - cz;
        double d = Math.sqrt((double) rx * rx + (double) rz * rz);
        if (d <= CLEAR || d > RADIUS) return 0;
        int g = G_NONE;
        if (onPath(seed, x, z, cx, cz, fx, fz)) return G_PATH;
        if (d < 30 && h(seed, x, z, 22) % 100 < (30 - d) * 2.2) g = G_ROOTED;
        else if (d < 42 && h(seed, x, z, 23) % 100 < 8) g = G_MOSS;
        if (d < 18) return g;                                         // the root zone stays bare
        int plant = P_NONE;
        double dens = Math.max(0.03, 0.16 - (d - 14) * 0.0011);
        boolean flowerCell = h(seed, x >> 3, z >> 3, 24) % 100 < 55;
        int roll = h(seed, x, z, 25) % 1000;
        if (flowerCell && roll < dens * 2200) {
            int kind = 1 + h(seed, x >> 3, z >> 3, 26) % FLOWER_TYPES;
            plant = h(seed, x, z, 27) % 100 < 15 ? 1 + h(seed, x, z, 28) % FLOWER_TYPES : kind;
        } else if (roll < 120 + (flowerCell ? 0 : 60)) {
            plant = h(seed, x, z, 29) % 100 < 18 ? P_FERN : P_GRASS;
        } else if (d > 30 && h(seed, x, z, 30) % 2400 == 0) {
            plant = P_BOULDER;
        }
        if (g != G_NONE && plant >= P_DANDELION && plant <= P_LILY) plant = P_NONE;   // flowers need plain ground
        return g | (plant << 4);
    }
}
