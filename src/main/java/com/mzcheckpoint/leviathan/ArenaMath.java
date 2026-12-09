package com.mzcheckpoint.leviathan;

/** Pure arena maths (no Minecraft types; unit-tested by tools/com/mzcheckpoint/leviathan/ArenaSim). */
public final class ArenaMath {
    private ArenaMath() {}

    /** Pulls (tx,ty,tz) horizontally back inside {@code radius} of (cx,cz), keeping the direction; inside points are returned unchanged. */
    public static double[] clamp(double cx, double cz, double tx, double ty, double tz, double radius) {
        double dx = tx - cx, dz = tz - cz, h = Math.hypot(dx, dz);
        if (h <= radius || h < 1.0E-6) return new double[] {tx, ty, tz};
        return new double[] {cx + dx / h * radius, ty, cz + dz / h * radius};
    }

    /** True when (x,z) lies in the box [x0-m, x1+m] x [z0-m, z1+m]. */
    public static boolean inFootprint(double x, double z, int x0, int x1, int z0, int z1, int m) { return x >= x0 - m && x <= x1 + m && z >= z0 - m && z <= z1 + m; }

    /** Clone attack weights {CHARGE, BITE, BEAM, FLYBY, LOW}: clone 0 charges/bites, clone 1 favours passes; both can offer the low pass (boarding). Never the previous attack. */
    public static double[] cloneWeights(int index, int last) {
        double[] w = {3, 2, 0, 2, 3};
        if (index == 0) { w[0] = 4; w[1] = 3; w[3] = 1; } else { w[0] = 1; w[1] = 1; w[3] = 4; }
        if (last >= 0) w[last] = 0;
        return w;
    }
}
