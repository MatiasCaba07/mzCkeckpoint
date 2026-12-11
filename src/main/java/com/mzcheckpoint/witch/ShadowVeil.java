package com.mzcheckpoint.witch;

/**
 * Pure rules of the Witch's shadow at the edges of the view (client visual of M1; no Minecraft classes, tested by
 * ScentSim). A very subtle atmospheric presence in the background, never an obstacle:
 *  - very low maximum opacity ({@link #MAX_OPACITY}) even at the highest scent, about half of it in daylight;
 *  - the texture leaves the centre of the screen completely clear (only the outer band and corners darken) and is
 *    drawn UNDER the HUD (hotbar, health, chat, menus stay on top);
 *  - no flicker, flashes, distortion or constant motion: a still image whose opacity changes only slowly
 *    ({@link #step}: about 25 s to reach the maximum), so it never draws attention;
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

    /** One client tick towards the target: slow to appear, quick to withdraw, never a jump. */
    public static float step(float current, float target) {
        float d = target - current;
        float next = d > 0 ? current + Math.min(d, RISE_PER_TICK) : current + Math.max(d, -FALL_PER_TICK);
        return next < 0.001F && target == 0F ? 0F : next;
    }
}
