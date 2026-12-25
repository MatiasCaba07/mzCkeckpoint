package com.mzcheckpoint.leviathan;

/**
 * Geometry of the whale's interior (pure maths). An ellipsoidal chamber centred at (cx,cy,cz) with semi-axes A x B x C, a shell 2 blocks thick and a flat floor.
 * Three valves on the wall (120 degrees apart) and the core on a pedestal in the middle. Everything is derived from the centre, so tests can check it without Minecraft.
 */
public final class FinaleGeometry {
    public static final int A = 24, B = 14, C = 24, SHELL = 2, FLOOR_DROP = 6;      // floor plane = cy - FLOOR_DROP (top of the floor), floor is 2 thick
    public final int cx, cy, cz;
    public FinaleGeometry(int cx, int cy, int cz) { this.cx = cx; this.cy = cy; this.cz = cz; }

    private static double norm(double dx, double dy, double dz, double a, double b, double c) { return dx * dx / (a * a) + dy * dy / (b * b) + dz * dz / (c * c); }
    /** Inside the outer surface (shell + hollow). */
    public boolean inOuter(int x, int y, int z) { return norm(x - cx, y - cy, z - cz, A + 0.5, B + 0.5, C + 0.5) <= 1.0; }
    /** Inside the hollow (air). */
    public boolean inHollow(int x, int y, int z) { return norm(x - cx, y - cy, z - cz, A - SHELL + 0.5, B - SHELL + 0.5, C - SHELL + 0.5) <= 1.0 && y > floorTop(); }
    public int floorTop() { return cy - FLOOR_DROP; }
    /** Playable volume (what counts as "inside the whale" for rescue/protection): the whole outer ellipsoid plus 3 blocks. */
    public boolean contains(double x, double y, double z) { return norm(x - cx, y - cy, z - cz, A + 3, B + 3, C + 3) <= 1.0; }
    public int minX() { return cx - A - 1; } public int maxX() { return cx + A + 1; }
    public int minY() { return cy - B - 1; } public int maxY() { return cy + B + 1; }
    public int minZ() { return cz - C - 1; } public int maxZ() { return cz + C + 1; }

    /** Where expelled/entering players stand (floor top + 1 is air), opposite side of the core. */
    public int[] entry() { return new int[] {cx, floorTop() + 1, cz + 17}; }
    /** Pedestal and core: 3x3x3 cluster centred here. */
    public int[] core() { return new int[] {cx, floorTop() + 3, cz}; }
    public boolean inCore(int x, int y, int z) { int[] k = core(); return Math.abs(x - k[0]) <= 1 && Math.abs(y - k[1]) <= 1 && Math.abs(z - k[2]) <= 1; }
    /** Valve i centre on the wall (radius 21 from the axis, 3 blocks above the floor). */
    public int[] valve(int i) {
        double a = Math.toRadians(90 + 120.0 * i + 30);
        return new int[] {(int) Math.round(cx + Math.cos(a) * 21.0), floorTop() + 4, (int) Math.round(cz + Math.sin(a) * 21.0)};
    }
    /**
     * Dry ground against the acid: in front of valve i, a two-step ledge (7x7 one block high, 5x5 two blocks high) centred 15.5 blocks from the axis along the valve's direction.
     * Standing on the top step (feet 2 blocks over the floor surface) is above the acid's maximum level. Cells are {x, y, z, height} (height 1 or 2 = layer).
     */
    public int[][] ledge(int i) {
        double a = Math.toRadians(90 + 120.0 * i + 30);
        int mx = (int) Math.round(cx + Math.cos(a) * 15.5), mz = (int) Math.round(cz + Math.sin(a) * 15.5);
        java.util.ArrayList<int[]> r = new java.util.ArrayList<>();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            r.add(new int[] {mx + dx, floorTop() + 1, mz + dz, 1});
            if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) r.add(new int[] {mx + dx, floorTop() + 2, mz + dz, 2});
        }
        return r.toArray(new int[0][]);
    }

    /** Which valve (0..2) owns this block, or -1: within 3 blocks of the valve centre (as easy to hit as the core). */
    public int valveAt(int x, int y, int z) {
        for (int i = 0; i < FinaleState.VALVES; i++) { int[] v = valve(i); if (Math.abs(x - v[0]) <= 3 && Math.abs(y - v[1]) <= 3 && Math.abs(z - v[2]) <= 3) return i; }
        return -1;
    }
    /**
     * Stepping stones: 2x2 bone platforms (top at the same height as the ledges' upper step, so dry) along straight diagonals between the three ledges (and spokes towards the middle), one every ~3 blocks.
     * They give a jumping route from any ledge to the next valve even while the acid is up. Cells are {x, y, z}; none overlaps a ledge, the entry column or the core.
     */
    public int[][] stones() {
        java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>(); java.util.ArrayList<int[]> r = new java.util.ArrayList<>();
        java.util.HashSet<String> ledge = new java.util.HashSet<>(); for (int i = 0; i < FinaleState.VALVES; i++) for (int[] c : ledge(i)) ledge.add(c[0] + "," + c[2]);
        int[] en = entry(); int[] co = core();
        double[][] L = new double[FinaleState.VALVES][2];
        for (int i = 0; i < FinaleState.VALVES; i++) { double a = Math.toRadians(90 + 120.0 * i + 30); L[i][0] = cx + Math.cos(a) * 15.5; L[i][1] = cz + Math.sin(a) * 15.5; }
        // straight diagonal chords between the ledges (a triangle, not a ring) plus one offset zig-zag from each ledge towards the middle: several routes, none circular
        java.util.ArrayList<double[]> pts = new java.util.ArrayList<>();
        for (int i = 0; i < FinaleState.VALVES; i++) {
            double[] a = L[i], b = L[(i + 1) % FinaleState.VALVES]; double len = Math.hypot(b[0] - a[0], b[1] - a[1]); int n = (int) Math.round(len / 3.0);
            for (int k = 1; k < n; k++) { double u = k / (double) n, off = (k % 2 == 0 ? 1.0 : -1.0) * 0.9; double dx = (b[0] - a[0]) / len, dz = (b[1] - a[1]) / len; pts.add(new double[] {a[0] + (b[0] - a[0]) * u - dz * off, a[1] + (b[1] - a[1]) * u + dx * off}); }
            double mx = cx + 0.5 - a[0], mz = cz + 0.5 - a[1], ml = Math.hypot(mx, mz);                       // spoke from the ledge to near the core (stops 5 blocks short of it)
            for (double d = 4.0; d < ml - 5.0; d += 3.0) pts.add(new double[] {a[0] + mx / ml * d, a[1] + mz / ml * d});
        }
        java.util.Random rnd = new java.util.Random(cx * 73856093L ^ cz * 19349663L ^ 0x5EEDL);       // deterministic: rebuilds and dismantles always see the same layout
        for (double[] pt : pts) {
            int px = (int) Math.round(pt[0] + (rnd.nextDouble() - 0.5) * 1.8), pz = (int) Math.round(pt[1] + (rnd.nextDouble() - 0.5) * 1.8);
            int w = 2 + (rnd.nextInt(4) == 0 ? 1 : 0), h = 2 + (rnd.nextInt(4) == 0 ? 1 : 0);                 // irregular rafts: 2x2, 3x2, 2x3 (rarely 3x3), never narrower than 2 so every jump stays doable
            java.util.ArrayList<int[]> cells = new java.util.ArrayList<>(); boolean bad = false;
            for (int dx = 0; dx < w; dx++) for (int dz = 0; dz < h; dz++) {
                if (w * h >= 6 && rnd.nextInt(7) == 0 && (dx == w - 1 && dz == h - 1)) continue;                    // ragged corner
                int x = px + dx, z = pz + dz;
                if (ledge.contains(x + "," + z) || (Math.abs(x - en[0]) <= 1 && Math.abs(z - en[2]) <= 1) || (Math.abs(x - co[0]) <= 3 && Math.abs(z - co[2]) <= 3) || !inHollow(x, floorTop() + 2, z)) bad = true;
                cells.add(new int[] {x, z});
            }
            if (bad) continue;
            for (int[] c : cells) if (seen.add(c[0] + "," + c[1])) r.add(new int[] {c[0], floorTop() + 2, c[1]});
        }
        return r.toArray(new int[0][]);
    }
    /** Which salvaged object a stepping stone is made of (0..5), stable per column. */
    public int stoneKind(int x, int z) { return Math.floorMod(x * 31 + z * 17 + (x >> 2) * 7 + (z >> 2) * 13, 6); }
    /** Candidate valve patches must be on the shell inner wall, never in the middle of the air (checked by tests). */
    public boolean valveOnWall(int i) { int[] v = valve(i); return inOuter(v[0], v[1], v[2]) && !inHollow(v[0], v[1], v[2]) || norm(v[0] - cx, v[1] - cy, v[2] - cz, A - SHELL + 0.5, B - SHELL + 0.5, C - SHELL + 0.5) > 0.8; }
}
