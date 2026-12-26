package com.mzcheckpoint.client.direct;

import com.mzcheckpoint.cinematic.GardenExitTimeline;
import com.mzcheckpoint.direct.Pose;
import com.mzcheckpoint.direct.Sequence;

/**
 * Cinematic-engine version of the seated part of the Garden exit (shots A, B and C, 0 - 26 s): the classic camera is SAMPLED ({@link SampledSequence}) so framing and
 * timing are the approved ones; the engine adds a calm hand-held. The three cuts stay HARD on purpose (the scene already marks them with its pale flash). The wake-up on
 * the floor (live position of the player) keeps the classic camera. Opt-in with {@code /zerocine jardin motor}; the classic camera is the fallback. UNVERIFIED in game.
 */
public final class GardenExitEngine {
    private static boolean on;
    private static Sequence seq;
    private static final Sequence.Frame frame = new Sequence.Frame();

    private GardenExitEngine() {}

    public static boolean enabled() { return on; }
    public static void setEnabled(boolean v) { on = v; seq = null; }

    /** Camera for scene time t: fills {@code out}: x, y, z, yaw, pitch. {@code legacy} is the classic seated camera. */
    public static void sample(float t, SampledSequence.Legacy legacy, double[] out) {
        if (seq == null) seq = SampledSequence.build(new float[] {0f, GardenExitTimeline.CUT_B_S, GardenExitTimeline.CUT_C_S, GardenExitTimeline.WHITE_S + 1f}, legacy, 0f, 0.08, 11);
        seq.sample(Math.min(t, seq.total()), frame);
        Pose p = frame.pose;
        out[0] = p.x; out[1] = p.y; out[2] = p.z; out[3] = p.yaw; out[4] = p.pitch;
    }
}
