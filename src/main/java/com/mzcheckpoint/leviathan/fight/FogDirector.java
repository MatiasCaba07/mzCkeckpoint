package com.mzcheckpoint.leviathan.fight;

import java.util.Random;

/**
 * The fog as a combat mechanic (pure maths, no Minecraft imports). The mist breathes in a cycle CLEAR -> ROLLING -> DENSE -> BREAK:
 * clear = the whale is readable from afar, rolling = the mist closes in (audible warning), dense = visibility of about 10-15 blocks (the whale is heard and glimpsed, not seen),
 * break = a gap opens (the original shows itself). Each phase has its own rhythm (more dense time the further the fight goes). The density follows the target at a limited
 * rate (never a pop). Density maps to blocks through LifausFog.fogEnd: end = base * (1 - 0.975 * density), so 0.93 gives ~12 blocks at 8 chunks of render distance (~15 at 10, ~18 at 12).
 */
public final class FogDirector {
    public enum Mode { CLEAR, ROLLING, DENSE, BREAK }

    public static final double CLEAR_D = 0.45, DENSE_D = 0.93, RATE = 0.006;
    public record Profile(int clear, int rolling, int dense, int brk, double denseDensity) {}

    /** Cycle lengths in ticks per phase (1 = original, 2 = clones, 3 = wounded). */
    public static Profile profile(int phase) {
        return switch (phase) {
            case 1 -> new Profile(400, 120, 160, 100, 0.85);
            case 2 -> new Profile(200, 80, 300, 80, DENSE_D);
            default -> new Profile(150, 60, 260, 60, DENSE_D);
        };
    }

    private Mode mode = Mode.CLEAR;
    private int age;
    private int len = -1;
    private double density = CLEAR_D;

    public Mode mode() { return mode; }
    public double density() { return density; }
    public void reset() { mode = Mode.CLEAR; age = 0; len = -1; density = CLEAR_D; }

    private int lenOf(Profile p, Mode m, Random r) {
        int base = switch (m) { case CLEAR -> p.clear; case ROLLING -> p.rolling; case DENSE -> p.dense; case BREAK -> p.brk; };
        return (int) Math.max(20, base * (0.85 + 0.3 * r.nextDouble()));
    }

    private double target(Profile p) {
        double u = len <= 0 ? 1 : Math.min(1.0, age / (double) len), s = u * u * (3 - 2 * u);
        return switch (mode) {
            case CLEAR -> CLEAR_D;
            case ROLLING -> CLEAR_D + (p.denseDensity - CLEAR_D) * s;
            case DENSE -> p.denseDensity;
            case BREAK -> p.denseDensity + (CLEAR_D - p.denseDensity) * s;
        };
    }

    /** One tick. Returns the density to apply (0..1). */
    public double step(int phase, Random r) {
        Profile p = profile(phase);
        if (len < 0) len = lenOf(p, mode, r);
        if (++age >= len) { mode = Mode.values()[(mode.ordinal() + 1) % 4]; age = 0; len = lenOf(p, mode, r); }
        double t = target(p);
        density = density < t ? Math.min(t, density + RATE) : Math.max(t, density - RATE);
        return density;
    }
}
