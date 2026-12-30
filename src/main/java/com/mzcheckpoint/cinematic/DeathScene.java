package com.mzcheckpoint.cinematic;

import java.util.List;

/**
 * Pure logic (no Minecraft imports) of the death scenes of Return by Death: which category a death belongs to, which camera plan the category gets,
 * which pose the dead body takes and how long the world-space scene may last. The client turns a {@link Plan} into a normal engine
 * {@code com.mzcheckpoint.direct.Sequence}; nothing here is a second cinematic engine, it is only data.
 * Positions of a shot are in the frame of the dead player: forward / right (blocks, from where he looked when he died) and up (from his feet).
 */
public final class DeathScene {
    private DeathScene() {}

    /** Ordinal = priority: a higher category wins when several apply (a boss killing you in a story scene is a BOSS scene). */
    public enum Category { ACCIDENT, COMBAT, CREATURE, NARRATIVE, CINEMATIC, BOSS }
    public enum Trans { CUT, MORPH, FLASH, DIP }
    /** Attacker kinds as sent by the server. */
    public static final int ATK_NONE = 0, ATK_ARMED = 1, ATK_CREATURE = 2;

    public record ShotSpec(float dur, double[] from, double[] to, float fov0, float fov1, double aimUp, float shake, float rollDeg,
                           Trans after, float afterS, int rgb, float afterPeak) {}
    /** {@code sound}: name under assets/mzcheckpoint/sounds/cine (played as "cine." + sound, see tools/generar_sonidos_muerte.py). */
    public record Plan(Category category, List<ShotSpec> shots, boolean bars, int pose, String sound) {}

    public static Category classify(int cause, int attacker, boolean boss, boolean narrative, boolean cinematic) {
        if (boss) return Category.BOSS;
        if (cinematic) return Category.CINEMATIC;
        if (narrative) return Category.NARRATIVE;
        // RbdTimeline.Cause ordinals: OTHER 0, FALL 1, DROWN 2, FIRE 3, MOB 4
        if (cause == 4 || attacker != ATK_NONE) return attacker == ATK_CREATURE ? Category.CREATURE : Category.COMBAT;
        return Category.ACCIDENT;
    }

    public static Category max(Category a, Category b) { return a.ordinal() >= b.ordinal() ? a : b; }
    public static Category fromOrdinal(int o) { Category[] v = Category.values(); return v[Math.floorMod(o, v.length)]; }

    /** Story and boss deaths are never the quick blink: at least the FULL tier (RbdTimeline.Tier ordinal: SHORT 0, FULL 1, LOOP 2). */
    public static int tier(int tier, Category c) {
        int min = (c == Category.BOSS || c == Category.NARRATIVE || c == Category.CINEMATIC) ? 1 : 0;
        return Math.max(tier, min);
    }

    /** The quick blink (SHORT) never gets a world scene, so a death loop stays fast; every other tier does. */
    public static boolean hasScene(int tier) { return tier != 0; }

    /** Nominal length of the scene: the shots plus the transitions between them (the engine's own total may differ by a little; only used to time the fade to black). */
    public static float totalS(Plan p) {
        float t = 0; int n = p.shots().size();
        for (int i = 0; i < n; i++) { ShotSpec s = p.shots().get(i); t += s.dur(); if (i < n - 1 && s.after() != Trans.CUT) t += s.afterS(); }
        return t;
    }

    /** 0..1 black veil over the world in the last half second of the scene, so the cut to the black of the Return by Death presentation is a fade, not a jump. */
    public static float fadeOut(float t, float total) { float k = (t - (total - 0.5f)) / 0.5f; return k <= 0f ? 0f : k >= 1f ? 1f : k; }

    /** Upper bound the client waits for the engine to finish the scene by itself (it also ends early when the player skips it). */
    public static float maxSceneS(Plan p) {
        float t = 0;
        for (ShotSpec s : p.shots()) t += s.dur() + (s.after() == Trans.CUT ? 0f : s.afterS());
        return t + 1.5f;
    }

    // ------------------------------------------------------------------ pose of the body (seen by everybody)
    public static final int POSE_NONE = 0, POSE_COMBAT = 1, POSE_CREATURE = 2, POSE_ACCIDENT = 3, POSE_SOLEMN = 4;

    public static int poseFor(Category c) {
        return switch (c) { case COMBAT -> POSE_COMBAT; case CREATURE -> POSE_CREATURE; case ACCIDENT -> POSE_ACCIDENT; default -> POSE_SOLEMN; };
    }

    /** Arm angles (radians) of a dead body: out[0] = xRot, out[1] = zRot (positive z opens the right arm outwards; mirrored for the left). */
    public static void arm(int pose, boolean left, float[] out) {
        float side = left ? -1f : 1f;
        switch (pose) {
            case POSE_COMBAT -> { out[0] = -0.3f; out[1] = 1.2f * side; }          // flung open
            case POSE_CREATURE -> { out[0] = -2.2f; out[1] = 0.3f * side; }        // raised in front of the face
            case POSE_ACCIDENT -> { out[0] = 0.2f; out[1] = 0.15f * side; }        // limp
            case POSE_SOLEMN -> { out[0] = -0.9f; out[1] = -0.35f * side; }        // folded over the chest
            default -> { out[0] = 0f; out[1] = 0f; }
        }
    }

    public static void leg(int pose, boolean left, float[] out) {
        float side = left ? -1f : 1f;
        switch (pose) {
            case POSE_COMBAT -> { out[0] = 0f; out[1] = 0.25f * side; }
            case POSE_CREATURE -> { out[0] = -1.2f; out[1] = 0.05f * side; }       // curled up
            case POSE_ACCIDENT -> { out[0] = 0.1f; out[1] = 0.08f * side; }
            case POSE_SOLEMN -> { out[0] = 0f; out[1] = 0.05f * side; }
            default -> { out[0] = 0f; out[1] = 0f; }
        }
    }

    // ------------------------------------------------------------------ camera plans
    private static double[] p(double fwd, double right, double up) { return new double[] {fwd, right, up}; }
    private static ShotSpec s(float dur, double[] a, double[] b, float f0, float f1, double aimUp, float shake, float roll, Trans after, float afterS, int rgb, float peak) {
        return new ShotSpec(dur, a, b, f0, f1, aimUp, shake, roll, after, afterS, rgb, peak);
    }

    public static Plan plan(Category c) {
        return switch (c) {
            case COMBAT -> new Plan(c, List.of(
                s(1.3f, p(2.6, 0.6, 1.0), p(1.7, 0.4, 0.8), 62, 50, 1.1, 0.5f, 3f, Trans.FLASH, 0.25f, 0xB00000, 0.6f),
                s(1.4f, p(1.0, 2.0, 0.3), p(0.6, 2.4, 0.4), 50, 44, 0.3, 0.15f, 8f, Trans.CUT, 0f, 0, 0f)),
                false, POSE_COMBAT, "death_combat");
            case CREATURE -> new Plan(c, List.of(
                s(1.0f, p(-3.4, 1.2, 1.6), p(-2.6, 0.8, 1.4), 70, 60, 1.0, 0.7f, 0f, Trans.CUT, 0f, 0, 0f),
                s(1.8f, p(1.5, 1.5, 1.2), p(0.2, 0.3, 4.2), 55, 70, 0.2, 0.2f, -4f, Trans.CUT, 0f, 0, 0f)),
                false, POSE_CREATURE, "death_creature");
            case ACCIDENT -> new Plan(c, List.of(
                s(2.2f, p(1.4, 0.9, 0.4), p(0.5, 0.3, 3.6), 50, 62, 0.2, 0.1f, 0f, Trans.CUT, 0f, 0, 0f)),
                false, POSE_ACCIDENT, "death_accident");
            case NARRATIVE -> new Plan(c, List.of(
                s(1.6f, p(4.5, 2.5, 2.2), p(4.0, 2.0, 2.0), 55, 50, 0.6, 0.05f, 0f, Trans.MORPH, 1.0f, 0, 0f),
                s(2.4f, p(2.2, -1.8, 0.7), p(2.0, 1.8, 0.9), 48, 42, 0.5, 0.1f, 0f, Trans.CUT, 0f, 0, 0f)),
                true, POSE_SOLEMN, "death_narrative");
            case CINEMATIC -> new Plan(c, List.of(
                s(1.2f, p(1.1, 0.2, 1.0), p(0.9, 0.1, 0.9), 45, 38, 0.9, 0.3f, 0f, Trans.FLASH, 0.3f, 0xFFFFFF, 0.8f),
                s(1.2f, p(0.9, 0.1, 0.9), p(3.5, 0.5, 2.6), 38, 58, 0.5, 0.1f, 0f, Trans.CUT, 0f, 0, 0f)),
                true, POSE_SOLEMN, "death_cinematic");
            case BOSS -> new Plan(c, List.of(
                s(1.4f, p(-2.2, 0.8, 0.5), p(-2.6, 0.6, 0.7), 70, 55, 1.2, 0.6f, 6f, Trans.DIP, 0.3f, 0x600000, 1f),
                s(1.8f, p(3.0, 0.0, 1.0), p(1.2, 0.0, 0.7), 58, 40, 0.5, 0.25f, 0f, Trans.FLASH, 0.4f, 0xFFFFFF, 0.9f),
                s(2.0f, p(1.0, 0.8, 1.0), p(0.8, 0.4, 6.0), 40, 75, 0.2, 0.1f, 0f, Trans.CUT, 0f, 0, 0f)),
                true, POSE_SOLEMN, "death_boss");
        };
    }
}
