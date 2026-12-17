package com.mzcheckpoint.cinematic;

/**
 * Garden entry, "El pecho se hunde" (pure: no Minecraft classes; tested by tools/.../GardenEntrySim). Canon it is based on: Subaru passes out
 * and his chest caves in, then he finds himself sitting in a white chair across the table from Echidna. Everything else is the mod's adaptation.
 *
 * Four shots with hard cuts that land on a heartbeat (a cold flash marks each cut), ~49 s in all:
 *   SCENE  0 - 32 s   the real player model, seen from outside:
 *     shot 1   0 - 6    CONFUSION  low, slow crane up behind his shoulder; the world goes silent and the colour leaves it
 *     shot 2   6 - 12   FEAR       close on the chest from the front; the pendant wakes and beats, slowly, then faster; he starts to double over
 *     shot 3  12 - 18   VERTIGO    high over the shoulder looking at the floor; the view sways more and more; the beats race
 *     shot 4  18 - 32   one long take: slow orbit almost frozen as the chest caves in (light gathers inward), then the camera sinks with
 *                       the body to the floor and looks up through a column of light; a disc of light grows from the chest (no black anywhere)
 *   WHITE  >= 1 s      full light while the server moves and seats the player (the client waits for the Garden)
 *   OPEN   8.0 s       the light opens from the centre like an iris; first person, seated; the head lifts; the view creeps toward Echidna's
 *                      face and settles back on the seat's own view
 *
 * Camera shots are given relative to the player's feet and facing: {forward, right, up}.
 */
public final class GardenEntryTimeline {
    private GardenEntryTimeline() {}

    public static final float CUT2_S = 6f, CUT3_S = 12f, CUT4_S = 18f, FALL_S = 26f, WHITE_START_S = 28.6f, SCENE_S = 32f;
    public static final float[] CUTS = {CUT2_S, CUT3_S, CUT4_S};
    /** He starts to double over at the end of shot 2. */
    public static final float CROUCH_AT_S = 10.0f;
    public static final float WHITE_MIN_S = 1.0f;
    public static final float IRIS_S = 1.8f, OPEN_S = 8.0f;
    /** Hard limits (client): waiting for the Garden in the light, and the whole thing. */
    public static final float WHITE_MAX_S = 18f, TOTAL_MAX_S = 70f;
    /** The pendant's first pulse is also the start of its glow. */
    public static final float WAKE_PENDANT_S = 6.4f;
    /** Pulses of the pendant (seconds): slow at first, faster and faster until the long fall. Built once, strictly accelerating. */
    public static final float[] BEATS = beats();
    /** The one heavy blow of the chest caving in. */
    public static final float IMPACT_S = 25.2f;
    /** The seated first-person view the server leaves the player with (yaw faces Echidna; same as TeaCeremony's seat). */
    public static final float SEAT_YAW = -90f, SEAT_PITCH = 8f;

    private static float[] beats() {
        java.util.ArrayList<Float> l = new java.util.ArrayList<>(); float t = WAKE_PENDANT_S, gap = 1.7f;
        while (t < IMPACT_S - 1.0f) { l.add(t); t += gap; gap = Math.max(0.42f, gap * 0.88f); }     // a breath of silence before the blow
        float[] out = new float[l.size()]; for (int i = 0; i < out.length; i++) out[i] = l.get(i);
        return out;
    }

    private static float ss(float t) { return ViewMath.smoother(t); }

    // ------------------------------------------------------------ the camera (relative to the player's feet and facing)
    /** Which shot (1..4) is playing at t. */
    public static int shotAt(float t) { return t < CUT2_S ? 1 : t < CUT3_S ? 2 : t < CUT4_S ? 3 : 4; }

    /** Fills {@code cam} and {@code tgt} with {forward, right, up} (blocks, relative to the feet). Valid for 0 <= t <= SCENE_S (clamped). */
    public static void shot(float t, double[] cam, double[] tgt) {
        t = Math.max(0f, Math.min(SCENE_S, t));
        double th, d, h; double tf, tr, tu;
        switch (shotAt(t)) {
            case 1 -> {                                                   // low crane up behind the shoulder
                float u = ss(t / CUT2_S);
                th = Math.toRadians(ViewMath.lerp(152, 176, u)); d = ViewMath.lerp(3.7, 2.9, u); h = ViewMath.lerp(0.40, 1.65, u);
                tf = ViewMath.lerp(3.4, 0.4, u * u); tr = 0.0; tu = ViewMath.lerp(1.2, 1.45, u);
            }
            case 2 -> {                                                   // in front of him, close on the chest
                float u = ss((t - CUT2_S) / (CUT3_S - CUT2_S));
                th = Math.toRadians(ViewMath.lerp(16, -14, u)); d = ViewMath.lerp(1.55, 0.95, u); h = ViewMath.lerp(1.40, 1.12, u);
                tf = 0.12; tr = 0.0; tu = 1.25 - 0.10 * ss((t - CROUCH_AT_S) / 2f);
            }
            case 3 -> {                                                   // high over the shoulder, the floor tilting
                float u = ss((t - CUT3_S) / (CUT4_S - CUT3_S));
                double amp = 0.55 * u;
                th = Math.toRadians(ViewMath.lerp(206, 192, u)); d = ViewMath.lerp(1.05, 1.5, u); h = ViewMath.lerp(2.05, 1.35, u);
                tf = 0.9 + 0.4 * u; tr = amp * Math.sin(t * 2.3); tu = ViewMath.lerp(0.55, 0.15, u) + 0.25 * amp * Math.sin(t * 1.7 + 1.0);
            }
            default -> {                                                  // the long take: orbit, then the fall
                float o = ss((t - CUT4_S) / (SCENE_S - CUT4_S));
                th = Math.toRadians(ViewMath.lerp(70, 300, o)); d = ViewMath.lerp(2.5, 1.2, o);
                h = 1.05 - 0.55 * ss((t - CUT4_S) / 7f) - 0.35 * ss((t - FALL_S) / 4f);
                tf = 0.12; tr = 0.0; tu = chestUp(t) + 1.6 * ss((t - 28f) / 4f);          // looks up through the column only at the very end
            }
        }
        double chestF = 0.12;
        float sway = (float) Math.sin(t * 1.45);
        double shake = 0.020 * pulse(t);
        cam[0] = chestF + Math.cos(th) * d;
        cam[1] = Math.sin(th) * d + 0.012 * sway;
        cam[2] = h + 0.010 * Math.sin(t * 1.1 + 0.7) + shake;
        tgt[0] = tf; tgt[1] = tr; tgt[2] = tu;
    }

    /** Degrees added to the player's head pitch: the head hangs. */
    public static float headDroop(float t) { return 42f * ss((t - 10.4f) / 6f); }
    public static boolean crouching(float t) { return t >= CROUCH_AT_S && t < SCENE_S; }
    /** Height above the feet of the point the pendant light is drawn at (follows the chest down). */
    public static double chestUp(float t) { return 1.25 - 0.70 * ss((t - 21f) / 6f); }

    // ------------------------------------------------------------ light and mood
    /** 0..1 strength of the pendant light on the chest. */
    public static float chestGlow(float t) { return Math.min(1f, ss((t - WAKE_PENDANT_S) / 9f) * (0.9f + 0.1f * pulse(t))); }
    /** Squeeze of the heart: jumps on every beat (and on the impact) and decays. */
    public static float pulse(float t) {
        float v = 0f;
        for (float b : BEATS) if (t >= b && t < FALL_S) v = Math.max(v, (float) Math.exp(-(t - b) * 6.5));
        if (t >= IMPACT_S) v = Math.max(v, (float) Math.exp(-(t - IMPACT_S) * 2.2));
        return v;
    }
    /** Cold flash that marks every hard cut: 0..1, 0.45 s. */
    public static float flash(float t) {
        float v = 0f;
        for (float c : CUTS) if (t >= c && t < c + 0.6f) v = Math.max(v, (float) Math.exp(-(t - c) * 8.0));
        return v;
    }
    /** Slow breath of the vignette in the first shot (the confusion). */
    public static float breathe(float t) { return 0.07f * (float) Math.sin(t * 1.9) * (1f - ss((t - CUT2_S) / 2f)); }
    public static float vignette(float t) { return 0.18f + 0.55f * ss(t / 16f) + breathe(t); }
    /** Cold blue-grey wash: the colour leaves the world. */
    public static float tint(float t) { return 0.34f * ss((t - 0.8f) / 11f); }
    /** Radius of the growing disc of light, as a fraction of the screen diagonal (>= 1.05 covers everything). */
    public static float disc(float t) { float u = ss((t - WHITE_START_S) / (SCENE_S - WHITE_START_S)); return 1.08f * u * (float) Math.sqrt(u); }
    /** The column of light falls from above during the fall. */
    public static float column(float t) { return ss((t - 23.5f) / 2.0f); }
    /** Light gathering inward into the chest while it caves in (0 outside shot 4's middle). */
    public static float gather(float t) { return ss((t - 19f) / 3f) * (1f - ss((t - 27.5f) / 1.5f)); }

    /** Letterbox bars (fraction of the screen height each): slide in at the start, slide out into the light. */
    public static float bars(float t) { return 0.085f * ss(t / 1.6f) * (1f - ss((t - WHITE_START_S) / (SCENE_S - WHITE_START_S))); }

    // ------------------------------------------------------------ OPEN (u = seconds since the Garden is ready)
    /** Radius of the clear hole of the iris, as a fraction of the diagonal (grows from the centre). */
    public static float hole(float u) { return 1.10f * ViewMath.easeOut(u / IRIS_S); }
    /** Light haze over the first moments. */
    public static float haze(float u) { return 0.40f * (1f - ss(u / 4.4f)); }
    /** Degrees added to the pitch: the head hangs, then lifts. Ends at exactly 0. */
    public static float openPitch(float u) {
        float k = ss((u - 0.9f) / 4.6f);
        return 36f * (1f - k) + (k < 1f ? 1.4f * (float) Math.sin(u * 2.1) * (1f - k) : 0f);
    }
    /** Eye height added (negative: slumped). Ends at exactly 0. */
    public static double openDy(float u) { return -0.12 * (1f - ss((u - 0.9f) / 4.6f)); }
    public static float openBars(float u) { return 0.085f * (1f - ss(u / 2.4f)); }
    public static float openVignette(float u) { return 0.70f * (1f - ss(u / 5f)); }
    /** Slow creep toward Echidna\'s face (about 0.7 blocks at the deepest) and back. Ends at the seat's own view (0 at u = OPEN_S). */
    public static double openPush(float u) { float k = ss((u - 2.4f) / 5.6f); return 2.8 * k * (1f - k); }
}
