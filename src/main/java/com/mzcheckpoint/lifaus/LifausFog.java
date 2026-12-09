package com.mzcheckpoint.lifaus;

/**
 * Basic ambient mist of the Plains of Lifaus (pure maths, shared by server and client).
 *
 * Density is a number 0..1 per player. Only PARTICIPANTS of the encounter ever get a density above 0 (LifausService); it is sent to the
 * client as a whole percent and applied by the render-fog hook (client.lifaus.LifausFogHook): density 1 = about 5-8 blocks of visibility
 * ({@link #fogEnd} never goes under {@value #MIN_VISIBILITY}). The ambient()/shaped() helpers of the first delivery are no longer used by the service
 * (no mist for non participants) and are kept only because they are tested; particles are no longer used.
 */
public final class LifausFog {
    private LifausFog() {}

    public static final double OUTER = 170, INNER = 55, AMBIENT_MAX = 0.30, MIN_VISIBILITY = 5;
    /** Fog colour the renderer is tinted towards (grey-white mist). */
    public static final float MIST_R = 0.78f, MIST_G = 0.80f, MIST_B = 0.82f;
    /** Players taking part in the encounter see this density (0.7 = tuned value; 1.0 = about 5-8 blocks of visibility). */
    public static final double ENCOUNTER_DENSITY = 0.7;

    /** Light mist around the tree: 0 beyond OUTER, AMBIENT_MAX within INNER, smooth in between. */
    public static double ambient(double dist) {
        if (dist >= OUTER) return 0;
        if (dist <= INNER) return AMBIENT_MAX;
        double t = (OUTER - dist) / (OUTER - INNER);
        return AMBIENT_MAX * t * t * (3 - 2 * t);
    }

    /** More mist at dawn and dusk, a slow breathing pulse; always within 0..AMBIENT_MAX*1.35 and zero where the base is zero. */
    public static double shaped(double base, long dayTime, long gameTime) {
        if (base <= 0) return 0;
        long t = Math.floorMod(dayTime, 24000L);
        double edge = (t >= 22000 || t <= 1500) ? 0.25 : (t >= 11500 && t <= 13500) ? 0.18 : 0;
        double pulse = 0.06 * Math.sin(gameTime / 400.0);
        return clamp(base * (1 + edge + pulse), 0, AMBIENT_MAX * 1.35);
    }

    /** The event (stage 3) can only raise the density above the ambient one. */
    public static double combine(double ambient, double event) { return clamp(Math.max(ambient, event), 0, 1); }

    public static int toPercent(double density) { return (int) Math.round(clamp(density, 0, 1) * 100); }
    public static double fromPercent(int p) { return Math.max(0, Math.min(100, p)) / 100.0; }

    /** Moves {@code cur} towards {@code target} by at most {@code rate} (per call). */
    public static double approach(double cur, double target, double rate) {
        return cur < target ? Math.min(target, cur + rate) : Math.max(target, cur - rate);
    }

    /** Render fog end distance for a density; never under MIN_VISIBILITY and never above the base distance. */
    public static double fogEnd(double baseEnd, double density) {
        return Math.min(baseEnd, Math.max(MIN_VISIBILITY, baseEnd * (1 - 0.975 * clamp(density, 0, 1))));
    }

    /**
     * Value for one of the six floats of the renderer's fog buffer (0 env start, 1 env end, 2 render-distance start, 3 render-distance end,
     * 4 sky end, 5 cloud end). Density 0 returns {@code v} untouched. With density 1 the terrain fog ends at about 11-12 blocks (+-7% slow
     * breathing from {@code phase}), starts at 20% of that, and the sky/cloud fog closes in too, so the mist reaches the sky. Never below
     * {@link #MIN_VISIBILITY}, never above the original value.
     */
    public static float apply(int idx, float v, double density, double phase) {
        if (density <= 0.001 || idx < 0 || idx > 5) return v;
        double breath = 1 + 0.07 * Math.sin(phase) * clamp(density, 0, 1);
        double end = Math.min(v, fogEnd(Math.max(v, 1.0), density) * breath);
        end = Math.max(Math.min(v, MIN_VISIBILITY), end);
        switch (idx) {
            case 0: case 2: return (float) Math.min(v, Math.max(0, fogEnd(Math.max(v, 1.0), density) * 0.2 * breath));
            case 1: case 3: return (float) end;
            default: return (float) Math.min(v, Math.max(MIN_VISIBILITY, fogEnd(Math.max(v, 1.0), density) * 1.6 * breath));
        }
    }

    /** Client mist particles per 2 ticks for a density (hard cap: keeps the cost flat). */
    public static int particlesPerStep(double density) { return (int) Math.min(MAX_PARTICLES, Math.floor(clamp(density, 0, 1) * MAX_PARTICLES + 0.35)); }
    public static final int MAX_PARTICLES = 6;

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
