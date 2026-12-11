package com.mzcheckpoint.cinematic;

import java.util.List;

/**
 * Where every piece of the Witch's hands, her miasma and the blood goes on screen, frame by frame (pure: the game draws
 * this list, and tools/.../ShadowPreview draws the very same list to a video).
 */
public final class ShadowFx {
    private ShadowFx() {}

    public static final int HAND = 0, MIASMA = 1, BLOOD = 2, DRIP = 3;
    /** Texture sizes {w,h}, by id. */
    public static final int[][] SIZE = {{1536, 2560}, {1024, 256}, {2048, 512}, {64, 512}};
    private static final int FRAMES = 24, COLS = 6, FW = 256, FH = 640, SLICES = 32;

    /** One quad: rotate {@code angle} (radians) around (px,py), then draw the texture region at (x,y,w,h). */
    public record Sprite(int tex, float px, float py, float angle, float x, float y, float w, float h,
                         int u, int v, int uw, int vh, float alpha) {}

    private static float hash(int i, int k) {
        double s = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
        return (float) (s - Math.floor(s));
    }

    // ------------------------------------------------------------ miasma
    /** Smoke creeping in from the edges: every puff drifts, turns and breathes on its own. */
    public static void miasma(List<Sprite> out, int w, int h, float time, float amount) {
        if (amount <= 0.01f) return;
        float cx = w / 2f, cy = h / 2f;
        for (int i = 0; i < 64; i++) {
            float dir = i % 2 == 0 ? 1f : -1f;
            float a = i * 2.39996f + dir * time * (0.05f + 0.12f * hash(i, 1));
            float breathe = (float) Math.sin(time * (0.8f + hash(i, 2)) + i);
            float radius = 1.30f - 0.40f * amount * (0.35f + 0.65f * hash(i, 3)) + 0.05f * breathe;
            float size = h * (0.42f + 0.46f * hash(i, 4)) * (0.8f + 0.2f * amount) * (1f + 0.08f * breathe);
            float px = cx + (float) Math.cos(a) * cx * radius, py = cy + (float) Math.sin(a) * cy * radius;
            out.add(new Sprite(MIASMA, px, py, dir * time * (0.25f + 0.45f * hash(i, 5)) + i, -size / 2, -size / 2, size, size,
                    (i % 4) * 256, 0, 256, 256, Math.min(1f, amount * 1.3f) * (0.65f + 0.35f * hash(i, 6))));
        }
    }

    // ------------------------------------------------------------ hands
    /** {angle in degrees (0 = from below), size, delay, how close to the centre the fingers end} */
    private static final float[][] ARMS = {
            {0, 1.00f, 0.00f, 0.97f}, {64, 0.74f, 0.16f, 0.74f}, {-72, 0.68f, 0.26f, 0.70f},
            {132, 0.86f, 0.10f, 0.78f}, {-124, 0.80f, 0.20f, 0.72f}, {184, 0.64f, 0.32f, 0.66f}, {30, 0.56f, 0.40f, 0.60f}};

    public static int armCount(RbdTimeline.Tier tier) { return tier == RbdTimeline.Tier.SHORT ? 0 : tier == RbdTimeline.Tier.FULL ? 3 : ARMS.length; }

    /** The arms flow in toward the chest, writhing; {@code side} turns the whole group toward the attacker. */
    public static void hands(List<Sprite> out, RbdTimeline.Tier tier, int w, int h, float time, float reach, float pulse, float side) {
        float edge = (float) Math.hypot(w, h) / 2f;
        for (int i = armCount(tier) - 1; i >= 0; i--) {                  // the main one last: on top
            float[] arm = ARMS[i];
            float r = RbdTimeline.clamp01((reach - arm[2]) / (1f - arm[2]));
            if (r <= 0f) continue;
            float len = h * 1.35f * arm[1], wid = len * FW / FH * 1.25f;
            float tip = edge * (1f - RbdTimeline.smooth(r) * arm[3]) - h * 0.045f * pulse;
            float angle = (float) Math.toRadians(side + arm[0]) + 0.07f * (float) Math.sin(time * 1.4f + i * 1.9f);
            int frame = Math.floorMod((int) (time * 13f) + i * 7, FRAMES);
            int u = (frame % COLS) * FW, v = (frame / COLS) * FH;
            float alpha = Math.min(1f, r * 3.5f);
            // trail of smoke behind the arm
            for (int s = 0; s < 4; s++) {
                float size = wid * (1.2f + 0.35f * s), wob = (float) Math.sin(time * 2f + s * 1.7f + i) * wid * 0.18f;
                float dist = tip + len * (0.45f + 0.2f * s);
                out.add(new Sprite(MIASMA, w / 2f, h / 2f, angle, wob - size / 2, dist - size / 2, size, size,
                        ((i + s) % 4) * 256, 0, 256, 256, alpha * 0.40f));
            }
            for (int s = 0; s < SLICES; s++) {                            // thin slices swaying out of phase: the arm undulates
                float k = s / (float) (SLICES - 1);
                float sway = (float) Math.sin(time * 3.4f - k * 7.5f + i * 2.1f) * len * 0.034f * k;
                float y0 = tip + len * s / SLICES, sh = len / SLICES + 0.35f;
                out.add(new Sprite(HAND, w / 2f, h / 2f, angle, -wid / 2f + sway, y0, wid, sh, u, v + s * FH / SLICES, FW, FH / SLICES, alpha));
            }
        }
    }

    // ------------------------------------------------------------ blood
    /** Every drop has hit the screen by then. */
    public static final float BURST_S = 0.40f;
    private static final float FLIGHT_S = 0.10f;

    /**
     * Something bursts off screen, toward {@code from} (degrees on screen: 0 = right, 90 = below). The spray sweeps
     * across the screen: each drop flies in from that side (near ones first), smacks onto the glass, spreads, and the
     * heavy ones run down.
     */
    public static void blood(List<Sprite> out, int w, int h, float t, float from) {
        if (t < 0f) return;
        double a = Math.toRadians(from);
        float ox = w / 2f + (float) Math.cos(a) * w * 0.68f, oy = h / 2f + (float) Math.sin(a) * h * 0.80f;
        float aim = (float) Math.atan2(h / 2f - oy, w / 2f - ox), far = (float) Math.hypot(w, h) * 1.05f;
        for (int i = 0; i < 110; i++) {
            boolean big = i < 11, mist = i >= 60;
            float spread = (hash(i, 21) - 0.5f) * (big ? 1.25f : 1.7f);
            float dist = far * (big ? 0.22f + 0.52f * hash(i, 22) : 0.12f + 0.88f * hash(i, 22));
            float dx = (float) Math.cos(aim + spread), dy = (float) Math.sin(aim + spread);
            float land = FLIGHT_S + (BURST_S - FLIGHT_S) * (0.72f * Math.min(1f, dist / far) + 0.28f * hash(i, 24));
            float f = (t - (land - FLIGHT_S)) / FLIGHT_S;                    // 0 = leaves the burst, 1 = hits
            if (f <= 0f) continue;
            float size = h * (big ? 0.30f + 0.26f * hash(i, 23) : mist ? 0.04f + 0.09f * hash(i, 23) : 0.10f + 0.15f * hash(i, 23));
            float stretch = 1f + (dist / far) * (big ? 0.55f : 1.1f);
            int variant = mist ? 3 : big ? i % 3 : (i % 5 == 0 ? 3 : i % 3);
            float px, py, len, wid, alpha;
            if (f < 1f) {                                                    // in flight: thin streak along its path
                float d = dist * f * (2f - f);                               // the air brakes it
                px = ox + dx * d; py = oy + dy * d;
                len = size * stretch * 0.9f; wid = size * 0.30f; alpha = 0.55f + 0.45f * f;
            } else {                                                         // impact: it spreads on the glass
                float k = Math.min(1f, (t - land) / 0.09f), spreadK = 0.62f + 0.38f * k * (2f - k);
                px = ox + dx * dist; py = oy + dy * dist;
                len = size * stretch * spreadK; wid = size * spreadK; alpha = 1f;
                if (big && i % 2 == 0) {                                     // heavy ones run down
                    float run = RbdTimeline.smooth((t - land - 0.08f) / 0.8f);
                    if (run > 0f) {
                        float dw = h * (0.018f + 0.016f * hash(i, 25)), dh = h * (0.07f + 0.22f * hash(i, 26)) * run;
                        out.add(new Sprite(DRIP, 0, 0, 0, px - dw / 2, py, dw, dh, 0, 0, 64, 440, 1f));
                        out.add(new Sprite(DRIP, 0, 0, 0, px - dw / 2, py + dh - 0.5f, dw, dw * 72f / 64f, 0, 440, 64, 72, 1f));
                    }
                }
            }
            out.add(new Sprite(BLOOD, px, py, aim + spread, -len / 2, -wid / 2, len, wid, variant * 512, 0, 512, 512, alpha));
        }
    }
}
