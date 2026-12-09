package com.mzcheckpoint.map;

/**
 * The real Great Tree of the Re:Zero map (pure). Measured from the region files of the map (MUNDO_BASE.md / ARBOL_MAPA.md), not assumed:
 * trunk = oak_wood (bark on all sides) with an axis at about X 152.5, Z -1287.5; roots flare out at Y 71..80 (X 99..197, Z -1328..-1237);
 * 44,863 trunk/branch blocks Y 71..191; 152,775 leaf blocks Y 69..207 inside X 80..211, Z -1350..-1230 (oak_leaves, a few dark_oak_leaves).
 * The old procedural tree (GreatTreeModel) is NOT used in map worlds; the fall of the real tree is a later step.
 */
public final class MapTree {
    private MapTree() {}

    public static final int AXIS_X = 152, AXIS_Z = -1288, BASE_Y = 72, TRUNK_TOP_Y = 191, CROWN_TOP_Y = 207;
    /** Box that contains every block of the tree (inclusive). The statue of the whale starts above it on the map (Y >= 206, X 105..340, Z -1355..-1105), see MUNDO_BASE.md. */
    public static final int X0 = 80, X1 = 211, Y0 = 69, Y1 = 207, Z0 = -1350, Z1 = -1230;

    /** The stump that stays forever after the fall: trunk/root wood at or below this Y is never removed (roots flare out at Y 71..80). Leaves are removed at every height. */
    public static final int STUMP_TOP_Y = 79;
    public static boolean inBox(int x, int y, int z) { return x >= X0 && x <= X1 && y >= Y0 && y <= Y1 && z >= Z0 && z <= Z1; }

    /** Trunk/branch block of the tree (the bark of the map is oak_wood; stripped or plain logs of other builds are not part of it). */
    public static boolean isTreeBlock(String blockId) {
        return blockId.equals("minecraft:oak_wood") || blockId.equals("minecraft:oak_leaves") || blockId.equals("minecraft:dark_oak_leaves");
    }
}
