package com.mzcheckpoint.cinematic;

/**
 * Every rule and number of the Return by Death cinematic (pure: no Minecraft classes, tested by tools/.../RbdSim).
 *
 *   DEATH     SHORT: blood stains the screen, black. Others: silence, colour drains, the Witch's hands, heartbeats, black
 *   MEMORIES  (FULL / LOOP) dark fragments of the run; in a LOOP they go backwards
 *   VOID      black until the server has restored the checkpoint (at least voidMin)
 *   RETURN    no rewind effect: the restored world is simply there; breath, the head jerks up, control comes back
 */
public final class RbdTimeline {
    private RbdTimeline() {}

    /** SHORT: any death. FULL: first death after a quiet period. LOOP: death loop (the checkpoint steps back). */
    public enum Tier { SHORT, FULL, LOOP }
    public enum Cause { OTHER, FALL, DROWN, FIRE, MOB }

    public static Tier tier(boolean loop, boolean quiet) { return loop ? Tier.LOOP : quiet ? Tier.FULL : Tier.SHORT; }

    // LOOP: death + memories + void = 13.35 s, the length of loop_break.ogg, so it ends as the player reappears.
    // SHORT: only blood and black; no memories, no return: control comes back as soon as the player is alive.
    public static float deathS(Tier t)    { return t == Tier.SHORT ? 1.0f : t == Tier.FULL ? 5.0f : 6.4f; }
    public static float memoriesS(Tier t) { return t == Tier.SHORT ? 0f   : t == Tier.FULL ? 2.6f : 5.9f; }
    public static float voidMinS(Tier t)  { return t == Tier.SHORT ? 0f   : t == Tier.FULL ? 0.7f : 1.05f; }
    public static float returnS(Tier t)   { return t == Tier.SHORT ? 0f   : t == Tier.FULL ? 2.4f : 2.6f; }
    /** SHORT: the respawn is asked a bit before the screen is fully black, so no time is wasted. */
    public static float respawnAtS(Tier t) { return t == Tier.SHORT ? 0.7f : deathS(t); }
    /** SHORT: non-blocking fade from black, with the player already in control. */
    public static final float SHORT_FADE_S = 0.35f;
    public static float totalS(Tier t)    { return deathS(t) + memoriesS(t) + voidMinS(t) + returnS(t); }
    public static int memoryCount(Tier t) { return t == Tier.SHORT ? 0 : t == Tier.FULL ? 7 : 12; }
    /** The client gives up waiting for the restore, and the whole thing, after these. */
    public static final float VOID_MAX_S = 20f, HARD_MAX_S = 45f;

    private static final float[] BEATS_SHORT = {}, BEATS_FULL = {1.7f, 2.9f, 3.9f}, BEATS_LOOP = {1.5f, 2.7f, 3.8f, 4.7f, 5.5f};

    public static float[] beats(Tier t) { return t == Tier.SHORT ? BEATS_SHORT : t == Tier.FULL ? BEATS_FULL : BEATS_LOOP; }

    /** 0..1 squeeze of the heart: jumps on every beat and decays. */
    public static float pulse(Tier tier, float t) {
        float v = 0f;
        for (float b : beats(tier)) if (t >= b) v = Math.max(v, (float) Math.exp(-(t - b) * 7.0));
        return v;
    }

    public static float clamp01(float t) { return t < 0f ? 0f : (t > 1f ? 1f : t); }
    public static float smooth(float t) { t = clamp01(t); return t * t * (3f - 2f * t); }

    // ------------------------------------------------------------ DEATH (t = seconds since the death)
    /** 0 = full colour, 1 = grey. The first instant is untouched: the world simply stops. */
    public static float grey(Tier tier, float t) { return tier == Tier.SHORT ? 0f : smooth((t - 0.45f) / 1.4f); }
    /** 0 = no hand, 1 = fingers closed on the chest. SHORT deaths show no hand at all. */
    public static float reach(Tier tier, float t) {
        if (tier == Tier.SHORT) return 0f;
        return smooth((t - 0.7f) / (deathS(tier) - 2.1f));
    }
    /** Black over the frozen world: hard and early on SHORT, closing at the end otherwise. */
    public static float black(Tier tier, float t) {
        if (tier == Tier.SHORT) return smooth((t - 0.62f) / 0.33f);
        return smooth((t - (deathS(tier) - 0.55f)) / 0.45f);
    }

    // ------------------------------------------------------------ MEMORIES
    /** Which memory is on screen; in a LOOP they run from the newest to the oldest. */
    public static int memoryIndex(Tier tier, float m, int count) {
        if (count <= 0) return -1;
        int i = (int) (m / memoriesS(tier) * count);
        i = Math.max(0, Math.min(count - 1, i));
        return tier == Tier.LOOP ? count - 1 - i : i;
    }
    /** Visibility of the fragment on screen: fades in and out, black between two of them. */
    public static float memoryAlpha(Tier tier, float m, int count) {
        if (count <= 0 || m < 0 || m >= memoriesS(tier)) return 0f;
        float u = (m / memoriesS(tier) * count) % 1f;
        return (float) Math.pow(Math.sin(Math.PI * u), 0.7) * 0.85f;
    }

    // ------------------------------------------------------------ RETURN (r = seconds since the cut to the restored world)
    /** Eye opening. */
    public static float aperture(Tier tier, float r) { return returnS(tier) <= 0f ? 1f : smooth(r / (returnS(tier) * 0.45f)); }
    /** Degrees added to the pitch: the head hangs and jerks up. Ends at exactly 0. */
    public static float headPitch(Tier tier, float r) {
        float dur = returnS(tier) * 0.75f;
        if (dur <= 0f) return 0f;
        float u = clamp01(r / dur);
        return u >= 1f ? 0f : 22f * (float) (Math.cos(u * Math.PI * 1.5) * (1 - u));
    }
    public static float returnVignette(Tier tier, float r) { return returnS(tier) <= 0f ? 0f : 0.8f * (1f - smooth(r / returnS(tier))); }
}
