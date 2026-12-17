package com.mzcheckpoint.cinematic;

/**
 * Garden exit, "El precio saldado" (pure; tested by tools/.../GardenExitSim). Canon it is based on (light novel, arc 4 ch. 48): Echidna collects
 * her "price" from Subaru, declares it paid and curtsies, he returns the curtsy and thanks her, a white light fills the room, and he wakes on the
 * cold floor of the tomb. Adaptations: nothing is taken from the inventory (the gesture is only visual) and the player wakes in the Sanctuary room.
 *
 *   SEATED 0 - 26 s   three shots, hard cuts marked by a pale flash; the action is hers (the server plays her gestures at the *_S times):
 *     shot A   0 - 10   seat view, first person, nearly still; slow push toward her face. 1.0 she sets the cup down; then silence and her gaze
 *     shot B  10 - 17   wide side view across the table, both of them and the parasol; 10.2 she leans in and reaches toward his chest
 *     shot C  17 - 26   back to the seat, closer: 19.0 she sits back and curtsies, the camera answers with a small bow (19.8 - 21.4);
 *                       22.0 - 26.0 white light born at the table fills the Garden
 *   WHITE  >= 0.6 s    the server teleports home while the screen is white (no black)
 *   WAKE   7.0 s       low on the cold floor, haze and chill; he coughs; after a long moment he gets up; ends on the normal eye pose
 */
public final class GardenExitTimeline {
    private GardenExitTimeline() {}

    public static final float CUP_DOWN_S = 1.0f, REACH_S = 10.2f, CURTSY_S = 19.0f, LIGHT_S = 22.0f, WHITE_S = 26.0f;
    public static final float CUT_B_S = 10.0f, CUT_C_S = 17.0f;
    public static final float[] CUTS = {CUT_B_S, CUT_C_S};
    public static final float BOW_FROM_S = 19.8f, BOW_PEAK_S = 20.6f, BOW_TO_S = 21.4f;
    public static final float WHITE_MIN_S = 0.6f, WHITE_MAX_S = 15f, TOTAL_MAX_S = 60f;
    public static final float WAKE_S = 7.0f, LYING_S = 3.0f;
    /** Height of the eye above the floor when he wakes. */
    public static final double LYING_EYE = 0.30;

    private static float ss(float t) { return ViewMath.smoother(t); }

    // ------------------------------------------------------------ SEATED
    /** Blocks the camera pushes toward Echidna. */
    public static double dolly(float t) { return t < CUT_B_S ? 0.7 * ss(t / CUT_B_S) : 0.4 + 0.7 * ss((t - CUT_C_S) / 8f); }
    /** Which shot (0 = A, 1 = B, 2 = C) is playing at t. */
    public static int shotAt(float t) { return t < CUT_B_S ? 0 : t < CUT_C_S ? 1 : 2; }
    /** Shot B: 0..1 slow lateral drift of the wide side view. */
    public static float drift(float t) { return ss((t - CUT_B_S) / (CUT_C_S - CUT_B_S)); }
    /** Pale flash that marks every hard cut. */
    public static float flash(float t) {
        float v = 0f;
        for (float c : CUTS) if (t >= c && t < c + 0.6f) v = Math.max(v, (float) Math.exp(-(t - c) * 8.0));
        return v;
    }
    /** Letterbox bars (fraction of the height each): in at the start, out into the light. */
    public static float bars(float t) { return 0.085f * ss(t / 1.6f) * (1f - ss((t - LIGHT_S) / (WHITE_S - LIGHT_S))); }
    /** 0..1 bump of the player's own bow (the answer to her curtsy). */
    public static float bow(float t) { return ss((t - BOW_FROM_S) / (BOW_PEAK_S - BOW_FROM_S)) * (1f - ss((t - BOW_PEAK_S) / (BOW_TO_S - BOW_PEAK_S))); }
    public static float bowPitch(float t) { return 7f * bow(t); }
    public static double bowDy(float t) { return -0.07 * bow(t); }
    /** Barely-there breathing. */
    public static float swayPitch(float t) { return 0.25f * (float) Math.sin(t * 1.38); }
    public static float swayYaw(float t) { return 0.20f * (float) Math.sin(t * 1.07 + 1.0); }

    /** Radius of the light born at the table, as a fraction of the diagonal. */
    public static float disc(float t) { float u = ss((t - LIGHT_S) / (WHITE_S - LIGHT_S)); return 1.10f * u * (float) Math.sqrt(u); }
    /** Full-screen white at the very end. */
    public static float white(float t) { return ss((t - (WHITE_S - 0.8f)) / 0.8f); }
    public static float vignette(float t) { return 0.35f * ss(t / 2f) + 0.12f * ss((t - 6f) / 4f) - 0.12f * ss((t - CUT_B_S) / 1f); }

    // ------------------------------------------------------------ WAKE (w = seconds since the player is back)
    /** Haze of the white that was filling the room: gone in 1.2 s. */
    public static float haze(float w) { return 1f - ss(w / 2.2f); }
    public static float chill(float w) { return 0.34f * (1f - ss(w / WAKE_S)); }
    public static float vignetteWake(float w) { return 0.85f * (1f - ss((w - 1.5f) / 4.5f)); }
    /** 0 = lying, 1 = standing. */
    public static float rise(float w) { return ss((w - LYING_S) / (WAKE_S - LYING_S)); }
    /** Eye height above the feet: lying at first, ends exactly at {@code eye}. */
    public static double eyeHeight(float w, double eye) { return ViewMath.lerp(LYING_EYE, eye, rise(w)); }
    /** Pitch (degrees) added to the home pitch: looking down at the floor, coughing twice, then up. Ends at exactly 0. */
    public static float wakePitch(float w) {
        float k = rise(w);
        float cough = 0f;
        for (float c : new float[] {0.9f, 1.5f, 2.3f}) if (w >= c) cough += 3.5f * (float) Math.exp(-(w - c) * 9.0);
        return (28f + cough) * (1f - k);
    }
    /** Yaw (degrees) added to the home yaw: head turned on the floor. Ends at exactly 0. */
    public static float wakeYaw(float w) { return 25f * (1f - rise(w)); }
    /** Blocks the camera is behind the standing position (lying: a little further back). Ends at exactly 0. */
    public static double wakeBack(float w) { return 0.45 * (1f - rise(w)); }
}
