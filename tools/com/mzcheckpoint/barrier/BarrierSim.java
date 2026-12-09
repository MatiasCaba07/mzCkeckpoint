package com.mzcheckpoint.barrier;

import java.util.Random;

import com.mzcheckpoint.realm.RealmRules.Phase;

/** Pure-logic checks of stage 6.2. NOT a test inside Minecraft. */
public final class BarrierSim {
    static int ok, bad;
    static void check(String name, boolean c) { if (c) ok++; else bad++; System.out.println((c ? "  OK   " : "  FALLA ") + name); }

    public static void main(String[] a) {
        SanctuaryLocation loc = SanctuaryLocation.compute(123456789L);
        BarrierGeometry g = loc.geometry();

        System.out.println("Ubicacion");
        check("misma semilla -> mismo lugar", SanctuaryLocation.compute(123456789L).cx == loc.cx && SanctuaryLocation.compute(123456789L).cz == loc.cz);
        boolean far = true, differ = false, aligned = true;
        for (long s = -500; s < 500; s++) {
            SanctuaryLocation l = SanctuaryLocation.compute(s * 7919L);
            double d = Math.hypot(l.cx, l.cz);
            far &= d >= 1750 && d <= 3050; aligned &= l.cx % 16 == 0 && l.cz % 16 == 0;
            differ |= l.cx != loc.cx;
        }
        check("1000 semillas: lejos del spawn (1750..3050) y alineado a 16", far && aligned);
        check("semillas distintas dan lugares distintos", differ);

        System.out.println("Persistencia");
        loc.markPlaced(3); loc.markPlaced(17); loc.markPlaced(99);
        SanctuaryLocation r = SanctuaryLocation.read(loc.write());
        check("guardar/leer conserva centro, radio y pilares", r != null && r.cx == loc.cx && r.cz == loc.cz && r.radius == loc.radius && r.isPlaced(3) && r.isPlaced(17) && r.placedCount() == 2);
        check("texto basura -> null (se recalcula de la semilla)", SanctuaryLocation.read("hola") == null && SanctuaryLocation.read(null) == null && SanctuaryLocation.read("") == null);
        check("archivo medio roto no lanza", SanctuaryLocation.read("ZCL1\nc\t1\nxx\np\tz\t4\n") == null);
        SanctuaryLocation r2 = SanctuaryLocation.read("ZCL1\nc\t160\t-320\t48\t24\np\t5\tabc\t-1\t24\t7\n");
        check("pilares invalidos se ignoran, validos se leen", r2 != null && r2.isPlaced(5) && r2.isPlaced(7) && r2.placedCount() == 2);

        System.out.println("Geometria y empuje");
        check("centro esta dentro, lejos esta fuera", g.inside(g.cx, g.cz) && !g.inside(g.cx + 200, g.cz));
        int bad360 = 0, badMargin = 0;
        for (int deg = 0; deg < 360; deg++) for (double depth = 0; depth < g.radius; depth += 3.7) {
            double ang = Math.toRadians(deg), rr = g.radius - 0.01 - depth;
            double x = g.cx + rr * Math.cos(ang), z = g.cz + rr * Math.sin(ang);
            if (!g.inside(x, z)) continue;
            double[] t = g.pushTarget(x, z, 1.5);
            if (g.inside(t[0], t[1])) bad360++;
            if (g.signedDistToEdge(t[0], t[1]) < 1.49) badMargin++;
        }
        check("360 angulos x profundidades: el destino SIEMPRE queda fuera", bad360 == 0);
        check("el destino queda a >= 1.5 del borde", badMargin == 0);
        double[] t0 = g.pushTarget(g.cx, g.cz, 1.5);
        check("justo en el centro tambien sale (sin NaN)", !Double.isNaN(t0[0]) && !g.inside(t0[0], t0[1]));

        // simulated walker: unauthorised player walks straight at the centre from many angles; server pushes each tick
        int entered = 0, maxPush = 0;
        for (int deg = 0; deg < 360; deg += 5) {
            double ang = Math.toRadians(deg);
            double x = g.cx + (g.radius + 30) * Math.cos(ang), z = g.cz + (g.radius + 30) * Math.sin(ang);
            PushLimiter lim = new PushLimiter(); int pushes = 0;
            for (long tick = 0; tick < 400; tick++) {
                double dx = g.cx - x, dz = g.cz - z, d = Math.hypot(dx, dz);
                x += dx / d * 0.28; z += dz / d * 0.28;                     // sprinting towards the centre
                if (g.inside(x, z)) {
                    int m = lim.onViolation(tick);
                    if (m > 0) { double[] t = g.pushTarget(x, z, 1.5 * m); x = t[0]; z = t[1]; pushes++; }
                }
                if (g.inside(x, z) && !lim.paused(tick)) entered++;
            }
            maxPush = Math.max(maxPush, pushes);
        }
        check("jugador sin permiso insistiendo desde 72 angulos: nunca queda dentro", entered == 0);
        check("empujes por intento acotados por el limitador (max " + maxPush + " en 400 ticks)", maxPush <= 60);

        System.out.println("Limitador de empujes");
        PushLimiter l = new PushLimiter();
        int first = l.onViolation(0);
        int wide = 0, paused = 0;
        for (long t = 1; t < 30; t++) { int m = l.onViolation(t); if (m == 4) wide++; if (m == 0) paused++; }
        check("primer empuje normal, luego margen ancho, luego pausa", first == 1 && wide > 0 && paused > 0);
        check("la pausa termina y vuelve a empujar", l.onViolation(30 + PushLimiter.PAUSE_TICKS + 5) == 1);
        PushLimiter l2 = new PushLimiter(); l2.onViolation(0);
        check("un empuje aislado mucho despues no escala", l2.onViolation(10_000) == 1);

        System.out.println("Brujula y pilares");
        BarrierGeometry n = new BarrierGeometry(0, -100, 48, 24);
        check("centro al norte (z negativa) desde el origen = norte", n.compass(0, 0).equals("norte"));
        check("este / sur / oeste", new BarrierGeometry(100, 0, 48, 24).compass(0, 0).equals("este") && new BarrierGeometry(0, 100, 48, 24).compass(0, 0).equals("sur") && new BarrierGeometry(-100, 0, 48, 24).compass(0, 0).equals("oeste"));
        check("noreste", new BarrierGeometry(100, -100, 48, 24).compass(0, 0).equals("noreste"));
        boolean ring = true;
        for (int i = 0; i < g.slots; i++) ring &= Math.abs(g.dist(g.slotX(i), g.slotZ(i)) - g.radius) < 1e-6 && g.nearestSlot(g.slotX(i), g.slotZ(i)) == i;
        check("los 24 pilares estan sobre el borde y se reconocen", ring);

        System.out.println("Senales por fase (cada jugador la suya)");
        Random rnd = new Random(1);
        check("fase NONE: nada", SignsModel.delayTicks(Phase.NONE, rnd) < 0 && SignsModel.pick(Phase.NONE, 500, false, rnd) == null && SignsModel.shimmer(Phase.NONE, 1) == 0);
        boolean driftEarly = false, driftLate = false, hintNear = false;
        for (int i = 0; i < 3000; i++) {
            if (SignsModel.pick(Phase.SIGNS, 800, false, rnd) == SignsModel.Sign.DRIFT || SignsModel.pick(Phase.SIGNS, 800, false, rnd) == SignsModel.Sign.HINT_TEXT) driftEarly = true;
            if (SignsModel.pick(Phase.HINTS, 800, false, rnd) == SignsModel.Sign.DRIFT) driftLate = true;
            if (SignsModel.pick(Phase.HINTS, 50, false, rnd) == SignsModel.Sign.HINT_TEXT || SignsModel.pick(Phase.HINTS, 50, false, rnd) == SignsModel.Sign.DRIFT) hintNear = true;
        }
        check("fase SIGNS no da direccion; HINTS si (y solo lejos)", !driftEarly && driftLate && !hintNear);
        check("el brillo de la barrera crece con la fase", SignsModel.shimmer(Phase.SIGNS, 3) < SignsModel.shimmer(Phase.REACTION, 3) && SignsModel.shimmer(Phase.HINTS, 30) == 0 && SignsModel.shimmer(Phase.REACTION, 30) == 2 && SignsModel.shimmer(Phase.WORTHY, 10) == 3);
        boolean slower = true;
        long sumS = 0, sumR = 0; for (int i = 0; i < 500; i++) { sumS += SignsModel.delayTicks(Phase.SIGNS, rnd); sumR += SignsModel.delayTicks(Phase.REACTION, rnd); }
        check("las senales son mas raras en fase 1 que en fase 3", sumS > sumR);
        check("susurro mas fuerte con la fase", SignsModel.whisperVolume(Phase.SIGNS) < SignsModel.whisperVolume(Phase.REACTION));

        System.out.println("\n" + (ok + bad) + " comprobaciones, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
