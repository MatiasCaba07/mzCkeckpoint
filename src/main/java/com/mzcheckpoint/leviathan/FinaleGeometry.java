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
    /** Candidate valve patches must be on the shell inner wall, never in the middle of the air (checked by tests). */
    public boolean valveOnWall(int i) { int[] v = valve(i); return inOuter(v[0], v[1], v[2]) && !inHollow(v[0], v[1], v[2]) || norm(v[0] - cx, v[1] - cy, v[2] - cz, A - SHELL + 0.5, B - SHELL + 0.5, C - SHELL + 0.5) > 0.8; }
}
