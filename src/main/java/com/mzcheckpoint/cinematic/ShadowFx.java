package com.mzcheckpoint.cinematic;

import java.util.List;

/**
 * Where every piece of the Witch's hands, her miasma goes on screen, frame by frame (pure: the game draws
 * this list, and tools/.../ShadowPreview draws the very same list to a video).
 */
public final class ShadowFx {
    private ShadowFx() {}

    public static final int HAND = 0, MIASMA = 1;
    /** Texture sizes {w,h}, by id. */
    public static final int[][] SIZE = {{1536, 2560}, {1024, 256}};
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
}
