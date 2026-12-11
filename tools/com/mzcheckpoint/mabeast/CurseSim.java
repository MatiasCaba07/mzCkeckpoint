package com.mzcheckpoint.mabeast;

import java.util.UUID;

/**
 *   javac -d /tmp/c src/main/java/com/mzcheckpoint/mabeast/CurseBook.java tools/com/mzcheckpoint/mabeast/CurseSim.java
 *   java -cp /tmp/c com.mzcheckpoint.mabeast.CurseSim
 */
public final class CurseSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String what) {
        checks++;
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] a) {
        UUID p = UUID.randomUUID(), w1 = UUID.randomUUID(), w2 = UUID.randomUUID(), other = UUID.randomUUID();
        CurseBook b = new CurseBook();

        check(b.bite(p, w1, 1000), "el mordisco lanza una maldicion");
        check(!b.bite(p, w1, 1100), "un segundo mordisco del mismo lobo no la duplica");
        check(b.activeFor(p, 1000 + CurseBook.ACTIVATION_TICKS - 1).isEmpty(), "no se activa antes de medio dia");
        check(b.activeFor(p, 1000 + CurseBook.ACTIVATION_TICKS).size() == 1, "se activa a los 12000 ticks");
        check(b.activeFor(other, 99999).isEmpty(), "otro jugador no se ve afectado");

        // varias maldiciones
        check(b.bite(p, w2, 2000), "otro lobo lanza otra maldicion");
        check(b.boundFor(p).size() == 2, "dos maldiciones entrelazadas");
        check(b.isCaster(w1) && b.isCaster(w2) && !b.isCaster(other), "isCaster");

        // matar al lanzador rompe SOLO su maldicion
        long t = 1000 + CurseBook.ACTIVATION_TICKS + 500;
        check(b.casterDied(w1, t) == 1, "morir el lanzador rompe su maldicion");
        check(!b.isCaster(w1) && b.isCaster(w2), "el otro sigue ligado");
        check(b.activeFor(p, t).size() == 0 || b.activeFor(p, t).get(0).caster.equals(w2), "solo queda la del otro lobo");

        // lanzador perdido
        CurseBook b2 = new CurseBook();
        b2.bite(p, w1, 0);
        check(b2.activeFor(p, CurseBook.ACTIVATION_TICKS + 1).size() == 1, "activa con lanzador visto");
        b2.casterSeen(w1, 50000);
        check(b2.activeFor(p, 50000 + CurseBook.LOST_CASTER_TICKS - 1).size() == 1, "visto hace poco: sigue activa");
        check(b2.activeFor(p, 50000 + CurseBook.LOST_CASTER_TICKS).isEmpty(), "lanzador perdido 3 dias: se da por rota (anti soft-lock)");

        // tope
        CurseBook b3 = new CurseBook();
        int ok = 0;
        for (int i = 0; i < 12; i++) if (b3.bite(p, UUID.randomUUID(), i)) ok++;
        check(ok == CurseBook.MAX_PER_PLAYER, "tope de " + CurseBook.MAX_PER_PLAYER + " maldiciones por jugador");

        // Return by Death
        CurseBook r = new CurseBook();
        r.bite(p, w1, 100);            // antes del checkpoint
        r.bite(p, w2, 900);            // despues
        r.casterDied(w1, 1200);        // roto despues del checkpoint
        int[] res = r.rewind(p, 500, 2000);
        check(res[0] == 1, "RbD borra la maldicion lanzada despues del checkpoint");
        check(res[1] == 1, "RbD vuelve a ligar la que se rompio despues del checkpoint");
        check(r.isCaster(w1) && !r.isCaster(w2), "tras RbD: w1 ligado, w2 nunca existio");
        check(r.rewind(p, 500, 3000)[0] == 0, "RbD idempotente");

        // serializacion
        CurseBook s = new CurseBook();
        s.bite(p, w1, 10); s.bite(p, w2, 20); s.casterDied(w2, 30);
        CurseBook s2 = CurseBook.read(s.write());
        check(s2.all().size() == 2, "roundtrip: 2 maldiciones");
        check(s2.isCaster(w1) && !s2.isCaster(w2), "roundtrip: estado ligado/roto conservado");
        check(CurseBook.read(null).all().isEmpty(), "read(null) no falla");
        check(CurseBook.read("basura\n\t\t").all().isEmpty(), "formato desconocido se ignora");
        check(CurseBook.read("ZWC1\nmal\tlinea\n" + s.write().substring(5)).all().size() == 2, "lineas corruptas se saltan");

        // prune
        CurseBook pr = new CurseBook();
        pr.bite(p, w1, 0); pr.casterDied(w1, 10);
        pr.prune(10 + 1_000_000, 100_000);
        check(pr.all().isEmpty(), "prune elimina rotas antiguas");

        // clear
        CurseBook cl = new CurseBook(); cl.bite(p, w1, 0); cl.bite(other, w1, 0);
        check(cl.clear(p) == 1 && cl.all().size() == 1, "clear solo del jugador");

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
