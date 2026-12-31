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

    /** Guion de la Ballena: se rueda con el motor de camara, como las cinematicas de Petelgeuse. */
    private static SceneScript whale() {
        SceneScript s = new SceneScript();
        s.cine = true;
        return s;
    }

    /** Se llega a este plano fundiendo la camara desde el anterior (sin corte). */
    private static Shot M(Shot s) { s.morph = true; return s; }

    private static double fx(double yaw) { return -Math.sin(Math.toRadians(yaw)); }
    private static double fz(double yaw) { return Math.cos(Math.toRadians(yaw)); }

    // Direccion (diciembre 2026): pocas tomas largas y pegadas a la criatura, encadenadas; angulo bajo, horizonte torcido en los
    // momentos de locura y temblor creciente. Las duraciones y las anclas del servidor no cambian.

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

    /** Entrada (411). Anclas: latidos en 10/22/32/40, la sombra aparece hacia el tick 128, el rugido ~165, titulo en 248. Desde el tick 150 la camara sigue a la ballena. */
    public static SceneScript intro(double px, double py, double pz, double yaw, double dx, double dz) {
        double fx = fx(yaw), fz = fz(yaw), rx = -fz, rz = fx;
        double dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = whale();
        s.add(A(80, v(px - fx * 7 + rx * 3, py + 0.6, pz - fz * 7 + rz * 3), v(px - fx * 3 + rx * 1.5, py + 0.8, pz - fz * 3 + rz * 1.5), v(px + dx * 20, py + 8, pz + dz * 20), v(px + dx * 22, py + 14, pz + dz * 22), 1.15F, 0.95F, 0F, 0F, 0.15F).fade(1F, 0F));   // silencio en la niebla
        s.add(M(A(70, v(px + rx * 5, py + 1.1, pz + rz * 5), v(px - rx * 4, py + 1.4, pz - rz * 4), v(px + dx * 26, py + 22, pz + dz * 26), v(px + dx * 30, py + 34, pz + dz * 30), 1.0F, 1.0F, 0F, -10F, 0.3F)));   // algo se quiebra arriba
        s.add(W(80, L(dx, dz, 46, -11, 21), L(dx, dz, 37, -9, 18), L(dx, dz, 14, 4, 0), L(dx, dz, 14, 5, 0), 1.15F, 0.9F, -12F, -4F, 0.45F).flash(0.6F, 0F));       // el rostro, desde abajo
        s.add(M(W(70, L(dx, dz, 37, -9, 30), L(dx, dz, -18, 0, 32), L(dx, dz, 6, 4, 0), L(dx, dz, -4, 4, 0), 1.0F, 1.05F, 0F, 0F, 0.3F)));                            // reverencia: orbita a lo largo del cuerpo
        s.add(M(W(51, L(dx, dz, 40, 6, 30), L(dx, dz, 62, 14, 40), L(dx, dz, 0, 4, 0), L(dx, dz, 0, 5, 0), 1.0F, 1.4F, 0F, 6F, 0.6F).shake(0.3F, 0.9F)));              // se despliega entera
        s.add(new Shot(60).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        s.title(TITLE, "La Calamidad de la Niebla", 248, 70);
        return s;
    }

    /** La original se retira en la niebla y llegan los clones (335). */
    public static SceneScript withdraw(double wx, double wy, double wz, double px, double py, double pz) {
        double dx = wx - px, dz = wz - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = whale();
        s.add(W(60, L(dx, dz, 66, -5, 18), L(dx, dz, 55, -4, 13), L(dx, dz, 20, 5, 0), L(dx, dz, 20, 6, 0), 1.2F, 0.95F, -10F, -3F, 0.4F));
        s.add(M(W(60, L(dx, dz, 16, 8, 34), L(dx, dz, -20, 6, 32), L(dx, dz, 4, 4, 0), L(dx, dz, -8, 4, 0), 1.05F, 1.05F, 0F, 0F, 0.3F)));
        s.add(M(W(45, L(dx, dz, -50, 4, 26), L(dx, dz, -70, 10, 30), L(dx, dz, -20, 6, 0), L(dx, dz, -36, 6, 0), 1.0F, 1.3F, 0F, 6F, 0.5F).fade(0F, 0.35F)));
        s.add(A(70, v(px + 6, py + 1.2, pz - 6), v(px + 4, py + 1.6, pz - 4), v(px, py + 30, pz), v(px + 30, py + 24, pz + 20), 1.3F, 1.4F, -3F, 6F, 0.35F).flash(0.45F, 0F));
        s.add(W(60, L(dx, dz, 38, -6, 30), L(dx, dz, 24, -2, 24), L(dx, dz, 0, 3, 0), L(dx, dz, 0, 4, 0), 1.3F, 1.1F, 8F, -4F, 0.55F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Scene 3 (300): a retiring clone, the sky opens, the original above the fog, the head, the eye. */
    public static SceneScript reveal(double cx, double cy, double cz, double cdx, double cdz, double px, double py, double pz,
                                     double wyaw, double hx, double hy, double hz, double ex, double ey, double ez) {
        double cl = Math.max(1.0E-3, Math.hypot(cdx, cdz)); cdx /= cl; cdz /= cl;
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx;
        SceneScript s = whale();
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

    /** Golpe al ojo: detras de quien ataca, la camara se lanza sobre el ojo, impacto y reaccion. La ballena esta quieta hasta el tick 40. */
    public static SceneScript eyeHit(int variant, double wx, double wy, double wz, double ex, double ey, double ez, double wyaw, double px, double py, double pz) {
        double ox = ex - wx, oy = ey - wy, oz = ez - wz;
        double dx = ex - px, dz = ez - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        int dB = (int) Math.max(40, Math.min(90, Math.hypot(ex - px, ez - pz) / 1.9));
        SceneScript s = whale();
        s.add(A(30, v(px - dx * 3 + sx * 1.6, py + 1.0, pz - dz * 3 + sz * 1.6), v(px - dx * 4.5 + sx * 2.4, py + 1.4, pz - dz * 4.5 + sz * 2.4), v(ex, ey, ez), v(ex, ey, ez), 1.1F, 0.9F, 0F, -8F, 0.3F));
        s.add(new Shot(dB).cam(0, 0, 0, ex - dx * 14 + sx * 8, ey + 2.0, ez - dz * 14 + sz * 8).cont().look(0, 0, 0, ex, ey, ez).shake(0.2F, 0.6F).fov(0.9F, 0.75F).roll(-8F, 0F));
        s.add(new Shot(18).rel().cam(0, 0, 0, ex - dx * 17 + sx * 13 - wx, ey + 4.0 - wy, ez - dz * 17 + sz * 13 - wz).cont().look(ox, oy, oz, ox, oy - 2, oz).shake(variant == 1 ? 1.0F : 0.8F).flash(0.9F, 0F).fov(0.75F, 0.7F).roll(14F, -6F));
        s.add(new Shot(16).rel().cam(ex - dx * 17 + sx * 13 - wx, ey + 4.0 - wy, ez - dz * 17 + sz * 13 - wz, ex - dx * 38 + sx * 30 - wx, ey + 12.0 - wy, ez - dz * 38 + sz * 30 - wz).look(ox, oy - 2, oz, ox, oy - 2, oz).linear().shake(0.7F, 0.3F).fov(0.7F, 1.35F).roll(-6F, -12F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Transformacion herida (150): primer plano del ojo perdido y orbita baja. */
    public static SceneScript wounded(double wyaw, double ex, double ey, double ez, double wx, double wy, double wz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), ox = ex - wx, oy = ey - wy, oz = ez - wz;
        double[] e = v(ox, oy, oz);
        SceneScript s = whale();
        s.add(W(50, add(L(wfx, wfz, 20, 4, 14), ox, oy, oz), add(L(wfx, wfz, 15, 3, 10), ox, oy, oz), e, e, 1.1F, 0.8F, 14F, -10F, 0.6F).flash(0.55F, 0F));
        s.add(M(W(60, add(L(wfx, wfz, 24, -5, 24), ox, oy, oz), add(L(wfx, wfz, 34, 2, 32), ox, oy, oz), e, e, 1.0F, 1.35F, -6F, 6F, 0.8F).shake(0.9F, 0.4F)));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Interior transition (190): shots 5-7 (the maw closing, black) keep the exact geometry that guarantees the camera never crosses the head. */
    public static SceneScript swallow(double wyaw, double wx, double wy, double wz, double mx, double my, double mz) {
        double wfx = fx(wyaw), wfz = fz(wyaw), wrx = -wfz, wrz = wfx, ox = mx - wx, oy = my - wy, oz = mz - wz;
        double[] o = v(ox, oy, oz);
        SceneScript s = whale();
        s.add(W(35, add(L(wfx, wfz, 40, -4, 22), ox, oy, oz), add(L(wfx, wfz, 22, -2, 15), ox, oy, oz), add(L(wfx, wfz, 8, 7, 0), ox, oy, oz), o, 1.2F, 0.95F, 12F, 0F, 0.5F));
        s.add(new Shot(30).rel().cam(ox - wfx * 5, oy + 1.7, oz - wfz * 5, ox - wfx * 4, oy + 1.7, oz - wfz * 4).look(ox + wfx * 14, oy + 7, oz + wfz * 14, ox + wfx * 12, oy + 4, oz + wfz * 12).linear().shake(0.5F, 0.8F).fov(0.9F, 1.4F).roll(-6F, 9F));   // los ojos del jugador: las fauces encima
        s.add(W(20, add(L(wfx, wfz, 22, 2, 20), ox, oy, oz), add(L(wfx, wfz, 12, 3, 15), ox, oy, oz), o, add(L(wfx, wfz, 8, 0, 0), ox, oy, oz), 1.4F, 1.3F, 10F, 3F, 0.6F));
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
        SceneScript s = whale();
        s.add(W(40, add(L(wfx, wfz, 34, 6, 18), ox, oy, oz), add(L(wfx, wfz, 22, 2, 12), ox, oy, oz), o, o, 1.15F, 0.95F, 12F, -4F, 0.8F).fade(1F, 0F));
        s.add(M(W(35, add(L(wfx, wfz, 22, 4, 22), ox, oy, oz), add(L(wfx, wfz, 40, 9, 30), ox, oy, oz), o, add(L(wfx, wfz, 16, -10, 0), ox, oy, oz), 1.0F, 1.35F, -8F, 5F, 0.6F).flash(1F, 0F)));
        s.add(A(35, v(lx + sx * 22, ly + 1, lz + sz * 22), v(lx + sx * 14, ly + 2, lz + sz * 14), v(lx, ly + 30, lz), v(lx, ly + 8, lz), 1.3F, 1.2F, 10F, 0F, 0.7F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Interior tour. */
    public static SceneScript interior(double px, double py, double pz, double[][] valves, double cx, double cy, double cz) {
        SceneScript s = whale();
        // filmed from the CENTRE of the stomach, well above the core, inside the empty hollow: the camera never touches the walls (it used to clip through blocks and show the outside)
        double kx = cx, ky = cy + 6, kz = cz;
        double[] cam = v(kx, ky, kz), P = v(px, py + 1.0, pz), cur = P;
        s.add(new Shot(24).cam(kx, ky, kz, kx, ky, kz).look(P[0], P[1], P[2], P[0], P[1], P[2]).fade(1F, 0F).fov(1.5F, 1.4F));
        for (double[] vv : valves) {
            double[] V = v(vv[0], vv[1], vv[2]);
            pan(s, kx, ky, kz, cur, V, 28, 0.1F, true);
            s.add(A(34, cam, v(kx, ky + 0.8, kz), V, V, 1.4F, 1.1F, 4F, -3F, 0.08F).flash(0.3F, 0F));
            cur = V;
        }
        double[] K = v(cx, cy + 1, cz);
        pan(s, kx, ky, kz, cur, K, 24, 0.12F, true);
        s.add(A(30, cam, v(kx, ky + 1.0, kz), K, K, 1.3F, 1.0F, -4F, 3F, 0.1F).shake(0.05F, 0.14F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** The clones dissolving as holograms (120 ticks): the camera shows each one in turn from a long way off (clones hold still while they dissolve); with none left, a calm look at the sky. */
    public static SceneScript holo(double px, double py, double pz, double[][] cl) {
        SceneScript s = whale();
        if (cl.length == 0) {
            s.add(A(120, v(px, py + 2, pz), v(px, py + 5, pz), v(px + 30, py + 30, pz), v(px - 30, py + 34, pz), 1.4F, 1.3F, 0F, 0F, 0.05F));
            return s;
        }
        int n = Math.min(cl.length, 3), d = 120 / n;
        for (int i = 0; i < n; i++) {
            double[] c = cl[i];
            double ux = c[0] - px, uz = c[2] - pz, ul = Math.max(1.0E-3, Math.hypot(ux, uz)); ux /= ul; uz /= ul;
            double sx = -uz, sz = ux, dd = (i == n - 1) ? 120 - d * (n - 1) : d;
            s.add(A((int) dd, v(c[0] - ux * 62 + sx * 18, c[1] + 10, c[2] - uz * 62 + sz * 18), v(c[0] - ux * 52 + sx * 30, c[1] + 6, c[2] - uz * 52 + sz * 30), v(c[0], c[1] + 2, c[2]), v(c[0], c[1] + 2, c[2]), 1.4F, 1.3F, 4F, 0F, 0.05F).flash(0.35F, 0F));
        }
        return s;
    }

    /** One valve breaking (64). */
    public static SceneScript valve(double px, double py, double pz, double vx, double vy, double vz) {
        double dx = vx - px, dz = vz - pz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = whale();
        s.add(A(12, v(vx - dx * 7, vy + 0.5, vz - dz * 7), v(vx - dx * 5, vy + 0.8, vz - dz * 5), v(vx, vy, vz), v(vx, vy, vz), 1.1F, 0.8F, 8F, -4F, 0.7F).shake(0.7F, 0.5F).flash(0.9F, 0F));
        s.add(A(16, v(px - dx * 4 - dz * 4, py + 0.7, pz - dz * 4 + dx * 4), v(px - dx * 6 + dz * 2, py + 2.4, pz - dz * 6 - dx * 2), v(vx, vy, vz), v(vx, vy, vz), 1.5F, 1.4F, -11F, 4F, 0.5F));
        s.add(new Shot(36).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Tercera valvula (120): aparece el nucleo. */
    public static SceneScript coreExposed(double px, double py, double pz, double cx, double cy, double cz) {
        double dx = px - cx, dz = pz - cz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        SceneScript s = whale();
        double[] sh = shoulder(px, py, pz, cx, cz);
        s.add(A(30, v(sh[0], sh[1], sh[2]), v(cx + dx * 20 + sx * 6, cy + 1, cz + dz * 20 + sz * 6), v(sh[3], sh[4], sh[5]), v(cx, cy, cz), 1.2F, 1.0F, 6F, -5F, 0.3F));
        s.add(M(A(30, v(cx + sx * 11, cy + 1, cz + sz * 11), v(cx + dx * 9 + sx * 9, cy + 2, cz + dz * 9 + sz * 9), v(cx, cy + 2, cz), v(cx, cy + 2, cz), 1.1F, 0.95F, 10F, -6F, 0.5F).flash(0.6F, 0F)));
        s.add(M(A(20, v(cx + dx * 15, cy + 5, cz + dz * 15), v(cx + dx * 8, cy + 2.5, cz + dz * 8), v(cx, cy, cz), v(cx, cy, cz), 1.2F, 0.9F, -6F, 4F, 0.6F).shake(0.5F, 0.9F)));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Corte del estomago (120 = EXIT_LEN). La camara no sale de la camara del estomago. */
    public static SceneScript coreDown(double px, double py, double pz, double cx, double cy, double cz) {
        double dx = px - cx, dz = pz - cz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx;
        double[] sh = shoulder(px, py, pz, cx, cz);
        SceneScript s = whale();
        s.add(A(40, v(sh[0], sh[1], sh[2]), v(cx + dx * 8 + sx * 3, cy + 2, cz + dz * 8 + sz * 3), v(sh[3], sh[4], sh[5]), v(cx, cy, cz), 1.2F, 0.85F, 4F, -8F, 0.4F).flash(0.8F, 0F));
        s.add(A(40, v(cx - dx * 11 - sx * 5, cy + 2, cz - dz * 11 - sz * 5), v(cx - dx * 8 - sx * 7, cy + 5, cz - dz * 8 - sz * 7), v(cx, cy + 1, cz), v(cx, cy + 1, cz), 1.3F, 1.2F, 12F, -10F, 1.0F));
        s.add(M(A(40, v(cx + dx * 16, cy + 6, cz + dz * 16), v(cx + dx * 22, cy + 8, cz + dz * 22), v(cx, cy, cz), v(cx, cy, cz), 1.2F, 1.45F, 4F, -4F, 0.8F).fade(0F, 1F)));
        return s;
    }

    /** Llegada al arbol (180, entra desde negro). */
    public static SceneScript treeIntro(double tx, double ty, double tz, double topY, double wx, double wy, double wz, double px, double py, double pz) {
        double mx = (tx + wx) / 2, mz = (tz + wz) / 2, dx = wx - tx, dz = wz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, midY = (ty + topY) / 2;
        SceneScript s = whale();
        s.add(A(50, v(mx + sx * 130, ty + 3, mz + sz * 130), v(mx + sx * 108, ty + 5, mz + sz * 108), v(mx, midY, mz), v(mx, midY + 10, mz), 1.2F, 1.05F, 0F, 0F, 0.15F).fade(1F, 0F));
        s.add(A(40, v(tx + sx * 120, ty + 4, tz + sz * 120), v(tx + sx * 112, ty + 40, tz + sz * 112), v(tx, ty + 20, tz), v(tx, topY - 40, tz), 1.25F, 1.35F, -10F, 6F, 0.25F));
        s.add(A(50, v(wx - dx * 60 + sx * 50, wy + 2, wz - dz * 60 + sz * 50), v(wx - dx * 34 + sx * 40, wy + 8, wz - dz * 34 + sz * 40), v(wx, wy + 8, wz), v(wx, wy + 8, wz), 1.1F, 0.85F, 10F, 0F, 0.45F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Las raices resuenan (116). */
    public static SceneScript wedge(double tx, double ty, double tz, double px, double py, double pz, double wx, double wy, double wz) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        SceneScript s = whale();
        double[] sh = shoulder(px, py, pz, tx, tz);
        s.add(A(26, v(tx + dx * 4 - dz * 2, ty + 1.2, tz + dz * 4 + dx * 2), v(tx + dx * 3 - dz * 2, ty + 1.3, tz + dz * 3 + dx * 2), v(tx, ty + 1, tz), v(tx, ty + 1, tz), 1.1F, 0.8F, 12F, -6F, 0.45F).flash(0.7F, 0F));
        s.add(M(A(30, v(sh[0], sh[1], sh[2]), v(tx + dx * 9, ty + 2.5, tz + dz * 9), v(tx, ty + 1.5, tz), v(tx, ty + 16, tz), 1.15F, 1.4F, -7F, 4F, 0.6F).shake(0.3F, 0.8F)));
        s.add(A(20, v((tx + wx) / 2 + dx * 30 - dz * 20, (ty + wy) / 2 + 6, (tz + wz) / 2 + dz * 30 + dx * 20), v((tx + wx) / 2 + dx * 24 - dz * 16, (ty + wy) / 2 + 12, (tz + wz) / 2 + dz * 24 + dx * 16), v(wx, wy + 8, wz), v(wx, wy + 8, wz), 1.1F, 0.9F, 10F, 4F, 0.8F));
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }

    /** Tree fall (760). Anchors: the first three beats (140 ticks) happen before anything falls; the collapse starts at tick 140. */
    public static SceneScript treeFall(double tx, double ty, double tz, double topY, double wx, double wy, double wz, double px, double py, double pz) {
        double dx = px - tx, dz = pz - tz, dl = Math.max(1.0E-3, Math.hypot(dx, dz)); dx /= dl; dz /= dl;
        double sx = -dz, sz = dx, mx = (tx + wx) / 2, mz = (tz + wz) / 2, midY = (ty + topY) / 2;
        double wdx = wx - tx, wdz = wz - tz, wl = Math.max(1.0E-3, Math.hypot(wdx, wdz)); wdx /= wl; wdz /= wl;
        SceneScript s = whale();
        final double R = 175;      // shots 1-3 are blinded by a white flash with shaking (explosion: the whale's death and the tree rebuilding on the ground are never seen); every camera stays far outside the crown (no foliage or trunk blocks in frame): long, slow, wide shots
        s.add(A(70, v(tx + sx * R, ty + 20, tz + sz * R), v(tx + sx * (R - 25), ty + 28, tz + sz * (R - 25)), v(tx, ty + 60, tz), v(tx, midY, tz), 1.35F, 1.25F, 2F, 0F, 0.04F).flash(1F, 1F).shake(1.1F, 0.9F));               // 1 the whole tree, calm
        s.add(A(70, v(tx - dx * R + sx * 40, ty + 35, tz - dz * R + sz * 40), v(tx - dx * (R - 20) + sx * 55, ty + 50, tz - dz * (R - 20) + sz * 55), v(tx, midY, tz), v(tx, topY - 30, tz), 1.3F, 1.3F, -2F, 0F, 0.04F).flash(1F, 0.85F).shake(0.8F, 0.5F));   // 2 from the other side, it creaks
        s.add(A(120, v(mx + sx * 200, midY + 60, mz + sz * 200), v(mx + sx * 190, midY + 70, mz + sz * 190), v(tx + wdx * 20, topY - 20, tz + wdz * 20), v(mx, midY - 20, mz), 1.3F, 1.25F, 3F, 0F, 0.05F).flash(0.85F, 0F).shake(0.4F, 0.1F));   // 3 the fall, wide side view
        s.add(A(120, v(mx - sx * 200, midY + 30, mz - sz * 200), v(mx - sx * 190, midY + 20, mz - sz * 190), v(mx, midY, mz), v(wx, wy + 10, wz), 1.3F, 1.35F, -3F, 0F, 0.05F));                          // 4 the other side, towards the whale
        s.add(A(120, v(mx, midY + 190, mz), v(mx + sx * 15, midY + 170, mz + sz * 15), v(mx, ty, mz), v(mx + wdx * 30, ty, mz + wdz * 30), 1.25F, 1.3F, 6F, 4F, 0.05F));                              // 5 from high above
        s.add(A(110, v(wx + wdx * 140 + sx * 40, wy + 30, wz + wdz * 140 + sz * 40), v(wx + wdx * 130 + sx * 50, wy + 40, wz + wdz * 130 + sz * 50), v(mx, midY - 30, mz), v(wx, wy, wz), 1.3F, 1.3F, 3F, 0F, 0.06F));   // 6 the whale under it, from beyond
        s.add(A(110, v(tx + sx * 150, ty + 30, tz + sz * 150), v(tx + sx * 160, ty + 45, tz + sz * 160), v(mx, ty + 10, mz), v(tx + wdx * 60, ty + 10, tz + wdz * 60), 1.25F, 1.3F, 0F, 0F, 0.04F));   // 7 the felled tree and the stump
        s.add(new Shot(40).cam(0, 0, 0, 0, 0, 0).cont().toPlayer());
        return s;
    }
}
