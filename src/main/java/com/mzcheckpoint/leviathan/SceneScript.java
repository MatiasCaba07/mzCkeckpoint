package com.mzcheckpoint.leviathan;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure (no Minecraft types) description of a camera scene: a list of shots, each a smooth move of the camera position and of the look-at point
 * (smoothstep or linear), with optional black fade, shake and a caption. Built on the server (per player: every player gets their own camera),
 * sent as {@link SceneCamPayload}, played on the client by SceneClient. Because it is pure it is unit-tested (tools/.../SceneSim).
 * Shot flags: {@code rel} = coordinates are offsets from the (single, live) whale position; {@code cont} = starts where the previous shot ended
 * (no jump); {@code toPlayer} = ends on the player's own view (hand-back without a pop).
 */
public final class SceneScript {
    public static final int MAX_SHOTS = 64, MAX_TICKS = 1200;

    public static final class Shot {
        public int dur;
        public boolean rel, cont, toPlayer, linear, morph;
        public final double[] cam = new double[6], look = new double[6];   // from xyz, to xyz
        public float fade0, fade1, shake, shake1 = -1F, flash0, flash1, fov0 = 1F, fov1 = 1F, roll0, roll1;
        public Shot(int dur) { this.dur = Math.max(1, dur); }
        public Shot rel() { rel = true; return this; }
        public Shot cont() { cont = true; return this; }
        public Shot toPlayer() { toPlayer = true; return this; }
        public Shot linear() { linear = true; return this; }
        public Shot cam(double ax, double ay, double az, double bx, double by, double bz) { cam[0] = ax; cam[1] = ay; cam[2] = az; cam[3] = bx; cam[4] = by; cam[5] = bz; return this; }
        public Shot look(double ax, double ay, double az, double bx, double by, double bz) { look[0] = ax; look[1] = ay; look[2] = az; look[3] = bx; look[4] = by; look[5] = bz; return this; }
        public Shot fade(float a, float b) { fade0 = a; fade1 = b; return this; }
        public Shot shake(float s) { shake = s; return this; }
        /** Shake that ramps from {@code a} to {@code b} across the shot (tension build-up). */
        public Shot shake(float a, float b) { shake = a; shake1 = b; return this; }
        /** White flash overlay (lightning, impact): alpha 0..1 ramping across the shot. */
        public Shot flash(float a, float b) { flash0 = a; flash1 = b; return this; }
        /** Field-of-view multiplier ramping across the shot (1 = normal, below 1 = zoom in, above 1 = wide). */
        public Shot fov(float a, float b) { fov0 = a; fov1 = b; return this; }
        /** Camera roll in degrees ramping across the shot (the tilted horizon of a staggering camera). */
        public Shot roll(float a, float b) { roll0 = a; roll1 = b; return this; }
        public float shakeAt(double u) { return shake1 < 0F ? shake : (float) lerp(shake, shake1, u); }
    }

    public final List<Shot> shots = new ArrayList<>();
    public String title = "", sub = "";
    public int titleAt, titleLen;
    /** Se rueda con el motor de camara (escenas de la Ballena). */
    public boolean cine;

    public SceneScript add(Shot s) { if (shots.size() < MAX_SHOTS) shots.add(s); return this; }
    public SceneScript title(String t, String s, int at, int len) { title = t == null ? "" : t; sub = s == null ? "" : s; titleAt = at; titleLen = len; return this; }
    public int total() { int t = 0; for (Shot s : shots) t += s.dur; return Math.min(t, MAX_TICKS); }

    // ------------------------------------------------------------------------------ shared maths (client + tests)
    public static double smooth(double x) { x = x < 0 ? 0 : x > 1 ? 1 : x; return x * x * (3 - 2 * x); }
    public static double lerp(double a, double b, double u) { return a + (b - a) * u; }
    public static double wrap(double d) { d %= 360.0; if (d >= 180) d -= 360; if (d < -180) d += 360; return d; }
    public static double yawTo(double dx, double dz) { return Math.toDegrees(Math.atan2(-dx, dz)); }
    public static double pitchTo(double dx, double dy, double dz) { return -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))); }

    /** Pose of shot {@code i} at local tick {@code t} (0..dur), for a script with all-absolute coordinates (rel offsets given by wx,wy,wz; prevCam/prevLook for cont shots). out = camXYZ, lookXYZ. */
    public static void pose(Shot s, double t, double wx, double wy, double wz, double[] prevCam, double[] prevLook, double[] out) {
        double u = s.linear ? Math.max(0, Math.min(1, t / s.dur)) : smooth(t / s.dur);
        double ox = s.rel ? wx : 0, oy = s.rel ? wy : 0, oz = s.rel ? wz : 0;
        for (int k = 0; k < 3; k++) {
            double o = k == 0 ? ox : k == 1 ? oy : oz;
            double c0 = s.cont && prevCam != null ? prevCam[k] : s.cam[k] + o, c1 = s.toPlayer ? c0 : s.cam[3 + k] + o;       // toPlayer: holds the pose, the client blends it to the live view (see blend)
            double l0 = s.cont && prevLook != null ? prevLook[k] : s.look[k] + o, l1 = s.toPlayer ? l0 : s.look[3 + k] + o;
            out[k] = lerp(c0, c1, u); out[3 + k] = lerp(l0, l1, u);
        }
    }

    /** Hand-back: blends a camera pose (yaw, pitch, position) into the player's own view with weight u (0..1). out = yaw, pitch, x, y, z. Shared by the client and the tests. */
    public static void blend(double yaw, double pitch, double cx, double cy, double cz, double ex, double ey, double ez, double pyaw, double ppitch, double u, double[] out) {
        out[0] = yaw + wrap(pyaw - yaw) * u; out[1] = pitch + (ppitch - pitch) * u;
        out[2] = lerp(cx, ex, u); out[3] = lerp(cy, ey, u); out[4] = lerp(cz, ez, u);
    }
}
