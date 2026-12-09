package com.mzcheckpoint.crystal;

/** Central constants of the perimeter crystal system (no Minecraft imports). Everything tunable lives here. */
public final class CrystalRules {
    private CrystalRules() {}

    /** Maximum horizontal distance between two consecutive crystals of a perimeter. */
    public static final int MAX_SEGMENT = 32;
    /** Minimum distance between consecutive crystals (stops tiny clusters from counting as a perimeter). */
    public static final int MIN_SEGMENT = 4;
    /** Maximum height difference between consecutive crystals (the check is horizontal; this only tolerates uneven terrain). */
    public static final int MAX_ADJACENT_DY = 24;
    /** Segments per side for levels 1..4 (4, 8, 16, 32 crystals). */
    public static final int[] SEGS = {1, 2, 4, 8};
    /** Mabeasts keep this many blocks away from an active perimeter, and when leaving they aim this far beyond it. */
    public static final int FLEE_MARGIN = 5, FLEE_PUSH = 6;
    /** Spatial index padding (must be >= FLEE_MARGIN). */
    public static final int INDEX_MARGIN = 8;

    public static int crystalsOf(int segs) { return 4 * segs; }
    public static int levelOf(int segs) { for (int i = 0; i < SEGS.length; i++) if (SEGS[i] == segs) return i + 1; return 0; }
    public static boolean validSegs(int s) { return levelOf(s) > 0; }
    /** Largest possible side of a perimeter with this many segments per side. */
    public static int maxSide(int segs) { return segs * MAX_SEGMENT; }
}
