package com.mzcheckpoint.leviathan;

/** Pure rule for the structure keep-out around the Great Tree (see StructureKeepOutMixin). */
public final class BattleKeepOut {
    private BattleKeepOut() {}
    public static final int RADIUS = 380;                              // blocks around the tree axis (about the arena plus the approach of the whale)
    /** Tree axis {x, z}: the real tree of the map, otherwise the validated Great Tree site; null (not known yet) = no keep-out. */
    private static int[] axis() {
        try {
            if (com.mzcheckpoint.map.RezeroMap.active()) return new int[] {com.mzcheckpoint.map.MapTree.AXIS_X, com.mzcheckpoint.map.MapTree.AXIS_Z};
            net.minecraft.core.BlockPos c = com.mzcheckpoint.lifaus.LifausService.centre();
            return c == null ? null : new int[] {c.getX(), c.getZ()};
        } catch (Throwable t) { return null; }
    }

    public static boolean blocks(String structureId, int x, int z) {
        int[] a = axis();
        if (a == null || structureId == null || structureId.startsWith("mzcheckpoint:")) return false;
        long dx = x - a[0], dz = z - a[1];
        return dx * dx + dz * dz <= (long) RADIUS * RADIUS;
    }
}
