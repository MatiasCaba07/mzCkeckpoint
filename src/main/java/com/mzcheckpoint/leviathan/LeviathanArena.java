package com.mzcheckpoint.leviathan;

import com.mzcheckpoint.lifaus.LifausService;
import com.mzcheckpoint.map.MapTree;
import com.mzcheckpoint.map.RezeroMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Arena rules of the White Whale. ROOT CAUSE of "the whale never attacks / flies away": the Great Tree (crown Y69..207, X80..211, Z-1350..-1230) counts as
 * ground for Heightmap.MOTION_BLOCKING and blocks Level#canSeeSky, so (a) every attack was cancelled while the player stood under the crown and (b) the
 * whale's terrain clearance forced it above Y207. Here "ground" ignores the tree and the whale (inside the tree box only) does not collide with the tree.
 * Pure helpers (no world access) are unit-tested in tools/.../ArenaSim.
 */
public final class LeviathanArena {
    private LeviathanArena() {}

    /** Whale must stay within this horizontal radius of the arena centre; targets are pulled back inside. */
    public static final double RADIUS = 130.0, SOFT = 100.0;
    /** The tree box is inflated horizontally by this much for "the tree covers this player". */
    public static final int TREE_MARGIN = 12;

    /** Arena centre (tree axis in map worlds, encounter site otherwise); null when unknown. */
    public static Vec3 centre() {
        if (RezeroMap.active()) return new Vec3(MapTree.AXIS_X + 0.5, MapTree.BASE_Y, MapTree.AXIS_Z + 0.5);
        BlockPos c = LifausService.centre();
        return c == null ? null : new Vec3(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
    }

    /** True when (x,z) is under/around the real tree (map worlds only). */
    public static boolean underTree(double x, double z) {
        return RezeroMap.active() && ArenaMath.inFootprint(x, z, MapTree.X0, MapTree.X1, MapTree.Z0, MapTree.Z1, TREE_MARGIN);
    }

    /** True when the whale body at this position is inside the tree box (it flies through the foliage there instead of bumping into it). */
    public static boolean insideTreeBox(double x, double y, double z) {
        return RezeroMap.active() && MapTree.inBox((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    /** Terrain height ignoring the tree crown: inside the tree footprint the ground is the stump level, elsewhere the normal heightmap. */
    public static double groundY(Level level, double x, double z) {
        if (underTree(x, z)) return MapTree.BASE_Y;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
    }

    /** A player can dodge an attack when the sky is open above them OR they stand under the tree crown (the whale flies through the foliage). */
    public static boolean exposed(Level level, BlockPos p) { return underTree(p.getX() + 0.5, p.getZ() + 0.5) || level.canSeeSky(p); }

    public static Vec3 clamp(Vec3 t, double radius) {
        Vec3 c = centre();
        if (c == null || t == null) return t;
        double[] r = ArenaMath.clamp(c.x, c.z, t.x, t.y, t.z, radius);
        return new Vec3(r[0], r[1], r[2]);
    }

    public static boolean outside(Vec3 p, double radius) { Vec3 c = centre(); return c != null && Math.hypot(p.x - c.x, p.z - c.z) > radius; }
}
