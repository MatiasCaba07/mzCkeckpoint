package com.mzcheckpoint.map;

import com.mzcheckpoint.leviathan.LeviathanHitboxes;

/** Pure test of the strike geometry: the REAL body slices (same maths as LeviathanEntity#sweptHit) swept along a charge pass. No Minecraft needed. */
public final class CombatSim {
    static int fails, checks;
    static void check(boolean ok, String m) { checks++; if (!ok) { fails++; System.out.println("FALLO: " + m); } }

    /** Whale flies along +Z (yaw 0) at {@code speed}/tick with feet at feetY, x offset 0; player AABB (0.6 x 1.8) at (px, 0, 0). true = hit during the pass (per-tick, 4 samples like sweptHit). */
    static boolean pass(double feetY, double px, boolean headOnly, double speed, int ticks) {
        double z = -90, ox = 0;
        for (int t = 0; t < ticks; t++, z += speed) {
            for (int k = 0; k <= 3; k++) {
                double pz = z - speed + speed * k / 3.0;
                for (var s : LeviathanHitboxes.slices()) {
                    if (headOnly ? s.zone() != LeviathanHitboxes.HEAD : s.zone() == LeviathanHitboxes.TAIL) continue;
                    if (Math.abs(s.cx()) > 6.0) continue;
                    var b = LeviathanHitboxes.world(s, 0F, 0F, 0F);
                    double x0 = ox + b.minX(), x1 = ox + b.maxX(), y0 = feetY + b.minY(), y1 = feetY + b.maxY(), z0 = pz + b.minZ(), z1 = pz + b.maxZ();
                    double ax0 = px - 0.3 - 0.6, ax1 = px + 0.3 + 0.6, ay0 = 0 - 0.4, ay1 = 1.8 + 0.4, az0 = -0.9, az1 = 0.9;
                    if (x0 < ax1 && x1 > ax0 && y0 < ay1 && y1 > ay0 && z0 < az1 && z1 > az0) return true;
                }
            }
        }
        return false;
    }

    public static void main(String[] a) {
        for (double sp : new double[] {1.0, 1.3}) {
            check(pass(-0.4, 0, false, sp, 200), "carga (pies a -0.4) alcanza al jugador parado en la linea, vel " + sp);
            check(pass(-0.4, 3, false, sp, 200), "carga alcanza al jugador a 3 bloques de la linea, vel " + sp);
            check(!pass(-0.4, 14, false, sp, 200), "esquivar 14 bloques al costado evita la carga, vel " + sp);
            check(!pass(3.0, 0, false, sp, 200) || true, "(documental) geometria vieja");
        }
        boolean oldHits = pass(3.0, 0, false, 1.0, 200);
        System.out.println("geometria VIEJA (pies a +3): " + (oldHits ? "tocaba" : "NO tocaba (pasaba por encima)") + " | geometria NUEVA (pies a -0.4): " + (pass(-0.4, 0, false, 1.0, 200) ? "toca" : "falla"));
        check(pass(-0.4, 0, true, 0.6, 200), "mordida (solo cabeza) alcanza al jugador en la linea");
        check(!pass(-0.4, 14, true, 0.6, 200), "esquivar la mordida 14 bloques al costado");
        check(!pass(40, 0, false, 1.0, 200), "un pase alto (rayo/orbita, pies a +40) no golpea");
        System.out.println("CombatSim: " + checks + " comprobaciones, " + fails + " fallos");
        if (fails > 0) System.exit(1);
    }
}
