package com.mzcheckpoint.map;

import java.util.Random;

import com.mzcheckpoint.leviathan.LeviathanFlight;
import com.mzcheckpoint.leviathan.LeviathanHitboxes;

/**
 * Flight-dynamics test of the strike runs (pure maths, no Minecraft): replicates LeviathanEntity#steer + LeviathanCombat APPROACH/TELEGRAPH/ATTACK with LeviathanFlight and the real hit slices.
 * It is the test that FOUND the root cause (OLD profile: 0 hits; the whale crossed the player ~11 blocks too high). Prints OLD vs NEW and fails when the NEW profile does not hit a still player / does hit a dodger.
 */
public final class CombatDyn {
    static double x, y, z, yaw, pitch, speed;
    static void steer(double tx, double ty, double tz, double clr, float yawStep, double spd, double acc, float pMax, float pStep) {
        ty = Math.max(ty, clr);
        double dx = tx - x, dy = ty - y, dz = tz - z;
        float want = LeviathanFlight.yawTo(dx, dz);
        yaw = LeviathanFlight.approachAngle((float) yaw, want, yawStep > 0 ? yawStep : LeviathanFlight.MAX_YAW_STEP);
        float wp = Math.max(-pMax, Math.min(pMax, LeviathanFlight.pitchTo(dx, dy, dz)));
        pitch = LeviathanFlight.approach((float) pitch, wp, pStep);
        float err = LeviathanFlight.wrap(want - (float) yaw);
        speed = LeviathanFlight.approach((float) speed, (float) (spd >= 0 ? spd : LeviathanFlight.targetSpeed(err)), (float) (acc > 0 ? acc : LeviathanFlight.ACCEL));
        double[] d = LeviathanFlight.direction((float) yaw, (float) pitch);
        x += d[0] * speed; y += d[1] * speed; z += d[2] * speed;
    }

    /** Swept hit against a player standing at (qx, 0, qz) (0.6 x 1.8, padded like LeviathanCombat). */
    static boolean hits(double ox, double oy, double oz, double qx, double qz, boolean headOnly) {
        for (var s : LeviathanHitboxes.slices()) {
            if (headOnly ? s.zone() != LeviathanHitboxes.HEAD : s.zone() == LeviathanHitboxes.TAIL) continue;
            if (Math.abs(s.cx()) > 6.0) continue;
            var b = LeviathanHitboxes.world(s, (float) yaw, (float) pitch, 0F);
            if (ox + b.minX() < qx + 0.9 && ox + b.maxX() > qx - 0.9 && oy + b.minY() < 2.2 && oy + b.maxY() > -0.4 && oz + b.minZ() < qz + 0.9 && oz + b.maxZ() > qz - 0.9) return true;
        }
        return false;
    }

    /** @return {hits on a still player, hits on a player who sidestepped 12 blocks, mean height of the feet when crossing}. */
    static double[] run(boolean bite, boolean neu, int n, long seed) {
        Random r = new Random(seed); int still = 0, dodge = 0; double sumY = 0;
        for (int i = 0; i < n; i++) {
            double ang = r.nextDouble() * Math.PI * 2, dist = 45 + r.nextDouble() * 40, rr = r.nextDouble() * Math.PI * 2;
            x = Math.cos(ang) * dist; z = Math.sin(ang) * dist; y = 14 + r.nextDouble() * 10; yaw = r.nextDouble() * 360 - 180; pitch = 0; speed = 0.35;
            double dirx = Math.cos(rr), dirz = Math.sin(rr), H = bite ? (neu ? 10 : 11) : (neu ? 14 : 16), D = bite ? 45 : 50;
            double sx = -dirx * D, sy = H, sz = -dirz * D; int age = 0;
            while (Math.sqrt((x - sx) * (x - sx) + (y - sy) * (y - sy) + (z - sz) * (z - sz)) >= 14 && age < 220) { steer(sx, sy, sz, 8, -1, -1, -1, 18F, 0.8F); age++; }
            for (int t = 0; t < (bite ? 35 : 50); t++) steer(0, 0, 0, 8, neu ? 3.0F : 1.5F, bite ? 0.12 : 0.10, -1, neu ? 30F : 18F, neu ? 1.5F : 0.8F);
            double dx = -x, dz = -z, l = Math.hypot(dx, dz); dx /= l; dz /= l;
            double off = bite && neu ? 18 : 0, run = bite ? 30 : 90;
            boolean hs = false, hd = false; double yc = 99;
            int maxAge = bite ? (neu ? 75 : 45) : 100;
            for (int t = 1; t <= maxAge; t++) {
                double px = x, py = y, pz = z;
                double ahead = (-dx * off - x) * dx + (-dz * off - z) * dz;
                if (neu) {
                    double ax = -dx * off, az = -dz * off; boolean homing = ahead > 12;
                    steer(homing ? ax : ax + dx * run, -0.4, homing ? az : az + dz * run, 0.6, 1.2F, bite ? 0.9 : 1.0, 0.05, 35F, 2.0F);
                    if (ahead < (bite ? -25 : -45)) break;
                } else steer(dx * run, 3, dz * run, 3.0, bite ? 0.8F : 0.5F, bite ? 0.6 : 1.0, bite ? 0.04 : 0.04, 18F, 0.8F);
                for (int k = 0; k <= 3; k++) {
                    double u = k / 3.0, qx = px + (x - px) * u, qy = py + (y - py) * u, qz = pz + (z - pz) * u;
                    if (hits(qx, qy, qz, 0, 0, bite)) { hs = true; }
                    if (hits(qx, qy, qz, -dz * 12, dx * 12, bite)) hd = true;
                    if (Math.abs(qx * dx + qz * dz) < 3) yc = Math.min(yc, qy);
                }
            }
            if (hs) still++; if (hd) dodge++; sumY += yc > 90 ? 99 : yc;
        }
        return new double[] {100.0 * still / n, 100.0 * dodge / n, sumY / n};
    }

    public static void main(String[] a) {
        int fails = 0, N = 400;
        for (boolean bite : new boolean[] {false, true}) {
            double[] o = run(bite, false, N, 7), nw = run(bite, true, N, 7);
            System.out.printf("%s  VIEJO: impacta %.0f%% | esquiva 12 bloques: impacta %.0f%% | altura pies al cruzar %.1f%n", bite ? "MORDIDA" : "EMBESTIDA", o[0], o[1], o[2]);
            System.out.printf("%s  NUEVO: impacta %.0f%% | esquiva 12 bloques: impacta %.0f%% | altura pies al cruzar %.1f%n", bite ? "MORDIDA" : "EMBESTIDA", nw[0], nw[1], nw[2]);
            if (nw[0] < 85) { fails++; System.out.println("FALLO: el ataque no alcanza a un jugador quieto (" + nw[0] + "%)"); }
            if (nw[1] > 10) { fails++; System.out.println("FALLO: no se puede esquivar (" + nw[1] + "%)"); }
        }
        System.out.println("CombatDyn: " + fails + " fallos");
        if (fails > 0) System.exit(1);
    }
}
