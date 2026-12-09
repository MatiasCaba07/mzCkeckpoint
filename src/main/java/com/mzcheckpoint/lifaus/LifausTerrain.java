package com.mzcheckpoint.lifaus;

/**
 * Geometry of the exclusive biome "Bruma de la Corona" (pure, no Minecraft classes): a 400 x 400 square centred on the tree, levelled to the site's
 * ground level, with a {@value #SKIRT}-block skirt that blends back into the natural terrain (so there is no cliff at the border).
 * Offsets are relative to the tree axis: the square covers dx, dz in [-HALF, HALF-1]. Every column is a function of (baseY, natural height, dx, dz) only,
 * so each chunk can be shaped once without looking at its neighbours.
 */
public final class LifausTerrain {
    private LifausTerrain() {}

    public static final int HALF = LifausSite.HALF;          // 200 -> 400 x 400
    public static final int SKIRT = 32;
    public static final int CLEAR_ABOVE = 64;                 // vegetation/trees are cleared up to this height above the new surface
    public static final String BIOME_ID = "bruma_de_la_corona";

    /** Distance outside the square (Chebyshev, in blocks): <= 0 inside the biome square, > 0 outside. */
    public static int outside(int dx, int dz) {
        return Math.max(Math.max(dx, -dx - 1), Math.max(dz, -dz - 1)) - (HALF - 1);
    }

    public static boolean inBiome(int dx, int dz) { return outside(dx, dz) <= 0; }
    public static boolean inRegion(int dx, int dz) { return outside(dx, dz) < SKIRT; }

    /** Final ground height of a column: baseY inside the square, a smooth blend over the skirt, the natural height beyond it. */
    public static int target(int baseY, int natural, int dx, int dz) {
        int e = outside(dx, dz);
        if (e <= 0) return baseY;
        if (e >= SKIRT) return natural;
        double t = e / (double) SKIRT, s = t * t * (3 - 2 * t);
        return (int) Math.round(baseY + (natural - baseY) * s);
    }

    /** True when the chunk has at least one column in the levelled region (square + skirt). */
    public static boolean chunkInRegion(int chx, int chz, int cx, int cz) {
        int x0 = chx * 16 - cx, z0 = chz * 16 - cz;
        return x0 + 15 >= -(HALF + SKIRT - 1) && x0 <= HALF + SKIRT - 2 && z0 + 15 >= -(HALF + SKIRT - 1) && z0 <= HALF + SKIRT - 2;
    }

    /** Biome is assigned per 4x4 cell (Minecraft stores biomes at that resolution): a cell belongs to the biome when its centre is inside the square. */
    public static boolean biomeCell(int cellX, int cellZ, int cx, int cz) { return inBiome(cellX * 4 + 2 - cx, cellZ * 4 + 2 - cz); }

    /** Ambient mist of the biome (0..{@link #AMBIENT}): constant inside the square, fading to 0 over the last 24 blocks outside it. */
    public static final double AMBIENT = 0.40;
    public static double ambientFog(int dx, int dz) {
        int e = outside(dx, dz);
        if (e <= 0) return AMBIENT;
        if (e >= 24) return 0;
        double t = 1 - e / 24.0;
        return AMBIENT * t * t * (3 - 2 * t);
    }
}
