package com.mzcheckpoint.client.direct;

import com.mzcheckpoint.cinematic.GardenEntryTimeline;
import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Pose;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Spline;
import net.minecraft.world.phys.Vec3;

/**
 * Cinematic-engine version of the camera of the Garden entry (the same four shots, same timings and same framing as {@link GardenEntryTimeline}), for A/B comparison
 * in game. The geometry of each shot is SAMPLED from GardenEntryTimeline.shot (so it cannot drift from the approved look) into arc-length splines; what the engine adds is
 * a spring on the look-at (no mechanical aim), a calm hand-held, and a short morph at the three cuts instead of a hard cut. Opt-in: {@code /zerocine jardin motor};
 * the classic camera stays the default and is the fallback. Only the camera: sounds, effects, input, acks and the world are not touched.
 * UNVERIFIED in game; the framing equivalence is by construction, the feel is what has to be judged.
 */
public final class GardenEntryEngine {
    private static boolean on;
    private static Sequence seq;
    private static final Sequence.Frame frame = new Sequence.Frame();
    private static Vec3 feet; private static double yawRad;
    private static float now;

    private GardenEntryEngine() {}

    public static boolean enabled() { return on; }
    public static void setEnabled(boolean v) { on = v; seq = null; }
    /** Forget the built sequence (call when a new entry starts). */
    public static void reset() { seq = null; }

    /** World position / look for a legacy frame (forward, right, up) relative to the feet and the frozen yaw. */
    private static void toWorld(double[] fru, double[] out) {
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad), rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);
        out[0] = feet.x + fx * fru[0] + rx * fru[1]; out[1] = feet.y + fru[2]; out[2] = feet.z + fz * fru[0] + rz * fru[1];
    }

    private static double[] camAt(float t) { double[] c = new double[3], g = new double[3], w = new double[3]; GardenEntryTimeline.shot(t, c, g); toWorld(c, w); return w; }

    private static Shot shot(float t0, float t1, int n, long seed) {
        double[][] pts = new double[n + 1][];
        for (int i = 0; i <= n; i++) pts[i] = camAt(t0 + (t1 - t0) * i / n);
        Shot.Target look = out -> {
            double[] c = new double[3], g = new double[3], w = new double[3];
            GardenEntryTimeline.shot(Math.max(t0, Math.min(t1, now)), c, g); toWorld(g, w);
            out[0] = w[0]; out[1] = w[1]; out[2] = w[2];
        };
        return Shot.on(t1 - t0, new Spline(pts)).ease(Ease.LINEAR).aimAt(look, 0, 0, 0, 12.0, 1.0).handheld(Handheld.calm(seed));
    }

    private static Sequence build() {
        float c2 = GardenEntryTimeline.CUT2_S, c3 = GardenEntryTimeline.CUT3_S, c4 = GardenEntryTimeline.CUT4_S, end = GardenEntryTimeline.SCENE_S;
        return Sequence.begin()
            .shot(shot(0, c2, 8, 3)).morph(0.35f, Ease.SMOOTHER)
            .shot(shot(c2, c3, 8, 5)).morph(0.35f, Ease.SMOOTHER)
            .shot(shot(c3, c4, 12, 7)).morph(0.35f, Ease.SMOOTHER)
            .shot(shot(c4, end, 28, 9))
            .build();
    }

    /** Camera for scene time t (seconds); fills {@code out}: x, y, z, yaw, pitch. */
    public static void sample(float t, Vec3 feetPos, float frozenYawDeg, double[] out) {
        if (seq == null || feet == null || feet.distanceToSqr(feetPos) > 1e-6 || Math.abs(Math.toRadians(frozenYawDeg) - yawRad) > 1e-6) {
            feet = feetPos; yawRad = Math.toRadians(frozenYawDeg); seq = build(); seq.reset();
        }
        now = t;
        seq.sample(t, frame);
        Pose p = frame.pose;
        out[0] = p.x; out[1] = p.y; out[2] = p.z; out[3] = p.yaw; out[4] = p.pitch;
    }
}
