package com.mzcheckpoint.leviathan.fight;

/** Pure maths of the ground shockwave (Howl) and the plunge impact: an expanding ring that only hurts whoever is on the ground. No Minecraft imports. */
public final class ShockGeom {
    private ShockGeom() {}

    /** Ring radius {@code age} ticks after the howl (age 1-based) at {@code speed} blocks/tick, capped at {@code max}. */
    public static double radius(int age, double speed, double max) { return Math.min(max, Math.max(0, age) * speed); }

    /** True when a point at horizontal distance {@code dist} from the centre is inside the ring band (radius +- halfWidth). */
    public static boolean inBand(double dist, double radius, double halfWidth) { return Math.abs(dist - radius) <= halfWidth; }

    /** Jumping clears the ring: feet higher than {@code clear} above the ground are safe. */
    public static boolean airborne(double feetAboveGround, double clear) { return feetAboveGround > clear; }

    /** Full hit test of the ring against one player (grounded and inside the band). */
    public static boolean hits(double dist, double radius, double halfWidth, double feetAboveGround, double clear) {
        return inBand(dist, radius, halfWidth) && !airborne(feetAboveGround, clear);
    }

    /** Ticks the ring needs to cross a point at {@code dist} (for fairness checks: a jump of ~12 ticks must cover the band crossing). */
    public static double crossTicks(double halfWidth, double speed) { return 2 * halfWidth / speed; }
}
