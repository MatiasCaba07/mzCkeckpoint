package com.mzcheckpoint.leviathan;

import java.util.Random;

/** Pure flight maths for the Leviathan (no Minecraft types, so it is unit-tested by tools/com/mzcheckpoint/leviathan/LeviathanSim.java). */
public final class LeviathanFlight {
    private LeviathanFlight() {}

    /** Cruise speed in blocks per tick (7 blocks/s: slow and stately for a 40-block creature). */
    public static final double CRUISE = 0.35;
    public static final float MAX_YAW_STEP = 1.2F;     // degrees per tick (24 deg/s)
    public static final float MAX_PITCH_STEP = 0.8F;
    public static final float MAX_PITCH = 18.0F;
    public static final double ACCEL = 0.01;
    public static final double LEASH = 120.0;          // never wanders further than this from its home
    public static final double ORBIT_MIN = 28.0, ORBIT_MAX = 52.0;
    public static final double ALT_MIN = 12.0, ALT_MAX = 26.0;   // above the reference level (player / home)
    public static final double CLEARANCE = 14.0;       // preferred height above the terrain ahead

    /** Shortest signed angle in degrees, in (-180, 180]. */
    public static float wrap(float deg) {
        deg %= 360.0F;
        if (deg > 180.0F) deg -= 360.0F;
        if (deg <= -180.0F) deg += 360.0F;
        return deg;
    }

    /** Moves {@code cur} towards {@code target} (both degrees) by at most {@code maxStep}, along the short way. */
    public static float approachAngle(float cur, float target, float maxStep) {
        float d = wrap(target - cur);
        if (d > maxStep) d = maxStep;
        if (d < -maxStep) d = -maxStep;
        return cur + d;
    }

    public static float approach(float cur, float target, float maxStep) {
        float d = target - cur;
        return cur + Math.max(-maxStep, Math.min(maxStep, d));
    }

    /** Minecraft yaw (0 = +Z, -90 = +X) of the horizontal direction (dx, dz). */
    public static float yawTo(double dx, double dz) { return (float) Math.toDegrees(Math.atan2(-dx, dz)); }

    /** Minecraft pitch (positive = looking down) towards a target (dx, dy, dz). */
    public static float pitchTo(double dx, double dy, double dz) { return (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))); }

    /** Unit direction of a Minecraft yaw/pitch. */
    public static double[] direction(float yaw, float pitch) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        return new double[] {-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p)};
    }

    /** Target speed: cruise, slowed down while turning hard (up to 45 % less at a 90 degree error). */
    public static double targetSpeed(float yawError) {
        return CRUISE * (1.0 - 0.45 * Math.min(1.0, Math.abs(yawError) / 90.0));
    }

    /**
     * Next patrol point: a random point on a ring of radius ORBIT_MIN..ORBIT_MAX around (cx, cz) at ALT_MIN..ALT_MAX above cy.
     * If the centre is further than the leash from home, the centre is replaced by home. Result {x, y, z}.
     */
    public static double[] pickWaypoint(Random r, double cx, double cy, double cz, double hx, double hy, double hz) {
        if (Math.hypot(cx - hx, cz - hz) > LEASH) { cx = hx; cy = hy; cz = hz; }
        double a = r.nextDouble() * Math.PI * 2, d = ORBIT_MIN + r.nextDouble() * (ORBIT_MAX - ORBIT_MIN);
        double x = cx + Math.cos(a) * d, z = cz + Math.sin(a) * d;
        double y = cy + ALT_MIN + r.nextDouble() * (ALT_MAX - ALT_MIN);
        // keep the point inside the leash of home as well
        double dx = x - hx, dz = z - hz, h = Math.hypot(dx, dz);
        if (h > LEASH) { x = hx + dx / h * LEASH; z = hz + dz / h * LEASH; }
        return new double[] {x, y, z};
    }

    /** Smoothed jaw: moves {@code mouth} towards {@code target}, opening faster than closing. */
    public static float jaw(float mouth, float target) { return approach(mouth, target, target > mouth ? 0.10F : 0.05F); }

    /** Banking (roll) in degrees from the yaw change of the last tick; positive banks to the inside of the turn. */
    public static float bankFor(float yawDelta) { return Math.max(-22.0F, Math.min(22.0F, yawDelta * 14.0F)); }
}
