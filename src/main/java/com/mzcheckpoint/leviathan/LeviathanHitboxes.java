package com.mzcheckpoint.leviathan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hit zones of the Leviathan (pure maths, no Minecraft classes), DERIVED from {@link LeviathanLayout} so they always match the model.
 *
 * Why: vanilla gives an entity ONE axis-aligned box that never rotates, so a 40-block whale cannot be covered by it. Like the Ender Dragon, the entity
 * is split into several sub-boxes (invisible entities, see LeviathanPart), each an axis-aligned box that is re-centred and re-sized EVERY tick from the
 * real pose (yaw, pitch, bank). Zones: HEAD, BODY, TAIL (used by combat to know what was hit). The main entity box stays only for terrain movement
 * and is not pickable, so there is no big invisible target.
 *
 * Construction: every cube of the layout is moved through its part chain (rest pose, no animation) and through the renderer's exact transform
 * ({@link #toLocal}); cubes are grouped into slices of about {@value #SLICE} blocks along the body axis; each slice keeps an oriented box
 * (centre + half extents in the whale's own frame: x = right, y = up, z = forward). {@link #world} then rotates a slice by the live yaw/pitch/bank
 * (same order and signs as LeviathanRenderer) and returns its axis-aligned world box.
 */
public final class LeviathanHitboxes {
    private LeviathanHitboxes() {}

    public static final double SLICE = 5.0;            // blocks of body length per sub-box
    public static final double BELLY_DROP = 4.4;       // renderer translate(0,-4.4,0)
    public static final int HEAD = 0, BODY = 1, TAIL = 2;

    /** One sub-box: centre and half extents in the whale frame, zone. */
    public record Slice(int zone, double cx, double cy, double cz, double hx, double hy, double hz) {}
    /** Axis-aligned world box. */
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        public double sx() { return maxX - minX; } public double sy() { return maxY - minY; } public double sz() { return maxZ - minZ; }
    }

    public static Slice[] slices() { return SLICES.clone(); }
    /** Model cubes for the static block replica of the whale (FinaleReplica): {part name, double[8][3] corners in the whale frame}. */
    public static List<Object[]> replicaCubes() { List<Object[]> o = new ArrayList<>(); for (Item it : cubes()) o.add(new Object[] {it.part(), it.corners()}); return o; }
    /** Real damage taken: clones show the hit but are immortal (only the original loses health). */
    public static float appliedDamage(boolean clone, float amount) { return clone ? 0F : Math.max(0F, amount); }
    public static int count() { return SLICES.length; }

    // ------------------------------------------------------------------ model -> whale frame
    /** Model point (units) -> whale frame (blocks, feet line = y 0, forward = +z), exactly as LeviathanRenderer draws it at pitch 0 / bank 0. */
    static double[] toLocal(double mx, double my, double mz) {
        double k = LeviathanLayout.SCALE / 16.0;
        // renderer: rotation Y(180 - bodyRot) o translate(0,-4.4,0) o [scale(-1,-1,1), S, translate(0,-1.501,0)]
        double x1 = -mx * k, y1 = -(my / 16.0 - 1.501) * LeviathanLayout.SCALE, z1 = mz * k;
        // 180 degrees about Y (bodyRot = 0 is subtracted later with the real yaw)
        return new double[] {-x1, y1 - BELLY_DROP, -z1};
    }

    // ------------------------------------------------------------------ part chain
    private static double[] mul(double[] m, double[] v) { return new double[] {m[0] * v[0] + m[1] * v[1] + m[2] * v[2] + m[9], m[3] * v[0] + m[4] * v[1] + m[5] * v[2] + m[10], m[6] * v[0] + m[7] * v[1] + m[8] * v[2] + m[11]}; }

    /** 3x3 (row-major) + translation, for T(p) * Rz * Ry * Rx. */
    private static double[] local(LeviathanLayout.Part p) {
        double cx = Math.cos(p.rx()), sx = Math.sin(p.rx()), cy = Math.cos(p.ry()), sy = Math.sin(p.ry()), cz = Math.cos(p.rz()), sz = Math.sin(p.rz());
        double[] rx = {1, 0, 0, 0, cx, -sx, 0, sx, cx}, ry = {cy, 0, sy, 0, 1, 0, -sy, 0, cy}, rz = {cz, -sz, 0, sz, cz, 0, 0, 0, 1};
        double[] r = m3(rz, m3(ry, rx));
        return new double[] {r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[7], r[8], p.px(), p.py(), p.pz()};
    }

    private static double[] m3(double[] a, double[] b) {
        double[] o = new double[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) o[i * 3 + j] += a[i * 3 + k] * b[k * 3 + j];
        return o;
    }

    private static double[] compose(double[] parent, double[] child) {
        double[] r = m3(new double[] {parent[0], parent[1], parent[2], parent[3], parent[4], parent[5], parent[6], parent[7], parent[8]},
            new double[] {child[0], child[1], child[2], child[3], child[4], child[5], child[6], child[7], child[8]});
        double[] t = mul(parent, new double[] {child[9], child[10], child[11]});
        return new double[] {r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[7], r[8], t[0], t[1], t[2]};
    }

    /** A cube of the model: its part name, its ancestors (self first) and its 8 whale-frame corners. */
    record Item(String part, List<String> chain, double[][] corners) {}

    static List<Item> cubes() {
        Map<String, double[]> world = new HashMap<>();
        Map<String, String> parentOf = new HashMap<>();
        List<Item> out = new ArrayList<>();
        for (LeviathanLayout.Part p : LeviathanLayout.PARTS) {
            double[] m = p.parent().isEmpty() ? local(p) : compose(world.get(p.parent()), local(p));
            world.put(p.name(), m);
            parentOf.put(p.name(), p.parent());
            List<String> chain = new ArrayList<>();
            for (String n = p.name(); n != null && !n.isEmpty(); n = parentOf.get(n)) chain.add(n);
            for (LeviathanLayout.Cube c : p.cubes()) {
                double[][] corners = new double[8][];
                int n = 0;
                for (int ix = 0; ix < 2; ix++) for (int iy = 0; iy < 2; iy++) for (int iz = 0; iz < 2; iz++)
                    corners[n++] = toLocal(mul(m, new double[] {c.x() + ix * c.w(), c.y() + iy * c.h(), c.z() + iz * c.d()}));
                out.add(new Item(p.name(), chain, corners));
            }
        }
        return out;
    }

    private static double[] toLocal(double[] p) { return toLocal(p[0], p[1], p[2]); }

    /** Appendages that get a box of their own (a fin 20 blocks to the side must not fatten the torso box). The halo is decoration and has none. */
    private static final Map<String, Integer> APPENDAGES = Map.ofEntries(
        Map.entry("RightFlipper", BODY), Map.entry("LeftFlipper", BODY), Map.entry("RightTopWing", BODY), Map.entry("LeftTopWing", BODY),
        Map.entry("RightFin", TAIL), Map.entry("LeftFin", TAIL), Map.entry("BackRightFlipper", TAIL), Map.entry("BackLeftFlipper", TAIL),
        Map.entry("Sail", TAIL), Map.entry("BottomRightSail", TAIL), Map.entry("BottomLeftSail", TAIL));
    private static final Slice[] SLICES = build();

    private static double cz(Item it) { double z = 0; for (double[] p : it.corners()) z += p[2] / 8; return z; }

    private static Slice[] build() {
        List<Item> items = cubes();
        List<Item> main = new ArrayList<>();
        Map<String, List<Item>> app = new java.util.LinkedHashMap<>();
        double headMinZ = Double.MAX_VALUE, tailMaxZ = -Double.MAX_VALUE;
        for (Item it : items) {
            if (it.chain().contains("Halo")) continue;
            String key = null;
            for (String n : it.chain()) if (APPENDAGES.containsKey(n)) { key = n; break; }
            if (key != null) { app.computeIfAbsent(key, k -> new ArrayList<>()).add(it); continue; }
            main.add(it);
            if (it.chain().contains("head")) headMinZ = Math.min(headMinZ, cz(it));
            if (it.chain().contains("tail_2")) tailMaxZ = Math.max(tailMaxZ, cz(it));
        }
        double zmin = Double.MAX_VALUE, zmax = -Double.MAX_VALUE;
        for (Item it : main) for (double[] p : it.corners()) { zmin = Math.min(zmin, p[2]); zmax = Math.max(zmax, p[2]); }
        int n = Math.max(1, (int) Math.ceil((zmax - zmin) / SLICE));
        double step = (zmax - zmin) / n;
        List<List<Item>> groups = new ArrayList<>();
        for (int i = 0; i < n; i++) groups.add(new ArrayList<>());
        for (Item it : main) groups.get(Math.max(0, Math.min(n - 1, (int) ((cz(it) - zmin) / step)))).add(it);
        List<Slice> out = new ArrayList<>();
        for (List<Item> g : groups) {
            if (g.isEmpty()) continue;
            double z = 0; for (Item it : g) z += cz(it); z /= g.size();
            out.add(box(z >= headMinZ ? HEAD : z <= tailMaxZ ? TAIL : BODY, g));
        }
        for (Map.Entry<String, List<Item>> e : app.entrySet()) out.add(box(APPENDAGES.get(e.getKey()), e.getValue()));
        return out.toArray(new Slice[0]);
    }

    private static Slice box(int zone, List<Item> g) {
        double[] lo = {1e9, 1e9, 1e9}, hi = {-1e9, -1e9, -1e9};
        for (Item it : g) for (double[] p : it.corners()) for (int a = 0; a < 3; a++) { lo[a] = Math.min(lo[a], p[a]); hi[a] = Math.max(hi[a], p[a]); }
        return new Slice(zone, (lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2, (lo[2] + hi[2]) / 2, (hi[0] - lo[0]) / 2, (hi[1] - lo[1]) / 2, (hi[2] - lo[2]) / 2);
    }

    // ------------------------------------------------------------------ horn
    private static double[] HORN_TIP;

    /** Tip of the horn in the whale frame (blocks, pose 0/0/0, relative to the entity position; forward = +z): the centre of the 4 corners of the last horn segment that lie farthest forward. Same maths as the hit zones. */
    public static synchronized double[] hornTip() {
        if (HORN_TIP == null) {
            double[][] best = null;
            for (Item it : cubes()) if (it.part().equals("Horn_c4")) { best = it.corners().clone(); }
            if (best == null) throw new IllegalStateException("Horn_c4 no existe en el modelo");
            java.util.Arrays.sort(best, (a, b) -> Double.compare(b[2], a[2]));        // farthest forward first
            double[] t = new double[3];
            for (int i = 0; i < 4; i++) for (int a = 0; a < 3; a++) t[a] += best[i][a] / 4.0;
            HORN_TIP = t;
        }
        return HORN_TIP.clone();
    }

    /** World position of the horn tip for a whale at (x,y,z) with the given yaw/pitch/bank (the same pose the renderer and the zones use). */
    public static double[] hornTipWorld(double x, double y, double z, float yawDeg, float pitchDeg, float bankDeg) {
        double[] t = hornTip(), r = pose(t[0], t[1], t[2], yawDeg, pitchDeg, bankDeg);
        return new double[] {x + r[0], y + r[1], z + r[2]};
    }

    // ------------------------------------------------------------------ live pose
    /** Same rotations and signs as LeviathanRenderer: bodyRot (yaw), pitch about the body centre, bank about the body centre. Returns the point relative to the entity position. */
    public static double[] pose(double x, double y, double z, float yawDeg, float pitchDeg, float bankDeg) {
        double cy = LeviathanLayout.CENTER_BLOCKS;
        // the renderer pitches and banks in the model frame (front = -z, BEFORE the 180-degree turn): go back to it
        double xp = -x, zp = -z, yp = y + BELLY_DROP - cy;
        double b = Math.toRadians(-bankDeg), x1 = xp * Math.cos(b) - yp * Math.sin(b), y1 = xp * Math.sin(b) + yp * Math.cos(b);       // ZP(-bank)
        double q = Math.toRadians(-pitchDeg), y2 = y1 * Math.cos(q) - zp * Math.sin(q), z2 = y1 * Math.sin(q) + zp * Math.cos(q);      // XP(-xRot)
        y2 += cy - BELLY_DROP;
        double xl = -x1, zl = -z2;                                   // the 180 degrees of YP(180 - bodyRot)
        double a = Math.toRadians(-yawDeg);                          // ... and the -bodyRot of it
        return new double[] {xl * Math.cos(a) + zl * Math.sin(a), y2, -xl * Math.sin(a) + zl * Math.cos(a)};
    }

    /** Axis-aligned world box (relative to the entity position) of a slice at the live pose. */
    public static Box world(Slice s, float yawDeg, float pitchDeg, float bankDeg) {
        double[] mn = {1e9, 1e9, 1e9}, mx = {-1e9, -1e9, -1e9};
        for (int ix = -1; ix <= 1; ix += 2) for (int iy = -1; iy <= 1; iy += 2) for (int iz = -1; iz <= 1; iz += 2) {
            double[] p = pose(s.cx() + ix * s.hx(), s.cy() + iy * s.hy(), s.cz() + iz * s.hz(), yawDeg, pitchDeg, bankDeg);
            for (int a = 0; a < 3; a++) { mn[a] = Math.min(mn[a], p[a]); mx[a] = Math.max(mx[a], p[a]); }
        }
        return new Box(mn[0], mn[1], mn[2], mx[0], mx[1], mx[2]);
    }

    /** Union of all slice boxes (relative to the entity position). */
    public static Box all(float yawDeg, float pitchDeg, float bankDeg) {
        double[] mn = {1e9, 1e9, 1e9}, mx = {-1e9, -1e9, -1e9};
        for (Slice s : SLICES) { Box b = world(s, yawDeg, pitchDeg, bankDeg); mn[0] = Math.min(mn[0], b.minX()); mn[1] = Math.min(mn[1], b.minY()); mn[2] = Math.min(mn[2], b.minZ()); mx[0] = Math.max(mx[0], b.maxX()); mx[1] = Math.max(mx[1], b.maxY()); mx[2] = Math.max(mx[2], b.maxZ()); }
        return new Box(mn[0], mn[1], mn[2], mx[0], mx[1], mx[2]);
    }
}
