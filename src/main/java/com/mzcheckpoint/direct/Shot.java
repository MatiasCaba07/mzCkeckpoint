package com.mzcheckpoint.direct;

import com.mzcheckpoint.cinematic.ViewMath;

/**
 * One continuous camera take: a path (position), what it looks at (a live target smoothed by a spring, or yaw/pitch keyframes), FOV and roll tracks and an optional
 * hand-held wobble. Time is LOCAL (0..duration) but any value is accepted: outside the take the path keeps its end speed and the tracks hold, which is what a
 * morph transition needs while two takes overlap. A shot is stateful (the aim spring), so ask for increasing times; going back resets the smoothing.
 */
public final class Shot {
    /** A world point that may move (an entity); written fresh every time it is asked. */
    public interface Target { void at(double[] out); }

    public final float duration;
    private final PosFn path;
    private Ease pathEase = Ease.SMOOTHER;
    private Target target; private Spring3 spring; private double offX, offY, offZ;
    private Track yawT = Track.angle().key(0, 0), pitchT = Track.angle().key(0, 0);
    private Track fov = Track.constant(70f), roll = Track.constant(0f);
    private Handheld hand = Handheld.NONE;
    private double last = Double.NaN;
    private final double[] pt = new double[3], tp = new double[3], sm = new double[3], ang = new double[3], bob = new double[3];

    private Shot(float duration, PosFn path) {
        if (duration <= 0) throw new IllegalArgumentException("duration must be > 0");
        this.duration = duration; this.path = path;
    }

    public static Shot on(float duration, PosFn path) { return new Shot(duration, path); }
    public Shot ease(Ease e) { pathEase = e; return this; }
    /** Look at a live target (+ offset in blocks); omega ~ 4 follows closely, ~ 1.5 lags like a heavy camera head; zeta 1 = no overshoot. */
    public Shot aimAt(Target t, double offX, double offY, double offZ, double omega, double zeta) { target = t; spring = new Spring3(omega, zeta); this.offX = offX; this.offY = offY; this.offZ = offZ; return this; }
    public Shot aimTracks(Track yaw, Track pitch) { target = null; spring = null; yawT = yaw; pitchT = pitch; return this; }
    public Shot fov(Track t) { fov = t; return this; }
    public Shot roll(Track t) { roll = t; return this; }
    public Shot handheld(Handheld h) { hand = h; return this; }
    public void reset() { last = Double.NaN; if (spring != null) spring.reset(); }

    /** Path fraction for a local time: eased inside the take, continuing at the end speed outside it. */
    float fraction(float local) {
        if (local >= 0 && local <= duration) return pathEase.at(local / duration);
        float edge = local < 0 ? 0f : 1f, eps = 0.01f;
        float slope = local < 0 ? (pathEase.at(eps) - pathEase.at(0f)) / eps : (pathEase.at(1f) - pathEase.at(1f - eps)) / eps;
        return pathEase.at(edge) + slope * (local - (local < 0 ? 0 : duration)) / duration;
    }

    /** Camera for a local time (seconds). */
    public Pose pose(float local, Pose out) {
        double dt = Double.isNaN(last) ? 0 : local - last;
        if (Double.isNaN(last) || dt < 0 || dt > 0.5) { if (spring != null) spring.reset(); dt = 0; }
        last = local;
        path.at(fraction(local), pt);
        float yaw, pitch;
        if (target != null) {
            target.at(tp); tp[0] += offX; tp[1] += offY; tp[2] += offZ;
            spring.step(dt, tp, sm);
            yaw = ViewMath.yawTo(pt[0], pt[2], sm[0], sm[2]);
            pitch = ViewMath.pitchTo(pt[0], pt[1], pt[2], sm[0], sm[1], sm[2]);
        } else { yaw = yawT.at(local); pitch = pitchT.at(local); }
        hand.sample(local, ang, bob);
        out.x = pt[0] + bob[0]; out.y = pt[1] + bob[1]; out.z = pt[2] + bob[2];
        out.yaw = yaw + (float) ang[0]; out.pitch = pitch + (float) ang[1]; out.roll = roll.at(local) + (float) ang[2];
        out.fov = fov.at(local);
        return out;
    }
}
