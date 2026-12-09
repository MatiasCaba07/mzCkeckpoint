package com.mzcheckpoint.crystal;

import java.util.List;

/** Pure geometry: ring layout of a perimeter and the "keep away / leave" steering used by the Mabeasts. */
public final class PerimeterGeometry {
    private PerimeterGeometry() {}

    /**
     * Candidate block columns (1 or 2) for ring point {@code idx} (0 .. 4*s-1) of the rectangle. Ring order: north side west->east, east side north->south,
     * south side east->west, west side south->north; index {@code k*s} is a corner. Intermediate points are the ideal fractional subdivision rounded down or up
     * (|c - ideal| < 1), so odd sizes still work; corners are exact. Returns {x,z} pairs.
     */
    public static int[][] candidates(int x0, int z0, int x1, int z1, int s, int idx) {
        int side = idx / s, k = idx % s, w = x1 - x0, d = z1 - z0;
        if (k == 0) {
            return switch (side) { case 0 -> new int[][]{{x0, z0}}; case 1 -> new int[][]{{x1, z0}}; case 2 -> new int[][]{{x1, z1}}; default -> new int[][]{{x0, z1}}; };
        }
        long num; boolean alongX; int fixed;
        switch (side) {
            case 0 -> { num = (long) x0 * s + (long) k * w; alongX = true; fixed = z0; }
            case 1 -> { num = (long) z0 * s + (long) k * d; alongX = false; fixed = x1; }
            case 2 -> { num = (long) x1 * s - (long) k * w; alongX = true; fixed = z1; }
            default -> { num = (long) z1 * s - (long) k * d; alongX = false; fixed = x0; }
        }
        int lo = (int) Math.floorDiv(num, (long) s);
        boolean frac = Math.floorMod(num, (long) s) != 0;
        int[][] r = new int[frac ? 2 : 1][2];
        for (int i = 0; i < r.length; i++) { int c = lo + i; r[i][0] = alongX ? c : fixed; r[i][1] = alongX ? fixed : c; }
        return r;
    }

    private static double outside(Perimeter p, double x, double z) {
        double dx = Math.max(Math.max(p.x0 - x, 0), x - (p.x1 + 1.0)), dz = Math.max(Math.max(p.z0 - z, 0), z - (p.z1 + 1.0));
        return Math.hypot(dx, dz);
    }

    /**
     * Hard guard for a displacement (dx,dz) of something standing at (x,z): a step that would bring it closer to a perimeter while its centre would end up
     * nearer than {@code pad} (its half-width) to the protected box (or inside it) is cancelled; if only one axis is the problem the entity slides along the border.
     * Something already inside is never restricted (it can always leave), and steps that do not get closer are always allowed (no sticking).
     */
    public static double[] clampMove(List<Perimeter> near, double x, double z, double dx, double dz, double pad) {
        for (Perimeter p : near) {
            double cur = outside(p, x, z);
            if (cur == 0) continue;
            if (blocked(p, cur, x + dx, z + dz, pad)) {
                boolean keepX = dx != 0 && !blocked(p, cur, x + dx, z, pad), keepZ = dz != 0 && !blocked(p, cur, x, z + dz, pad);
                dx = keepX ? dx : 0; dz = keepZ ? dz : 0;
                if (keepX && keepZ) { dx = 0; dz = 0; }              // (cannot happen for a convex box, but never leave a diagonal loophole)
            }
        }
        return new double[]{dx, dz};
    }

    private static boolean blocked(Perimeter p, double cur, double nx, double nz, double pad) {
        double d = outside(p, nx, nz);
        return d < pad && d < cur;
    }

    /**
     * Where a Mabeast at (x,z) (continuous coordinates) should walk to, or null if it is neither inside nor within {@code margin} blocks of any of the given
     * perimeters. Inside: out through the nearest side. Outside but close: straight away from the nearest border point.
     * The protected box is [x0, x1+1) x [z0, z1+1).
     */
    public static double[] escape(List<Perimeter> near, double x, double z, int margin, int push) {
        double bestD = Double.MAX_VALUE; double[] best = null;
        for (Perimeter p : near) {
            double minX = p.x0, maxX = p.x1 + 1.0, minZ = p.z0, maxZ = p.z1 + 1.0;
            double dx = Math.max(Math.max(minX - x, 0), x - maxX), dz = Math.max(Math.max(minZ - z, 0), z - maxZ);
            double dOut = Math.hypot(dx, dz);
            if (dOut > margin) continue;
            double[] exit; double score;
            if (dOut == 0) {
                double toW = x - minX, toE = maxX - x, toN = z - minZ, toS = maxZ - z;
                double m = Math.min(Math.min(toW, toE), Math.min(toN, toS));
                if (m == toW) exit = new double[]{minX - push, z};
                else if (m == toE) exit = new double[]{maxX + push, z};
                else if (m == toN) exit = new double[]{x, minZ - push};
                else exit = new double[]{x, maxZ + push};
                score = -1.0 + m * 1e-3;                       // inside beats outside; nearest exit first
            } else {
                double qx = Math.min(Math.max(x, minX), maxX), qz = Math.min(Math.max(z, minZ), maxZ);
                double ux = (x - qx) / dOut, uz = (z - qz) / dOut;
                exit = new double[]{qx + ux * (margin + push), qz + uz * (margin + push)};
                score = dOut;
            }
            if (score < bestD) { bestD = score; best = exit; }
        }
        return best;
    }
}
