package com.mzcheckpoint.garden;

/**
 * Pure geometry of the Garden of Echidna (no Minecraft imports; tested by tools/.../GardenPlanSim).
 * Reference image: a smooth, saturated-green dome hill under a huge blue sky; on top a white iron table, two facing chairs,
 * a pot of lilac hydrangeas with two cups and a white-lavender lace parasol with a pointed finial. Nothing else.
 * Coordinates: dx/dz relative to the hill centre, dy relative to {@link #SURFACE_Y} (the centre grass block is dy 0).
 */
public final class GardenPlan {
    public static final int VERSION = 2;   // 2: table, tea set and parasol moved TABLE_DZ blocks south so the pole no longer hides Echidna's face from the player's chair
    public static final int SURFACE_Y = 128;        // world Y of the centre grass block (high: sky and clouds around)
    public static final int R = 70;                 // radius of the sphere the dome is cut from
    public static final int A = 44;                 // dome footprint radius (cap height 16)
    public static final int H = 16, DEPTH = 14;     // cap height; extra depth of the soil bowl under the hill
    public static final int SCENE_TOP = 9;
    public static final double[] ARRIVAL = {0.5, 1.0, 5.5};   // dx, dy(feet), dz: south of the table, facing north
    public static final float ARRIVAL_YAW = 180F;

    public enum Kind { AIR, GRASS, SOIL, TABLE, TEA_SET, CHAIR_EAST, CHAIR_WEST, POLE, LACE, TIP }

    private GardenPlan() {}

    /** Relative Y of the grass block of this column, or Integer.MIN_VALUE outside the hill. Flat (0) within ~8 blocks of the table. */
    public static int surface(int dx, int dz) {
        int r2 = dx * dx + dz * dz;
        if (r2 > A * A) return Integer.MIN_VALUE;
        return (int) Math.round(Math.sqrt((double) R * R - r2) - R);
    }

    /** Lowest soil block of the column (smooth bowl under the hill). */
    public static int bottom(int dx, int dz) {
        double fr = (double) (dx * dx + dz * dz) / (A * A);
        return (int) Math.floor(-H - DEPTH * (1.0 - fr));
    }

    /** The table, tea set, pole and parasol are centred this many blocks south of the chairs' axis (the chairs stay at dz 0 and face each other past the table). */
    public static final int TABLE_DZ = 1;

    public static Kind kindAt(int dx, int dy, int dz) {
        int s = surface(dx, dz);
        if (s == Integer.MIN_VALUE) return Kind.AIR;
        int d2 = dx * dx + dz * dz;
        int tz = dz - TABLE_DZ, t2 = dx * dx + tz * tz;      // distance terms relative to the table
        if (dy >= 1) {                                   // the tea party
            if (dx == 0 && tz == 0) {
                if (dy == 1) return Kind.TABLE;
                if (dy == 2) return Kind.TEA_SET;
                if (dy >= 3 && dy <= 5) return Kind.POLE;
                if (dy >= 6 && dy <= 8) return t2 <= 2 ? Kind.LACE : Kind.AIR;
                if (dy == 9) return Kind.TIP;
            }
            if (dz == 0 && dy == 1 && dx == -2) return Kind.CHAIR_EAST;   // Subaru's side: faces the table
            if (dz == 0 && dy == 1 && dx == 2) return Kind.CHAIR_WEST;    // Echidna's side
            if (dy == 6 && t2 <= 13) return Kind.LACE;                    // parasol: stepped cone, wide skirt
            if (dy == 7 && t2 <= 7) return Kind.LACE;
            if (dy == 8 && t2 <= 2) return Kind.LACE;
            return Kind.AIR;
        }
        if (dy == s) return Kind.GRASS;
        if (dy < s && dy >= bottom(dx, dz)) return Kind.SOIL;
        return Kind.AIR;
    }
}
