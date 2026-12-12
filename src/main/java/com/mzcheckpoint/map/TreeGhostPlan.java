package com.mzcheckpoint.map;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure plan of the VISIBLE falling tree: the real tree (manifest) is coarsened into cubes of {@link #CELL} blocks; each occupied cube becomes one block display that tilts rigidly about the
 * stump (pivot) towards +X while the real blocks are removed layer by layer underneath it. Pure maths only (no Minecraft types), unit-tested in tools/.../TreeGhostSim.
 */
public final class TreeGhostPlan {
    private TreeGhostPlan() {}

    public static final int CELL = 6;
    /** Minimum blocks of the tree inside a cube for it to be drawn (6 of 216: also keeps thin branches). */
    public static final int MIN_BLOCKS = 6;

    /** What the plan needs from the tree: wood/leaf per block. */
    public interface Tree { boolean wood(int x, int y, int z); boolean leaf(int x, int y, int z); }

    /** {ox, oy, oz} = corner of the cube relative to the pivot; wood = trunk/branch cube (otherwise leaves). */
    public record Cell(double ox, double oy, double oz, boolean wood) {}

    /** All cubes above the stump (wood) / anywhere (leaves) inside box [x0..x1]x[y0..y1]x[z0..z1]; pivot = foot of the trunk. */
    public static List<Cell> build(Tree t, int x0, int x1, int y0, int y1, int z0, int z1, int stumpTop, double px, double py, double pz) {
        List<Cell> r = new ArrayList<>();
        for (int y = stumpTop + 1; y <= y1; y += CELL) for (int x = x0; x <= x1; x += CELL) for (int z = z0; z <= z1; z += CELL) {
            int w = 0, l = 0;
            for (int dy = 0; dy < CELL && y + dy <= y1; dy++) for (int dx = 0; dx < CELL && x + dx <= x1; dx++) for (int dz = 0; dz < CELL && z + dz <= z1; dz++) {
                if (t.wood(x + dx, y + dy, z + dz)) w++; else if (t.leaf(x + dx, y + dy, z + dz)) l++;
            }
            if (w + l < MIN_BLOCKS) continue;
            r.add(new Cell(x - px, y - py, z - pz, w * 10 >= (w + l) * 4));
        }
        return r;
    }

    /** Tilt angle in degrees at {@code tick} after the tilt began: slow start, accelerating like a real fall, 90 at {@code total}. */
    public static double angle(double tick, double total) { double u = Math.max(0, Math.min(1, tick / total)); return 90.0 * Math.pow(u, 2.2); }

    /** Position of a cube corner (relative to the pivot) after tilting {@code deg} degrees towards +X about the Z axis: up (+Y) turns into +X. */
    public static double[] rotate(double ox, double oy, double oz, double deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        return new double[] {ox * c + oy * s, -ox * s + oy * c, oz};
    }

    /** Left-rotation quaternion {x, y, z, w} of the same tilt (rotation of -deg about +Z). */
    public static double[] quat(double deg) { double h = Math.toRadians(deg) / 2; return new double[] {0, 0, -Math.sin(h), Math.cos(h)}; }
}
