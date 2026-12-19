package com.mzcheckpoint.leviathan;

import com.mzcheckpoint.leviathan.SceneScript.Shot;

/**
 * "Trailer" grade applied to every scene before it is sent (pure, tested): what separates a game trailer from a spectator's view.
 *  - WIDE lens: the telephoto zooms (fov < 1) of the old scenes become a wide-angle look (about 1.0-1.7x), which stretches the edges and makes the whale loom.
 *  - Dutch angle: shots without their own roll get a canted horizon (alternating sides); continued shots keep the roll of the previous one, the hand-back levels it to 0.
 *  - Hard cuts get a short white pop; static shots with a distant target drift slowly forward (the camera is never perfectly still).
 * Durations, positions of cuts and the hand-back are not changed, so the server timing of every scene stays exactly as it was.
 */
public final class SceneStyle {
    private SceneStyle() {}
    public static final float WIDE_BASE = 1.22F, WIDE_K = 0.45F, FOV_MIN = 0.85F, FOV_MAX = 1.7F;

    public static float wide(float f) { return Math.max(FOV_MIN, Math.min(FOV_MAX, WIDE_BASE + (f - 1F) * WIDE_K)); }

    public static SceneScript trailer(SceneScript s) {
        float prevRoll = 0F; int side = 1, idx = 0;
        for (Shot h : s.shots) {
            h.fov0 = wide(h.fov0); h.fov1 = wide(h.fov1);
            if (h.toPlayer) { h.roll0 = prevRoll; h.roll1 = 0F; h.fov0 = Math.min(h.fov0, 1.1F); h.fov1 = 1F; }                    // hand-back: level horizon and the player's own lens
            else {
                if (h.roll0 == 0F && h.roll1 == 0F) {
                    float r = (5F + (idx * 7 % 6)) * side; side = -side;
                    if (h.cont) h.roll0 = prevRoll; else h.roll0 = r;
                    h.roll1 = r * 0.4F;
                }
                if (idx > 0 && !h.cont && h.flash0 == 0F && h.flash1 == 0F) h.flash(0.3F, 0F);                                     // hard-cut pop
                if (!h.cont && !h.rel && h.dur >= 20 && same(h.cam)) {                                                            // static: slow push-in towards the look point
                    double dx = h.look[0] - h.cam[0], dy = h.look[1] - h.cam[1], dz = h.look[2] - h.cam[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (l > 25) { double k = Math.min(4.0, h.dur * 0.1) / l; h.cam[3] = h.cam[0] + dx * k; h.cam[4] = h.cam[1] + dy * k; h.cam[5] = h.cam[2] + dz * k; }
                }
            }
            prevRoll = h.roll1; idx++;
        }
        return s;
    }

    private static boolean same(double[] c) { return c[0] == c[3] && c[1] == c[4] && c[2] == c[5]; }
}
