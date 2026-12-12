package com.mzcheckpoint.cinematic;

/**
 * Garden exit, "El precio saldado" (pure; tested by tools/.../GardenExitSim). Canon it is based on (light novel, arc 4 ch. 48): Echidna collects
 * her "price" from Subaru, declares it paid and curtsies, he returns the curtsy and thanks her, a white light fills the room, and he wakes on the
 * cold floor of the tomb. Adaptations: nothing is taken from the inventory (the gesture is only visual) and the player wakes in the Sanctuary room.
 *
 *   SEATED 0 - 9.0 s   first person, seated, nearly still, looking at Echidna. The action is hers (the server plays her gestures at SERVER_* times):
 *                        0.4  she sets the cup down      2.0 - 5.4 she leans in and reaches toward the chest
 *                        5.4 - 7.9 she sits back and curtsies; the camera answers with a small bow (6.0 - 7.4)
 *                        7.0 - 9.0 white light born at the table fills the Garden
 *   WHITE  >= 0.6 s    the server teleports home while the screen is white (no black)
 *   WAKE   3.4 s       low on the cold floor, haze and chill; a cough; the player gets up; ends on the normal eye pose
 */
public final class GardenExitTimeline {
    private GardenExitTimeline() {}

    public static final float CUP_DOWN_S = 0.4f, REACH_S = 2.0f, CURTSY_S = 5.4f, LIGHT_S = 7.0f, WHITE_S = 9.0f;
    public static final float BOW_FROM_S = 6.0f, BOW_PEAK_S = 6.7f, BOW_TO_S = 7.4f;
    public static final float WHITE_MIN_S = 0.6f, WHITE_MAX_S = 15f, TOTAL_MAX_S = 30f;
    public static final float WAKE_S = 3.4f, LYING_S = 1.0f;
    /** Height of the eye above the floor when he wakes. */
    public static final double LYING_EYE = 0.30;

    private static float ss(float t) { return ViewMath.smoother(t); }

    // ------------------------------------------------------------ SEATED
    /** Blocks the camera pushes toward Echidna. */
    public static double dolly(float t) { return 0.45 * ss((t - 1.2f) / 3.8f); }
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
    public static float white(float t) { return ss((t - 8.2f) / (WHITE_S - 8.2f)); }
    public static float vignette(float t) { return 0.35f * ss(t / 2f); }

    // ------------------------------------------------------------ WAKE (w = seconds since the player is back)
    /** Haze of the white that was filling the room: gone in 1.2 s. */
    public static float haze(float w) { return 1f - ss(w / 1.2f); }
    public static float chill(float w) { return 0.30f * (1f - ss(w / WAKE_S)); }
    public static float vignetteWake(float w) { return 0.80f * (1f - ss((w - 0.8f) / 2.4f)); }
    /** 0 = lying, 1 = standing. */
    public static float rise(float w) { return ss((w - LYING_S) / (WAKE_S - LYING_S)); }
    /** Eye height above the feet: lying at first, ends exactly at {@code eye}. */
    public static double eyeHeight(float w, double eye) { return ViewMath.lerp(LYING_EYE, eye, rise(w)); }
    /** Pitch (degrees) added to the home pitch: looking down at the floor, coughing twice, then up. Ends at exactly 0. */
    public static float wakePitch(float w) {
        float k = rise(w);
        float cough = 0f;
        for (float c : new float[] {0.55f, 0.85f}) if (w >= c) cough += 3.5f * (float) Math.exp(-(w - c) * 9.0) ;
        return (28f + cough) * (1f - k);
    }
    /** Yaw (degrees) added to the home yaw: head turned on the floor. Ends at exactly 0. */
    public static float wakeYaw(float w) { return 25f * (1f - rise(w)); }
    /** Blocks the camera is behind the standing position (lying: a little further back). Ends at exactly 0. */
    public static double wakeBack(float w) { return 0.45 * (1f - rise(w)); }
}
