package com.mzcheckpoint.cinematic;

/** Small pure helpers shared by the cinematics (no Minecraft classes). Angles are Minecraft degrees (yaw 0 = south, pitch negative = up). */
public final class ViewMath {
    private ViewMath() {}

    public static float clamp01(float t) { return t < 0f ? 0f : (t > 1f ? 1f : t); }
    /** Smoothstep: zero speed at both ends. */
    public static float smooth(float t) { t = clamp01(t); return t * t * (3f - 2f * t); }
    /** Smootherstep: zero speed and zero acceleration at both ends (used for camera paths: no visible start/stop). */
    public static float smoother(float t) { t = clamp01(t); return t * t * t * (t * (t * 6f - 15f) + 10f); }
    public static float easeOut(float t) { t = clamp01(t); float u = 1f - t; return 1f - u * u * u; }
    public static float easeIn(float t) { t = clamp01(t); return t * t * t; }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    /** Minecraft yaw that looks from (fx,fz) to (tx,tz). */
    public static float yawTo(double fx, double fz, double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(-(tx - fx), tz - fz));
    }

    public static float pitchTo(double fx, double fy, double fz, double tx, double ty, double tz) {
        double h = Math.hypot(tx - fx, tz - fz);
        return (float) -Math.toDegrees(Math.atan2(ty - fy, h));
    }

    /** Shortest signed difference b - a in degrees, in (-180, 180]. */
    public static float angleDiff(float a, float b) { return ((b - a) % 360f + 540f) % 360f - 180f; }
}
