package com.mzcheckpoint.cinematic;

/** Offline checks of PropMath (parasol sway). python3 tools/run_pure_tests.py Prop */
public final class PropSim {
    static int fails, ok;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-9; }

    public static void main(String[] a) {
        double[] id = PropMath.quat(new double[] { 0, 0, 0 });
        check(id[3] == 1 && id[0] == 0 && id[1] == 0 && id[2] == 0, "rotacion nula = identidad");
        double[] P = { 0.5, 134, 1.5 }, O = { 3, 134, -1 };
        double[] t0 = PropMath.pivotTranslation(id, P, O);
        check(near(t0[0], 0) && near(t0[1], 0) && near(t0[2], 0), "sin rotacion no hay traslacion (el bloque vuelve exacto a su sitio)");
        double[] r = { 0.04, 0, -0.03 }, q = PropMath.quat(r);
        check(near(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3], 1), "cuaternion unitario");
        // the pivot is a fixed point: a display at P does not move
        double[] tp = PropMath.pivotTranslation(q, P, P);
        check(near(tp[0], 0) && near(tp[1], 0) && near(tp[2], 0), "el pivote no se mueve");
        // rigid: world point of a display = O + T + R v must equal P + R (O + v - P) for any v
        for (double[] v : new double[][] { { 0, 0, 0 }, { 1, 1, 1 }, { 0.5, 0, 1 } }) {
            double[] T = PropMath.pivotTranslation(q, P, O), rv = PropMath.rotate(q, v);
            double[] got = { O[0] + T[0] + rv[0], O[1] + T[1] + rv[1], O[2] + T[2] + rv[2] };
            double[] w = PropMath.rotate(q, new double[] { O[0] + v[0] - P[0], O[1] + v[1] - P[1], O[2] + v[2] - P[2] });
            check(near(got[0], P[0] + w[0]) && near(got[1], P[1] + w[1]) && near(got[2], P[2] + w[2]), "giro rigido alrededor del pivote");
        }
        // a quarter turn about Y sends +X to -Z (sanity of the rotation convention)
        double[] qy = PropMath.quat(new double[] { 0, Math.PI / 2, 0 }), vx = PropMath.rotate(qy, new double[] { 1, 0, 0 });
        check(near(vx[0], 0) && near(vx[2], -1), "convencion de giro (regla de la mano derecha)");
        // sway: starts at rest, bounded, eased, never a fixed rhythm
        double[] s0 = PropMath.sway(0);
        check(s0[0] == 0 && s0[2] == 0, "el vaiven arranca quieto");
        double max = 0; boolean moved = false;
        for (long t = 0; t < 20 * 60; t++) {
            double[] s = PropMath.sway(t);
            double m = Math.hypot(s[0], s[2]); max = Math.max(max, m); if (m > PropMath.SWAY_MAX * 0.5) moved = true;
            check(s[1] == 0, "sin giro sobre el eje vertical");
        }
        check(max <= PropMath.SWAY_MAX * 1.42 + 1e-9, "inclinacion acotada " + max);
        check(moved, "el vaiven llega a moverse de verdad");
        // finial displacement stays small (about 3 blocks above the pivot)
        double[] top = PropMath.pivotTranslation(PropMath.quat(new double[] { PropMath.SWAY_MAX, 0, 0 }), P, new double[] { 0.5, 137, 1.5 });
        check(Math.hypot(top[0], top[2]) < 0.3 && Math.hypot(top[0], top[2]) > 0.05, "desplazamiento del remate visible pero sutil " + Math.hypot(top[0], top[2]));
        System.out.println(ok + " OK, " + fails + " fallos");
        if (fails > 0) System.exit(1);
    }
}
