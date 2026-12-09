package com.mzcheckpoint.barrier;

import com.mzcheckpoint.barrier.SiteRules.Choice;
import com.mzcheckpoint.barrier.SiteRules.Terrain;

/** Pure-logic checks of site validation (6.3a). NOT a test inside Minecraft: real terrain sampling is only verifiable in game. */
public final class SiteSim {
    static int ok, bad;
    static void check(String n, boolean c) { if (c) ok++; else bad++; System.out.println((c ? "  OK   " : "  FALLA ") + n); }

    interface F { int at(int x, int z); }
    static Terrain t(F surface, F floor) {
        return new Terrain() {
            public int surface(int x, int z) { return surface.at(x, z); }
            public int floor(int x, int z) { return floor.at(x, z); }
            public int seaLevel() { return 63; }
        };
    }

    public static void main(String[] a) {
        Terrain flat = t((x, z) -> 70, (x, z) -> 70);
        check("llanura a y=70: apta", SiteRules.evaluate(flat, 0, 0, 48).ok());
        Terrain ocean = t((x, z) -> 63, (x, z) -> 40);
        check("oceano: rechazado por agua", !SiteRules.evaluate(ocean, 0, 0, 48).ok() && SiteRules.evaluate(ocean, 0, 0, 48).reason().startsWith("agua"));
        Terrain cliff = t((x, z) -> x < 0 ? 70 : 110, (x, z) -> x < 0 ? 70 : 110);
        check("acantilado de 40: rechazado", !SiteRules.evaluate(cliff, 0, 0, 48).ok());
        Terrain peak = t((x, z) -> 200, (x, z) -> 200);
        check("meseta a y=200: rechazada", !SiteRules.evaluate(peak, 0, 0, 48).ok());
        Terrain coast = t((x, z) -> 64, (x, z) -> 64);
        check("playa a nivel del mar: rechazada", !SiteRules.evaluate(coast, 0, 0, 48).ok());
        Terrain smallPond = t((x, z) -> 70, (x, z) -> (x == 16 && z == 16) ? 66 : 70);
        check("un estanque diminuto no descarta (<4%)", SiteRules.evaluate(t((x, z) -> (x == 16 && z == 16) ? 70 : 70, (x, z) -> 70), 0, 0, 48).ok());
        check("una sola muestra mojada de 49: aun apta", SiteRules.evaluate(t((x, z) -> (x == 16 && z == 16) ? 71 : 70, (x, z) -> 70), 0, 0, 48).ok());

        System.out.println("Eleccion");
        int moved = 0, allOcean = 0; boolean det = true, dist = true, aligned = true, fitWhenPossible = true;
        for (long s = -300; s < 300; s++) {
            long seed = s * 104729L + 17;
            SanctuaryLocation c0 = SanctuaryLocation.compute(seed);
            // el primer candidato cae en oceano; el resto es tierra firme
            Terrain w = t((x, z) -> (Math.abs(x - c0.cx) < 120 && Math.abs(z - c0.cz) < 120) ? 63 : 72,
                          (x, z) -> (Math.abs(x - c0.cx) < 120 && Math.abs(z - c0.cz) < 120) ? 40 : 72);
            Choice ch = SiteRules.choose(seed, w, 48), ch2 = SiteRules.choose(seed, w, 48);
            det &= ch.loc().cx == ch2.loc().cx && ch.loc().cz == ch2.loc().cz && ch.attempt() == ch2.attempt();
            double d = Math.hypot(ch.loc().cx, ch.loc().cz);
            dist &= d >= 1750 && d <= 3050; aligned &= ch.loc().cx % 16 == 0 && ch.loc().cz % 16 == 0;
            if (ch.attempt() > 0) moved++;
            fitWhenPossible &= ch.fit() && ch.attempt() > 0;
        }
        check("candidato 0 en oceano: siempre se elige otro apto (600 semillas)", fitWhenPossible && moved == 600);
        check("misma semilla y terreno -> misma eleccion", det);
        check("todos los candidatos siguen a 1800..3000 del origen y alineados a 16", dist && aligned);
        Terrain sea = t((x, z) -> 63, (x, z) -> 30);
        Choice worst = SiteRules.choose(99L, sea, 48);
        check("mundo todo oceano: devuelve igualmente un lugar (el menos malo), sin fallar", worst != null && !worst.fit());
        check("candidato 0 coincide con compute()", SanctuaryLocation.candidate(5L, 0).cx == SanctuaryLocation.compute(5L).cx);
        boolean distinct = SanctuaryLocation.candidate(5L, 1).cx != SanctuaryLocation.candidate(5L, 0).cx || SanctuaryLocation.candidate(5L, 1).cz != SanctuaryLocation.candidate(5L, 0).cz;
        check("candidatos distintos entre si", distinct);
        Terrain boom = t((x, z) -> { throw new IllegalStateException("x"); }, (x, z) -> 70);
        check("error al muestrear: no se propaga", SiteRules.choose(1L, boom, 4) != null);

        System.out.println("Persistencia");
        SanctuaryLocation l = SanctuaryLocation.candidate(7L, 3); l.markValidated(3, 12); l.markPlaced(4);
        SanctuaryLocation r = SanctuaryLocation.read(l.write());
        check("validado/intento/penalizacion/pilares sobreviven", r != null && r.isValidated() && r.attempt() == 3 && r.penalty() == 12 && r.isPlaced(4) && r.cx == l.cx);
        check("archivo 6.2 SIN pilares: se valida otra vez", !SanctuaryLocation.read("ZCL1\nc\t160\t-320\t48\t24\np\n").isValidated());
        check("archivo 6.2 CON pilares: no se mueve (queda validado)", SanctuaryLocation.read("ZCL1\nc\t160\t-320\t48\t24\np\t5\t7\n").isValidated());
        check("linea v rota: no lanza", SanctuaryLocation.read("ZCL1\nc\t160\t-320\t48\t24\nv\tx\np\n") != null);
        System.out.println(ok + " comprobaciones, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
