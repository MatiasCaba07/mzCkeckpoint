package com.mzcheckpoint.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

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

    /** Position of a cube corner (relative to the pivot) after tilting {@code deg} degrees towards the horizontal unit direction (ux, uz): up (+Y) turns into u. */
    public static double[] rotate(double ox, double oy, double oz, double deg, double ux, double uz) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        double along = ox * ux + oz * uz, px = ox - along * ux, pz = oz - along * uz;           // component along u and the part perpendicular to it (unchanged)
        double na = along * c + oy * s, ny = -along * s + oy * c;
        return new double[] {px + na * ux, ny, pz + na * uz};
    }
    /** Same tilt towards +X (the direction the felled tree replica lies in). */
    public static double[] rotate(double ox, double oy, double oz, double deg) { return rotate(ox, oy, oz, deg, 1, 0); }

    /** Left-rotation quaternion {x, y, z, w} of the tilt towards u: rotation by {@code deg} about the axis (uz, 0, -ux). */
    public static double[] quat(double deg, double ux, double uz) { double h = Math.toRadians(deg) / 2, sn = Math.sin(h); return new double[] {uz * sn, 0, -ux * sn, Math.cos(h)}; }
    public static double[] quat(double deg) { return quat(deg, 1, 0); }

    // ------------------------------------------------------------------ vanilla command strings (pure, so a real server can run exactly these in the smoke test)
    private static String d(double v) { return String.format(Locale.ROOT, "%.4f", v); }
    private static String f(double v) { return String.format(Locale.ROOT, "%.4ff", v); }

    /** NBT {@code transformation} compound of a cube tilted {@code deg} degrees towards (ux, uz). */
    public static String transform(Cell c, double deg, double ux, double uz) {
        double[] p = rotate(c.ox(), c.oy(), c.oz(), deg, ux, uz), q = quat(deg, ux, uz);
        double sc = CELL + 0.04;
        return "{left_rotation:[" + f(q[0]) + "," + f(q[1]) + "," + f(q[2]) + "," + f(q[3]) + "],scale:[" + f(sc) + "," + f(sc) + "," + f(sc) + "],translation:[" + f(p[0] - 0.02) + "," + f(p[1] - 0.02) + "," + f(p[2] - 0.02) + "],right_rotation:[0f,0f,0f,1f]}";
    }

    public static String summon(Cell c, UUID id, double px, double py, double pz, String tag) {
        long m = id.getMostSignificantBits(), l = id.getLeastSignificantBits();
        String uuid = "[I;" + (int) (m >> 32) + "," + (int) m + "," + (int) (l >> 32) + "," + (int) l + "]";
        String block = c.wood() ? "{Name:\"minecraft:oak_wood\",Properties:{axis:\"y\"}}" : "{Name:\"minecraft:oak_leaves\",Properties:{persistent:\"true\"}}";
        return "summon minecraft:block_display " + d(px) + " " + d(py) + " " + d(pz) + " {UUID:" + uuid + ",Tags:[\"" + tag + "\"],block_state:" + block + ",view_range:4f,width:300f,height:300f,transformation:" + transform(c, 0, 1, 0) + "}";
    }

    public static String merge(UUID id, Cell c, double deg, double ux, double uz, int steps) {
        return "data merge entity " + id + " {start_interpolation:0,interpolation_duration:" + steps + ",transformation:" + transform(c, deg, ux, uz) + "}";
    }
}
