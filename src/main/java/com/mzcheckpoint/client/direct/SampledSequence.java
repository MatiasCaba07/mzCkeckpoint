package com.mzcheckpoint.client.direct;

import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Track;

/**
 * Builds an engine {@link Sequence} from an existing hand-coded camera function (time -> position, yaw, pitch) by SAMPLING it, so the approved framing and timing of a
 * legacy cinematic are kept exactly while the engine adds its own layers (hand-held, transitions at the cuts). Each shot covers [bounds[i], bounds[i+1]] of the legacy clock.
 */
public final class SampledSequence {
    /** Legacy camera: fills pos (x,y,z) and rot (yaw,pitch) for scene time t. */
    public interface Legacy { void at(float t, double[] pos, float[] rot); }

    private SampledSequence() {}

    /** @param transition seconds of MORPH at the cuts (0 = hard cut); @param handheld hand-held intensity in degrees (0 = none) */
    static Sequence build(float[] bounds, Legacy fn, float transition, double handheld, long seed) {
        Sequence.Builder b = Sequence.begin();
        for (int i = 0; i + 1 < bounds.length; i++) {
            float t0 = bounds[i], t1 = bounds[i + 1];
            int n = Math.max(2, (int) Math.ceil((t1 - t0) / 0.25f));
            double[][] pts = new double[n + 1][3]; Track yaw = Track.angle(), pitch = Track.scalar();
            double[] pos = new double[3]; float[] rot = new float[2];
            for (int k = 0; k <= n; k++) {
                float t = t0 + (t1 - t0) * k / n;
                fn.at(t, pos, rot);
                pts[k][0] = pos[0]; pts[k][1] = pos[1]; pts[k][2] = pos[2];
                yaw.key(t - t0, rot[0], Ease.LINEAR); pitch.key(t - t0, rot[1], Ease.LINEAR);
            }
            Shot s = Shot.on(t1 - t0, new TimedPath(pts)).ease(Ease.LINEAR).aimTracks(yaw, pitch)
                .fov(Track.constant(70f)).handheld(handheld > 0 ? new Handheld(handheld, 0.9, seed + i, 0, 1) : Handheld.NONE);
            b.shot(s);
            if (i + 2 < bounds.length) { if (transition > 0) b.morph(transition, Ease.SMOOTHER); else b.cut(); }
        }
        return b.build();
    }
}
