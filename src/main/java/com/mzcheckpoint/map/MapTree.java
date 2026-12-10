package com.mzcheckpoint.map;

/**
 * The real Great Tree of the Re:Zero map (pure). Measured from the region files of the map (MUNDO_BASE.md / ARBOL_MAPA.md), not assumed:
 * trunk = oak_wood (bark on all sides) with an axis at about X 152.5, Z -1287.5; roots flare out at Y 71..80 (X 99..197, Z -1328..-1237);
 * 44,863 trunk/branch blocks Y 71..191; 152,775 leaf blocks Y 69..207 inside X 80..211, Z -1350..-1230 (oak_leaves, a few dark_oak_leaves).
 * The old procedural tree (GreatTreeModel) is NOT used in map worlds; the fall of the real tree is a later step.
 */
public final class MapTree {
    private MapTree() {}

    private static final int B_AXIS_X = 152, B_AXIS_Z = -1288, B_BASE_Y = 72, B_TRUNK_TOP_Y = 191, B_CROWN_TOP_Y = 207;
    private static final int B_X0 = 80, B_X1 = 211, B_Y0 = 69, B_Y1 = 207, B_Z0 = -1350, B_Z1 = -1230, B_STUMP_TOP_Y = 79;
    /** Corner of the box as stored in great_tree.bin (coordinates of the map's own world, never shifted). */
    public static final int ORG_X0 = B_X0, ORG_Y0 = B_Y0, ORG_Z0 = B_Z0;

    /** WORLD coordinates. Equal to the map's own in a template world; in a RezeroMap (regions) world {@link #shift} moves them rigidly, once, at server start (see MapFrame). */
    public static volatile int AXIS_X = B_AXIS_X, AXIS_Z = B_AXIS_Z, BASE_Y = B_BASE_Y, TRUNK_TOP_Y = B_TRUNK_TOP_Y, CROWN_TOP_Y = B_CROWN_TOP_Y;
    /** Box that contains every block of the tree (inclusive). The statue of the whale starts above it on the map (Y >= 206, X 105..340, Z -1355..-1105), see MUNDO_BASE.md. */
    public static volatile int X0 = B_X0, X1 = B_X1, Y0 = B_Y0, Y1 = B_Y1, Z0 = B_Z0, Z1 = B_Z1;
    /** The stump that stays forever after the fall: trunk/root wood at or below this Y is never removed (roots flare out at Y 71..80). Leaves are removed at every height. */
    public static volatile int STUMP_TOP_Y = B_STUMP_TOP_Y;
    /** Current displacement from the map's own coordinates (what {@link #shift} was given). */
    public static volatile int SHIFT_X, SHIFT_Y, SHIFT_Z;

    public static synchronized void shift(int dx, int dy, int dz) {
        SHIFT_X = dx; SHIFT_Y = dy; SHIFT_Z = dz;
        AXIS_X = B_AXIS_X + dx; AXIS_Z = B_AXIS_Z + dz; BASE_Y = B_BASE_Y + dy; TRUNK_TOP_Y = B_TRUNK_TOP_Y + dy; CROWN_TOP_Y = B_CROWN_TOP_Y + dy;
        X0 = B_X0 + dx; X1 = B_X1 + dx; Y0 = B_Y0 + dy; Y1 = B_Y1 + dy; Z0 = B_Z0 + dz; Z1 = B_Z1 + dz; STUMP_TOP_Y = B_STUMP_TOP_Y + dy;
    }

    public static boolean inBox(int x, int y, int z) { return x >= X0 && x <= X1 && y >= Y0 && y <= Y1 && z >= Z0 && z <= Z1; }

    /** Trunk/branch block of the tree (the bark of the map is oak_wood; stripped or plain logs of other builds are not part of it). */
    public static boolean isTreeBlock(String blockId) {
        return blockId.equals("minecraft:oak_wood") || blockId.equals("minecraft:oak_leaves") || blockId.equals("minecraft:dark_oak_leaves");
    }
}
