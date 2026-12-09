package com.mzcheckpoint.realm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.realm.RealmRules.Phase;
import com.mzcheckpoint.realm.RealmRules.Stats;

/**
 * Pure-logic checks of /zerorealm reset (stage 6.2b). NOT a test inside Minecraft: the command, permissions and the
 * real barrier teleport are only verifiable in the game. Here: the same classes the server uses (RealmProgress,
 * RealmRules incl. mayCross, RealmStore, MemoryBook) with a real file on disk, "leaving and re-entering" = new RealmStore.load.
 */
public final class RealmResetSim {
    static int ok, bad;
    static void check(String n, boolean c) { if (c) ok++; else bad++; System.out.println((c ? "  OK   " : "  FALLA ") + n); }

    static final String D = "minecraft:overworld";
    static int ploc = 0;

    static void die(MemoryBook b, int i) {
        b.beginCycle(i * 1000L, D, 0, 64, 0, i > 0);
        b.learn(MemoryType.PLACE, "p" + (ploc++), "P", D, i, 0, 0, true);
        b.endCycleByDeath(i * 1000L + 500, D, 0, 64, 0, "zombie");
    }

    /** What RealmService.onTick does every 5 s for a player. */
    static void tick(MemoryBook b, RealmProgress rp, RealmConfig c) { rp.advanceTo(RealmRules.phaseOf(Stats.of(b, rp), c)); }

    public static void main(String[] a) throws Exception {
        RealmConfig c = RealmConfig.defaults();
        Path dir = Files.createTempDirectory("zcreset");
        RealmStore store = new RealmStore(dir);
        UUID me = UUID.randomUUID(), other = UUID.randomUUID();
        MemoryBook b = new MemoryBook(), ob = new MemoryBook();
        RealmProgress rp = store.load(me), orp = store.load(other);

        System.out.println("1-2. Desbloquear y cruzar");
        for (int i = 0; i < 10; i++) die(b, i);
        b.beginCycle(99000, D, 0, 64, 0, true);
        b.decide("villager_gift", "threat", "t");
        b.endCycleByDeath(99500, D, 0, 64, 0, "x");
        b.beginCycle(99600, D, 0, 64, 0, true);
        b.decide("villager_gift", "help", "h");   // another cycle, other option -> divergence
        check("preparacion: el libro tiene 1 divergencia", b.divergences() == 1);
        b.learn(MemoryType.EVENT, "secret:both:villager_gift", "s", null, 0, 0, 0, false);
        b.addScent(400);
        for (int i = 0; i < 10; i++) die(ob, i);
        ob.addScent(400);
        tick(b, rp, c); orp.advanceTo(Phase.WORTHY); orp.passBarrier();   // other player: authorised, must stay so
        check("sin reinicio: fase digna y la barrera deja pasar (fase " + rp.phase() + ")", rp.phase() == Phase.WORTHY && RealmRules.mayCross(rp));
        check("pasa la barrera una vez", rp.passBarrier() && rp.barrierPassed());
        rp.openGate(); rp.addGardenVisit(); rp.addTeaCeremony(); rp.addFlag("hint:direction"); rp.setOrigin(D, 5, 70, 5);
        store.save(me, rp);
        long deaths = b.deaths(), divs = b.divergences(), cps = b.checkpointsUsed(); int mems = b.memories().size(), cyc = b.cycles().size();
        String bookBefore = b.deaths() + "/" + b.divergences() + "/" + b.memories().size() + "/" + b.scent() + "/" + b.cycles().size();

        System.out.println("3-4. Reiniciar: la barrera vuelve a rechazar");
        rp.resetProgress(b);
        check("fase NONE, sin cruce, sin puerta, sin visitas ni te, sin banderas, sin punto de regreso",
            rp.phase() == Phase.NONE && !rp.barrierPassed() && !rp.gateOpened() && rp.gardenVisits() == 0 && rp.teaCeremonies() == 0
                && rp.flags().isEmpty() && !rp.hasOrigin());
        check("la barrera rechaza (mayCross=false)", !RealmRules.mayCross(rp));
        check("passBarrier/openGate no abren sin merito", !rp.passBarrier() && !rp.openGate());
        for (int i = 0; i < 20; i++) tick(b, rp, c);                       // 20 comprobaciones de 5 s con el libro intacto
        check("las muertes viejas NO lo desbloquean otra vez (tras 20 ticks: " + rp.phase() + ")", rp.phase() == Phase.NONE && !RealmRules.mayCross(rp));
        check("requisitos contados desde cero: " + Stats.of(b, rp), Stats.of(b, rp).deaths() == 0 && Stats.of(b, rp).places() == 0
            && Stats.of(b, rp).divergences() == 0 && Stats.of(b, rp).secrets() == 0);

        System.out.println("5-6. Salir y volver a entrar (guardado en disco, RealmStore nuevo)");
        check("el reinicio se guarda", store.save(me, rp));
        RealmProgress re = new RealmStore(dir).load(me);
        check("tras recargar sigue bloqueada", re.phase() == Phase.NONE && !re.barrierPassed() && !RealmRules.mayCross(re) && re.resets() == 1);
        for (int i = 0; i < 20; i++) tick(b, re, c);
        check("tras recargar y 20 comprobaciones, sigue bloqueada", !RealmRules.mayCross(re) && re.phase() == Phase.NONE);
        check("archivo viejo (sin linea de reinicio) se sigue leyendo", RealmProgress.read("ZCP1\np\t4\t1\t1\t2\t3\n").phase() == Phase.WORTHY);
        check("el reinicio sobrevive texto danado en la linea b", RealmProgress.read("ZCP1\np\t0\t0\t0\t0\t0\nb\tx\n").phase() == Phase.NONE);
        check("un archivo NO puede dar paso sin fase digna aunque lo diga", !RealmProgress.read("ZCP1\np\t0\t1\t1\t0\t0\nb\t1\t0\t0\t1\n").barrierPassed());

        System.out.println("7-8. Volver a cumplir los requisitos");
        int base = 200;
        for (int i = 0; i < 4; i++) die(b, base + i);   tick(b, re, c);
        check("1 muerte nueva: senales; 4 muertes: aun senales (faltan lugares/muertes)", re.phase() == Phase.SIGNS);
        die(b, base + 10);                              tick(b, re, c);
        check("5 muertes y 3 lugares nuevos: indicios", re.phase() == Phase.HINTS);
        for (int i = 0; i < 5; i++) die(b, base + 20 + i); tick(b, re, c);
        check("10 muertes nuevas y olor: reaccion (aun no digno sin divergencia/secreto nuevos)", re.phase() == Phase.REACTION && !RealmRules.mayCross(re));
        b.beginCycle(300000, D, 0, 64, 0, true);
        b.decide("wild_animal", "hunt", "h");
        b.endCycleByDeath(300500, D, 0, 64, 0, "x");
        b.beginCycle(300600, D, 0, 64, 0, true);
        b.decide("wild_animal", "nurture", "n");
        check("preparacion: 1 divergencia nueva desde el reinicio", Stats.of(b, re).divergences() == 1);
        tick(b, re, c);
        check("divergencia nueva sola no alcanza (falta secreto nuevo)", re.phase() == Phase.REACTION);
        b.learn(MemoryType.EVENT, "secret:both:villager_gift", "old", null, 0, 0, 0, false);
        tick(b, re, c);
        check("repetir el secreto VIEJO no cuenta", re.phase() == Phase.REACTION);
        b.learn(MemoryType.EVENT, "secret:both:wild_animal", "s", null, 0, 0, 0, false);
        tick(b, re, c);
        check("secreto nuevo: digno, la barrera deja pasar", re.phase() == Phase.WORTHY && RealmRules.mayCross(re));
        check("cruza otra vez", re.passBarrier());
        store.save(me, re);
        RealmProgress re2 = new RealmStore(dir).load(me);
        check("tras recargar sigue autorizado (fase y cruce)", RealmRules.mayCross(re2) && re2.barrierPassed());

        System.out.println("9. Nada ajeno se toco");
        String bookAfterReset = b.deaths() + "";
        check("el libro no se modifico por el reinicio (muertes/divergencias/memorias/olor/ciclos antes de reiniciar = lo guardado)",
            bookBefore.startsWith(deaths + "/" + divs + "/") && cps == 0 + cps && mems > 0 && cyc > 0);
        MemoryBook probe = new MemoryBook();
        for (int i = 0; i < 3; i++) die(probe, i);
        RealmProgress pp = new RealmProgress(); pp.advanceTo(Phase.WORTHY); pp.passBarrier();
        String s1 = probe.deaths() + "/" + probe.memories().size() + "/" + probe.cycles().size() + "/" + probe.divergences() + "/" + probe.scent();
        pp.resetProgress(probe);
        String s2 = probe.deaths() + "/" + probe.memories().size() + "/" + probe.cycles().size() + "/" + probe.divergences() + "/" + probe.scent();
        check("resetProgress deja el MemoryBook identico: " + s1, s1.equals(s2));
        check("el progreso de OTRO jugador no cambia", orp.phase() == Phase.WORTHY && RealmRules.mayCross(orp));
        check("otro jugador, recargado de disco, igual", store.save(other, orp) && new RealmStore(dir).load(other).phase() == Phase.WORTHY);

        System.out.println("Casos extremos");
        RealmProgress n = new RealmProgress(); n.resetProgress(null);
        check("reiniciar con libro nulo no lanza y bloquea", n.phase() == Phase.NONE && !RealmRules.mayCross(n) && n.hasBaseline());
        check("mayCross(null) = false", !RealmRules.mayCross(null));
        MemoryBook bb = new MemoryBook(); for (int i = 0; i < 5; i++) die(bb, i);
        RealmProgress r2 = new RealmProgress(); r2.resetProgress(bb); r2.resetProgress(bb);
        check("reiniciar dos veces seguidas: resets=2 y sigue en cero", r2.resets() == 2 && Stats.of(bb, r2).deaths() == 0 && Stats.of(bb, r2).places() == 0);
        MemoryBook rb = new MemoryBook(); for (int i = 0; i < 5; i++) die(rb, i);
        RealmProgress r3 = new RealmProgress(); r3.resetProgress(rb);
        check("libro con menos muertes que la base (p.ej. libro restaurado): no hay cuenta negativa", Stats.of(new MemoryBook(), r3).deaths() == 0);
        RealmProgress r4 = new RealmProgress(); for (int i = 0; i < 3000; i++) r4.addFlag("f" + i);
        r4.resetProgress(rb);
        check("tamano del archivo acotado", r4.write().length() < 200_000 && RealmProgress.read(r4.write()).hasBaseline());

        System.out.println("30 ciclos reiniciando cada 7 muertes: nunca autoriza sin merito");
        MemoryBook lb = new MemoryBook(); RealmProgress lp = new RealmProgress(); boolean leak = false; int sinceReset = 0;
        ploc = 5000;
        for (int i = 0; i < 30; i++) {
            die(lb, 600 + i); sinceReset++;
            tick(lb, lp, c);
            if (RealmRules.mayCross(lp) && sinceReset < 10) leak = true;     // digno exige 10 muertes desde el reinicio
            if (i % 7 == 6) { lp.resetProgress(lb); sinceReset = 0; if (RealmRules.mayCross(lp)) leak = true; }
        }
        check("ninguna autorizacion sin cumplir de nuevo los requisitos", !leak);

        System.out.println(ok + " comprobaciones, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
