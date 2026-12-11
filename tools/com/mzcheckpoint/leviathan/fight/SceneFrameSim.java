package com.mzcheckpoint.leviathan.fight;

import com.mzcheckpoint.leviathan.LeviathanHitboxes;
import com.mzcheckpoint.leviathan.SceneBuilder;
import com.mzcheckpoint.leviathan.SceneScript;

/**
 * Framing check of the whale cinematics (pure maths): for every shot given in whale-relative coordinates (rel, not cont) the camera must never be INSIDE the whale's body
 * (hitbox slices, margin 1.5) and must stay within 110 blocks of it; the look-at point must be within 60 blocks. Run over several flight directions.
 * It cannot say whether a shot LOOKS good, only that it is not broken (camera in the flesh, looking at empty sky).
 */
public final class SceneFrameSim {
    static int bad = 0, n = 0;
    static void ok(boolean c, String m) { n++; if (!c) { bad++; System.out.println("FALLA: " + m); } }

    static boolean inside(double x, double y, double z, double yaw, double margin) {
        for (var s : LeviathanHitboxes.slices()) {
            var b = LeviathanHitboxes.world(s, (float) yaw, 0F, 0F);
            if (x > b.minX() - margin && x < b.maxX() + margin && y > b.minY() - margin && y < b.maxY() + margin && z > b.minZ() - margin && z < b.maxZ() + margin) return true;
        }
        return false;
    }

    public static void main(String[] a) {
        double[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {0.7, 0.7}, {-0.6, 0.8}};
        for (double[] d : dirs) {
            double dl = Math.hypot(d[0], d[1]), dx = d[0] / dl, dz = d[1] / dl;
            SceneScript sc = SceneBuilder.intro(0, 70, 0, 0, dx, dz);
            double yaw = SceneScript.yawTo(dx, dz);
            int idx = 0;
            for (SceneScript.Shot s : sc.shots) {
                idx++;
                if (!s.rel || s.cont) continue;
                for (int k = 0; k <= 8; k++) {
                    double[] out = new double[6];
                    SceneScript.pose(s, s.dur * k / 8.0, 0, 0, 0, new double[3], new double[3], out);
                    ok(!inside(out[0], out[1], out[2], yaw, 1.5), "intro dir(" + dx + "," + dz + ") plano " + idx + " t=" + k + "/8: la camara esta dentro del cuerpo (" + out[0] + "," + out[1] + "," + out[2] + ")");
                    ok(Math.sqrt(out[0] * out[0] + out[1] * out[1] + out[2] * out[2]) < 110, "intro plano " + idx + ": camara a mas de 110 bloques");
                    ok(Math.sqrt(out[3] * out[3] + out[4] * out[4] + out[5] * out[5]) < 60, "intro plano " + idx + ": mira a mas de 60 bloques de la ballena");
                }
            }
        }
        System.out.println(bad == 0 ? "OK " + n + " comprobaciones, 0 fallos" : "FALLO " + n + " comprobaciones, " + bad + " fallos");
        if (bad != 0) System.exit(1);
    }
}
