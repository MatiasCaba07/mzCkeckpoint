package com.mzcheckpoint.lifaus;

/**
 * The Great Tree of Flugel as a pure function of position (no Minecraft classes): {@link #blockAt} says which material goes at a cell
 * {@code (dx, dy, dz)} relative to the trunk axis ({@code dx, dz}) and to the first free layer above the ground ({@code dy = 0}).
 * Because the tree is a function and not a list of placements, it can be built chunk by chunk, in any order, any number of times,
 * with identical results: reloading chunks can never duplicate it or leave seams.
 *
 * Shape (see LIFAUS.md): an octagonal trunk with bark ridges and a wide flare at the base (r 12.5 -> 6.2 -> 3.8), nine roots that
 * crawl away from the trunk (except in front of the resonance plate), eight stepped limbs that carry the lower tiers, and eight tiers of canopy (lens-shaped discs
 * with ragged rims and hanging strands, up to 40 blocks of radius, from y 66 to y 150) so the silhouette reads as a layered crown from kilometres away.
 * Height {@value #HEIGHT} blocks. Trunk bottom is buried {@value #BURY} blocks so slopes never show a gap.
 *
 * Fall preparation (stage 8 uses it, nothing here moves): the tree has a fixed fall direction ({@code fallQuarter}: 0=+X, 1=+Z, 2=-X, 3=-Z),
 * a stump height ({@value #STUMP}), a hinge and one {@code PLATE} block panel (the "resonance point") on the trunk face that looks
 * along that direction, at the height a player can reach from the ground.
 */
public final class GreatTreeModel {
    public static final int AIR = 0, BARK_Y = 1, BARK_X = 2, BARK_Z = 3, LEAVES = 4, LEAVES_PALE = 5, PLATE = 6;
    public static final String[] NAMES = {"air", "bark_y", "bark_x", "bark_z", "leaves", "leaves_pale", "plate"};

    /** Highest layer of the trunk (dy), so the tree spans dy 0..HEIGHT-1 above ground. */
    public static final int HEIGHT = 152;
    /** How deep (below dy 0) the trunk and roots are anchored. */
    public static final int BURY = 8;
    /** Layers above the ground that remain as the stump after the fall (stage 8). */
    public static final int STUMP = 8;
    /** Height of the resonance plate centre. Reachable from the ground (survival reach). */
    public static final int PLATE_Y = 2;
    /** Vertical work bands (units of generation). Band b covers dy in [b*BAND-BURY, (b+1)*BAND-BURY). */
    public static final int BAND = 40, BANDS = (HEIGHT + BURY + BAND - 1) / BAND;

    private static final int ROOTS = 9, LIMBS = 8, TIERS = 8;
    private static final double[][] TIER = {   // yc, half-thickness, radius
        {70, 3.0, 24}, {82, 3.5, 33}, {95, 4.0, 40}, {108, 3.5, 35}, {120, 3.0, 28}, {131, 3.0, 20}, {141, 2.5, 12}, {149, 2.0, 6}};

    private final long seed;
    public final int fallQuarter, fx, fz;
    private final double[] rootCos = new double[ROOTS], rootSin = new double[ROOTS], rootLen = new double[ROOTS];
    private final int[] rootAxisX = new int[ROOTS];
    private final double[][] limb = new double[LIMBS][];            // x0,y0,z0, x1,y1,z1
    private final double[] tierPh1 = new double[TIERS], tierPh2 = new double[TIERS];
    private final double[] bound = new double[HEIGHT + BURY];       // max horizontal reach per layer (index dy+BURY)

    public GreatTreeModel(long seed, int fallQuarter) {
        this.seed = seed;
        this.fallQuarter = Math.floorMod(fallQuarter, 4);
        this.fx = new int[] {1, 0, -1, 0}[this.fallQuarter];
        this.fz = new int[] {0, 1, 0, -1}[this.fallQuarter];
        double fallAng = Math.atan2(fz, fx);
        for (int k = 0; k < ROOTS; k++) {                            // never closer than 22 degrees to the plate direction
            int h = h(seed, k, 11, 3);
            double ang = fallAng + Math.toRadians(28 + k * 38 + (h % 13) - 6);
            rootCos[k] = Math.cos(ang); rootSin[k] = Math.sin(ang);
            rootLen[k] = 26 + h % 11;
            rootAxisX[k] = Math.abs(rootCos[k]) >= Math.abs(rootSin[k]) ? 1 : 0;
        }
        for (int k = 0; k < LIMBS; k++) {
            int h = h(seed, k, 12, 5);
            double ang = Math.toRadians(k * 45 + (h % 21) - 10), ca = Math.cos(ang), sa = Math.sin(ang);
            double y0 = 54 + (k % 4) * 5, rho1 = 20 + (k % 3) * 5, y1 = y0 + 10 + (k % 2) * 4;
            limb[k] = new double[] {ca * 4.0, y0, sa * 4.0, ca * rho1, y1, sa * rho1};
        }
        for (int i = 0; i < TIERS; i++) {
            tierPh1[i] = (h(seed, i, 13, 7) % 628) / 100.0;
            tierPh2[i] = (h(seed, i, 14, 9) % 628) / 100.0;
        }
        for (int dy = -BURY; dy < HEIGHT; dy++) bound[dy + BURY] = computeBound(dy);
    }

    // ------------------------------------------------------------------ small helpers

    /** Deterministic 31-bit hash of a cell (seed-dependent, no state). */
    static int h(long seed, int a, int b, int c) {
        long z = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (c * 0x165667B19E3779F9L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return (int) ((z ^ (z >>> 31)) >>> 33);
    }

    /** Trunk apothem (octagon) at a layer, before bark ridges. */
    public static double trunkRadius(int dy) {
        if (dy < 0) dy = 0;
        double r = dy < 24 ? 6.2 + 6.3 * Math.exp(-dy / 7.0) : 6.2 - 2.4 * (dy - 24) / 126.0;
        if (dy > 146) r = Math.max(1.2, r - (dy - 146) * 0.4);
        return r;
    }

    private double computeBound(int dy) {
        double b = trunkRadius(dy) * 1.0824 + 1.6;
        if (dy >= -4 && dy <= 6) { double m = 0; for (double l : rootLen) m = Math.max(m, l); b = Math.max(b, m + 1.5); }
        if (dy >= 50 && dy <= 90) b = Math.max(b, 33.5);
        for (double[] t : TIER) {
            int span = (int) Math.ceil(t[1] * 1.15) + 10;
            if (dy >= t[0] - span && dy <= t[0] + Math.ceil(t[1] * 1.15)) b = Math.max(b, t[2] + 1.0);
        }
        return b;
    }

    /** Largest horizontal distance from the axis at which anything can exist at this layer. */
    public double reach(int dy) { return dy < -BURY || dy >= HEIGHT ? 0 : bound[dy + BURY]; }

    public static int bandOf(int dy) { return (dy + BURY) / BAND; }
    public static int bandMinDy(int band) { return band * BAND - BURY; }
    public static int bandMaxDy(int band) { return Math.min(HEIGHT - 1, (band + 1) * BAND - BURY - 1); }

    /**
     * Does the work unit (a chunk-sized column slice x vertical band) hold any part of the tree? The chunk is given by its
     * rectangle relative to the trunk axis (minDx..maxDx, minDz..maxDz, inclusive).
     */
    public boolean unitNeeded(int minDx, int maxDx, int minDz, int maxDz, int band) {
        if (band < 0 || band >= BANDS) return false;
        double nx = minDx > 0 ? minDx : maxDx < 0 ? -maxDx : 0, nz = minDz > 0 ? minDz : maxDz < 0 ? -maxDz : 0;
        double near = Math.hypot(nx, nz), best = 0;
        for (int dy = bandMinDy(band); dy <= bandMaxDy(band); dy++) best = Math.max(best, reach(dy));
        return near <= best;
    }

    // ------------------------------------------------------------------ trunk / plate

    private double ridge(int dx, int dy, int dz) {
        if (dy < 0) return 0;
        int v = dx * fx + dz * fz, u = -dx * fz + dz * fx;
        if (v > 0 && Math.abs(u) < 5 && dy < 14) return 0;           // smooth patch around the plate
        double th = Math.atan2(dz, dx);
        return 0.9 * Math.sin(5 * th + dy * 0.045) + 0.6 * ((h(seed, (int) Math.round(th * 8), dy / 5, 1) % 100) / 100.0 - 0.5);
    }

    /** Positive inside the trunk (distance to the surface along the octagon metric), <= 0 outside. */
    private double trunkReach(int dx, int dy, int dz) {
        double ax = Math.abs(dx), az = Math.abs(dz);
        double d = Math.max(Math.max(ax, az), (ax + az) * 0.70710678);
        double a = trunkRadius(dy);
        if (d > a * 1.0824 + 1.6) return -1;
        return a + ridge(dx, dy, dz) - d;
    }

    private boolean isPlate(int dx, int dy, int dz, double reach) {
        if (dy < PLATE_Y - 1 || dy > PLATE_Y + 1 || reach <= 0 || reach > 2.0) return false;
        int v = dx * fx + dz * fz, u = -dx * fz + dz * fx;
        return v > 0 && Math.abs(u) <= 1;
    }

    /** Centre cell of the resonance plate (the outer layer of the panel). Cell relative to the trunk axis / dy 0. */
    public int[] plateCenter() {
        int d = (int) Math.floor(trunkRadius(PLATE_Y));
        return new int[] {fx * d, PLATE_Y, fz * d};
    }

    /** Where a player stands to face the plate: {@code dist} blocks out from the trunk face, on the ground (dy 0). */
    public int[] approachCell(int dist) {
        int d = (int) Math.floor(trunkRadius(PLATE_Y)) + dist;
        return new int[] {fx * d, 0, fz * d};
    }

    /** Hinge of the fall (stage 8): trunk axis at the stump height. {x, y, z, fallX, fallZ} relative to the axis / dy 0. */
    public double[] hinge() { return new double[] {0, STUMP, 0, fx, fz}; }

    // ------------------------------------------------------------------ roots / limbs / canopy

    private boolean inRoot(int dx, int dy, int dz) {
        if (dy < -4 || dy > 6) return false;
        for (int k = 0; k < ROOTS; k++) {
            double s = dx * rootCos[k] + dz * rootSin[k];
            if (s < 0 || s > rootLen[k]) continue;
            double lat = Math.abs(-dx * rootSin[k] + dz * rootCos[k]);
            double t = Math.max(0.8, 3.4 - 2.6 * s / rootLen[k]);
            if (lat > t) continue;
            double top = Math.max(1.0, 4.6 - 0.14 * s) * Math.sqrt(Math.max(0, 1 - (lat / t) * (lat / t)));
            if (dy <= top) return true;
        }
        return false;
    }

    private int rootAxis(int dx, int dz) {
        int best = 0; double bs = -1;
        for (int k = 0; k < ROOTS; k++) {
            double s = dx * rootCos[k] + dz * rootSin[k];
            if (s < 0 || s > rootLen[k]) continue;
            double lat = Math.abs(-dx * rootSin[k] + dz * rootCos[k]);
            if (lat <= 3.4 && (bs < 0 || lat < bs)) { bs = lat; best = rootAxisX[k]; }
        }
        return best == 1 ? BARK_X : BARK_Z;
    }

    private int limbAxis(int dx, int dy, int dz) {
        if (dy < 50 || dy > 90) return 0;
        for (int k = 0; k < LIMBS; k++) {
            double[] l = limb[k];
            double ex = l[3] - l[0], ey = l[4] - l[1], ez = l[5] - l[2], len2 = ex * ex + ey * ey + ez * ez;
            double px = dx - l[0], py = dy - l[1], pz = dz - l[2];
            double t = Math.max(0, Math.min(1, (px * ex + py * ey + pz * ez) / len2));
            double qx = px - ex * t, qy = py - ey * t, qz = pz - ez * t;
            if (Math.sqrt(qx * qx + qy * qy + qz * qz) <= 2.4 - 1.4 * t) return Math.abs(ex) >= Math.abs(ez) ? BARK_X : BARK_Z;
        }
        return 0;
    }

    /** Is the canopy body cell here present (not eroded at the rim, not one of the airy gaps)? Same rule as the body test in {@link #canopy}. */
    private boolean bodyCell(int dx, int dy, int dz, double ratio) {
        int hh = h(seed, dx, dy, dz);
        if (ratio > 0.78 && hh % 1000 < (ratio - 0.78) * 3200) return false;
        return hh % 100 >= 3;
    }

    private int canopy(int dx, int dy, int dz) {
        double rho = 0, th = 0; boolean polar = false;
        for (int i = 0; i < TIERS; i++) {
            double yc = TIER[i][0], half = TIER[i][1], R = TIER[i][2];
            int span = (int) Math.ceil(half * 1.15) + 10;
            if (dy < yc - span || dy > yc + Math.ceil(half * 1.15)) continue;
            if (!polar) { rho = Math.sqrt((double) dx * dx + (double) dz * dz); th = Math.atan2(dz, dx); polar = true; }
            if (rho > R + 0.5) continue;
            double rt = R * (0.74 + 0.16 * Math.sin(3 * th + tierPh1[i]) + 0.10 * Math.sin(5 * th + tierPh2[i]));
            if (rho > rt) continue;
            double ratio = rho / rt, halfT = half * (1.15 - ratio * ratio);
            double dyd = dy - yc;
            int hh = h(seed, dx, dy, dz);
            boolean body = Math.abs(dyd) <= halfT;
            if (body) {
                if (ratio > 0.78 && hh % 1000 < (ratio - 0.78) * 3200) body = false;      // ragged rim
                else if (hh % 100 < 3) body = false;                                      // airy gaps
            }
            if (body) {
                boolean pale = (i == 5 ? (hh >> 10) % 3 == 0 : (dyd >= halfT - 0.5 && (hh >> 10) % 4 == 0) || (hh >> 10) % 9 == 0);
                return pale ? LEAVES_PALE : LEAVES;
            }
            if (i >= 1 && i <= 4 && ratio >= 0.45 && ratio <= 0.92) {                     // hanging strands under the big tiers (2x2 clumps)
                int hc = h(seed, dx >> 1, dz >> 1, i + 7);
                if (hc % 41 == 0) {
                    int len = 3 + ((hc >> 9) & 7), base = (int) (yc - Math.floor(halfT)) - 1;
                    if (dy <= base && dy > base - len && bodyCell(dx, base + 1, dz, ratio)) return (dy == base - len + 1) ? LEAVES_PALE : LEAVES;   // only hangs from a leaf that exists
                }
            }
        }
        return AIR;
    }

    // ------------------------------------------------------------------ the function

    /** Material at a cell (see constants). dy in [-BURY, HEIGHT), anything else is AIR. */
    public int blockAt(int dx, int dy, int dz) {
        if (dy < -BURY || dy >= HEIGHT) return AIR;
        double b = bound[dy + BURY];
        if ((long) dx * dx + (long) dz * dz > b * b) return AIR;
        double tr = trunkReach(dx, dy, dz);
        if (tr > 0) return isPlate(dx, dy, dz, tr) ? PLATE : BARK_Y;
        if (inRoot(dx, dy, dz)) return rootAxis(dx, dz);
        if (dy >= 0) {
            int l = limbAxis(dx, dy, dz);
            if (l != 0) return l;
            if (dy >= 58) return canopy(dx, dy, dz);
        }
        return AIR;
    }

    public long seed() { return seed; }
}
