package com.mzcheckpoint.client.direct;

import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Pose;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Track;
import com.mzcheckpoint.leviathan.SceneScript;

/**
 * Cinematic-engine camera for the whale scenes (client only: the SceneScript the server sends, built by SceneBuilder, is not touched). Every script shot becomes an
 * engine shot whose path and look point are the script's own (live: they follow the whale), so framing and timing are the scripted ones; the engine adds a spring on the
 * look-at (no mechanical aim) and its hand-held / trauma noise in place of the old sine shake. Cuts stay cuts (the scripts already fade or flash where they want to).
 * The final hand-back shot (toPlayer), the camera collision, the whale-body push-out, the fades, flashes, bars and title stay the existing SceneClient code.
 * Opt-in: {@code /zerocine ballena motor} / {@code /zerocine ballena clasico}; the classic camera is the default and the fallback. UNVERIFIED in game.
 */
public final class WhaleSceneEngine {
    private static boolean on;
    private static Sequence seq;
    private static SceneScript built;
    private static final Sequence.Frame frame = new Sequence.Frame();
    private static double wx, wy, wz;
    private static float nowTicks;
    private static float baseFov = 70f;

    private WhaleSceneEngine() {}

    public static boolean enabled() { return on; }
    public static void setEnabled(boolean v) { on = v; seq = null; built = null; }
    public static void reset() { seq = null; built = null; }

    /** Pose of shot i at local tick (cam xyz, look xyz), with the chain of "cont" shots resolved from the previous shots' ends. */
    private static void shotPose(SceneScript sc, int i, double local, double[] out) {
        double[] pc = null, pl = null;
        if (sc.shots.get(i).cont && i > 0) { double[] pe = new double[6]; shotPose(sc, i - 1, sc.shots.get(i - 1).dur, pe); pc = pe; pl = new double[] {pe[3], pe[4], pe[5]}; pc = new double[] {pe[0], pe[1], pe[2]}; }
        SceneScript.pose(sc.shots.get(i), local, wx, wy, wz, pc, pl, out);
    }

    private static Sequence build(SceneScript sc) {
        Sequence.Builder b = Sequence.begin();
        int start = 0;
        for (int i = 0; i < sc.shots.size(); i++) {
            final int idx = i; final int st = start; SceneScript.Shot s = sc.shots.get(i); final int dur = s.dur;
            float sec = dur / 20f;
            double sk = Math.max(s.shake, s.shake1 < 0 ? 0 : s.shake1);
            Handheld hh = new Handheld(0.10 + 0.30 * Math.min(1.0, sk), 0.9, 100 + i, Math.min(0.8, sk * 0.5), 0.0);
            Ease e = s.linear ? Ease.LINEAR : Ease.SMOOTH;
            Shot shot = Shot.on(sec, (f, out) -> { double[] p = new double[6]; shotPose(sc, idx, Math.max(0, Math.min(dur, f * dur)), p); out[0] = p[0]; out[1] = p[1]; out[2] = p[2]; })
                .ease(Ease.LINEAR)
                .aimAt(out -> { double[] p = new double[6]; shotPose(sc, idx, Math.max(0, Math.min(dur, nowTicks - st)), p); out[0] = p[3]; out[1] = p[4]; out[2] = p[5]; }, 0, 0, 0, 10.0, 1.0)
                .fov(Track.scalar().key(0, baseFov * s.fov0, e).key(sec, baseFov * s.fov1, e))
                .roll(Track.scalar().key(0, s.roll0, e).key(sec, s.roll1, e))
                .handheld(hh);
            b.shot(shot);
            if (i + 1 < sc.shots.size()) b.cut();
            start += dur;
        }
        return b.build();
    }

    /**
     * Camera for the script at {@code ticks} (age + partial tick). out: x, y, z, yaw, pitch, fovMultiplier, rollDegrees. The whale position (wx, wy, wz) is the live one the
     * "rel" shots are relative to. Returns false when there is nothing to sample.
     */
    public static boolean sample(SceneScript sc, double whaleX, double whaleY, double whaleZ, double ticks, float optionsFov, double[] out) {
        if (sc == null || sc.shots.isEmpty()) return false;
        wx = whaleX; wy = whaleY; wz = whaleZ; nowTicks = (float) ticks; baseFov = optionsFov;
        if (seq == null || built != sc) { built = sc; seq = build(sc); seq.reset(); }
        seq.sample((float) Math.min(ticks / 20.0, seq.total()), frame);
        Pose p = frame.pose;
        out[0] = p.x; out[1] = p.y; out[2] = p.z; out[3] = p.yaw; out[4] = p.pitch; out[5] = p.fov / optionsFov; out[6] = p.roll;
        return true;
    }
}
