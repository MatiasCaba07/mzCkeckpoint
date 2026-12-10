package com.mzcheckpoint.client.cinematic;

/**
 * Pure maths of the Garden entry cinematic (no Minecraft classes, tested by tools/.../GardenIntroSim).
 *
 *   GLOW     2.2 s   (client only, before everything) the crystal pendant rises into view, pulses and blazes; flash -> CONTACT/FALL
 *   CONTACT  0.45 s  camera still, facing the portal
 *   FALL     1.15 s  head tips back, camera drops and drifts backwards, eyelids close (black at FALL_END)
 *   DARK     >= 2.4 s  black (the server moves the player; the client waits until the Garden is ready)
 *   WAKE     1.35 s  eyes open slowly, lying on the grass looking at the sky
 *   RISE     2.30 s  head lifts, torso sits up, stands; ends EXACTLY on the normal first-person eye pose
 *
 * Conventions: yaw/pitch in Minecraft degrees (pitch negative = up); offsets in blocks relative to the player's
 * standing eye position; "back" = opposite to the direction of yaw.
 */
public final class GardenIntroTimeline {
    private GardenIntroTimeline() {}

    public static final float GLOW_S = 2.2f;
    /** Pendant intensity 0..1: appears at 0.35 s, grows with a heartbeat pulse, maximum at the end. */
    public static float glow(float g) { float k = smooth((g - 0.35f) / 1.7f); return clamp01(k * (0.82f + 0.18f * (float) Math.sin(g * 9.0 + 6.0 * k))); }
    /** Blue-white flash after the glow, decaying during the first half second of the fall. */
    public static float flash(float t) { return 0.8f * (1f - smooth(t / 0.55f)); }
    public static final float CONTACT_S = 0.45f, FALL_S = 1.15f;
    public static final float FALL_END_S = CONTACT_S + FALL_S;       // screen fully black here
    public static final float DARK_MIN_S = 1.8f;
    public static final float WAKE_S = 1.35f, RISE_S = 1.90f;
    /** After standing: the camera cranes back and shows the hill, the sky, the parasol and Echidna. */
    public static final float REVEAL_S = 3.0f;
    /** Hard limits (client): waiting for the Garden in the dark, and the whole thing. */
    public static final float DARK_MAX_S = 18f, TOTAL_MAX_S = 40f;

    /** Pose of the camera: offsets from the standing eye position, absolute rotation. */
    public static final class Pose {
        public double back, side, dy;       // back: along -forward; side: along the player's right; dy: relative to the standing eye
        public float yaw, pitch;
    }

    // ------------------------------------------------------------------ easing
    public static float clamp01(float t) { return t < 0f ? 0f : (t > 1f ? 1f : t); }
    public static float smooth(float t) { t = clamp01(t); return t * t * (3f - 2f * t); }
    public static float easeIn(float t) { t = clamp01(t); return t * t * t; }
    public static float easeOut(float t) { t = clamp01(t); float u = 1f - t; return 1f - u * u * u; }
    static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    /** Fall easing: slow start (balance is lost), acceleration, soft landing. Monotonic 0..1. */
    public static float fallEase(float u) { return 0.65f * smooth(u) + 0.35f * easeIn(u); }

    // ------------------------------------------------------------------ CONTACT + FALL (t = seconds since BEGIN)
    public static final float FALL_PITCH_UP = 62f, FALL_DROP = 0.78f, FALL_BACK = 0.55f;

    public static void fall(float t, float yaw0, float pitch0, double eye, Pose o) {
        float u = clamp01((t - CONTACT_S) / FALL_S);
        float e = fallEase(u);
        float env = (float) Math.sin(Math.PI * u);                    // 0 at both ends: wobble never pops
        // barely perceptible swaying while the portal is still in front of the player
        float calm = smooth(t / CONTACT_S) * (1f - u);
        o.pitch = pitch0 - FALL_PITCH_UP * e + 3.2f * env * (float) Math.sin(u * 2 * Math.PI * 1.7) + 0.4f * calm * (float) Math.sin(t * 5.0);
        o.yaw = yaw0 + 7.5f * env * (float) Math.sin(u * 2 * Math.PI * 1.1 + 0.6) + 0.5f * calm * (float) Math.sin(t * 3.1);
        o.back = FALL_BACK * e * e;
        o.dy = -FALL_DROP * Math.pow(e, 1.6);
        o.side = 0.05 * env * Math.sin(u * 2 * Math.PI * 1.3);
        o.pitch = Math.max(-78f, o.pitch);                            // never reaches the zenith (no flip)
    }

    /** Eyelid opening during CONTACT/FALL: 1 = open, 0 = closed. */
    public static float fallAperture(float t) { return 1f - smooth((t - 0.55f) / (FALL_END_S - 0.55f)); }
    /** Soft darkening of the whole image during the fall. */
    public static float fallVignette(float t) { return 0.15f + 0.45f * smooth((t - 0.15f) / 1.0f); }

    // ------------------------------------------------------------------ WAKE (w = seconds since the eyes began to open)
    public static final float LIE_BACK = 0.95f, LIE_DY = 0.30f, LIE_PITCH = -80f, LIE_YAW_OFFSET = 18f;

    /** Lying on the grass looking at the sky: tiny breathing only. */
    public static void wake(float w, float yawF, double eye, Pose o) {
        float breath = (float) Math.sin(w * 2.2);
        o.pitch = LIE_PITCH + 1.2f * breath;
        o.yaw = yawF + LIE_YAW_OFFSET - 3.0f * smooth(w / WAKE_S);
        o.back = LIE_BACK;
        o.dy = (LIE_DY - eye) + 0.008 * breath;
        o.side = 0.0;
    }

    /** Eyes opening: slow, with one half-blink on the way. Monotonic enough, ends at 1. */
    public static float wakeAperture(float w) {
        if (w < 0.55f) return 0.30f * smooth(w / 0.55f);
        if (w < 0.80f) return lerp(0.30f, 0.16f, smooth((w - 0.55f) / 0.25f));
        return lerp(0.16f, 1f, easeOut((w - 0.80f) / (WAKE_S - 0.80f)));
    }
    /** Bright haze of the sky at the first instants (fades out). */
    public static float wakeHaze(float w) { return 0.38f * (1f - smooth(w / (WAKE_S + 0.6f))); }

    // ------------------------------------------------------------------ RISE (r = seconds since RISE began)
    /** yawF/pitchF = final first-person rotation; eye = standing eye height. At r >= RISE_S the pose equals the normal one exactly. */
    public static void rise(float r, float yawF, float pitchF, double eye, Pose o) {
        float u = clamp01(r / RISE_S);
        float a = smooth(u / 0.35f);                         // head lifts
        float b = smooth((u - 0.25f) / 0.55f);               // torso rises
        float c = smooth((u - 0.70f) / 0.30f);               // settles
        double h = LIE_DY + 0.22 * a + (eye - LIE_DY - 0.22) * b;   // = eye at b = 1
        o.dy = h - eye;
        o.back = LIE_BACK * (1 - b);
        o.side = 0.03 * Math.sin(u * Math.PI * 2) * (1 - b);
        float lift = LIE_PITCH + 46f * a;                    // -80 -> -34
        o.pitch = lift * (1 - b) + pitchF * b + 2.5f * (float) Math.sin(Math.PI * c);
        float yawOff = (LIE_YAW_OFFSET - 3f) * (1f - smooth(u / 0.9f));
        o.yaw = yawF + yawOff + 2.0f * (float) Math.sin(u * 2 * Math.PI) * (1 - u);
        if (u >= 1f) { o.back = 0; o.side = 0; o.dy = 0; o.yaw = yawF; o.pitch = pitchF; }
    }
    public static float riseVignette(float r) { return 0.45f * (1f - smooth(r / (RISE_S * 0.85f))); }

    // ------------------------------------------------------------------ crane shots (reveal of the Garden, exit)
    /** Weight of the crane: eases out to 1, holds, eases back to exactly 0. */
    public static float revealWeight(float t) {
        float u = clamp01(t / REVEAL_S);
        return u < 0.42f ? smooth(u / 0.42f) : u < 0.68f ? 1f : 1f - smooth((u - 0.68f) / 0.32f);
    }

    /**
     * Camera pulled away from {@code table}: {@code w}=0 is exactly the first-person eye and rotation; w=1 is {@code back}
     * blocks further from the table, {@code up} higher and {@code side} to the right, looking at it. out = {x,y,z}, rot = {yaw,pitch}.
     */
    public static void crane(double[] eye, double[] table, float yaw0, float pitch0, float w, double back, double up, double side,
                             double[] out, float[] rot) {
        double dx = eye[0] - table[0], dz = eye[2] - table[2], len = Math.max(1e-3, Math.hypot(dx, dz));
        dx /= len; dz /= len;
        out[0] = eye[0] + (dx * back + dz * side) * w;
        out[1] = eye[1] + up * w;
        out[2] = eye[2] + (dz * back - dx * side) * w;
        float yaw = yawTo(out[0], out[2], table[0], table[2]), pitch = pitchTo(out[0], out[1], out[2], table[0], table[1], table[2]);
        float d = ((yaw - yaw0) % 360f + 540f) % 360f - 180f;
        float k = smooth(Math.min(1f, w * 1.6f));
        rot[0] = yaw0 + d * k;
        rot[1] = pitch0 + (pitch - pitch0) * k;
    }

    // ------------------------------------------------------------------ exit: the dream closes, waking in the stone chamber
    public static final float EXIT_LIFT_S = 3.2f, EXIT_WHITE_S = 0.8f, EXIT_DARK_MIN_S = 0.8f, EXIT_WAKE_S = 2.6f;
    /** White creeping in from the edges (0..1), then the full white. */
    public static float exitEdges(float t) { return smooth((t - 0.6f) / (EXIT_LIFT_S - 0.6f)); }
    public static float exitWhite(float t) { return smooth((t - (EXIT_LIFT_S - 1.1f)) / 1.1f); }
    /** Eyes opening in the chamber: slow, with one closing again on the way. */
    public static float exitAperture(float t) {
        if (t < 0.7f) return 0.28f * smooth(t / 0.7f);
        if (t < 1.1f) return 0.28f - 0.24f * smooth((t - 0.7f) / 0.4f);
        return 0.04f + 0.96f * smooth((t - 1.1f) / 1.2f);
    }

    // ------------------------------------------------------------------ facing the Echidna
    /** Minecraft yaw (0 = south, 90 = west, 180 = north) that looks from (fx,fz) to (tx,tz). */
    public static float yawTo(double fx, double fz, double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(-(tx - fx), tz - fz));
    }
    public static float pitchTo(double fx, double fy, double fz, double tx, double ty, double tz) {
        double h = Math.hypot(tx - fx, tz - fz);
        return (float) -Math.toDegrees(Math.atan2(ty - fy, h));
    }
}
