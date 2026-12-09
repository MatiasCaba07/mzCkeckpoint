package com.mzcheckpoint.leviathan;

import java.util.Random;

/** Logic tests of the arena maths (NOT a Minecraft test). */
public final class ArenaSim {
    static int ok, bad;
    static void check(boolean c, String m) { if (c) ok++; else { bad++; System.out.println("FALLA: " + m); } }
    public static void main(String[] a) {
        Random r = new Random(3);
        for (int i = 0; i < 20000; i++) {
            double cx = r.nextDouble() * 400 - 200, cz = r.nextDouble() * 400 - 200, tx = cx + (r.nextDouble() - .5) * 800, tz = cz + (r.nextDouble() - .5) * 800, ty = r.nextDouble() * 300, rad = 130;
            double[] o = ArenaMath.clamp(cx, cz, tx, ty, tz, rad);
            double h = Math.hypot(o[0] - cx, o[2] - cz), h0 = Math.hypot(tx - cx, tz - cz);
            check(h <= rad + 1e-6, "dentro del radio");
            check(o[1] == ty, "la altura no cambia");
            if (h0 <= rad) check(o[0] == tx && o[2] == tz, "un objetivo interior no se mueve");
            else check(Math.abs((o[0] - cx) * (tz - cz) - (o[2] - cz) * (tx - cx)) < 1e-6 * h0 * h0 + 1e-6, "misma direccion");
        }
        check(!Double.isNaN(ArenaMath.clamp(5, 5, 5, 1, 5, 10)[0]), "objetivo en el centro");
        // the real map tree: crown box X80..211 Z-1350..-1230; a player at the trunk is under it, one 100 blocks away is not
        check(ArenaMath.inFootprint(152, -1288, 80, 211, -1350, -1230, 12), "tronco bajo la copa");
        check(!ArenaMath.inFootprint(152 + 150, -1288, 80, 211, -1350, -1230, 12), "lejos del arbol no");
        for (int last = -1; last < 5; last++) for (int ix = 0; ix < 2; ix++) {
            double[] w = ArenaMath.cloneWeights(ix, last); double s = 0; for (double d : w) s += d;
            check(w[2] == 0, "el clon nunca usa el rayo"); check(s > 0, "siempre hay un ataque"); if (last >= 0) check(w[last] == 0, "nunca repite");
            check(w[4] > 0 || last == 4, "el pase bajo (montarse) esta disponible");
        }
        System.out.println("ArenaSim: " + ok + " OK, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
