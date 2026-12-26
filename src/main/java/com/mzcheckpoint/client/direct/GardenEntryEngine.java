package com.mzcheckpoint.client.direct;

import com.mzcheckpoint.cinematic.GardenEntryTimeline;
import com.mzcheckpoint.cinematic.ViewMath;
import com.mzcheckpoint.direct.Pose;
import com.mzcheckpoint.direct.Sequence;
import net.minecraft.world.phys.Vec3;

/**
 * Cinematic-engine version of the camera of the Garden entry: the same four shots, timings and framing as {@link GardenEntryTimeline}. The legacy camera is SAMPLED
 * ({@link SampledSequence}, equal time steps, so position and look are the legacy ones at every instant); the engine adds a calm hand-held and a short morph at the
 * three cuts instead of a hard cut. Opt-in ({@code /zerocine jardin motor}); the classic camera is the default and the fallback. Only the camera.
 * UNVERIFIED in game; equivalence of framing is by construction, the feel is what has to be judged.
 */
public final class GardenEntryEngine {
    private static boolean on;
    private static Sequence seq;
    private static final Sequence.Frame frame = new Sequence.Frame();
    private static Vec3 feet; private static double yawRad;

    private GardenEntryEngine() {}

    public static boolean enabled() { return on; }
    public static void setEnabled(boolean v) { on = v; seq = null; }
    /** Forget the built sequence (call when a new entry starts). */
    public static void reset() { seq = null; }

    private static void toWorld(double[] fru, double[] out) {
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad), rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);
        out[0] = feet.x + fx * fru[0] + rx * fru[1]; out[1] = feet.y + fru[2]; out[2] = feet.z + fz * fru[0] + rz * fru[1];
    }

    private static void legacy(float t, double[] pos, float[] rot) {
        double[] c = new double[3], g = new double[3], w = new double[3], look = new double[3];
        GardenEntryTimeline.shot(t, c, g); toWorld(c, w); toWorld(g, look);
        pos[0] = w[0]; pos[1] = w[1]; pos[2] = w[2];
        rot[0] = ViewMath.yawTo(w[0], w[2], look[0], look[2]); rot[1] = ViewMath.pitchTo(w[0], w[1], w[2], look[0], look[1], look[2]);
    }

    private static Sequence build() {
        float[] bounds = {0f, GardenEntryTimeline.CUT2_S, GardenEntryTimeline.CUT3_S, GardenEntryTimeline.CUT4_S, GardenEntryTimeline.SCENE_S};
        return SampledSequence.build(bounds, GardenEntryEngine::legacy, 0.35f, 0.10, 3);
    }

    /** Camera for scene time t (seconds); fills {@code out}: x, y, z, yaw, pitch. */
    public static void sample(float t, Vec3 feetPos, float frozenYawDeg, double[] out) {
        if (seq == null || feet == null || feet.distanceToSqr(feetPos) > 1e-6 || Math.abs(Math.toRadians(frozenYawDeg) - yawRad) > 1e-6) {
            feet = feetPos; yawRad = Math.toRadians(frozenYawDeg); seq = build(); seq.reset();
        }
        seq.sample(Math.min(t, seq.total()), frame);
        Pose p = frame.pose;
        out[0] = p.x; out[1] = p.y; out[2] = p.z; out[3] = p.yaw; out[4] = p.pitch;
    }
}
