package com.mzcheckpoint.leviathan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stage 6: the walkable platform on the whale's back, expressed in the WHALE FRAME (feet line y=0, +z forward), so it follows position, yaw, pitch and bank
 * automatically (LeviathanHitboxes#pose is the same transform the renderer uses). Minecraft has no moving rotated collision, so the surface is "virtual":
 * the client keeps the rider's local coordinates constant across ticks (carry) and holds him on the plane TOP inside the footprint; the server only
 * validates (see LeviathanRide). Footprint derived from the BODY slices of the hit zones: the middle ~76% of the torso length, never head, tail or belly.
 */
public final class LeviathanPlatform {
    private LeviathanPlatform() {}

    public static final double TOP, ZMIN, ZMAX, ZMID, HX;
    static {
        List<Double> tops = new ArrayList<>();
        double zmin = Double.MAX_VALUE, zmax = -Double.MAX_VALUE, hx = 0; int n = 0;
        for (LeviathanHitboxes.Slice s : LeviathanHitboxes.slices()) {
            if (s.zone() != LeviathanHitboxes.BODY) continue;
            tops.add(s.cy() + s.hy()); zmin = Math.min(zmin, s.cz() - s.hz()); zmax = Math.max(zmax, s.cz() + s.hz()); hx += s.hx(); n++;
        }
        if (n == 0) { TOP = 12; ZMIN = -8; ZMAX = 8; HX = 4; }
        else {
            Collections.sort(tops);
            double len = zmax - zmin;
            TOP = tops.get(tops.size() / 2);                       // median dorsal height: the player stands on the typical back line
            ZMIN = zmin + len * 0.12; ZMAX = zmax - len * 0.12;
            HX = Math.min(6.0, hx / n * 0.7);
        }
        ZMID = (ZMIN + ZMAX) / 2.0;
    }

    private static double[] axis(float yaw, float pitch, float bank, double x, double y, double z, double[] o) {
        double[] p = LeviathanHitboxes.pose(x, y, z, yaw, pitch, bank);
        return new double[] {p[0] - o[0], p[1] - o[1], p[2] - o[2]};
    }

    /** World offset (from the entity position) -> whale-frame coordinates {lx, ly, lz}. */
    public static double[] toLocal(double dx, double dy, double dz, float yaw, float pitch, float bank) {
        double[] o = LeviathanHitboxes.pose(0, 0, 0, yaw, pitch, bank);
        double[] ex = axis(yaw, pitch, bank, 1, 0, 0, o), ey = axis(yaw, pitch, bank, 0, 1, 0, o), ez = axis(yaw, pitch, bank, 0, 0, 1, o);
        double wx = dx - o[0], wy = dy - o[1], wz = dz - o[2];
        return new double[] {wx * ex[0] + wy * ex[1] + wz * ex[2], wx * ey[0] + wy * ey[1] + wz * ey[2], wx * ez[0] + wy * ez[1] + wz * ez[2]};
    }

    /** Whale-frame coordinates -> world offset from the entity position. */
    public static double[] fromLocal(double lx, double ly, double lz, float yaw, float pitch, float bank) {
        return LeviathanHitboxes.pose(lx, ly, lz, yaw, pitch, bank);
    }

    public static boolean onSurface(double lx, double lz, double margin) { return Math.abs(lx) <= HX + margin && lz >= ZMIN - margin && lz <= ZMAX + margin; }
}
