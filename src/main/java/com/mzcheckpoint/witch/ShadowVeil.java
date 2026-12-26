package com.mzcheckpoint.witch;

/**
 * Pure rules of the Witch's shadow at the edges of the view (client visual of M1; no Minecraft classes, tested by
 * ScentSim). A very subtle atmospheric presence in the background, never an obstacle:
 *  - very low maximum opacity ({@link #MAX_OPACITY}) even at the highest scent, about half of it in daylight;
 *  - the texture leaves the centre of the screen completely clear (only the outer band and corners darken) and is
 *    drawn UNDER the HUD (hotbar, health, chat, menus stay on top);
 *  - no flicker, flashes or distortion; opacity changes only slowly ({@link #step}: about 25 s to reach the maximum);
 *  - organic, very slow motion (redesign): three layers of depth (rim, front, haze) whose shapes morph through
 *    seamless frame sequences of 17 and 23 frames (coprime: no recognisable repetition) and advance or withdraw with
 *    the presence and a non-periodic wander (value noise in time, cells of 20-30 s); never inward past the
 *    texture's clear centre (scale always >= 1);
 *  - withdraws quickly (about 1 s) in combat, cinematics or anything that makes seeing harder;
 *  - the player can lower it or turn it off (client configuration); that never touches the scent or its effects,
 *    which live on the server.
 */
public final class ShadowVeil {
    private ShadowVeil() {}

    public static final float MAX_OPACITY = 0.16F;
    /** Opacity by level (0..4). Level 0 and the permanent level 1 draw nothing. */
    private static final float[] BASE = {0F, 0F, 0.05F, 0.085F, 0.12F};
    private static final float FRESH_MAX = 0.04F;
    public static final float RISE_PER_TICK = MAX_OPACITY / 500F;   // ~25 s from nothing to the maximum
    public static final float FALL_PER_TICK = MAX_OPACITY / 20F;    // ~1 s to withdraw

    /**
     * @param darkness     0 = full light .. 1 = darkness (already smoothed)
     * @param intensityPct the player's setting, 0..100 (0 = off)
     * @param suppressed   combat, cinematic, Garden, hidden HUD, impaired vision...
     */
    public static float target(int total, int fresh, float darkness, int intensityPct, boolean suppressed) {
        if (suppressed || intensityPct <= 0) return 0F;
        int level = WitchModel.levelOf(total);
        float base = BASE[Math.max(0, Math.min(4, level))];
        float freshPart = level == 0 ? 0F : Math.min(FRESH_MAX, fresh / 1000F * 0.12F);
        float light = 0.5F + 0.5F * Math.max(0F, Math.min(1F, darkness));
        float pct = Math.min(100, intensityPct) / 100F;
        return Math.min(MAX_OPACITY, (base + freshPart) * light) * pct;
    }

    /**
     * Local darkening when an apparition of Satella is near: proximity 0..1 (1 = very close) raises the veil up to 75 % of the usual maximum (12 % opacity), even with
     * no scent. It never passes the global maximum and obeys the same intensity setting and suppression (combat, cinematics...).
     */
    public static float presence(float proximity, int intensityPct, boolean suppressed) {
        if (suppressed || intensityPct <= 0) return 0F;
        float p = Math.max(0F, Math.min(1F, proximity));
        return Math.min(MAX_OPACITY, MAX_OPACITY * 0.75F * p) * Math.min(100, intensityPct) / 100F;
    }

    // ------------------------------------------------------------------ redesign: layers and slow organic motion

    /** Layer weights: the composite never passes {@code shown} (they add up to 1). */
    public static final float W_RIM = 0.50F, W_FRONT = 0.35F, W_HAZE = 0.15F;
    public static final int RIM_FRAMES = 17, FRONT_FRAMES = 23;
    public static final double RIM_SEC_PER_FRAME = 1.9, FRONT_SEC_PER_FRAME = 2.7;
    /** Base over-scan so drift never uncovers a screen edge. */
    public static final float OVERSCAN = 1.03F;
    public static final float MAX_DRIFT_X = 2.5F, MAX_DRIFT_Y = 1.5F;   // GUI pixels

    /** Smooth non-periodic wander in [-1, 1]: 1D value noise with smoothstep, one random value per cell. */
    public static double wander(long seed, double t, double cellSeconds) {
        double x = t / cellSeconds;
        long i = (long) Math.floor(x);
        double f = x - i;
        f = f * f * (3 - 2 * f);
        return lerp(hash(seed, i), hash(seed, i + 1), f);
    }

    private static double lerp(double a, double b, double f) { return a + (b - a) * f; }

    private static double hash(long seed, long i) {
        long h = seed * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 31); h *= 0x94D049BB133111EBL; h ^= (h >>> 29);
        return ((h >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }

    /**
     * Scale of a layer around the screen centre (>= {@link #OVERSCAN}): the less presence, the further out the shadow is
     * pushed (it "invades" as the scent grows and withdraws as it fades), plus a slow breath-like wander.
     */
    public static float layerScale(float shown, double t, long seed, double cellSeconds) {
        float p = Math.max(0F, Math.min(1F, shown / MAX_OPACITY));
        double retreat = 0.16 * Math.pow(1 - p, 1.5) + 0.025 * (wander(seed, t, cellSeconds) + 1) / 2;
        return (float) (OVERSCAN + retreat);
    }

    /** Flipbook position: {frame, next frame, blend 0..1}; seamless at the loop. */
    public static double[] frame(double t, int frames, double secPerFrame) {
        double pos = t / secPerFrame;
        long i = (long) Math.floor(pos);
        double f = pos - i;
        int a = (int) Math.floorMod(i, (long) frames);
        return new double[] {a, (a + 1) % frames, f};
    }

    /** One client tick towards the target: slow to appear, quick to withdraw, never a jump. */
    public static float step(float current, float target) {
        float d = target - current;
        float next = d > 0 ? current + Math.min(d, RISE_PER_TICK) : current + Math.max(d, -FALL_PER_TICK);
        return next < 0.001F && target == 0F ? 0F : next;
    }
}
