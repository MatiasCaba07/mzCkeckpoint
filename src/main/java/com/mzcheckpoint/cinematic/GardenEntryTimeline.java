package com.mzcheckpoint.cinematic;

/**
 * Garden entry, "El pecho se hunde" (pure: no Minecraft classes; tested by tools/.../GardenEntrySim). Canon it is based on: Subaru passes out
 * and his chest caves in, then he finds himself sitting in a white chair across the table from Echidna. Everything else is the mod's adaptation.
 *
 *   SCENE  0 - 7.6 s   the real player model, seen from outside:
 *                        0 - 2.6   over the shoulder, slow and low, the world goes silent; breath and a pulse
 *                        2.6 - 5.2 the camera swings round to the chest; the pendant light beats faster; the player doubles over
 *                        5.2 - 7.2 the camera drops with the body to the floor, looking up through a column of light
 *                        6.1 - 7.6 a disc of light grows out of the chest until it fills the screen (no black anywhere)
 *   WHITE  >= 1 s      full light while the server moves and seats the player (the client waits for the Garden)
 *   OPEN   6.0 s       the light opens from the centre like an iris onto the Garden; first person, seated; the head lifts; the sky opens
 *
 * Camera shots are given relative to the player's feet and facing: {forward, right, up}.
 */
public final class GardenEntryTimeline {
    private GardenEntryTimeline() {}

    public static final float BREATH_S = 2.6f, CHEST_S = 5.2f, FALL_S = 7.2f, WHITE_START_S = 6.1f, SCENE_S = 7.6f;
    public static final float CROUCH_AT_S = 1.9f;
    public static final float WHITE_MIN_S = 1.0f;
    public static final float IRIS_S = 1.8f, OPEN_S = 6.0f;
    /** Hard limits (client): waiting for the Garden in the light, and the whole thing. */
    public static final float WHITE_MAX_S = 18f, TOTAL_MAX_S = 45f;
    /** Pulses of the pendant (seconds): faster and faster. */
    public static final float[] BEATS = {2.6f, 3.3f, 3.9f, 4.4f, 4.85f, 5.25f, 5.6f};
    /** The seated first-person view the server leaves the player with (yaw faces Echidna; same as TeaCeremony's seat). */
    public static final float SEAT_YAW = -90f, SEAT_PITCH = 8f;

    private static float ss(float t) { return ViewMath.smoother(t); }

    // ------------------------------------------------------------ the camera (relative to the player's feet and facing)
    /** Orbit angle around the chest, degrees: 0 = in front of the player, 90 = to his right, 180 = behind. */
    static float theta(float t) { return 168f + 170f * ss((t - 0.6f) / 6.4f); }
    static float dist(float t) { return 2.9f - 1.7f * ss(t / FALL_S); }
    static float height(float t) { return 1.95f - 0.60f * ss(t / CHEST_S) - 1.17f * ss((t - 5.0f) / 2.2f); }

    /** Where the camera looks: far ahead over the shoulder at first, then the chest, which sinks as the player doubles over. */
    static void target(float t, double[] out) {
        float k = ss((t - 1.4f) / 2.6f);
        double chestUp = 1.25 - 0.55 * ss((t - 5.0f) / 2.2f);
        out[0] = ViewMath.lerp(3.2, 0.12, k);
        out[1] = 0.0;
        out[2] = ViewMath.lerp(1.45, chestUp, k);
    }

    /** Fills {@code cam} and {@code tgt} with {forward, right, up} (blocks, relative to the feet). Valid for 0 <= t <= SCENE_S (clamped). */
    public static void shot(float t, double[] cam, double[] tgt) {
        t = Math.max(0f, Math.min(SCENE_S, t));
        double th = Math.toRadians(theta(t)), d = dist(t);
        double chestF = 0.12;
        float sway = (float) Math.sin(t * 1.45);
        cam[0] = chestF + Math.cos(th) * d;
        cam[1] = Math.sin(th) * d + 0.012 * sway;
        cam[2] = height(t) + 0.010 * Math.sin(t * 1.1 + 0.7);
        target(t, tgt);
    }

    /** Degrees added to the player's head pitch: the head hangs. */
    public static float headDroop(float t) { return 40f * ss((t - 1.5f) / 2.9f); }
    public static boolean crouching(float t) { return t >= CROUCH_AT_S && t < SCENE_S; }
    /** Height above the feet of the point the pendant light is drawn at (follows the chest down). */
    public static double chestUp(float t) { return 1.25 - 0.55 * ss((t - 5.0f) / 2.2f); }

    // ------------------------------------------------------------ light and mood
    /** 0..1 strength of the pendant light on the chest. */
    public static float chestGlow(float t) { return Math.min(1f, ss((t - 2.2f) / 3.4f) * (0.9f + 0.1f * pulse(t))); }
    /** Squeeze of the heart: jumps on every beat and decays. */
    public static float pulse(float t) {
        float v = 0f;
        for (float b : BEATS) if (t >= b) v = Math.max(v, (float) Math.exp(-(t - b) * 6.5));
        return v;
    }
    public static float vignette(float t) { return 0.20f + 0.55f * ss(t / 6f); }
    /** Cold blue-grey wash: the colour leaves the world. */
    public static float tint(float t) { return 0.30f * ss((t - 0.5f) / 4f); }
    /** Radius of the growing disc of light, as a fraction of the screen diagonal (>= 1.05 covers everything). */
    public static float disc(float t) { float u = ss((t - WHITE_START_S) / (SCENE_S - WHITE_START_S)); return 1.08f * u * (float) Math.sqrt(u); }
    /** Light that starts at the first pulse: a column falls from above during the fall. */
    public static float column(float t) { return ss((t - 5.0f) / 1.2f); }

    // ------------------------------------------------------------ OPEN (u = seconds since the Garden is ready)
    /** Radius of the clear hole of the iris, as a fraction of the diagonal (grows from the centre). */
    public static float hole(float u) { return 1.10f * ViewMath.easeOut(u / IRIS_S); }
    /** Light haze over the first moments. */
    public static float haze(float u) { return 0.40f * (1f - ss(u / 3.4f)); }
    /** Degrees added to the pitch: the head hangs, then lifts. Ends at exactly 0. */
    public static float openPitch(float u) {
        float k = ss((u - 0.7f) / 2.9f);
        return 36f * (1f - k) + (k < 1f ? 1.4f * (float) Math.sin(u * 2.1) * (1f - k) : 0f);
    }
    /** Eye height added (negative: slumped). Ends at exactly 0. */
    public static double openDy(float u) { return -0.12 * (1f - ss((u - 0.7f) / 2.9f)); }
    public static float openVignette(float u) { return 0.70f * (1f - ss(u / 4f)); }
    /** Slow push toward the table in the last seconds. Ends at the seat's own view (0 at u = OPEN_S). */
    public static double openPush(float u) { float k = ss((u - 3.0f) / 3.0f); return 1.4 * k * (1f - k); }
}
