package com.mzcheckpoint.client.cinematic;

/**
 * Every number of the revive cinematic in one place, plus the pure maths that depends on them
 * (no Minecraft classes, so it can be tested on its own).
 *
 * Timeline:
 *   MEMORIES  13.351 s  (same length as loop_break.ogg)  flashing real captures of the match
 *   AWAIT     until the server says the checkpoint is restored (black)
 *   SCENE     6.4 s     third person: wide shot -> push-in -> hold on the face
 *   BLINK     1.8 s     eyelids close, camera goes back to first person, eyelids open
 */
public final class CinematicTiming {
    private CinematicTiming() {}

    // ------------------------------------------------------------ memories
    public static final long MEMORY_NS = 13_351_000_000L;

    /**
     * The reference clip lasts {@link #REF_TOTAL_S} s; the whole of it is stretched over {@link #MEMORY_NS}
     * (the length of loop_break.ogg, which never changes). Every moment below is a FRACTION of that length,
     * measured on the reference, so the proportions of the clip survive the stretch:
     *
     *   0.000 - 0.062   black lead                 (0.25 s of 4.04 s)
     *   0.062 - 0.31    dark ramp, green cast      (the image climbs from nothing to ~0.8)
     *   0.31  - 0.62    mid section, green cast    (with a dark dip at ~0.45)
     *   0.62  - 0.84    bright plateau, warm cast  (magenta / violet / amber)
     *   0.84  - 0.975   one last shot sinking into black, then ~0.1 s of black
     */
    static final float REF_TOTAL_S = 4.04f;
    /** Reference frame (1/23.976 s) expressed in memory-sequence seconds: the unit the cuts are quantised to. */
    static final float REF_FRAME_S = (MEMORY_NS / 1e9f) / (REF_TOTAL_S * 23.976f);

    /** Fraction of the sequence that stays black before the first shot. */
    static final float LEAD_FRAC = 0.062f;
    /** Fraction at which the last shot starts (it holds while the exposure sinks to black). */
    static final float LAST_SHOT_FRAC = 0.855f;
    /** After this fraction the colour grade goes from the green cast to the warm one. */
    static final float WARM_FROM = 0.62f;

    /**
     * Global exposure of the reference (99th percentile of the luminance of every frame, smoothed over 7 frames
     * and normalised), sampled at 41 evenly spaced points of the clip. 0 = black, 1 = the brightest it gets.
     */
    private static final float[] ENV = {
        0.00f, 0.00f, 0.07f, 0.12f, 0.16f, 0.19f, 0.19f, 0.21f, 0.25f, 0.31f,
        0.34f, 0.41f, 0.49f, 0.61f, 0.68f, 0.75f, 0.80f, 0.68f, 0.65f, 0.55f,
        0.67f, 0.74f, 0.86f, 0.90f, 0.92f, 0.95f, 0.99f, 0.91f, 0.83f, 0.85f,
        0.92f, 0.98f, 1.00f, 0.95f, 0.84f, 0.66f, 0.49f, 0.36f, 0.24f, 0.06f,
        0.00f};

    /** Global exposure (0 = black, 1 = full) at second {@code t} of the memory sequence. */
    public static float envelope(float t) {
        float tau = clamp01(t / (MEMORY_NS / 1e9f));
        float x = tau * (ENV.length - 1);
        int i = Math.min(ENV.length - 2, (int) x);
        return ENV[i] + (ENV[i + 1] - ENV[i]) * (x - i);
    }

    // ------------------------------------------------------------ waiting for the restore
    /** After the memories: how long we wait for the server before giving up and returning the game. */
    public static final long AWAIT_MAX_NS = 25_000_000_000L;
    /** Extra black ticks after the server reports the restore, so blocks and entities settle on the client. */
    public static final int SETTLE_TICKS = 10;
    /** Absolute ceiling of the whole cinematic. Past this the game is handed back no matter what. */
    public static final long HARD_TIMEOUT_NS = 60_000_000_000L;

    // ------------------------------------------------------------ third person scene
    public static final long SCENE_NS = 6_400_000_000L;
    static final float SCENE_FADE_IN_S = 0.50f;

    // ------------------------------------------------------------ final blink
    public static final long BLINK_NS = 1_800_000_000L;
    /** Eyelids are fully closed between these two moments (seconds into the blink). */
    public static final float BLINK_SWAP_S = 0.32f;
    public static final float BLINK_HUD_S = 0.50f;

    /** Eye opening, 0 = closed, 1 = fully open, {@code b} seconds into the blink. */
    public static float aperture(float b) {
        if (b < 0.28f) return 1f - easeIn(b / 0.28f);
        if (b < 0.50f) return 0f;
        if (b < 0.90f) return 0.35f * smooth((b - 0.50f) / 0.40f);
        if (b < 1.10f) return 0.35f + (0.10f - 0.35f) * smooth((b - 0.90f) / 0.20f);
        if (b < 1.80f) return 0.10f + 0.90f * easeOut((b - 1.10f) / 0.70f);
        return 1f;
    }

    // ------------------------------------------------------------ audio (seconds / ticks)
    /** The revive chime starts this many seconds after the face close-up is reached. */
    public static final float CHIME_DELAY_S = 0.10f;
    /** Recap's own audio is kept alive this many ticks after the cinematic ends so nothing is cut. */
    public static final int AUDIO_TAIL_TICKS = 40;
    /** How long Recap's renderer stays muted after a completed cinematic (recovery window). */
    public static final long RECAP_RENDER_MUTE_NS = 8_000_000_000L;

    // ------------------------------------------------------------ easing
    public static float clamp01(float t) { return t < 0f ? 0f : (t > 1f ? 1f : t); }
    public static float smooth(float t) { t = clamp01(t); return t * t * (3f - 2f * t); }
    public static float easeIn(float t) { t = clamp01(t); return t * t * t; }
    public static float easeOut(float t) { t = clamp01(t); float u = 1f - t; return 1f - u * u * u; }
}
