package com.mzcheckpoint.realm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.realm.RealmRules.Phase;
import com.mzcheckpoint.realm.RealmRules.Stats;

/** javac -d /tmp/r -sourcepath src/main/java tools/com/mzcheckpoint/realm/RealmSim.java && java -cp /tmp/r com.mzcheckpoint.realm.RealmSim */
public final class RealmSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String what) { checks++; System.out.println((ok ? "  OK   " : "  FAIL ") + what); if (!ok) failures++; }

    public static void main(String[] a) throws Exception {
        RealmConfig c = RealmConfig.defaults();
        System.out.println("Fases");
        check(RealmRules.phaseOf(new Stats(0, 9, 4, 5, 5), c) == Phase.NONE, "0 muertes: nada, aunque haya de todo lo demas");
        check(RealmRules.phaseOf(new Stats(1, 0, 0, 0, 0), c) == Phase.SIGNS, "1 muerte: senales");
        check(RealmRules.phaseOf(new Stats(5, 2, 0, 0, 0), c) == Phase.SIGNS, "5 muertes pero 2 lugares: sigue en senales");
        check(RealmRules.phaseOf(new Stats(5, 3, 0, 0, 0), c) == Phase.HINTS, "5 muertes y 3 lugares: indicios");
        check(RealmRules.phaseOf(new Stats(10, 3, 1, 5, 5), c) == Phase.HINTS, "10 muertes pero olor 1: sigue en indicios");
        check(RealmRules.phaseOf(new Stats(10, 3, 2, 0, 0), c) == Phase.REACTION, "10 muertes y olor 2: la barrera reacciona");
        check(RealmRules.phaseOf(new Stats(99, 9, 4, 1, 0), c) == Phase.REACTION, "muertes de sobra sin secreto: no alcanza");
        check(RealmRules.phaseOf(new Stats(99, 9, 4, 0, 1), c) == Phase.REACTION, "muertes de sobra sin divergencia: no alcanza");
        check(RealmRules.phaseOf(new Stats(10, 3, 2, 1, 1), c) == Phase.WORTHY, "con divergencia y secreto: digno");
        check(RealmRules.unmet(new Stats(10, 3, 2, 0, 1), c).equals(java.util.List.of(RealmRules.Req.DIVERGENCE)), "falta exactamente la divergencia");
        check(RealmRules.unmet(new Stats(10, 3, 2, 1, 1), c).isEmpty(), "digno: no falta nada");

        System.out.println("Libro real");
        MemoryBook b = new MemoryBook();
        check(RealmRules.phaseOf(Stats.of(b), c) == Phase.NONE && RealmRules.phaseOf(Stats.of(null), c) == Phase.NONE, "libro vacio / nulo");
        String d = "minecraft:overworld";
        for (int i = 0; i < 10; i++) {
            b.beginCycle(i * 1000L, d, i, 64, 0, i > 0);
            b.learn(MemoryType.PLACE, "p" + i, "L" + i, d, i, 64, 0, true);
            if (i == 3) b.decide("villager_gift", "kind", "k");
            if (i == 4) b.decide("villager_gift", "threat", "t");
            b.endCycleByDeath(i * 1000L + 500, d, i, 64, 0, "zombie");
            b.addScent(60);
        }
        b.learn(MemoryType.EVENT, "secret:both:villager_gift", "s", null, 0, 0, 0, false);
        b.addScent(300);
        Stats s = Stats.of(b);
        check(s.deaths() == 10 && s.places() >= 3 && s.divergences() == 1 && s.secrets() == 1 && s.scentLevel() >= 2, "estadisticas leidas del libro: " + s);
        check(RealmRules.phaseOf(s, c) == Phase.WORTHY, "el libro de 10 ciclos llega a digno");

        System.out.println("Progreso del jugador");
        RealmProgress p = new RealmProgress();
        check(p.advanceTo(Phase.HINTS) == Phase.HINTS && p.advanceTo(Phase.SIGNS) == null && p.phase() == Phase.HINTS, "la fase nunca retrocede");
        check(!p.passBarrier(), "no se cruza sin ser digno");
        check(!p.openGate(), "la puerta no abre sin cruzar la barrera");
        p.advanceTo(Phase.WORTHY);
        check(p.passBarrier() && !p.passBarrier(), "cruzar la barrera funciona una sola vez");
        check(p.openGate() && !p.openGate(), "la puerta abre una sola vez");
        p.addGardenVisit(); p.addTeaCeremony(); p.addTeaCeremony();
        p.addFlag("echidna:met"); p.addFlag("echidna:met"); p.addFlag("raro\ttab\nsalto");
        p.setOrigin("minecraft:overworld", -120, 70, 340);
        RealmProgress r = RealmProgress.read(p.write());
        check(r != null && r.phase() == Phase.WORTHY && r.barrierPassed() && r.gateOpened(), "ida y vuelta: fase y banderas");
        check(r.gardenVisits() == 1 && r.teaCeremonies() == 2 && r.flags().size() == 2, "ida y vuelta: contadores y banderas sin duplicar");
        check(r.hasOrigin() && r.originDim().equals("minecraft:overworld") && r.originX() == -120 && r.originZ() == 340, "ida y vuelta: punto de regreso");
        for (int i = 0; i < 500; i++) r.addFlag("f" + i);
        check(r.flags().size() <= RealmProgress.MAX_FLAGS, "banderas acotadas");

        System.out.println("Texto danado");
        check(RealmProgress.read("basura") == null && RealmProgress.read(null) == null && RealmProgress.read("") == null, "no es un archivo del Santuario");
        RealmProgress h = RealmProgress.read("ZCP1\np\tx\nzzz\np\t4\t1\t1\t2\t3\no\tx\n");
        check(h != null && h.phase() == Phase.WORTHY && h.gardenVisits() == 2, "lineas rotas se saltan, las buenas se leen");
        check(!RealmProgress.read("ZCP1\np\t1\t1\t1\t0\t0\n").barrierPassed(), "un archivo no puede dar paso sin fase digna");

        System.out.println("Configuracion");
        RealmConfig pc = RealmConfig.parse("hintsDeaths=7\nreactionScentLevel=99\nsignsDeaths=abc\n#x=1");
        check(pc.hintsDeaths == 7 && pc.reactionScentLevel == 4 && pc.signsDeaths == 1 && pc.passSecrets == 1, "valores validos, limitados y por defecto");
        check(RealmConfig.parse(null).hintsDeaths == 5 && RealmConfig.parse("\u0000\\u12").hintsDeaths == 5, "texto nulo o roto -> valores por defecto");
        RealmConfig rt = RealmConfig.parse(pc.toText());
        check(rt.hintsDeaths == 7 && rt.reactionScentLevel == 4, "toText se vuelve a leer igual");
        RealmConfig z = new RealmConfig(0, 0, 0, 0, 0, 0, 0);
        check(RealmRules.phaseOf(new Stats(0, 0, 0, 0, 0), z) == Phase.NONE && RealmRules.phaseOf(new Stats(1, 0, 0, 0, 0), z) == Phase.WORTHY, "con todo en 0 igual hace falta morir una vez");

        System.out.println("Guardado en disco");
        Path dir = Files.createTempDirectory("zcp");
        RealmStore st = new RealmStore(dir);
        UUID id = UUID.randomUUID();
        check(st.load(id).phase() == Phase.NONE, "sin archivo: progreso vacio");
        check(st.save(id, p) && st.load(id).gateOpened(), "guardar y recargar");
        Files.writeString(dir.resolve(id + ".zcp"), "ZCP1\np\t4\t1");   // truncated mid-line
        check(st.load(id) != null, "archivo cortado no lanza excepcion");
        Files.writeString(dir.resolve(id + ".zcp"), "no soy un archivo");
        check(st.load(id).phase() == Phase.NONE && Files.exists(dir.resolve(id + ".zcp.corrupt")), "archivo ilegible: se aparta como .corrupt y se empieza de cero");

        System.out.println("30 ciclos: la fase solo sube");
        MemoryBook lb = new MemoryBook(); RealmProgress lp = new RealmProgress(); boolean mono = true; int prev = 0;
        for (int i = 0; i < 30; i++) {
            lb.beginCycle(i * 1000L, d, 0, 64, 0, i > 0);
            lb.learn(MemoryType.PLACE, "q" + i, "Q", d, i, 0, 0, true);
            if (i == 6) lb.decide("wild_animal", "hunt", "h");
            if (i == 7) lb.decide("wild_animal", "nurture", "n");
            if (i == 12) lb.learn(MemoryType.EVENT, "secret:both:wild_animal", "s", null, 0, 0, 0, false);
            lb.endCycleByDeath(i * 1000L + 400, d, 0, 0, 0, "x");
            lb.addScent(i % 2 == 0 ? 90 : -20);
            lp.advanceTo(RealmRules.phaseOf(Stats.of(lb), c));
            if (lp.phase().ordinal() < prev) mono = false;
            prev = lp.phase().ordinal();
        }
        check(mono && lp.phase() == Phase.WORTHY, "monotona y termina en digno (fase " + lp.phase() + ")");

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
