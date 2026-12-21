package com.mzcheckpoint.leviathan;

import com.mzcheckpoint.leviathan.SceneScript.Shot;

/**
 * Pure builders of the camera scenes of the White Whale (no Minecraft types: unit-tested by tools/.../SceneSim, which checks smoothness of every shot,
 * that no shot is degenerate and that every scene hands the view back). Coordinates are world coordinates except in shots marked rel (offsets from the whale).
 * Wide shots (50-90 blocks) give the size; close-ups (eye, valves, core, wedge) sit 6-18 blocks away. Durations are ticks.
 */
public final class SceneBuilder {
    private SceneBuilder() {}

    public static final String TITLE = "BALLENA BLANCA";

    /** Over-the-shoulder start: camera 3 blocks behind the player (relative to the target) and 1.3 up, looking 6 blocks ahead of the player towards the target. out = cam xyz, look xyz. */
    private static double[] shoulder(double px, double py, double pz, double tx, double tz) {
        double dx = tx - px, dz = tz - pz, l = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= l; dz /= l;
        return new double[] { px - dx * 3, py + 1.3, pz - dz * 3, px + dx * 6, py + 1.0, pz + dz * 6 };
    }

    /** Appends a pan of the look point around a FIXED camera: spherical interpolation of the viewing direction in segments of at most 20 degrees (linear each, so the turn speed is constant and the look point never sweeps through the camera). */
    private static double lerp3(double a, double b, double u) { return a + (b - a) * u; }

    private static void pan(SceneScript s, double cx, double cy, double cz, double[] a, double[] b, int dur, float shake, boolean first) {
        double[] da = { a[0] - cx, a[1] - cy, a[2] - cz }, db = { b[0] - cx, b[1] - cy, b[2] - cz };
        double la = Math.max(3.0, Math.sqrt(da[0] * da[0] + da[1] * da[1] + da[2] * da[2])), lb = Math.max(3.0, Math.sqrt(db[0] * db[0] + db[1] * db[1] + db[2] * db[2]));
        double na = Math.max(1.0E-9, Math.sqrt(da[0] * da[0] + da[1] * da[1] + da[2] * da[2])); for (int k = 0; k < 3; k++) da[k] /= na;
        double nb = Math.max(1.0E-9, Math.sqrt(db[0] * db[0] + db[1] * db[1] + db[2] * db[2])); for (int k = 0; k < 3; k++) db[k] /= nb;
        double dot = Math.max(-1.0, Math.min(1.0, da[0] * db[0] + da[1] * db[1] + da[2] * db[2])), ang = Math.acos(dot);
        int seg = Math.max(1, (int) Math.ceil(Math.toDegrees(ang) / 20.0));
        double px = a[0], py = a[1], pz = a[2];
        for (int i = 1; i <= seg; i++) {
            double u = i / (double) seg, sn = Math.sin(ang), w0 = sn < 1.0E-6 ? 1 - u : Math.sin((1 - u) * ang) / sn, w1 = sn < 1.0E-6 ? u : Math.sin(u * ang) / sn, r = la + (lb - la) * u;
            double dx = da[0] * w0 + db[0] * w1, dy = da[1] * w0 + db[1] * w1, dz = da[2] * w0 + db[2] * w1, dl = Math.max(1.0E-9, Math.sqrt(dx * dx + dy * dy + dz * dz));
            double nx = cx + dx / dl * r, ny = cy + dy / dl * r, nz = cz + dz / dl * r;
            Shot h = new Shot(Math.max(2, dur / seg)).look(px, py, pz, nx, ny, nz).cam(cx, cy, cz, cx, cy, cz).shake(shake);
            if (seg > 1) h.linear();
            if (!(first && i == 1)) h.cont();
            s.add(h); px = nx; py = ny; pz = nz;
        }
    }

    /**
     * Orbit around (cx, cy + lookY, cz): the camera moves on a circle (radius r0 -> r1, height h0 -> h1 above cy, angle a0 -> a1 in degrees measured from +x towards +z, eased), always looking at the centre.
     * Built from linear segments of about 5 ticks, so the motion is a real arc with parallax, not a straight slide. Fade, shake and FOV ramp across the whole orbit.
     */
    private static void orbit(SceneScript s, boolean rel, double cx, double cy, double cz, double r0, double r1, double h0, double h1, double a0, double a1, double lookY, int dur,
                              float shake0, float shake1, float fov0, float fov1, float fade0, float fade1) {
        int n = Math.max(2, dur / 5), used = 0;
        for (int i = 0; i < n; i++) {
            double u0 = i / (double) n, u1 = (i + 1) / (double) n, e0 = SceneScript.smooth(u0), e1 = SceneScript.smooth(u1);
            double ang0 = Math.toRadians(a0 + (a1 - a0) * e0), ang1 = Math.toRadians(a0 + (a1 - a0) * e1), ra = r0 + (r1 - r0) * e0, rb = r0 + (r1 - r0) * e1, ha = h0 + (h1 - h0) * e0, hb = h0 + (h1 - h0) * e1;
            int d = i == n - 1 ? dur - used : dur / n; used += d;
            Shot h = new Shot(d).linear().cam(cx + Math.cos(ang0) * ra, cy + ha, cz + Math.sin(ang0) * ra, cx + Math.cos(ang1) * rb, cy + hb, cz + Math.sin(ang1) * rb)
                .look(cx, cy + lookY, cz, cx, cy + lookY, cz)
                .shake((float) SceneScript.lerp(shake0, shake1, u0), (float) SceneScript.lerp(shake0, shake1, u1))
                .fov((float) SceneScript.lerp(fov0, fov1, u0), (float) SceneScript.lerp(fov0, fov1, u1)).fade((float) SceneScript.lerp(fade0, fade1, u0), (float) SceneScript.lerp(fade0, fade1, u1));
            if (rel) h.rel();
            s.add(h);
        }
    }


    /**
     * Trailer burst: instead of ONE slow arc, three hard cuts of a third of the time each around the same centre: a low fast sweep (close, wide lens), a high 3/4 sweep, and a reverse low sweep
     * from the other side. Camera speed is 1.5-3 blocks/tick, never perfectly still. {@code r} is the reference radius (the old orbit's), {@code fadeIn} fades the first cut in from black.
     */
    private static void burst(SceneScript s, boolean rel, double cx, double cy, double cz, double a, double r, double lookY, int dur, boolean fadeIn) {
        int d1 = dur / 3, d2 = dur / 3, d3 = dur - d1 - d2;
        orbit(s, rel, cx, cy, cz, r * 0.72, r * 0.66, 2, 4, a - 75, a - 15, lookY, d1, 0.22F, 0.16F, 1.5F, 1.65F, fadeIn ? 1F : 0F, 0F);
        orbit(s, rel, cx, cy, cz, r * 0.88, r * 0.8, r * 0.38, r * 0.3, a + 35, a + 105, lookY, d2, 0.12F, 0.1F, 1.35F, 1.3F, 0F, 0F);
        orbit(s, rel, cx, cy, cz, r * 0.7, r * 0.62, 5, 3, a + 170, a + 120, lookY, d3, 0.2F, 0.26F, 1.55F, 1.7F, 0F, 0F);
    }

    private static double fx(double yaw) { return -Math.sin(Math.toRadians(yaw)); }
    private static double fz(double yaw) { return Math.cos(Math.toRadians(yaw)); }

    // =================================================================================================================================
    // NEW CINEMATOGRAPHY (December 2026). Every scene was thrown away and re-shot with the grammar of a game trailer: hard cuts of 12-25 ticks, a camera that is always travelling (tracking at the creature's
    // speed, fly-bys, crane moves, top-down dives), wide lens, canted horizon, a close-up on every beat. Durations and server anchors (heartbeats, roar, title, impact tick, collapse tick) are exactly those of the old scenes.
    // =================================================================================================================================

    /** Local frame of a whale: f ahead, y up, r to its right. */
    private static double[] L(double wfx, double wfz, double f, double y, double r) { return new double[] { f * wfx - r * wfz, y, f * wfz + r * wfx }; }
    /** Whale-relative travelling shot. */
    private static Shot W(int d, double[] c0, double[] c1, double[] l0, double[] l1, float fov0, float fov1, float roll0, float roll1, float sh) {
        return new Shot(d).rel().linear().cam(c0[0], c0[1], c0[2], c1[0], c1[1], c1[2]).look(l0[0], l0[1], l0[2], l1[0], l1[1], l1[2]).fov(fov0, fov1).roll(roll0, roll1).shake(sh);
    }
    /** World-space travelling shot. */
    private static Shot A(int d, double[] c0, double[] c1, double[] l0, double[] l1, float fov0, float fov1, float roll0, float roll1, float sh) {
        return new Shot(d).linear().cam(c0[0], c0[1], c0[2], c1[0], c1[1], c1[2]).look(l0[0], l0[1], l0[2], l1[0], l1[1], l1[2]).fov(fov0, fov1).roll(roll0, roll1).shake(sh);
    }
    private static double[] v(double x, double y, double z) { return new double[] { x, y, z }; }
    private static double[] add(double[] a, double x, double y, double z) { return new double[] { a[0] + x, a[1] + y, a[2] + z }; }

    /** Scene 1 (330). Anchors: heartbeats at ticks 10/22/32/40, the roar reaches the player ~tick 165, the title at 200. */
    public static SceneScript intro(double px, double py, double pz, double yaw, double dx, double dz) {
        double fx = fx(yaw), fz = fz(yaw), rx = -fz, rz = fx;
        double dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        SceneScript s = new SceneScript();
        // 0-60: out of the black, hero low angle on the player, the lens creeps in with every heartbeat
        s.add(A(20, v(px + fx * 3.2 + rx * 1.2, py - 0.5, pz + fz * 3.2 + rz * 1.2), v(px + fx * 2.6 + rx * 1.0, py - 0.3, pz + fz * 2.6 + rz * 1.0), v(px, py + 0.9, pz), v(px, py + 1.1, pz), 1.5F, 1.4F, 7F, 5F, 0.08F).fade(1F, 0.4F));
        s.add(A(20, v(px - fx * 2.8 - rx * 2.2, py + 1.2, pz - fz * 2.8 - rz * 2.2), v(px - fx * 2.2 - rx * 1.6, py + 1.3, pz - fz * 2.2 - rz * 1.6), v(px + fx * 4, py + 1.4, pz + fz * 4), v(px + fx * 5, py + 1.6, pz + fz * 5), 1.35F, 1.3F, -6F, -4F, 0.16F).fade(0.4F, 0.1F));
        s.add(A(20, v(px + fx * 2.6, py + 1.65, pz + fz * 2.6), v(px + fx * 2.1, py + 1.7, pz + fz * 2.1), v(px, py + 1.65, pz), v(px, py + 1.7, pz), 0.95F, 0.8F, 0F, 0F, 0.28F).fade(0.1F, 0F));
        // 60-100: the sky goes dark: ground-level crouch looking up, then a fast crane up away from the player
        s.add(A(18, v(px + fx * 6, py - 0.9, pz + fz * 6), v(px + fx * 5, py - 0.8, pz + fz * 5), v(px + fx * 1, py + 6, pz + fz * 1), v(px + dx * 8, py + 40, pz + dz * 8), 1.5F, 1.6F, 11F, 6F, 0.22F));
        s.add(A(22, v(px - fx * 8, py + 1.6, pz - fz * 8), v(px - fx * 12, py + 6, pz - fz * 12), v(px, py + 1, pz), v(px, py + 1, pz), 1.3F, 1.5F, -8F, 12F, 0.2F));
        // 100-150: something enormous crosses the mist: a far wide, a whip tilt up, a dolly under the cloud deck
        s.add(A(16, v(px + sx * 70, py + 3, pz + sz * 70), v(px + sx * 64, py + 4, pz + sz * 64), v(px + sx * 10, py + 28, pz + sz * 10), v(px + dx * 20, py + 34, pz + dz * 20), 1.4F, 1.35F, 9F, 4F, 0.1F));
        s.add(A(14, v(px - dx * 30, py + 1.7, pz - dz * 30), v(px + dx * 10, py + 1.7, pz + dz * 10), v(px + dx * 20, py + 36, pz + dz * 20), v(px + dx * 34, py + 38, pz + dz * 34), 1.5F, 1.65F, -10F, 6F, 0.3F).flash(0.35F, 0F));
        pan(s, px - fx * 3, py + 1.5, pz - fz * 3, new double[] { px + fx * 6, py + 3, pz + fz * 6 }, new double[] { px + sx * 8, py + 14, pz + sz * 8 }, 20, 0.2F, true);
        // 150-180: the face as the roar arrives (dolly zoom: the lens widens while the camera pulls back)
        s.add(new Shot(30).linear().cam(px + fx * 2.3, py + 0.08, pz + fz * 2.3, px + fx * 3.6, py + 0.1, pz + fz * 3.6).look(px, py, pz, px, py, pz).shake(0.25F, 0.5F).fov(0.55F, 1.1F).flash(0F, 0.85F));
        // 180-200: the whale hits the frame
        s.add(W(20, v(sx * 52, 6, sz * 52), v(sx * 66, 16, sz * 66), v(0, 30, 0), v(0, 0, 0), 0.9F, 1.5F, 9F, -5F, 0.3F).flash(0.85F, 0F));
        // 200-260: trailer sequence along the body
        s.add(W(14, v(dx * -46 + sx * 17, -12, dz * -46 + sz * 17), v(dx * 34 + sx * 17, -10, dz * 34 + sz * 17), v(dx * -14, 4, dz * -14), v(dx * 26, 6, dz * 26), 1.35F, 1.5F, 10F, -8F, 0.22F));
        s.add(W(16, v(dx * 36 + sx * 10, 5, dz * 36 + sz * 10), v(dx * 30 + sx * 7, 7, dz * 30 + sz * 7), v(dx * 22, 6, dz * 22), v(dx * 21, 7, dz * 21), 1.45F, 1.3F, -14F, -6F, 0.3F).flash(0.5F, 0F));
        s.add(W(14, v(sx * 8, 34, sz * 8), v(dx * 14 + sx * 6, 27, dz * 14 + sz * 6), v(dx * 4, 0, dz * 4), v(dx * 12, 0, dz * 12), 1.3F, 1.45F, 16F, 10F, 0.25F));
        s.add(W(16, v(dx * -20 + sx * 9, -22, dz * -20 + sz * 9), v(dx * 20 + sx * 9, -20, dz * 20 + sz * 9), v(0, 0, 0), v(dx * 10, 4, dz * 10), 1.5F, 1.4F, -10F, 6F, 0.35F));
        // 260-290: the shadow over the player, ground level; 290-330 hand-back
        s.add(A(30, v(px + sx * 14, py + 1.0, pz + sz * 14), v(px + sx * 10, py + 1.0, pz + sz * 10), v(px + dx * 4, py + 14, pz + dz * 4), v(px + dx * 12, py + 30, pz + dz * 12), 1F, 1.3F, 0F, -6F, 0.12F).shake(0.12F, 0.4F).flash(0.7F, 0F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        s.title(TITLE, "La Calamidad de la Niebla", 200, 70);
        return s;
    }

    /** Scene 2a (120): the original stops and withdraws into the mist. */
    public static SceneScript withdraw(double wx, double wy, double wz, double px, double py, double pz) {
        double dx = wx - px, dz = wz - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        s.add(W(12, L(dx, dz, -62, 3, 36), L(dx, dz, 10, 5, 36), L(dx, dz, -20, 6, 0), L(dx, dz, 10, 6, 0), 1.45F, 1.55F, 8F, -6F, 0.25F));                       // tracking along the flank, tail to head
        s.add(W(12, L(dx, dz, 74, -6, 18), L(dx, dz, 60, -4, 12), L(dx, dz, 24, 5, 0), L(dx, dz, 20, 5, 0), 1.55F, 1.4F, -12F, -4F, 0.3F));                         // head-on, low: it turns away
        s.add(W(13, L(dx, dz, 10, 46, 4), L(dx, dz, -12, 40, 6), L(dx, dz, 0, 0, 0), L(dx, dz, -6, 0, 0), 1.4F, 1.5F, 14F, 18F, 0.2F));                           // dive from above
        s.add(W(13, L(dx, dz, -74, 2, 22), L(dx, dz, -96, 9, 26), L(dx, dz, -30, 6, 0), L(dx, dz, -44, 6, 0), 1.35F, 1.2F, -6F, 4F, 0.15F));                        // the tail sinks into the grey
        double qx = px - wx, qy = py - wy, qz = pz - wz, ql = Math.max(1.0E-3, Math.hypot(qx, qz)), qk = Math.max(1.0, 50.0 / ql);
        s.add(new Shot(30).rel().cam(qx * qk, qy + 1.7, qz * qk, qx * qk, qy + 1.8, qz * qk).look(0, 6, 0, dx * 4, 9, dz * 4).shake(0.14F, 0.26F).fov(0.8F, 0.55F).fade(0F, 0.35F).roll(-2F, 3F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Scene 3 (300): a retiring clone, the sky opens, the original above the fog, the head, the eye. */
    public static SceneScript reveal(double cx, double cy, double cz, double cdx, double cdz, double px, double py, double pz,
                                     double wyaw, double hx, double hy, double hz, double ex, double ey, double ez) {
        double cl = Math.max(1.0E-3, Math.hypot(cdx, cdz)); cdx /= cl; cdz /= cl;
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx;
        SceneScript s = new SceneScript();
        s.add(A(20, v(cx - cdx * 40 - cdz * 16, cy + 1, cz - cdz * 40 + cdx * 16), v(cx + cdx * 18 - cdz * 16, cy + 4, cz + cdz * 18 + cdx * 16), v(cx - cdx * 6, cy, cz - cdz * 6), v(cx + cdx * 22, cy + 2, cz + cdz * 22), 1.45F, 1.55F, 9F, -5F, 0.2F));
        s.add(A(20, v(cx + cdx * 56 + cdz * 12, cy + 3, cz + cdz * 56 - cdx * 12), v(cx + cdx * 40 + cdz * 9, cy + 6, cz + cdz * 40 - cdx * 9), v(cx + cdx * 20, cy, cz + cdz * 20), v(cx + cdx * 10, cy + 1, cz + cdz * 10), 1.5F, 1.35F, -12F, -4F, 0.25F));
        s.add(A(20, v(cx - cdz * 10, cy + 42, cz + cdx * 10), v(cx + cdx * 20 - cdz * 8, cy + 36, cz + cdz * 20 + cdx * 8), v(cx + cdx * 4, cy, cz + cdz * 4), v(cx + cdx * 16, cy, cz + cdz * 16), 1.3F, 1.45F, 16F, 8F, 0.15F));
        // the sky opens: a whip tilt from the horizon to the zenith, then a flash on a ground-hugging camera
        s.add(A(20, v(px - wfx * 2, py - 0.2, pz - wfz * 2), v(px - wfx * 2, py - 0.2, pz - wfz * 2), v(cx + cdx * 60, cy + 2, cz + cdz * 60), v(px, py + 90, pz), 1.5F, 1.6F, 6F, -10F, 0.2F));
        s.add(A(20, v(px + wrx * 6, py - 0.9, pz + wrz * 6), v(px + wrx * 5, py - 0.8, pz + wrz * 5), v(px, py + 60, pz), v(px + wfx * 8, py + 70, pz + wfz * 8), 1.55F, 1.45F, -9F, 5F, 0.18F).flash(0.4F, 0F));
        // the original above the fog: four cuts around the whole body
        s.add(W(14, L(wfx, wfz, -70, -8, 40), L(wfx, wfz, -20, -4, 38), L(wfx, wfz, -30, 6, 0), L(wfx, wfz, 10, 6, 0), 1.5F, 1.55F, 10F, -6F, 0.25F));
        s.add(W(14, L(wfx, wfz, 62, 10, 28), L(wfx, wfz, 46, 12, 22), L(wfx, wfz, 24, 8, 0), L(wfx, wfz, 22, 8, 0), 1.45F, 1.3F, -12F, -5F, 0.3F));
        s.add(W(14, L(wfx, wfz, 0, 46, 0), L(wfx, wfz, -10, 40, 8), L(wfx, wfz, 0, 0, 0), L(wfx, wfz, -6, 0, 0), 1.35F, 1.5F, 15F, 9F, 0.18F));
        s.add(W(13, L(wfx, wfz, -10, -14, 48), L(wfx, wfz, 14, -10, 44), L(wfx, wfz, 0, 8, 0), L(wfx, wfz, 12, 9, 0), 1.55F, 1.45F, -8F, 6F, 0.28F));
        // the head: a sweeping pass, a hard cut to the other side, the eye
        s.add(new Shot(18).rel().linear().cam(hx + wfx * 52 + wrx * 34, hy + 1, hz + wfz * 52 + wrz * 34, hx + wfx * 36 + wrx * 26, hy + 5, hz + wfz * 36 + wrz * 26).look(hx, hy, hz, hx, hy, hz).shake(0.2F).fov(1.5F, 1.35F).roll(10F, 3F));
        s.add(new Shot(17).rel().linear().cam(hx + wfx * 30 - wrx * 30, hy + 7, hz + wfz * 30 - wrz * 30, hx + wfx * 22 - wrx * 26, hy + 8, hz + wfz * 22 - wrz * 26).look(hx, hy, hz, hx, hy, hz).shake(0.3F).fov(1.55F, 1.4F).roll(-13F, -6F).flash(0.45F, 0F));
        s.add(new Shot(15).rel().linear().cam(ex + wfx * 20 + wrx * 13, ey + 5, ez + wfz * 20 + wrz * 13, ex + wfx * 15 + wrx * 11, ey + 3, ez + wfz * 15 + wrz * 11).look(ex, ey, ez, ex, ey, ez).shake(0.3F).fov(1.5F, 1.3F).roll(8F, 0F));
        s.add(new Shot(15).rel().linear().cam(ex + wfx * 15 + wrx * 11, ey + 3, ez + wfz * 15 + wrz * 11, ex + wfx * 12 + wrx * 10, ey + 2.5, ez + wfz * 12 + wrz * 10).look(ex, ey, ez, ex, ey, ez).shake(0.12F, 0.5F).fov(0.9F, 0.55F));
        s.add(new Shot(24).rel().linear().cam(ex + wfx * 12 + wrx * 10, ey + 2.5, ez + wfz * 12 + wrz * 10, ex + wfx * 11 + wrx * 9, ey + 2.2, ez + wfz * 11 + wrz * 9).look(ex, ey, ez, ex, ey, ez).shake(0.5F, 0.2F).fov(0.55F, 0.5F).flash(0F, 0.2F));
        s.add(new Shot(16).rel().linear().cam(ex + wfx * 11 + wrx * 9, ey + 2.2, ez + wfz * 11 + wrz * 9, ex + wfx * 48 + wrx * 34, ey + 14, ez + wfz * 48 + wrz * 34).look(ex, ey, ez, hx, hy, hz).shake(0.12F).fov(0.7F, 1.5F).roll(0F, -9F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Eye strike (100 + push-in): attacker's view, the shot travelling, the impact at the eye, the reaction, hand-back. Anchors: the whale hovers still until tick 40. */
    public static SceneScript eyeHit(int variant, double wx, double wy, double wz, double ex, double ey, double ez, double wyaw, double px, double py, double pz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx;
        double ox = ex - wx, oy = ey - wy, oz = ez - wz;
        double dx = ex - px, dz = ez - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        int dB = (int) Math.max(40, Math.min(90, Math.hypot(ex - px, ez - pz) / 1.9));
        SceneScript s = new SceneScript();
        s.add(A(15, v(px - dx * 3 + sx * 1.6, py + 1.0, pz - dz * 3 + sz * 1.6), v(px - dx * 4.5 + sx * 2.4, py + 1.4, pz - dz * 4.5 + sz * 2.4), v(ex, ey, ez), v(ex, ey, ez), 1.4F, 1.5F, 5F, 2F, 0.12F));      // over the attacker's shoulder, the eye far ahead
        s.add(A(15, v(ex - dx * 44 + sx * 34, ey - 5, ez - dz * 44 + sz * 34), v(ex - dx * 34 + sx * 28, ey - 2, ez - dz * 34 + sz * 28), v(ex, ey, ez), v(ex, ey, ez), 1.55F, 1.45F, -10F, -5F, 0.14F));    // CUT: the whole head from the side, low
        s.add(new Shot(dB).cam(0, 0, 0, ex - dx * 14 + sx * 8, ey + 2.0, ez - dz * 14 + sz * 8).cont().look(0, 0, 0, ex, ey, ez).shake(0.1F, 0.5F).fov(1.5F, 0.8F).roll(-5F, 0F));                      // the push-in: a fast rush onto the eye
        s.add(new Shot(18).rel().cam(0, 0, 0, ex - dx * 17 + sx * 13 - wx, ey + 4.0 - wy, ez - dz * 17 + sz * 13 - wz).cont().look(ox, oy, oz, ox, oy - 2, oz).shake(variant == 1 ? 0.8F : 0.6F).flash(0.9F, 0F).fov(0.8F, 0.7F).roll(10F, -4F));
        s.add(new Shot(16).rel().cam(ex - dx * 17 + sx * 13 - wx, ey + 4.0 - wy, ez - dz * 17 + sz * 13 - wz, ex - dx * 38 + sx * 30 - wx, ey + 12.0 - wy, ez - dz * 38 + sz * 30 - wz).look(ox, oy - 2, oz, ox, oy - 2, oz).linear().shake(0.5F, 0.25F).fov(0.7F, 1.5F).roll(-4F, -12F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Wounded transformation (150). */
    public static SceneScript wounded(double wyaw, double ex, double ey, double ez, double wx, double wy, double wz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), ox = ex - wx, oy = ey - wy, oz = ez - wz;
        double[] e = v(ox, oy, oz);
        SceneScript s = new SceneScript();
        s.add(W(20, add(L(wfx, wfz, 20, 4, 12), ox, oy, oz), add(L(wfx, wfz, 15, 3, 10), ox, oy, oz), e, e, 1.2F, 0.8F, 10F, 0F, 0.4F).flash(0.55F, 0F));
        s.add(W(16, add(L(wfx, wfz, 26, 6, -20), ox, oy, oz), add(L(wfx, wfz, 22, 5, -17), ox, oy, oz), e, e, 1.45F, 1.3F, -9F, 0F, 0.5F));
        s.add(W(14, add(L(wfx, wfz, 24, -2, 30), ox, oy, oz), add(L(wfx, wfz, 30, 8, 40), ox, oy, oz), add(e, 0, 2, 0), add(e, 0, 2, 0), 1.3F, 1.55F, 7F, -7F, 0.3F));
        s.add(W(15, L(wfx, wfz, -70, -6, 44), L(wfx, wfz, -10, -2, 40), L(wfx, wfz, -20, 6, 0), L(wfx, wfz, 14, 6, 0), 1.5F, 1.55F, 9F, -6F, 0.25F));
        s.add(W(15, L(wfx, wfz, 70, 8, 30), L(wfx, wfz, 52, 12, 24), L(wfx, wfz, 24, 8, 0), L(wfx, wfz, 22, 8, 0), 1.45F, 1.3F, -13F, -5F, 0.3F));
        s.add(W(15, L(wfx, wfz, 0, 46, 0), L(wfx, wfz, -14, 40, 10), L(wfx, wfz, 0, 0, 0), L(wfx, wfz, -4, 0, 0), 1.35F, 1.5F, 16F, 10F, 0.2F));
        s.add(W(15, L(wfx, wfz, -18, -14, 52), L(wfx, wfz, 16, -8, 46), L(wfx, wfz, 0, 8, 0), L(wfx, wfz, 10, 9, 0), 1.55F, 1.45F, -8F, 7F, 0.3F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Interior transition (190): shots 5-7 (the maw closing, black) keep the exact geometry that guarantees the camera never crosses the head. */
    public static SceneScript swallow(double wyaw, double wx, double wy, double wz, double mx, double my, double mz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx, ox = mx - wx, oy = my - wy, oz = mz - wz;
        double[] o = v(ox, oy, oz);
        SceneScript s = new SceneScript();
        s.add(W(20, add(L(wfx, wfz, 30, -4, 38), ox, oy, oz), add(L(wfx, wfz, 8, -3, 26), ox, oy, oz), add(L(wfx, wfz, 10, 8, 0), ox, oy, oz), add(L(wfx, wfz, 4, 5, 0), ox, oy, oz), 1.5F, 1.6F, 11F, 3F, 0.25F));         // ground level: the shadow slides over the camera
        s.add(W(25, add(L(wfx, wfz, 44, 9, 8), ox, oy, oz), add(L(wfx, wfz, 26, 3, 6), ox, oy, oz), o, o, 1.45F, 1.3F, -8F, 0F, 0.3F));                                                                    // head-on: it comes down at the lens
        s.add(new Shot(20).rel().cam(ox - wfx * 5, oy + 1.7, oz - wfz * 5, ox - wfx * 4, oy + 1.7, oz - wfz * 4).look(ox + wfx * 14, oy + 7, oz + wfz * 14, ox + wfx * 12, oy + 4, oz + wfz * 12).linear().shake(0.4F, 0.6F).fov(0.9F, 1.5F).roll(-4F, 7F));   // the player's own eyes: the maw above
        s.add(W(20, add(L(wfx, wfz, 22, 2, 20), ox, oy, oz), add(L(wfx, wfz, 12, 3, 15), ox, oy, oz), o, add(L(wfx, wfz, 8, 0, 0), ox, oy, oz), 1.55F, 1.4F, 10F, 3F, 0.35F));                              // side, the jaws open
        s.add(new Shot(35).rel().cam(0, 0, 0, ox + wfx * 10 + wrx * 3, oy + 1.5, oz + wfz * 10 + wrz * 3).cont().look(0, 0, 0, ox + wfx * 5, oy, oz + wfz * 5).fade(0F, 0.15F).shake(0.3F));
        s.add(new Shot(40).rel().cam(0, 0, 0, ox + wfx * 3, oy + 0.5, oz + wfz * 3).cont().look(0, 0, 0, ox - wfx * 12, oy, oz - wfz * 12).fade(0.15F, 1F).shake(0.2F, 0.6F).fov(1F, 1.35F));
        s.add(new Shot(90).rel().cam(ox + wfx * 3, oy + 0.5, oz + wfz * 3, ox + wfx * 3, oy + 0.5, oz + wfz * 3).look(ox - wfx * 12, oy, oz - wfz * 12, ox - wfx * 12, oy, oz - wfz * 12).fade(1F, 1F));    // black held 90 ticks: the interior is built and the player moved while nothing is visible
        return s;
    }

    /** Expulsion (150). */
    public static SceneScript expulsion(double wyaw, double wx, double wy, double wz, double mx, double my, double mz, double lx, double ly, double lz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), ox = mx - wx, oy = my - wy, oz = mz - wz;
        double dx = lx - mx, dz = lz - mz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        double[] o = v(ox, oy, oz);
        SceneScript s = new SceneScript();
        s.add(W(25, add(L(wfx, wfz, 34, 6, 18), ox, oy, oz), add(L(wfx, wfz, 24, 3, 12), ox, oy, oz), o, o, 1.45F, 1.3F, 8F, 0F, 0.5F).fade(1F, 0F));
        s.add(W(14, add(L(wfx, wfz, 10, 12, 30), ox, oy, oz), add(L(wfx, wfz, 34, 8, 22), ox, oy, oz), o, add(L(wfx, wfz, 6, -4, 0), ox, oy, oz), 1.4F, 1.5F, -10F, 4F, 0.4F));
        s.add(W(16, add(L(wfx, wfz, 40, 3, -24), ox, oy, oz), add(L(wfx, wfz, 46, 9, -30), ox, oy, oz), add(L(wfx, wfz, 12, -6, 0), ox, oy, oz), add(L(wfx, wfz, 30, -14, 0), ox, oy, oz), 1.5F, 1.35F, 7F, -5F, 0.35F));
        s.add(A(18, v(lx + sx * 22, ly + 1, lz + sz * 22), v(lx + sx * 14, ly + 2, lz + sz * 14), v(lx, ly + 30, lz), v(lx, ly + 18, lz), 1.5F, 1.4F, 10F, 4F, 0.3F));
        s.add(A(18, v(lx - dx * 6, ly + 40, lz - dz * 6), v(lx - dx * 3, ly + 20, lz - dz * 3), v(lx, ly, lz), v(lx, ly, lz), 1.4F, 1.6F, -14F, -6F, 0.3F));
        s.add(A(19, v(lx + dx * 16, ly + 1, lz + dz * 16), v(lx + dx * 10, ly + 2, lz + dz * 10), v(lx, ly + 2, lz), v(lx, ly + 1, lz), 1.55F, 1.4F, 6F, 0F, 0.5F).flash(0.6F, 0F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Interior tour. */
    public static SceneScript interior(double px, double py, double pz, double[][] valves, double cx, double cy, double cz) {
        SceneScript s = new SceneScript();
        double ex = px, ey = py + 1.0, ez = pz;
        double[] cur = { px + 6, ey, pz };
        s.add(new Shot(12).cam(ex, ey, ez, ex, ey, ez).look(cur[0], cur[1], cur[2], cur[0], cur[1], cur[2]).fade(1F, 0F).fov(1.4F, 1.3F));
        double mdx = cx - px, mdz = cz - pz, ml = Math.max(1.0E-3, Math.hypot(mdx, mdz)); mdx /= ml; mdz /= ml;      // sideways moves go towards the middle of the chamber (never into the wall)
        for (double[] vv : valves) {
            double vx = vv[0] - ex, vy = vv[1] - ey, vz = vv[2] - ez, vl = Math.max(1.0E-3, Math.sqrt(vx * vx + vy * vy + vz * vz));
            if (vl < 6.0) {                                                                                                  // the valve is practically on the camera: hold, looking at it from a point 8 blocks along the same line
                double[] gq = v(ex + vx / vl * 8, ey + vy / vl * 8, ez + vz / vl * 8);
                s.add(A(30, v(ex, ey, ez), v(ex, ey, ez), cur, gq, 1.5F, 1.4F, 4F, 0F, 0.1F)); s.add(A(36, v(ex, ey, ez), v(ex, ey, ez), gq, gq, 1.4F, 1.1F, 0F, -4F, 0.12F).flash(0.3F, 0F)); cur = gq; continue;
            }
            double ux = vx / vl, uz = vz / vl, sdx = -uz, sdz = ux; if (sdx * mdx + sdz * mdz < 0) { sdx = -sdx; sdz = -sdz; }
            double k = Math.min(1.0, vl / 22.0);                                                                             // a valve right next to the player: the camera moves less so the look never whips
            double qx = ex + (ux * 3 + sdx * 5) * k, qy = ey + 0.5, qz = ez + (uz * 3 + sdz * 5) * k, tx = ex + (ux * 4.5 + sdx * 2.5) * k, tz = ez + (uz * 4.5 + sdz * 2.5) * k;
            pan(s, ex, ey, ez, cur, v(vv[0], vv[1], vv[2]), 30, 0.12F, true);                                                         // a whip pan (spherical: it never sweeps through the camera)
            s.add(A(24, v(ex, ey, ez), v(tx, ey + 0.6, tz), v(vv[0], vv[1], vv[2]), v(vv[0], vv[1], vv[2]), 1.5F, 1.1F, 9F, -4F, 0.06F).shake(0.05F, 0.16F));     // push-in on the valve
            s.add(new Shot(12).cam(tx, ey + 0.6, tz, tx, ey + 0.6, tz).look(vv[0], vv[1], vv[2], vv[0], vv[1], vv[2]).fov(1.1F, 0.9F).flash(0.4F, 0F).shake(0.16F).roll(-4F, -4F));
            ex = px; ey = py + 1.0; ez = pz; cur = v(vv[0], vv[1], vv[2]);
        }
        double gx = cx - px, gy = cy + 3 - (py + 1.0), gz = cz - pz, gl = Math.max(1.0E-3, Math.sqrt(gx * gx + gy * gy + gz * gz)), gk = Math.max(8.0, gl) / gl;       // the look point is always at least 8 blocks away (a core right next to the camera never makes it spin)
        double[] gp = v(px + gx * gk, py + 1.0 + gy * gk, pz + gz * gk);
        pan(s, px, py + 1.0, pz, cur, gp, 20, 0.12F, true);
        s.add(A(20, v(px, py + 1.0, pz), v(px - mdx * 2, py + 2.0, pz - mdz * 2), gp, add(gp, 0, 1, 0), 1.55F, 1.4F, -6F, 0F, 0.2F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** One valve breaking (64). */
    public static SceneScript valve(double px, double py, double pz, double vx, double vy, double vz) {
        double dx = vx - px, dz = vz - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        s.add(A(12, v(vx - dx * 7, vy + 0.5, vz - dz * 7), v(vx - dx * 5, vy + 0.8, vz - dz * 5), v(vx, vy, vz), v(vx, vy, vz), 1.1F, 0.8F, 8F, -4F, 0.7F).shake(0.7F, 0.5F).flash(0.9F, 0F));
        s.add(A(16, v(px - dx * 4 - dz * 4, py + 0.7, pz - dz * 4 + dx * 4), v(px - dx * 6 + dz * 2, py + 2.4, pz - dz * 6 - dx * 2), v(vx, vy, vz), v(vx, vy, vz), 1.5F, 1.4F, -11F, 4F, 0.5F));
        s.add(new Shot(36).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Third valve (120): the core appears. */
    public static SceneScript coreExposed(double px, double py, double pz, double cx, double cy, double cz) {
        double dx = px - cx, dz = pz - cz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        SceneScript s = new SceneScript();
        double[] sh = shoulder(px, py, pz, cx, cz);
        s.add(A(14, v(sh[0], sh[1], sh[2]), v(cx + dx * 26, cy + 8, cz + dz * 26), v(sh[3], sh[4], sh[5]), v(cx, cy, cz), 1.4F, 1.5F, 6F, -5F, 0.25F));
        s.add(A(16, v(cx + dx * 20 + sx * 6, cy - 1, cz + dz * 20 + sz * 6), v(cx + dx * 15 + sx * 5, cy - 1, cz + dz * 15 + sz * 5), v(cx, cy + 3, cz), v(cx, cy + 3, cz), 1.5F, 1.2F, 6F, -3F, 0.45F).flash(0.6F, 0F));
        s.add(A(10, v(cx + sx * 11, cy + 1, cz + sz * 11), v(cx + dx * 9 + sx * 9, cy + 2, cz + dz * 9 + sz * 9), v(cx, cy + 2, cz), v(cx, cy + 2, cz), 1.55F, 1.6F, 10F, 3F, 0.4F));
        s.add(A(10, v(cx - dx * 12, cy + 9, cz - dz * 12), v(cx - dx * 9 + sx * 4, cy + 8, cz - dz * 9 + sz * 4), v(cx, cy, cz), v(cx, cy, cz), 1.45F, 1.5F, -14F, -8F, 0.35F));
        s.add(A(10, v(cx - sx * 10, cy - 0.5, cz - sz * 10), v(cx - sx * 8 + dx * 6, cy, cz - sz * 8 + dz * 6), v(cx, cy + 2, cz), v(cx, cy + 3, cz), 1.6F, 1.5F, 8F, -2F, 0.45F));
        s.add(A(20, v(cx + dx * 15, cy + 5, cz + dz * 15), v(cx + dx * 8, cy + 2.5, cz + dz * 8), v(cx, cy, cz), v(cx, cy, cz), 1.4F, 0.95F, -6F, 4F, 0.5F).shake(0.45F, 0.7F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Stomach cut (120): fits EXIT_LEN. The camera stays inside the chamber. */
    public static SceneScript coreDown(double px, double py, double pz, double cx, double cy, double cz) {
        double dx = px - cx, dz = pz - cz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        double[] sh = shoulder(px, py, pz, cx, cz);
        SceneScript s = new SceneScript();
        s.add(A(25, v(sh[0], sh[1], sh[2]), v(cx + dx * 12 + sx * 4, cy + 3, cz + dz * 12 + sz * 4), v(sh[3], sh[4], sh[5]), v(cx, cy, cz), 1.4F, 1.2F, 4F, -6F, 0.2F).flash(0.8F, 0F));
        s.add(A(20, v(cx + dx * 12 + sx * 4, cy + 3, cz + dz * 12 + sz * 4), v(cx + dx * 6 + sx * 2, cy + 1.5, cz + dz * 6 + sz * 2), v(cx, cy, cz), v(cx, cy, cz), 1.3F, 0.85F, -6F, 5F, 0.45F));
        s.add(A(25, v(cx - dx * 11 - sx * 5, cy + 2, cz - dz * 11 - sz * 5), v(cx - dx * 8 - sx * 7, cy + 5, cz - dz * 8 - sz * 7), v(cx, cy + 1, cz), v(cx, cy + 1, cz), 1.55F, 1.4F, 12F, -10F, 0.9F));
        s.add(A(20, v(cx + sx * 14, cy + 9, cz + sz * 14), v(cx + sx * 12, cy + 11, cz + sz * 12), v(cx, cy, cz), v(cx, cy, cz), 1.5F, 1.65F, -6F, 7F, 0.8F).shake(0.8F, 0.6F).fade(0F, 0.3F));
        s.add(A(30, v(cx + dx * 16, cy + 6, cz + dz * 16), v(cx + dx * 22, cy + 8, cz + dz * 22), v(cx, cy, cz), v(cx, cy, cz), 1.4F, 1.6F, 4F, -4F, 0.6F).fade(0.3F, 1F));
        return s;
    }

    /** Tree arrival (180; fade in from black). */
    public static SceneScript treeIntro(double tx, double ty, double tz, double topY, double wx, double wy, double wz, double px, double py, double pz) {
        double mx = (tx + wx) / 2, mz = (tz + wz) / 2, dx = wx - tx, dz = wz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, midY = (ty + topY) / 2;
        SceneScript s = new SceneScript();
        s.add(A(15, v(mx + sx * 130, ty + 3, mz + sz * 130), v(mx + sx * 115, ty + 6, mz + sz * 115), v(mx, midY, mz), v(mx, midY + 10, mz), 1.45F, 1.4F, 8F, 3F, 0.06F).fade(1F, 0.2F));                     // far, low: the tree and the whale on one skyline
        s.add(A(15, v(tx + sx * 60, ty + 2, tz + sz * 60), v(tx + sx * 54, ty + 40, tz + sz * 54), v(tx, ty + 20, tz), v(tx, topY - 40, tz), 1.5F, 1.6F, -10F, 6F, 0.1F).fade(0.2F, 0F));           // crane up the trunk
        s.add(A(15, v(wx - dx * 60 + sx * 50, wy + 4, wz - dz * 60 + sz * 50), v(wx - dx * 40 + sx * 44, wy + 8, wz - dz * 40 + sz * 44), v(wx, wy + 8, wz), v(wx, wy + 8, wz), 1.45F, 1.3F, 12F, 6F, 0.12F));  // the whale circling
        s.add(A(25, v(tx + sx * 50, ty + 2, tz + sz * 50), v(tx + sx * 30, ty + 3, tz + sz * 30), v(tx, midY, tz), v(tx, topY - 20, tz), 1.5F, 1.25F, -9F, 0F, 0.1F));
        s.add(A(35, v(tx + sx * 16, ty + 5, tz + sz * 16), v(tx + sx * 13, ty + 16, tz + sz * 13), v(tx, ty + 3, tz), v(tx, ty + 14, tz), 1.45F, 1.2F, 7F, -3F, 0.07F));
        s.add(A(35, v(tx - sx * 22, ty + 1.5, tz - sz * 22), v(tx - sx * 18, ty + 3, tz - sz * 18), v(tx, ty + 2, tz), v(tx, ty + 2, tz), 1.5F, 1.1F, -8F, 2F, 0.08F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Wedge placement (116). */
    public static SceneScript wedge(double tx, double ty, double tz, double px, double py, double pz, double wx, double wy, double wz) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        double[] sh = shoulder(px, py, pz, tx, tz);
        s.add(A(14, v(tx + dx * 4 - dz * 2, ty + 1.2, tz + dz * 4 + dx * 2), v(tx + dx * 3 - dz * 2, ty + 1.3, tz + dz * 3 + dx * 2), v(tx, ty + 1, tz), v(tx, ty + 1, tz), 1.2F, 0.8F, 9F, 0F, 0.25F).flash(0.7F, 0F));
        s.add(A(22, v(sh[0], sh[1], sh[2]), v(tx + dx * 7, ty + 2.5, tz + dz * 7), v(sh[3], sh[4], sh[5]), v(tx, ty + 1.5, tz), 1.45F, 1.3F, -7F, 4F, 0.15F));
        s.add(A(22, v(tx + dx * 9, ty + 2.5, tz + dz * 9), v(tx + dx * 9, ty + 2.5, tz + dz * 9), v(tx, ty + 1.5, tz), v(tx, ty + 16, tz), 1.5F, 1.6F, 5F, -8F, 0.3F));                           // whip up the trunk
        s.add(A(18, v((tx + wx) / 2 + dx * 30 - dz * 20, (ty + wy) / 2 + 6, (tz + wz) / 2 + dz * 30 + dx * 20), v((tx + wx) / 2 + dx * 24 - dz * 16, (ty + wy) / 2 + 12, (tz + wz) / 2 + dz * 24 + dx * 16), v(wx, wy + 8, wz), v(wx, wy + 8, wz), 1.45F, 1.3F, 10F, 4F, 0.25F));   // CUT: the whale reacts
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** One QTE round reaction (36). */
    public static SceneScript qteRound(double tx, double ty, double tz, double px, double py, double pz, float intensity) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        double[] sh = shoulder(px, py, pz, tx, tz);
        if (intensity > 0.5F) s.add(A(12, v(tx + dx * 11, ty + 1.0, tz + dz * 11), v(tx + dx * 8.5, ty + 1.6, tz + dz * 8.5), v(tx, ty + 14, tz), v(tx, ty + 26, tz), 1.5F, 1.6F, 8F, -4F, 0.4F + 0.4F * intensity).flash(0.7F, 0F));
        else s.add(A(12, v(sh[0], sh[1], sh[2]), v(tx + dx * 18, ty + 8, tz + dz * 18), v(sh[3], sh[4], sh[5]), v(tx, ty + 10, tz), 1.4F, 1.5F, -6F, 3F, 0.15F + 0.35F * intensity).flash(0.5F, 0F));
        s.add(new Shot(24).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** End of the QTE (90): silence; the camera pulls back from the whole tree. */
    public static SceneScript qtePullback(double tx, double ty, double tz, double topY, double px, double py, double pz) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, midY = (ty + topY) / 2;
        double[] sh = shoulder(px, py, pz, tx, tz);
        SceneScript s = new SceneScript();
        s.add(A(30, v(sh[0], sh[1], sh[2]), v(tx + dx * 60, ty + 20, tz + dz * 60), v(sh[3], sh[4], sh[5]), v(tx, ty + 30, tz), 1.35F, 1.5F, 5F, -3F, 0.1F));
        s.add(A(13, v(tx + dx * 120 + sx * 20, ty + 6, tz + dz * 120 + sz * 20), v(tx + dx * 110 + sx * 26, ty + 12, tz + dz * 110 + sz * 26), v(tx, midY, tz), v(tx, midY, tz), 1.5F, 1.45F, 10F, 5F, 0.04F));
        s.add(A(13, v(tx + sx * 130, midY + 60, tz + sz * 130), v(tx + sx * 120, midY + 90, tz + sz * 120), v(tx, midY, tz), v(tx, midY - 20, tz), 1.45F, 1.6F, -12F, -6F, 0.04F));
        s.add(A(14, v(tx - dx * 110, ty + 2, tz - dz * 110), v(tx - dx * 100 + sx * 20, ty + 6, tz - dz * 100 + sz * 20), v(tx, midY, tz), v(tx, midY + 20, tz), 1.55F, 1.5F, 8F, 3F, 0.04F));
        s.add(A(20, v(tx + dx * 140, midY + 20, tz + dz * 140), v(tx + dx * 160, midY + 30, tz + dz * 160), v(tx, midY + 10, tz), v(tx, midY + 10, tz), 1.3F, 1.5F, 0F, -4F, 0.03F));
        return s;
    }

    /** Tree fall (760). Anchors: the first three beats (140 ticks) happen before anything falls; the collapse starts at tick 140. */
    public static SceneScript treeFall(double tx, double ty, double tz, double topY, double wx, double wy, double wz, double px, double py, double pz) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, mx = (tx + wx) / 2, mz = (tz + wz) / 2, midY = (ty + topY) / 2;
        double wdx = wx - tx, wdz = wz - tz, wl = Math.max(1.0E-3, Math.hypot(wdx, wdz)); wdx /= wl; wdz /= wl;
        SceneScript s = new SceneScript();
        s.add(A(50, v(tx + dx * 8 + sx * 2.5, ty + 1.2, tz + dz * 8 + sz * 2.5), v(tx + dx * 6 + sx * 3, ty + 1.8, tz + dz * 6 + sz * 3), v(tx, ty + 3, tz), v(tx, ty + 4, tz), 1.4F, 1.0F, 6F, -3F, 0.3F));             // 1 macro on the cut
        s.add(A(40, v(tx + dx * 14 + sx * 6, ty + 8, tz + dz * 14 + sz * 6), v(tx + dx * 7 + sx * 3, ty + 4, tz + dz * 7 + sz * 3), v(tx, ty + 10, tz), v(tx, ty + 5, tz), 1.2F, 0.8F, -5F, 4F, 0.3F).shake(0.3F, 0.8F));     // 2 resonance
        s.add(A(50, v(tx + dx * 30 + sx * 14, ty + 0.8, tz + dz * 30 + sz * 14), v(tx + sx * 36, ty + 1.2, tz + sz * 36), v(tx, ty + 8, tz), v(tx, ty + 10, tz), 1.5F, 1.45F, 9F, -7F, 0.45F));                       // 3 low sweep around the roots
        s.add(A(40, v(tx + dx * 40 + sx * 30, ty + 3, tz + dz * 40 + sz * 30), v(tx + dx * 50 + sx * 40, midY + 40, tz + dz * 50 + sz * 40), v(tx, ty + 6, tz), v(tx, topY - 15, tz), 1.45F, 1.6F, -7F, 6F, 0.25F));     // 4a crane up
        s.add(A(40, v(tx - dx * 30 + sx * 10, ty + 4, tz - dz * 30 + sz * 10), v(tx - dx * 26 + sx * 8, ty + 10, tz - dz * 26 + sz * 8), v(tx, ty + 14, tz), v(tx, midY, tz), 1.4F, 1.2F, -5F, 3F, 0.45F).shake(0.4F, 0.6F));  // 4b from behind: it leans
        s.add(A(35, v(tx + sx * 125, midY + 20, tz + sz * 125), v(tx + sx * 118, midY + 30, tz + sz * 118), v(tx, topY - 25, tz), v(tx + wdx * 10, topY - 30, tz + wdz * 10), 1.3F, 1.4F, 8F, 3F, 0.12F));          // 5a crown
        s.add(A(35, v(tx - dx * 60 + sx * 70, ty + 2, tz - dz * 60 + sz * 70), v(tx - dx * 40 + sx * 60, ty + 4, tz - dz * 40 + sz * 60), v(tx, topY - 30, tz), v(tx + wdx * 30, topY - 60, tz + wdz * 30), 1.55F, 1.45F, -11F, -4F, 0.15F)); // 5b from the ground
        s.add(A(30, v(mx + sx * 175, midY + 10, mz + sz * 175), v(mx + sx * 160, midY + 16, mz + sz * 160), v(mx, midY - 10, mz), v(mx + wdx * 20, midY - 20, mz + wdz * 20), 1.25F, 1.4F, 7F, 2F, 0.08F));           // 6a the whole tree falling, side
        s.add(A(30, v(mx, midY + 170, mz), v(mx + sx * 10, midY + 150, mz + sz * 10), v(mx, ty, mz), v(mx + wdx * 30, ty, mz + wdz * 30), 1.3F, 1.5F, 20F, 14F, 0.08F));                                      // 6b top-down
        s.add(A(30, v(wx + wdx * 60 + sx * 30, wy + 2, wz + wdz * 60 + sz * 30), v(wx + wdx * 50 + sx * 24, wy + 6, wz + wdz * 50 + sz * 24), v(tx, topY - 20, tz), v(mx, midY - 30, mz), 1.55F, 1.4F, -10F, -4F, 0.1F));  // 6c from the whale's side: it comes at us
        s.add(A(27, v(wx + sx * 80 - wdx * 10, wy + 10, wz + sz * 80 - wdz * 10), v(wx + sx * 74 - wdx * 10, wy + 14, wz + sz * 74 - wdz * 10), v(wx, wy, wz), v(wx, wy + 4, wz), 1.4F, 1.35F, 8F, 3F, 0.15F));          // 7a the whale beneath it
        s.add(A(27, v(wx - wdx * 70 + sx * 20, wy + 34, wz - wdz * 70 + sz * 20), v(wx - wdx * 60 + sx * 24, wy + 28, wz - wdz * 60 + sz * 24), v(wx, wy, wz), v(wx, wy, wz), 1.5F, 1.55F, -13F, -8F, 0.15F));            // 7b high behind it
        s.add(A(26, v(wx + wdx * 64 - sx * 26, wy + 3, wz + wdz * 64 - sz * 26), v(wx + wdx * 56 - sx * 22, wy + 4, wz + wdz * 56 - sz * 22), v(wx, wy + 6, wz), v(wx, wy + 8, wz), 1.55F, 1.4F, 9F, 4F, 0.2F));         // 7c low, in its path
        s.add(A(20, v(wx + sx * 70, wy + 4, wz + sz * 70), v(wx + sx * 62, wy + 6, wz + sz * 62), v(wx, wy + 8, wz), v(wx, wy + 8, wz), 0.9F, 1.3F, 7F, -3F, 0.9F).shake(0.9F, 0.7F).flash(1F, 0.2F)); // 8a impact
        s.add(A(30, v(wx + sx * 62, wy + 6, wz + sz * 62), v(wx + sx * 50, wy + 12, wz + sz * 50), v(wx, wy, wz), v(wx, wy, wz), 1.3F, 1.5F, -6F, 5F, 0.55F).shake(0.55F, 0.3F).flash(0.2F, 0F));
        s.add(A(25, v(wx + sx * 38, wy + 3, wz + sz * 38), v(wx + sx * 34, wy + 5, wz + sz * 34), v(wx, wy, wz), v(wx, wy, wz), 1.5F, 1.4F, 11F, 6F, 0.3F));
        s.add(A(25, v(wx - sx * 44, wy + 20, wz - sz * 44), v(wx - sx * 40, wy + 28, wz - sz * 40), v(wx, wy, wz), v(wx, wy - 2, wz), 1.45F, 1.55F, -9F, -4F, 0.25F));
        s.add(A(40, v(tx + 82, ty + 40, tz - 113), v(tx + 96, ty + 34, tz - 113), v(tx + 82, ty + 14, tz + 22), v(tx + 82, ty + 14, tz + 22), 1.25F, 1.4F, 6F, 2F, 0.05F));   // 10a the felled tree lying along the ground, from afar
        s.add(A(40, v(tx + 82, ty + 3, tz + 88), v(tx + 100, ty + 5, tz + 84), v(tx + 82, ty + 10, tz + 22), v(tx + 96, ty + 10, tz + 22), 1.55F, 1.45F, -8F, -3F, 0.06F));        // 10b ground level along the trunk
        double sa = Math.toDegrees(Math.atan2(dz, dx));
        for (int k = 0; k < 4; k++) {
            double a0 = sa + 90 * k, a1 = a0 + 55; double[] c0 = v(tx + Math.cos(Math.toRadians(a0)) * 50, ty + (k % 2 == 0 ? 3 : 24), tz + Math.sin(Math.toRadians(a0)) * 50), c1 = v(tx + Math.cos(Math.toRadians(a1)) * 44, ty + (k % 2 == 0 ? 5 : 20), tz + Math.sin(Math.toRadians(a1)) * 44);
            s.add(A(20, c0, c1, v(tx, ty + 6, tz), v(tx, ty + 6, tz), 1.5F, 1.4F, (k % 2 == 0 ? 9F : -9F), (k % 2 == 0 ? 2F : -2F), 0.05F));                                                           // 11 the stump: four fast passes
        }
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }
}
