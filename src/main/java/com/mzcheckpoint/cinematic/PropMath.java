package com.mzcheckpoint.cinematic;

/**
 * Pure maths of the Garden props shown during the cinematics (parasol sway, chair slides). No Minecraft classes, tested by PropSim.
 * A block_display draws its block in [0,1]^3 from the entity position O; its transformation is v' = T + R v. To turn the canopy about a
 * pivot P the translation of the display at O must be T = P + R (O - P) - O.
 */
public final class PropMath {
    private PropMath() {}

    /** Largest tilt of the canopy (radians, ~2.6 degrees: about 0.16 blocks at the finial). */
    public static final float SWAY_MAX = 0.045f;
    public static final int SWAY_EASE_TICKS = 40;

    /** Rotation vector (rx, 0, rz) of the canopy at {@code tick}: two slow, unrelated oscillations (a breeze, never a metronome), eased in. */
    public static double[] sway(long tick) {
        double e = ViewMath.smooth(Math.min(1f, tick / (float) SWAY_EASE_TICKS));
        double a = SWAY_MAX * e;
        return new double[] { a * Math.sin(tick * 0.071) * 0.8 + a * 0.2 * Math.sin(tick * 0.173 + 0.7), 0, a * Math.sin(tick * 0.053 + 1.1) * 0.8 + a * 0.2 * Math.sin(tick * 0.131) };
    }

    /** Unit quaternion (x, y, z, w) of the rotation vector r (axis = r / |r|, angle = |r|); identity when r is zero. */
    public static double[] quat(double[] r) {
        double ang = Math.sqrt(r[0] * r[0] + r[1] * r[1] + r[2] * r[2]);
        if (ang < 1e-12) return new double[] { 0, 0, 0, 1 };
        double s = Math.sin(ang / 2) / ang;
        return new double[] { r[0] * s, r[1] * s, r[2] * s, Math.cos(ang / 2) };
    }

    /** Rotates v by the unit quaternion q. */
    public static double[] rotate(double[] q, double[] v) {
        double x = q[0], y = q[1], z = q[2], w = q[3];
        double tx = 2 * (y * v[2] - z * v[1]), ty = 2 * (z * v[0] - x * v[2]), tz = 2 * (x * v[1] - y * v[0]);
        return new double[] { v[0] + w * tx + (y * tz - z * ty), v[1] + w * ty + (z * tx - x * tz), v[2] + w * tz + (x * ty - y * tx) };
    }

    /** Translation of the display placed at O so that, with rotation q, the whole canopy turns rigidly about the pivot P. */
    public static double[] pivotTranslation(double[] q, double[] p, double[] o) {
        double[] r = rotate(q, new double[] { o[0] - p[0], o[1] - p[1], o[2] - p[2] });
        return new double[] { p[0] + r[0] - o[0], p[1] + r[1] - o[1], p[2] + r[2] - o[2] };
    }
}
