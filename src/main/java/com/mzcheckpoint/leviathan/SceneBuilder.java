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

    /** Scene 1 (310 ticks). p = player's eye, yaw = where the player looks, (dx,dz) = flight direction of the whale pass. Third person on the player, sky shadow, search, whale seen assembling, title, hand-back. */
    public static SceneScript intro(double px, double py, double pz, double yaw, double dx, double dz) {
        double fx = fx(yaw), fz = fz(yaw), rx = -fz, rz = fx;                 // right-hand vector (horizontal)
        double dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;                                            // side of the flight path
        SceneScript s = new SceneScript();
        // opening: out of the black, a slow push-in on the player (third person) in three linear beats; the camera trembles more with every heartbeat (server beats at scene ticks 10/22/32/40)
        double[] ca = {px + fx * 5.5 + rx * 3.0, py + 0.7, pz + fz * 5.5 + rz * 3.0}, cb = {px + fx * 4.2 - rx * 1.5, py + 0.9, pz + fz * 4.2 - rz * 1.5};
        double[] la = {px, py - 0.15, pz}, lb = {px, py - 0.05, pz};
        float[] shk = {0.06F, 0.14F, 0.26F}, fd0 = {1F, 0.25F, 0F}, fd1 = {0.25F, 0F, 0F};
        for (int k = 0; k < 3; k++) {
            double u0 = k / 3.0, u1 = (k + 1) / 3.0;
            s.add(new Shot(20).linear().cam(lerp3(ca[0], cb[0], u0), lerp3(ca[1], cb[1], u0), lerp3(ca[2], cb[2], u0), lerp3(ca[0], cb[0], u1), lerp3(ca[1], cb[1], u1), lerp3(ca[2], cb[2], u1))
                .look(lerp3(la[0], lb[0], u0), lerp3(la[1], lb[1], u0), lerp3(la[2], lb[2], u0), lerp3(la[0], lb[0], u1), lerp3(la[1], lb[1], u1), lerp3(la[2], lb[2], u1)).shake(shk[k]).fade(fd0[k], fd1[k]).fov((float) (1.0 - 0.15 * u0), (float) (1.0 - 0.15 * u1)));
        }
        double c1x = px + fx * 4.2 - rx * 1.5, c1y = py + 0.9, c1z = pz + fz * 4.2 - rz * 1.5;                                                                              // where the reaction shot ends
        double ul = Math.max(1.0E-3, Math.hypot(px - c1x, pz - c1z)), skx = c1x + (px - c1x) / ul * 40, sky = c1y + 55, skz = c1z + (pz - c1z) / ul * 40;      // straight up the line of sight: no swing through the zenith
        pan(s, c1x, c1y, c1z, new double[] { px, py - 0.05, pz }, new double[] { skx, sky, skz }, 40, 0.26F, false);                                      // sky shadow
        s.add(new Shot(50).rel().cam(0, 0, 0, sx * 45, 12, sz * 45).cont().look(skx, sky, skz, 0, 30, 0).shake(0.08F, 0.16F).fov(1F, 0.9F));                    // searches the source, the mist starts to open
        s.add(new Shot(30).cam(px + fx * 1.7, py + 0.05, pz + fz * 1.7, px + fx * 1.25, py + 0.02, pz + fz * 1.25).look(px, py - 0.05, pz, px, py - 0.05, pz).linear().shake(0.25F, 0.5F).fov(0.6F, 0.42F).flash(0F, 0.85F));   // CUT: the player's face as the roar arrives (scene tick ~165)
        s.add(new Shot(20).rel().cam(sx * 45, 12, sz * 45, sx * 62, 14, sz * 62).look(0, 30, 0, 0, 0, 0).shake(0.3F, 0.12F).flash(0.85F, 0F).fov(0.8F, 1F));     // CUT back: the whale is in the frame
        // TRAILER CUTS (60 ticks, same total as before): tracking along the body from below at speed, the head going by, a dive from above, then the ground-level pass below
        s.add(new Shot(14).rel().linear().cam(dx * -46 + sx * 17, -12, dz * -46 + sz * 17, dx * 34 + sx * 17, -10, dz * 34 + sz * 17).look(dx * -14, 4, dz * -14, dx * 26, 6, dz * 26).shake(0.22F).fov(1.35F, 1.5F).roll(10F, -8F));
        s.add(new Shot(16).rel().linear().cam(dx * 36 + sx * 10, 5, dz * 36 + sz * 10, dx * 30 + sx * 7, 7, dz * 30 + sz * 7).look(dx * 22, 6, dz * 22, dx * 21, 7, dz * 21).shake(0.3F, 0.18F).fov(1.45F, 1.3F).roll(-14F, -6F).flash(0.5F, 0F));
        s.add(new Shot(14).rel().linear().cam(sx * 8, 34, sz * 8, dx * 14 + sx * 6, 27, dz * 14 + sz * 6).look(dx * 4, 0, dz * 4, dx * 12, 0, dz * 12).shake(0.25F).fov(1.3F, 1.45F).roll(16F, 10F));
        s.add(new Shot(16).rel().linear().cam(dx * -20 + sx * 9, -22, dz * -20 + sz * 9, dx * 20 + sx * 9, -20, dz * 20 + sz * 9).look(0, 0, 0, dx * 10, 4, dz * 10).shake(0.35F, 0.2F).fov(1.5F, 1.4F).roll(-10F, 6F));
        s.add(new Shot(30).cam(0, 0, 0, px + sx * 10, py + 1.0, pz + sz * 10).cont().look(0, 0, 0, px + dx * 12, py + 30, pz + dz * 12).shake(0.12F, 0.4F).flash(0.7F, 0F).fov(1F, 1.3F).roll(0F, -6F));                                 // ground level: the body passes overhead, rumble rising
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        s.title(TITLE, "La Calamidad de la Niebla", 200, 70);
        return s;
    }

    /** Scene 2a (110): the original stops, withdraws into the mist (rel wide) and fades; the view is handed back at the start of the silence. */
    public static SceneScript withdraw(double wx, double wy, double wz, double px, double py, double pz) {
        double dx = wx - px, dz = wz - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        double ab = Math.toDegrees(Math.atan2(-dz, -dx));                                                                                 // angle of the point behind the whale (its heading is dx,dz)
        burst(s, true, 0, 0, 0, ab, 78, 3, 50, false);                                  // it turns away: a slow arc around it
        double qx = px - wx, qy = py - wy, qz = pz - wz, ql = Math.max(1.0E-3, Math.hypot(qx, qz)), qk = Math.max(1.0, 50.0 / ql);            // the player's own point of view (at least 50 blocks from the whale: never inside it)
        s.add(new Shot(30).rel().cam(qx * qk, qy + 1.7, qz * qk, qx * qk, qy + 1.8, qz * qk).look(0, 6, 0, dx * 4, 9, dz * 4).shake(0.14F, 0.26F).fov(0.8F, 0.55F).fade(0F, 0.35F).roll(-2F, 3F));   // CUT: from the player, the whale shrinks into the mist
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Scene 3 (30% reveal, 260): follow a retiring clone, the sky, the original high up, close on the head, and the eye. rel shots use the single remaining whale. */
    public static SceneScript reveal(double cx, double cy, double cz, double cdx, double cdz, double px, double py, double pz,
                                     double wyaw, double hx, double hy, double hz, double ex, double ey, double ez) {
        double cl = Math.max(1.0E-3, Math.hypot(cdx, cdz)); cdx /= cl; cdz /= cl;
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx;
        SceneScript s = new SceneScript();
        s.add(new Shot(20).linear().cam(cx - cdx * 40 - cdz * 16, cy + 1, cz - cdz * 40 + cdx * 16, cx + cdx * 18 - cdz * 16, cy + 4, cz + cdz * 18 + cdx * 16).look(cx - cdx * 6, cy, cz - cdz * 6, cx + cdx * 22, cy + 2, cz + cdz * 22).shake(0.2F).fov(1.45F, 1.55F).roll(9F, -5F));     // tracking at the clone's speed, low
        s.add(new Shot(20).linear().cam(cx + cdx * 56 + cdz * 12, cy + 3, cz + cdz * 56 - cdx * 12, cx + cdx * 40 + cdz * 9, cy + 6, cz + cdz * 40 - cdx * 9).look(cx + cdx * 20, cy, cz + cdz * 20, cx + cdx * 10, cy + 1, cz + cdz * 10).shake(0.25F).fov(1.5F, 1.35F).roll(-12F, -4F));   // CUT: head-on, it comes at the lens
        s.add(new Shot(20).linear().cam(cx - cdz * 10, cy + 42, cz + cdx * 10, cx + cdx * 20 - cdz * 8, cy + 36, cz + cdz * 20 + cdx * 8).look(cx + cdx * 4, cy, cz + cdz * 4, cx + cdx * 16, cy, cz + cdz * 16).shake(0.15F).fov(1.3F, 1.45F).roll(16F, 8F));       // CUT: from above, it withdraws into the mist
        s.add(new Shot(40).cam(0, 0, 0, px - wfx * 2, py - 0.3, pz - wfz * 2).cont().look(cx + cdx * 40, cy + 2, cz + cdz * 40, px, py + 90, pz).shake(0.12F));              // to the sky
        double ar = Math.toDegrees(Math.atan2(wrz, wrx));                                                                                  // angle of the whale's right side
        burst(s, true, 0, 0, 0, ar, 84, 4, 55, false);                                     // the original above the fog: a long arc around the whole body
        s.add(new Shot(35).rel().cam(hx + wfx * 46 + wrx * 30, hy + 2, hz + wfz * 46 + wrz * 30, hx + wfx * 36 + wrx * 22, hy + 4, hz + wfz * 36 + wrz * 22).look(0, 0, 0, hx, hy, hz).linear().shake(0.07F, 0.12F).fov(1F, 0.75F));       // closing on the head
        s.add(new Shot(30).rel().cam(hx + wfx * 34 - wrx * 28, hy + 6, hz + wfz * 34 - wrz * 28, hx + wfx * 30 - wrx * 24, hy + 7, hz + wfz * 30 - wrz * 24).look(hx, hy, hz, hx, hy, hz).linear().shake(0.1F, 0.18F).fov(0.7F, 0.62F).roll(-3F, 2F));   // CUT: the other side of the head
        s.add(new Shot(24).rel().cam(ex + wfx * 14 + wrx * 10, ey + 3, ez + wfz * 14 + wrz * 10, ex + wfx * 10 + wrx * 8, ey + 2, ez + wfz * 10 + wrz * 8).look(ex, ey, ez, ex, ey, ez).linear().shake(0.04F, 0.08F).fov(0.6F, 0.42F));          // CUT: the eye in macro
        s.add(new Shot(16).rel().cam(ex + wfx * 10 + wrx * 8, ey + 2, ez + wfz * 10 + wrz * 8, ex + wfx * 44 + wrx * 30, ey + 12, ez + wfz * 44 + wrz * 30).look(ex, ey, ez, hx, hy, hz).shake(0.12F).fov(0.5F, 1.0F));                       // it pulls back: the whale knows it is being watched
        return s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
    }

    /** Eye strike (variant 0 = ranged, 1 = melee, 2 = assisted at the timeout; 100 ticks): impact at the eye, violent reaction, hand-back. e = eye (world), rel to the whale. */
    public static SceneScript eyeHit(int variant, double wx, double wy, double wz, double ex, double ey, double ez, double wyaw, double px, double py, double pz) {
        // 1) over the attacker's shoulder: the shot (trail of particles) travels to the eye; 2) push-in on the eye at the moment of impact; 3) reaction + wound; 4) hand-back. Shots 1-2 are absolute: the whale hovers still until tick 40 (WhaleFinale.steer).
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx;
        double ox = ex - wx, oy = ey - wy, oz = ez - wz;
        double dx = ex - px, dz = ez - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, d = variant == 1 ? 9 : 16;
        int dB = (int) Math.max(40, Math.min(90, Math.hypot(ex - px, ez - pz) / 1.9));        // the push-in covers the distance at <= ~2.9 blocks/tick (smoothstep peak)
        SceneScript s = new SceneScript();
        s.add(new Shot(30).cam(px - dx * 3 + sx * 1.6, py + 1.0, pz - dz * 3 + sz * 1.6, px - dx * 4 + sx * 2.4, py + 1.4, pz - dz * 4 + sz * 2.4).look(ex, ey, ez, ex, ey, ez).shake(0.1F));            // attacker in the foreground, eye in the distance
        s.add(new Shot(dB).cam(0, 0, 0, ex - dx * 14 + sx * 8, ey + 2.0, ez - dz * 14 + sz * 8).cont().look(0, 0, 0, ex, ey, ez).shake(0.1F, 0.4F).fov(1F, 0.7F));                                                // impact close-up
        s.add(new Shot(18).rel().cam(0, 0, 0, ex - dx * 17 + sx * 13 - wx, ey + 4.0 - wy, ez - dz * 17 + sz * 13 - wz).cont().look(ox, oy, oz, ox, oy - 2, oz).shake(variant == 1 ? 0.7F : 0.5F).flash(0.85F, 0F).fov(0.8F, 0.65F).roll(8F, 0F));   // reaction, the wound (the camera only drifts on its own side: it never crosses the head)
        s.add(new Shot(16).rel().cam(ex - dx * 17 + sx * 13 - wx, ey + 4.0 - wy, ez - dz * 17 + sz * 13 - wz, ex - dx * 34 + sx * 26 - wx, ey + 10.0 - wy, ez - dz * 34 + sz * 26 - wz).look(ox, oy - 2, oz, ox, oy - 2, oz).shake(0.45F, 0.25F).fov(0.65F, 1.1F).roll(0F, -4F));   // it recoils: the camera lifts and pulls back
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Wounded transformation (150): the whale pulls away, the wounded eye, writhing, full body. */
    public static SceneScript wounded(double wyaw, double ex, double ey, double ez, double wx, double wy, double wz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx, ox = ex - wx, oy = ey - wy, oz = ez - wz;
        SceneScript s = new SceneScript();
        s.add(new Shot(20).rel().cam(ox + wfx * 20 + wrx * 12, oy + 4, oz + wfz * 20 + wrz * 12, ox + wfx * 16 + wrx * 10, oy + 3, oz + wfz * 16 + wrz * 10).look(ox, oy, oz, ox, oy, oz).linear().shake(0.4F).flash(0.55F, 0F).roll(10F, 0F).fov(0.7F, 0.55F));      // the wound, in close-up
        s.add(new Shot(16).rel().cam(ox + wfx * 26 - wrx * 20, oy + 6, oz + wfz * 26 - wrz * 20, ox + wfx * 22 - wrx * 17, oy + 5, oz + wfz * 22 - wrz * 17).look(ox, oy, oz, ox, oy, oz).linear().shake(0.5F, 0.35F).fov(0.75F, 0.65F).roll(-6F, 0F));   // CUT: the head whips to the other side
        s.add(new Shot(14).rel().cam(ox + wfx * 24 + wrx * 30, oy - 2, oz + wfz * 24 + wrz * 30, ox + wfx * 30 + wrx * 40, oy + 8, oz + wfz * 30 + wrz * 40).look(ox, oy + 2, oz, ox, oy + 2, oz).shake(0.3F).fov(0.9F, 1.15F));       // CUT: it rears up
        double ar = Math.toDegrees(Math.atan2(wrz, wrx));
        burst(s, true, 0, 0, 0, ar, 96, 2, 60, false);                                  // writhing, seen from all around
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Interior transition (120): the whale approaches, opens its mouth, the camera goes in and fades to black. Mouth point m = in front of the head (world). */
    public static SceneScript swallow(double wyaw, double wx, double wy, double wz, double mx, double my, double mz) {
        // Sequence (190): 1) the whale descends on the player, 2) mouth open, the player in front of it, 3) it takes the player, 4) the camera goes into the mouth while the screen goes black, 5) black hold (interior sounds are played by the server). The black fully covers the camera before it crosses the head, so the inside is never revealed.
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx, ox = mx - wx, oy = my - wy, oz = mz - wz;
        SceneScript s = new SceneScript();
        s.add(new Shot(20).rel().cam(ox + wfx * 14 + wrx * 34, oy - 1, oz + wfz * 14 + wrz * 34, ox + wfx * 10 + wrx * 30, oy - 1, oz + wfz * 10 + wrz * 30).look(ox + wfx * 10, oy + 8, oz + wfz * 10, ox + wfx * 6, oy + 5, oz + wfz * 6).linear().shake(0.18F, 0.3F).fov(1F, 0.8F).roll(4F, 0F));   // low, from the side: the shadow comes down
        s.add(new Shot(25).rel().cam(ox + wfx * 36 + wrx * 6, oy + 7, oz + wfz * 36 + wrz * 6, ox + wfx * 28 + wrx * 6, oy + 4, oz + wfz * 28 + wrz * 6).look(ox, oy + 1, oz, ox, oy, oz).shake(0.25F).fov(0.9F, 0.7F));      // CUT: ahead of the player, the whale comes down
        s.add(new Shot(20).rel().cam(ox - wfx * 5, oy + 1.7, oz - wfz * 5, ox - wfx * 4, oy + 1.7, oz - wfz * 4).look(ox + wfx * 14, oy + 7, oz + wfz * 14, ox + wfx * 12, oy + 4, oz + wfz * 12).linear().shake(0.35F, 0.5F).fov(0.8F, 1.25F).roll(-3F, 5F));   // CUT: the player's own view, the maw opening above
        s.add(new Shot(20).rel().cam(0, 0, 0, ox + wfx * 20 + wrx * 7, oy + 2, oz + wfz * 20 + wrz * 7).cont().look(ox, oy + 1, oz, ox + wfx * 10, oy, oz + wfz * 10).shake(0.3F).fov(1.2F, 1F));                         // CUT: open mouth, the player in front
        s.add(new Shot(35).rel().cam(0, 0, 0, ox + wfx * 10 + wrx * 3, oy + 1.5, oz + wfz * 10 + wrz * 3).cont().look(0, 0, 0, ox + wfx * 5, oy, oz + wfz * 5).fade(0F, 0.15F).shake(0.3F));                 // it takes the player
        s.add(new Shot(40).rel().cam(0, 0, 0, ox + wfx * 3, oy + 0.5, oz + wfz * 3).cont().look(0, 0, 0, ox - wfx * 12, oy, oz - wfz * 12).fade(0.15F, 1F).shake(0.2F, 0.6F).fov(1F, 1.35F));                                    // into the mouth, progressive black
        s.add(new Shot(30).rel().cam(ox + wfx * 3, oy + 0.5, oz + wfz * 3, ox + wfx * 3, oy + 0.5, oz + wfz * 3).look(ox - wfx * 12, oy, oz - wfz * 12, ox - wfx * 12, oy, oz - wfz * 12).fade(1F, 1F));       // black hold (camera stays OUTSIDE the head: never crosses the model)
        return s;
    }

    /** Expulsion (150): fade in from black on the open mouth, the player is thrown out, the camera cuts to the landing zone and watches the fall, hand-back. m = mouth (world), l = landing (world). */
    public static SceneScript expulsion(double wyaw, double wx, double wy, double wz, double mx, double my, double mz, double lx, double ly, double lz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx, ox = mx - wx, oy = my - wy, oz = mz - wz;
        double dx = lx - mx, dz = lz - mz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        SceneScript s = new SceneScript();
        s.add(new Shot(25).rel().cam(ox + wfx * 22 + wrx * 12, oy + 3, oz + wfz * 22 + wrz * 12, ox + wfx * 20 + wrx * 11, oy + 3, oz + wfz * 20 + wrz * 11).look(ox, oy, oz, ox, oy, oz).fade(1F, 0F).shake(0.5F));
        s.add(new Shot(14).rel().cam(0, 0, 0, ox + wfx * 34 + wrx * 22, oy + 8, oz + wfz * 34 + wrz * 22).cont().look(ox, oy, oz, ox + wfx * 6, oy - 4, oz + wfz * 6).shake(0.3F, 0.45F).fov(1F, 0.8F));
        s.add(new Shot(16).rel().cam(ox + wfx * 40 - wrx * 24, oy + 3, oz + wfz * 40 - wrz * 24, ox + wfx * 46 - wrx * 30, oy + 9, oz + wfz * 46 - wrz * 30).look(ox + wfx * 12, oy - 6, oz + wfz * 12, ox + wfx * 30, oy - 14, oz + wfz * 30).linear().shake(0.35F).fov(0.8F, 1.15F).roll(5F, -3F));   // CUT: the throw, seen from the side
        s.add(new Shot(18).linear().cam(lx + sx * 22, ly + 1, lz + sz * 22, lx + sx * 14, ly + 2, lz + sz * 14).look(lx, ly + 30, lz, lx, ly + 18, lz).shake(0.3F).fov(1.5F, 1.4F).roll(10F, 4F));     // ground level, the body falls from the sky
        s.add(new Shot(18).linear().cam(lx - dx * 6, ly + 40, lz - dz * 6, lx - dx * 3, ly + 20, lz - dz * 3).look(lx, ly, lz, lx, ly, lz).shake(0.3F, 0.5F).fov(1.4F, 1.6F).roll(-14F, -6F));        // CUT: straight down on the landing point
        s.add(new Shot(19).linear().cam(lx + dx * 16, ly + 1, lz + dz * 16, lx + dx * 10, ly + 2, lz + dz * 10).look(lx, ly + 2, lz, lx, ly + 1, lz).shake(0.5F, 0.2F).flash(0.6F, 0F).fov(1.55F, 1.4F).roll(6F, 0F));  // CUT: the impact, low
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Interior tour (fade in from black; chamber points are world coordinates): valves in turn, the core hidden, hand-back. */
    public static SceneScript interior(double px, double py, double pz, double[][] valves, double cx, double cy, double cz) {
        SceneScript s = new SceneScript();
        double ex = px, ey = py + 1.0, ez = pz;                                  // fixed camera at the player's head height, a little above
        double yaw = SceneScript.yawTo(valves[0][0] - px, valves[0][2] - pz);
        double[] start = { px - Math.sin(Math.toRadians(yaw + 70)) * 8, ey, pz + Math.cos(Math.toRadians(yaw + 70)) * 8 };
        s.add(new Shot(12).cam(ex, ey, ez, ex, ey, ez).look(start[0], start[1], start[2], start[0], start[1], start[2]).fade(1F, 0F));         // opens from black
        double[] cur = start;
        for (double[] v : valves) {
            pan(s, ex, ey, ez, cur, new double[] { v[0], v[1], v[2] }, 30, 0.05F, false);
            double vx = v[0] - ex, vy = v[1] - ey, vz = v[2] - ez, vl = Math.max(1.0E-3, Math.sqrt(vx * vx + vy * vy + vz * vz)), pu = Math.min(4.0, vl * 0.25);   // push-in: at most 4 blocks towards the valve (stays inside the chamber)
            double qx = ex + vx / vl * pu, qy = ey + vy / vl * pu * 0.4, qz = ez + vz / vl * pu;
            s.add(new Shot(24).linear().cam(ex, ey, ez, qx, qy, qz).look(v[0], v[1], v[2], v[0], v[1], v[2]).fov(1F, 0.62F).shake(0.05F, 0.14F).roll(0F, 3F));                  // CUT: slow push-in on the valve
            s.add(new Shot(14).cam(qx, qy, qz, qx, qy, qz).look(v[0], v[1], v[2], v[0], v[1], v[2]).fov(0.62F, 0.55F).flash(0.35F, 0F).shake(0.14F));                              // it pulses
            cur = new double[] { v[0], v[1], v[2] };
        }
        pan(s, ex, ey, ez, cur, new double[] { cx, cy + 3, cz }, 40, 0.08F, false);                                                           // the core stays hidden: a glance
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** One valve breaking (45): over-the-shoulder look at the valve, strong shake, hand-back. */
    public static SceneScript valve(double px, double py, double pz, double vx, double vy, double vz) {
        double[] sh = shoulder(px, py, pz, vx, vz);
        double dx = vx - px, dz = vz - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        s.add(new Shot(12).linear().cam(vx - dx * 7, vy + 0.5, vz - dz * 7, vx - dx * 5, vy + 0.8, vz - dz * 5).look(vx, vy, vz, vx, vy, vz).shake(0.7F, 0.5F).flash(0.9F, 0F).fov(0.6F, 0.45F));      // CUT: the valve bursts, in macro
        s.add(new Shot(16).cam(sh[0], sh[1], sh[2], px - dx * 5 - dz * 3, py + 2.2, pz - dz * 5 + dx * 3).look(px + (vx - px) * 0.5, py + 1, pz + (vz - pz) * 0.5, vx, vy, vz).shake(0.5F).fov(0.8F, 1.1F).roll(5F, 0F));
        s.add(new Shot(36).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Third valve (110): centre of the chamber, core exposed, internal roar. */
    public static SceneScript coreExposed(double px, double py, double pz, double cx, double cy, double cz) {
        double dx = px - cx, dz = pz - cz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double[] sh = shoulder(px, py, pz, cx, cz);
        SceneScript s = new SceneScript();
        double ang = Math.toDegrees(Math.atan2(dz, dx));
        s.add(new Shot(14).cam(sh[0], sh[1], sh[2], cx + dx * 26, cy + 8, cz + dz * 26).look(sh[3], sh[4], sh[5], cx, cy, cz).shake(0.25F).fov(1F, 0.85F));
        s.add(new Shot(16).linear().cam(cx + dx * 20 + dz * 6, cy - 1, cz + dz * 20 - dx * 6, cx + dx * 16 + dz * 5, cy - 1, cz + dz * 16 - dx * 5).look(cx, cy + 2, cz, cx, cy + 2, cz).shake(0.4F, 0.5F).fov(0.9F, 0.65F).roll(4F, -2F).flash(0.6F, 0F));   // CUT: from below, the core appears
        burst(s, false, cx, cy, cz, ang, 15, 0, 30, false);                                                                       // the camera circles the exposed core
        s.add(new Shot(20).linear().cam(cx + dx * 15, cy + 5, cz + dz * 15, cx + dx * 9, cy + 3, cz + dz * 9).look(cx, cy, cz, cx, cy, cz).shake(0.45F, 0.6F).fov(0.9F, 0.55F));         // push towards the core
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Stomach cut (120 ticks, fits EXIT_LEN): shoulder view of the weak zone, close-up of the slash (t 25-45), the stomach tearing open with the whale convulsing (t 45-70), fade to black. Camera stays inside the chamber (it never looks at the tree). */
    public static SceneScript coreDown(double px, double py, double pz, double cx, double cy, double cz) {
        double dx = px - cx, dz = pz - cz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        double[] sh = shoulder(px, py, pz, cx, cz);
        SceneScript s = new SceneScript();
        s.add(new Shot(25).cam(sh[0], sh[1], sh[2], cx + dx * 12 + sx * 4, cy + 3, cz + dz * 12 + sz * 4).look(sh[3], sh[4], sh[5], cx, cy, cz).shake(0.2F).flash(0.8F, 0F).fov(0.9F, 0.7F));
        s.add(new Shot(20).cam(0, 0, 0, cx + dx * 7 + sx * 3, cy + 2, cz + dz * 7 + sz * 3).cont().look(0, 0, 0, cx, cy, cz).shake(0.45F));
        s.add(new Shot(25).cam(0, 0, 0, cx + dx * 11 - sx * 4, cy + 4, cz + dz * 11 - sz * 4).cont().look(0, 0, 0, cx, cy + 1, cz).shake(0.9F));
        s.add(new Shot(20).linear().cam(cx + sx * 14, cy + 9, cz + sz * 14, cx + sx * 12, cy + 11, cz + sz * 12).look(cx, cy, cz, cx, cy, cz).shake(0.8F, 0.6F).fade(0F, 0.3F).fov(1F, 1.2F).roll(-4F, 4F));   // CUT: high angle, the stomach convulses
        s.add(new Shot(30).cam(cx + dx * 16, cy + 6, cz + dz * 16, cx + dx * 22, cy + 8, cz + dz * 22).look(cx, cy, cz, cx, cy, cz).fade(0.3F, 1F).shake(0.6F).fov(1.2F, 1.4F));
        return s;
    }

    /** Tree arrival (180; fade in from black): tree and whale framed wide, the base, the wedge, hand-back. t = tree base, top = crown. */
    public static SceneScript treeIntro(double tx, double ty, double tz, double topY, double wx, double wy, double wz, double px, double py, double pz) {
        double mx = (tx + wx) / 2, mz = (tz + wz) / 2, dx = wx - tx, dz = wz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, midY = (ty + topY) / 2;
        SceneScript s = new SceneScript();
        double ang = Math.toDegrees(Math.atan2(sz, sx));
        burst(s, false, mx, midY, mz, ang, 150, 0, 45, true);                                                            // tree and whale, a slow arc from the black
        s.add(new Shot(25).linear().cam(tx + sx * 50, ty + 2, tz + sz * 50, tx + sx * 30, ty + 3, tz + sz * 30).look(tx, midY, tz, tx, topY - 20, tz).shake(0.08F).fov(1.2F, 1F));       // CUT: low, the trunk towers up
        s.add(new Shot(35).linear().cam(tx + sx * 16, ty + 5, tz + sz * 16, tx + sx * 13, ty + 14, tz + sz * 13).look(tx, ty + 3, tz, tx, ty + 12, tz).shake(0.05F));                       // CUT: the base, rising
        s.add(new Shot(35).linear().cam(tx - sx * 18, ty + 2, tz - sz * 18, tx - sx * 16, ty + 3, tz - sz * 16).look(tx, ty + 2, tz, tx, ty + 2, tz).shake(0.05F).fov(0.8F, 0.65F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Wedge placement (90): close on the base where the wedge glows, tree vibrates, the whale reacts in the background, back to the player. */
    public static SceneScript wedge(double tx, double ty, double tz, double px, double py, double pz, double wx, double wy, double wz) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        double[] sh = shoulder(px, py, pz, tx, tz);
        s.add(new Shot(14).linear().cam(tx + dx * 4 - dz * 2, ty + 1.2, tz + dz * 4 + dx * 2, tx + dx * 3 - dz * 2, ty + 1.3, tz + dz * 3 + dx * 2).look(tx, ty + 1, tz, tx, ty + 1, tz).flash(0.7F, 0F).shake(0.25F).fov(0.55F, 0.45F));   // CUT: the wedge lights up
        s.add(new Shot(26).cam(sh[0], sh[1], sh[2], tx + dx * 7, ty + 2.5, tz + dz * 7).look(sh[3], sh[4], sh[5], tx, ty + 1.5, tz).shake(0.15F).fov(1F, 0.9F));
        pan(s, tx + dx * 7, ty + 2.5, tz + dz * 7, new double[] { tx, ty + 1.5, tz }, new double[] { (tx + wx) / 2, (ty + wy) / 2 + 20, (tz + wz) / 2 }, 36, 0.2F, false);      // the view goes up to the whale reacting (fixed camera, constant-speed pan)
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** One QTE round reaction (20): quick, readable shot of the vibrating base; intensity 0..1 raises the shake. The player keeps control (not locked). */
    public static SceneScript qteRound(double tx, double ty, double tz, double px, double py, double pz, float intensity) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = new SceneScript();
        double[] sh = shoulder(px, py, pz, tx, tz);
        if (intensity > 0.5F) s.add(new Shot(12).linear().cam(tx + dx * 11, ty + 1.2, tz + dz * 11, tx + dx * 9, ty + 1.6, tz + dz * 9).look(tx, ty + 14, tz, tx, ty + 12, tz).shake(0.4F + 0.4F * intensity).flash(0.7F, 0F).fov(0.9F, 1.2F).roll(6F, 0F));   // high intensity: low angle, the trunk looms
        else s.add(new Shot(12).cam(sh[0], sh[1], sh[2], tx + dx * 18, ty + 8, tz + dz * 18).look(sh[3], sh[4], sh[5], tx, ty + 10, tz).shake(0.15F + 0.35F * intensity).flash(0.5F, 0F).fov(0.85F, 1F).roll(-5F, 0F));
        s.add(new Shot(24).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** End of the QTE: silence, the camera pulls back to the whole tree (90). */
    public static SceneScript qtePullback(double tx, double ty, double tz, double topY, double px, double py, double pz) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double midY = (ty + topY) / 2;
        SceneScript s = new SceneScript();
        double[] sh = shoulder(px, py, pz, tx, tz);
        double ang = Math.toDegrees(Math.atan2(dz, dx));
        s.add(new Shot(30).cam(sh[0], sh[1], sh[2], tx + dx * 60, ty + 20, tz + dz * 60).look(sh[3], sh[4], sh[5], tx, ty + 30, tz).shake(0.1F).fov(1F, 0.9F));
        burst(s, false, tx, midY, tz, ang, 140, 10, 40, false);                                                                 // the silence: a slow arc around the whole tree
        s.add(new Shot(20).linear().cam(tx + Math.cos(Math.toRadians(ang + 60)) * 160, midY + 24, tz + Math.sin(Math.toRadians(ang + 60)) * 160, tx + Math.cos(Math.toRadians(ang + 60)) * 175, midY + 30, tz + Math.sin(Math.toRadians(ang + 60)) * 175).look(tx, midY + 10, tz, tx, midY + 10, tz).shake(0.03F).fov(1F, 1.1F));
        return s;
    }

    /** Tree fall (590 total): base, rise along the trunk, wide with the whale, impact on the whale, the whale falls, the stump, hand-back. */
    public static SceneScript treeFall(double tx, double ty, double tz, double topY, double wx, double wy, double wz, double px, double py, double pz) {
        // 12 beats (~720 ticks). The server starts the collapse at tick FALL_DELAY (140) so beats 1-4 show the cut point / resonance / roots before anything falls. Wide shots are placed to the SIDE (perpendicular to the player-tree line) so the whole trajectory is in frame; none points at the sky only.
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, mx = (tx + wx) / 2, mz = (tz + wz) / 2, midY = (ty + topY) / 2;
        double wdx = wx - tx, wdz = wz - tz, wl = Math.max(1.0E-3, Math.hypot(wdx, wdz)); wdx /= wl; wdz /= wl;
        SceneScript s = new SceneScript();
        s.add(new Shot(50).cam(tx + dx * 9 + sx * 3, ty + 3, tz + dz * 9 + sz * 3, tx + dx * 8 + sx * 3.5, ty + 3.5, tz + dz * 8 + sz * 3.5).look(tx, ty + 4, tz, tx, ty + 5, tz).shake(0.3F));                     // 1 close-up of the cut point
        s.add(new Shot(40).cam(0, 0, 0, tx + dx * 6 + sx * 2, ty + 3, tz + dz * 6 + sz * 2).cont().look(0, 0, 0, tx, ty + 6, tz).shake(0.3F, 0.8F).fov(1F, 0.8F));                                                             // 2 resonance
        s.add(new Shot(50).cam(0, 0, 0, tx + dx * 24 + sx * 16, ty + 2, tz + dz * 24 + sz * 16).cont().look(0, 0, 0, tx, ty + 8, tz).shake(0.45F));                                                        // 3 trunk detaching, roots
        s.add(new Shot(40).cam(0, 0, 0, tx + dx * 45 + sx * 34, midY, tz + dz * 45 + sz * 34).cont().look(0, 0, 0, tx, topY - 15, tz).shake(0.2F));                                                       // 4a the camera climbs the trunk
        s.add(new Shot(40).linear().cam(tx - dx * 30 + sx * 10, ty + 4, tz - dz * 30 + sz * 10, tx - dx * 26 + sx * 8, ty + 10, tz - dz * 26 + sz * 8).look(tx, ty + 14, tz, tx, midY, tz).shake(0.4F, 0.6F).fov(1.25F, 1F).roll(-5F, 3F));   // 4b CUT: from behind, the trunk starts to lean
        s.add(new Shot(70).cam(0, 0, 0, tx + sx * 125, midY + 20, tz + sz * 125).cont().look(0, 0, 0, tx, topY - 25, tz).shake(0.12F));                                                                   // 5 crown and branches begin to come down
        s.add(new Shot(90).cam(0, 0, 0, mx + sx * 175, midY + 10, mz + sz * 175).cont().look(0, 0, 0, mx, midY - 10, mz).shake(0.08F).fov(1F, 1.15F));                                                                   // 6 the whole tree falling
        s.add(new Shot(80).cam(0, 0, 0, wx + sx * 80 - wdx * 10, wy + 10, wz + sz * 80 - wdz * 10).cont().look(0, 0, 0, wx, wy, wz).shake(0.15F));                                                         // 7 the whale beneath it
        s.add(new Shot(20).linear().cam(wx + sx * 70, wy + 4, wz + sz * 70, wx + sx * 62, wy + 6, wz + sz * 62).look(wx, wy + 8, wz, wx, wy + 8, wz).shake(0.9F, 0.7F).flash(1F, 0.2F).fov(0.6F, 0.85F).roll(7F, -3F));    // 8a impact, hard cut
        s.add(new Shot(30).cam(wx + sx * 62, wy + 6, wz + sz * 62, wx + sx * 50, wy + 12, wz + sz * 50).look(wx, wy, wz, wx, wy, wz).shake(0.55F, 0.3F).flash(0.2F, 0F).fov(0.85F, 1F));                                                                                // 8 direct impact
        s.add(new Shot(50).cam(0, 0, 0, wx + sx * 38, wy + 3, wz + sz * 38).cont().look(0, 0, 0, wx, wy, wz).shake(0.25F));                                                                                // 9 final reaction
        s.add(new Shot(80).cam(0, 0, 0, tx + 82 + (sz < 0 ? 1 : -1) * 0, ty + 40, tz + 22 - 135).cont().look(0, 0, 0, tx + 82, ty + 14, tz + 22).shake(0.05F));      // (10) wide side view of the FELLED TREE replica (map.FinaleReplica: manifest rotated, +12..+150 east of the axis, 22 to the side) with the block whale under it                                                                      // 10 the fallen tree over the whale
        double sa = Math.toDegrees(Math.atan2(dz, dx));
        burst(s, false, tx, ty, tz, sa, 66, 6, 80, false);                                                                       // 11 the stump and the battlefield, a slow arc
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());                                                                                                                                         // 12 hand back
        return s;
    }
}
