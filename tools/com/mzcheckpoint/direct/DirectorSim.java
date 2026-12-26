package com.mzcheckpoint.direct;

/** Pure tests of the cinematic engine (curves, tracks, paths, springs, hand-held, shots, sequences, camera guard). Run: python3 tools/run_pure_tests.py Director */
public final class DirectorSim {
    static int ok, fail;
    static void check(boolean c, String what) { if (c) ok++; else { fail++; System.out.println("[FALLA] " + what); } }
    static boolean near(double a, double b, double eps) { return Math.abs(a - b) <= eps; }

    public static void main(String[] args) {
        ease(); track(); paths(); spring(); handheld(); shots(); sequences(); guard();
        System.out.println("DirectorSim: " + ok + " OK, " + fail + " fallos");
        if (fail > 0) System.exit(1);
    }

    static void ease() {
        for (Ease e : new Ease[] {Ease.LINEAR, Ease.SMOOTH, Ease.SMOOTHER, Ease.IN, Ease.OUT}) {
            check(near(e.at(0), 0, 1e-6) && near(e.at(1), 1, 1e-6), "curva 0->0 y 1->1");
            float prev = -1; boolean mono = true;
            for (int i = 0; i <= 100; i++) { float v = e.at(i / 100f); if (v < prev - 1e-6) mono = false; prev = v; }
            check(mono, "curva monotona");
            check(near(e.at(-1), 0, 1e-6) && near(e.at(2), 1, 1e-6), "curva fuera de rango se sujeta");
        }
        check(near(Ease.SMOOTHER.at(0.5f), 0.5, 1e-6), "smoother simetrica");
        check(near(Ease.bezier(0.25, 0.1, 0.25, 1.0).at(0.5f), 0.8024, 0.005), "bezier CSS 'ease' en 0.5");
        Ease lin = Ease.bezier(1.0 / 3, 1.0 / 3, 2.0 / 3, 2.0 / 3);
        for (int i = 0; i <= 10; i++) check(near(lin.at(i / 10f), i / 10f, 1e-3), "bezier lineal");
    }

    static void track() {
        Track t = Track.scalar().key(1, 10).key(3, 30, Ease.LINEAR).key(5, 20);
        check(t.at(0) == 10 && t.at(9) == 20, "track sujeta los extremos");
        check(near(t.at(1), 10, 1e-6) && near(t.at(3), 30, 1e-6) && near(t.at(5), 20, 1e-6), "track pasa por las claves");
        check(near(t.at(2), 20, 1e-4) , "easing lineal hacia la clave siguiente");
        check(t.at(1.25f) < 10 + 20 * 0.25f, "smoother arranca mas lento que lineal");
        Track a = Track.angle().key(0, 350).key(2, 10);
        float mid = a.at(1); check(near(Math.abs(Pose.angleDiff(mid, 0)), 0, 1e-3), "angulo 350->10 pasa por 0");
        boolean threw = false; try { Track.scalar().key(1, 0).key(1, 1); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "claves repetidas se rechazan");
    }

    static void paths() {
        double[][] w = {{0, 0, 0}, {4, 1, 0}, {5, 3, 6}, {-2, 2, 10}};
        Spline s = new Spline(w);
        double[] p = new double[3];
        for (double[] wp : w) {
            double best = 1e9;
            for (int i = 0; i <= 2000; i++) { s.at(i / 2000f, p); best = Math.min(best, Math.sqrt(sq(p[0] - wp[0]) + sq(p[1] - wp[1]) + sq(p[2] - wp[2]))); }
            check(best < 0.03, "la spline pasa por cada punto de control (" + best + ")");
        }
        s.at(0, p); check(near(p[0], 0, 1e-6) && near(p[2], 0, 1e-6), "spline empieza en el primer punto");
        s.at(1, p); check(near(p[0], -2, 1e-6) && near(p[2], 10, 1e-6), "spline termina en el ultimo punto");
        // velocidad constante con la curva lineal: pasos iguales de f -> distancias iguales
        double[] prev = new double[3], cur = new double[3]; s.at(0, prev); double dmin = 1e9, dmax = 0;
        for (int i = 1; i <= 100; i++) { s.at(i / 100f, cur); double d = Math.sqrt(sq(cur[0] - prev[0]) + sq(cur[1] - prev[1]) + sq(cur[2] - prev[2])); dmin = Math.min(dmin, d); dmax = Math.max(dmax, d); System.arraycopy(cur, 0, prev, 0, 3); }
        check(dmax / dmin < 1.06, "spline reparametrizada por longitud de arco (" + dmax / dmin + ")");
        s.at(1f, prev); s.at(1.2f, cur);
        check(near(Math.sqrt(sq(cur[0] - prev[0]) + sq(cur[1] - prev[1]) + sq(cur[2] - prev[2])), 0.2 * s.length(), 0.01 * s.length()), "fuera de 0..1 sigue recto por la tangente");
        s.at(-0.1f, cur); s.at(0f, prev);
        check(near(Math.sqrt(sq(cur[0] - prev[0]) + sq(cur[1] - prev[1]) + sq(cur[2] - prev[2])), 0.1 * s.length(), 0.01 * s.length()), "extension hacia atras");
        boolean threw = false; try { new Spline(new double[][] {{0, 0, 0}}); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "spline necesita 2 puntos");
        Orbit o = new Orbit(10, 5, -3, 6, 6, 0, 90, 2, 2);
        boolean rad = true; for (int i = 0; i <= 20; i++) { o.at(i / 20f, p); if (!near(Math.hypot(p[0] - 10, p[2] + 3), 6, 1e-9) || !near(p[1], 7, 1e-9)) rad = false; }
        check(rad, "orbita: radio y altura constantes");
        o.at(0, p); check(near(p[0], 10, 1e-9) && near(p[2], 3, 1e-9), "orbita angulo 0 = sur del centro");
    }

    static double sq(double v) { return v * v; }

    static void spring() {
        double[] tgt = {1, 0, 0}, out = new double[3];
        Spring3 crit = new Spring3(4, 1.0); crit.step(0, new double[] {0, 0, 0}, out);
        double max = 0; for (int i = 0; i < 600; i++) { crit.step(1 / 60.0, tgt, out); max = Math.max(max, out[0]); }
        check(max <= 1 + 1e-9, "resorte critico no rebasa");
        check(near(out[0], 1, 0.001), "resorte critico converge");
        Spring3 under = new Spring3(4, 0.4); under.step(0, new double[] {0, 0, 0}, out); max = 0;
        for (int i = 0; i < 600; i++) { under.step(1 / 60.0, tgt, out); max = Math.max(max, out[0]); }
        check(max > 1.05, "resorte subamortiguado rebasa un poco");
        Spring3 over = new Spring3(4, 2.0); over.step(0, new double[] {0, 0, 0}, out); max = 0;
        for (int i = 0; i < 1200; i++) { over.step(1 / 60.0, tgt, out); max = Math.max(max, out[0]); }
        check(max <= 1 + 1e-9 && near(out[0], 1, 0.01), "resorte sobreamortiguado converge sin rebasar");
        Spring3 a = new Spring3(5, 0.7), b = new Spring3(5, 0.7); double[] oa = new double[3], ob = new double[3];
        a.step(0, new double[] {0, 0, 0}, oa); b.step(0, new double[] {0, 0, 0}, ob);
        for (int i = 0; i < 60; i++) a.step(1 / 60.0, tgt, oa);
        for (int i = 0; i < 30; i++) b.step(1 / 30.0, tgt, ob);
        check(near(oa[0], ob[0], 1e-9), "independiente de los fps (60 vs 30)");
        Spring3 f = new Spring3(4, 1); f.step(0.1, new double[] {7, 8, 9}, out);
        check(out[0] == 7 && out[1] == 8 && out[2] == 9, "arranca exactamente en el objetivo");
        boolean threw = false; try { new Spring3(0, 1); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "omega <= 0 se rechaza");
    }

    static void handheld() {
        Handheld h = new Handheld(0.3, 1, 42, 0, 1), h2 = new Handheld(0.3, 1, 42, 0, 1), h3 = new Handheld(0.3, 1, 43, 0, 1);
        double[] a = new double[3], p = new double[3], a2 = new double[3], p2 = new double[3], a3 = new double[3], p3 = new double[3];
        boolean det = true, bounded = true, differs = false; double maxStep = 0, prev = 0;
        for (int i = 0; i < 2000; i++) {
            double t = i / 60.0; h.sample(t, a, p); h2.sample(t, a2, p2); h3.sample(t, a3, p3);
            if (a[0] != a2[0] || p[1] != p2[1]) det = false;
            if (Math.abs(a[0]) > 0.3 * 1.0 + 1e-9 || Math.abs(a[1]) > 0.3 + 1e-9 || Math.abs(a[2]) > 0.3 + 1e-9) bounded = false;
            if (a[0] != a3[0]) differs = true;
            if (i > 0) maxStep = Math.max(maxStep, Math.abs(a[0] - prev)); prev = a[0];
        }
        check(det, "handheld determinista"); check(bounded, "handheld acotado por la intensidad"); check(differs, "otra semilla, otro vaiven");
        check(maxStep < 0.02, "handheld suave entre cuadros (" + maxStep + ")");
        Handheld.NONE.sample(1.0, a, p); check(a[0] == 0 && a[1] == 0 && a[2] == 0 && p[0] == 0, "handheld NONE no mueve");
        Handheld tr = new Handheld(0.1, 1, 7, 1.0, 1.0);
        double m0 = 0, m1 = 0;
        for (int i = 0; i < 120; i++) { tr.sample(i / 60.0, a, p); m0 = Math.max(m0, Math.abs(a[0])); }
        for (int i = 0; i < 120; i++) { tr.sample(10 + i / 60.0, a, p); m1 = Math.max(m1, Math.abs(a[0])); }
        check(m0 > 2 * m1, "el trauma decae con el tiempo (" + m0 + " vs " + m1 + ")");
    }

    static Shot line(float dur, double x0, double x1) {
        return Shot.on(dur, new Spline(new double[] {x0, 0, 0}, new double[] {x1, 0, 0})).ease(Ease.LINEAR).aimTracks(Track.angle().key(0, 0), Track.angle().key(0, 0));
    }

    static void shots() {
        Shot s = line(4, 0, 8); Pose p = new Pose();
        s.pose(2, p); check(near(p.x, 4, 1e-6), "shot lineal: mitad del camino");
        s.pose(5, p); check(near(p.x, 10, 1e-4), "shot lineal sigue con la misma velocidad pasado el final");
        Shot e = Shot.on(4, new Spline(new double[] {0, 0, 0}, new double[] {8, 0, 0}));       // SMOOTHER: velocidad cero en los extremos
        e.pose(4, p); double x4 = p.x; e.pose(4.5f, p); check(near(p.x, x4, 1e-3), "con smoother el final no se extrapola (velocidad cero)");
        // aim con objetivo vivo y resorte
        double[] tg = {0, 0, 10};
        Shot aim = Shot.on(10, new Spline(new double[] {0, 0, 0}, new double[] {0, 0, 1})).aimAt(o -> System.arraycopy(tg, 0, o, 0, 3), 0, 0, 0, 5, 1.0);
        aim.pose(0, p); check(near(p.yaw, 0, 0.5), "aim: mira al objetivo (+z = yaw 0)");
        tg[0] = -10;                                                                              // el objetivo salta a un lado
        aim.pose(0.016f, p); float early = p.yaw;
        for (int i = 2; i < 200; i++) aim.pose(i * 0.016f, p);
        check(Math.abs(early) < 10 && Math.abs(p.yaw) > 30, "aim suavizado: no salta, converge despues (" + early + " -> " + p.yaw + ")");
        aim.pose(0, p); check(near(p.yaw, Pose.angleDiff(0, p.yaw), 1e-6), "ir hacia atras reinicia el resorte sin romper");
        Shot f = line(4, 0, 1).fov(Track.scalar().key(0, 60).key(4, 40)).roll(Track.scalar().key(0, 0).key(4, 5));
        f.pose(0, p); check(near(p.fov, 60, 1e-6) && near(p.roll, 0, 1e-6), "fov y roll al inicio");
        f.pose(4, p); check(near(p.fov, 40, 1e-6) && near(p.roll, 5, 1e-6), "fov y roll al final");
        boolean threw = false; try { Shot.on(0, new Spline(new double[] {0, 0, 0}, new double[] {1, 0, 0})); } catch (IllegalArgumentException x) { threw = true; }
        check(threw, "duracion 0 se rechaza");
        Pose a = new Pose(), b = new Pose(), o = new Pose(); a.yaw = 350; b.yaw = 10; a.fov = 40; b.fov = 90; a.x = 0; b.x = 10;
        Pose.blend(a, b, 0.5f, o); check(near(Math.abs(Pose.angleDiff(o.yaw, 0)), 0, 1e-4) && near(o.x, 5, 1e-9) && near(o.fov, 60, 1e-3), "blend: angulo corto, fov geometrico (" + o.fov + ")");
    }

    static void sequences() {
        Shot a = line(4, 0, 4), b = line(4, 10, 14), c = line(4, 20, 24);
        Sequence seq = Sequence.begin().shot(a).morph(1f, Ease.SMOOTHER).shot(b).cut().shot(c).bars(Track.scalar().key(0, 0).key(1, 0.1f)).build();
        check(near(seq.total(), 12, 1e-6) && seq.shotCount() == 3, "duracion total y numero de planos");
        Sequence.Frame fr = new Sequence.Frame(); Pose prev = new Pose(); double maxJump = 0;
        seq.sample(0, fr); check(near(fr.pose.x, 0, 1e-6) && fr.shot == 0, "empieza en el primer plano");
        // morph centrado en t=4: ventana 3.5..4.5; sin saltos entre cuadros
        seq.sample(3.49f, fr); prev.set(fr.pose);
        for (float t = 3.5f; t <= 4.5f; t += 1f / 120) { seq.sample(t, fr); maxJump = Math.max(maxJump, Math.abs(fr.pose.x - prev.x)); prev.set(fr.pose); }
        check(maxJump < 0.4, "morph continuo, sin saltos (" + maxJump + ")");
        seq.sample(3.5f, fr); double x0 = fr.pose.x; seq.sample(4.5f, fr); check(near(fr.pose.x, 10.5, 1e-3) && near(x0, 3.5, 1e-3), "morph: mezcla de A hacia B");
        seq.sample(4.0f, fr); check(near(fr.pose.x, (4 + 10) / 2.0, 1e-3), "morph: a mitad de ventana, mitad de peso");
        seq.sample(7.999f, fr); double before = fr.pose.x; seq.sample(8.001f, fr);
        check(Math.abs(fr.pose.x - before) > 5 && fr.shot == 2, "corte seco entre B y C");
        check(near(seq.total(), 12, 1e-6), "total estable");
        seq.sample(0.5f, fr); check(near(fr.bars, 0.05, 1e-3) || fr.bars > 0.0, "barras animadas");
        seq.sample(2f, fr); check(near(fr.bars, 0.1, 1e-6), "barras llegan a su valor");
        seq.sample(20f, fr); check(fr.done && near(fr.pose.x, 24 + 8, 1e-6) == false, "pasado el final: terminado");
        Sequence fl = Sequence.begin().shot(line(3, 0, 1)).flash(0.4f, 0xFFFFFF, 0.6f).shot(line(3, 5, 6)).dip(0.6f, 0x000000).shot(line(3, 9, 10)).build();
        fl.sample(3f, fr); check(near(fr.overlayAlpha, 0.6, 1e-3) && fr.overlayRgb == 0xFFFFFF, "flash: pico en el corte");
        fl.sample(2.5f, fr); check(fr.overlayAlpha == 0f, "flash: fuera de su ventana no hay overlay");
        fl.sample(6f, fr); check(near(fr.overlayAlpha, 1, 1e-3) && fr.overlayRgb == 0, "dip: negro total en el corte");
        fl.sample(5.8f, fr); double a1 = fr.overlayAlpha; fl.sample(5.9f, fr); check(fr.overlayAlpha > a1, "dip: oscurece al acercarse");
        boolean t1 = false, t2 = false, t3 = false;
        try { Sequence.begin().build(); } catch (IllegalStateException e) { t1 = true; }
        try { Sequence.begin().morph(1f, Ease.LINEAR); } catch (IllegalStateException e) { t2 = true; }
        try { Sequence.begin().shot(line(1, 0, 1)).morph(3f, Ease.LINEAR).shot(line(1, 0, 1)).build(); } catch (IllegalStateException e) { t3 = true; }
        check(t1 && t2 && t3, "validaciones del constructor de secuencias");
        // todos los cuadros muestreables en orden creciente y tambien al reves (seek) sin excepciones
        boolean okSeek = true; try { for (float t = 12; t >= 0; t -= 0.05f) seq.sample(t, fr); for (float t = 0; t <= 12; t += 0.05f) seq.sample(t, fr); } catch (Throwable x) { okSeek = false; }
        check(okSeek, "muestrear hacia adelante y atras no falla");
    }

    static void guard() {
        double[] anchor = {0.5, 64.5, 0.5}, cam = {10.5, 64.5, 0.5};
        CameraGuard.Solid wall = (x, y, z) -> x >= 5;
        check(CameraGuard.pullBack(anchor, cam, wall, 0.3) && cam[0] < 5 - 0.29 && cam[0] > 3, "la camara se frena antes de la pared (" + cam[0] + ")");
        double[] cam2 = {3.5, 64.5, 0.5}; check(!CameraGuard.pullBack(anchor, cam2, wall, 0.3) && cam2[0] == 3.5, "camara libre no se mueve");
        double[] cam3 = {7.5, 64.5, 0.5};
        CameraGuard.Solid cellOnly = (x, y, z) -> x == 7;
        check(CameraGuard.pullBack(anchor, cam3, cellOnly, 0.3) && cam3[0] < 7, "camara dentro de un bloque se saca");
        CameraGuard.Solid unloaded = (x, y, z) -> (x >> 4) >= 1;                                  // chunk no cargado = solido
        double[] cam4 = {40.5, 64.5, 0.5}; CameraGuard.pullBack(anchor, cam4, unloaded, 0.3);
        check(cam4[0] < 16, "no se sale del area cargada (" + cam4[0] + ")");
        double[] same = {0.5, 64.5, 0.5}; check(!CameraGuard.pullBack(anchor, same, wall, 0.3), "camara en el ancla no falla");
    }
}
