package com.mzcheckpoint.sanctuary;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryType;

/**
 * javac -d /tmp/s -sourcepath src/main/java tools/com/mzcheckpoint/sanctuary/SanctuarySim.java
 * java -cp /tmp/s com.mzcheckpoint.sanctuary.SanctuarySim
 */
public final class SanctuarySim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String what) {
        checks++;
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }
    static final String DIM = "minecraft:overworld";

    static void live(MemoryBook b, long t, String point, String opt) {
        b.beginCycle(t, DIM, 0, 64, 0, t > 0);
        if (point != null) b.decide(point, opt, opt);
        b.endCycleByDeath(t + 90_000, DIM, 10, 64, 10, "zombie");
    }

    public static void main(String[] a) {
        System.out.println("Libro vacio / nulo");
        SanctuarySnapshot e = SanctuaryModel.build(null);
        check(e.cycles.isEmpty() && e.scent == 0, "null -> snapshot vacio");
        e = SanctuaryModel.build(new MemoryBook());
        check(e.cycles.isEmpty() && e.currentCycle == 1, "libro nuevo: sin ciclos, proximo ciclo 1");
        check(SanctuarySnapshot.decode(e.encode()).cycles.isEmpty(), "ida y vuelta de un snapshot vacio");

        System.out.println("Ciclos y divergencias");
        MemoryBook b = new MemoryBook();
        live(b, 0, "villager_gift", "kind");
        live(b, 100_000, "villager_gift", "kind");
        live(b, 200_000, "villager_gift", "threat");
        b.beginCycle(300_000, DIM, 0, 64, 0, true);
        SanctuarySnapshot s = SanctuaryModel.build(b);
        check(s.cycles.size() == 4, "4 ciclos");
        check(!s.cycle(1).diverged() && !s.cycle(2).diverged(), "ciclos 1 y 2 no divergen");
        check(s.cycle(3).diverged(), "ciclo 3 diverge (cambio kind -> threat)");
        check(s.cycle(4).open() && s.currentCycle == 4, "ciclo 4 abierto y actual");
        check(s.divergences == 1 && s.deaths == 3, "totales: 1 divergencia, 3 muertes");
        check(s.count("villager_gift", "kind") == 2 && s.count("villager_gift", "threat") == 1, "conteos por opcion 2 / 1");
        check(s.decision(3, "villager_gift").kind().equals("CHANGED"), "decision del ciclo 3 = CHANGED");
        check(s.decision(4, "villager_gift") == null, "sin decision en el ciclo 4");
        check(s.hasSecret("villager_gift") == false, "secreto sin desbloquear");
        b.learn(MemoryType.EVENT, "secret:both:villager_gift", "Conoces ambos destinos", null, 0, 0, 0, false);
        check(SanctuaryModel.build(b).hasSecret("villager_gift"), "secreto desbloqueado se ve");

        System.out.println("Texto ida y vuelta");
        b.addScent(450);
        s = SanctuaryModel.build(b);
        SanctuarySnapshot r = SanctuarySnapshot.decode(s.encode());
        check(r.scent == s.scent && r.level == 2, "olor y nivel (nivel 2)");
        check(r.cycles.equals(s.cycles), "ciclos identicos");
        check(r.decisions.equals(s.decisions) && r.counts.equals(s.counts), "decisiones y conteos identicos");
        check(r.memories.equals(s.memories) && r.secrets.equals(s.secrets), "memorias y secretos identicos");
        check(r.deaths == s.deaths && r.divergences == s.divergences && r.currentCycle == s.currentCycle, "totales identicos");

        System.out.println("Texto danado y hostil");
        check(SanctuarySnapshot.decode(null).cycles.isEmpty(), "null no falla");
        check(SanctuarySnapshot.decode("basura\nC\tx\n\u0000\nH\t1").cycles.isEmpty(), "lineas rotas se saltan");
        SanctuarySnapshot part = SanctuarySnapshot.decode("H\tabc\n" + s.encode());
        check(part.cycles.size() == s.cycles.size(), "una linea mala no tira las demas");
        MemoryBook h = new MemoryBook();
        h.beginCycle(0, DIM, 0, 0, 0, false);
        h.learn(MemoryType.PLACE, "k", "con\ttab\ny salto", DIM, 1, 2, 3, true);
        SanctuarySnapshot hs = SanctuarySnapshot.decode(SanctuaryModel.build(h).encode());
        check(hs.memories.size() == 1 && !hs.memories.get(0).label().contains("\t") && !hs.memories.get(0).label().contains("\n"), "tab y salto en un texto no rompen el formato");

        System.out.println("Limites");
        MemoryBook big = new MemoryBook();
        for (int i = 0; i < 130; i++) {
            big.beginCycle(i * 1000L, DIM, 0, 64, 0, i > 0);
            big.decide("wild_animal", i % 2 == 0 ? "hunt" : "nurture", "x");
            for (int j = 0; j < 12; j++) big.learn(MemoryType.PLACE, "p" + i + "_" + j, "L".repeat(96), DIM, i, j, 0, true);
            big.recordEvent("e".repeat(90));
            big.endCycleByDeath(i * 1000L + 500, DIM, 0, 0, 0, "c".repeat(96));
        }
        SanctuarySnapshot bs = SanctuaryModel.build(big);
        check(bs.cycles.size() <= SanctuarySnapshot.MAX_CYCLES, "ciclos <= 40 (" + bs.cycles.size() + ")");
        check(bs.decisions.size() <= SanctuarySnapshot.MAX_DECISIONS, "decisiones <= 80");
        check(bs.memories.size() <= SanctuarySnapshot.MAX_MEMORIES, "memorias <= 150");
        check(bs.encode().length() <= SanctuarySnapshot.MAX_CHARS, "texto <= 30000 caracteres (" + bs.encode().length() + ")");
        check(bs.cycles.get(bs.cycles.size() - 1).id() == big.nextCycleId() - 1, "se conserva lo mas reciente");
        check(SanctuarySnapshot.decode(bs.encode()).cycles.size() == bs.cycles.size(), "el recortado tambien decodifica");

        System.out.println("Textos");
        MemoryBook tb = new MemoryBook();
        live(tb, 0, "wild_animal", "hunt");
        live(tb, 100_000, "wild_animal", "nurture");
        tb.beginCycle(200_000, DIM, 5, 70, 5, true);
        tb.recordEvent("witch:whisper");
        tb.learn(MemoryType.EVENT, "secret:both:wild_animal", "Conoces ambos destinos", null, 0, 0, 0, false);
        tb.learn(MemoryType.PLACE, "minecraft:plains", "Plains", DIM, 1, 2, 3, true);
        SanctuarySnapshot ts = SanctuarySnapshot.decode(SanctuaryModel.build(tb).encode());
        java.util.List<SanctuaryText.Line> cl = SanctuaryText.cycleLines(ts, ts.cycle(2));
        boolean gold = false, hdr = false;
        for (SanctuaryText.Line l : cl) { if (l.tone() == SanctuaryText.Tone.GOLD && l.text().contains("distinto")) gold = true; if (l.tone() == SanctuaryText.Tone.HEADER && l.text().equals("Ciclo 2")) hdr = true; }
        check(gold && hdr, "ciclo 2: titulo y decision distinta en dorado");
        check(SanctuaryText.cycleLines(ts, ts.cycle(3)).stream().anyMatch(l -> l.text().equals("Oíste un susurro")), "suceso de la Bruja con nombre legible");
        check(SanctuaryText.cycleLines(ts, null).size() == 1, "sin ciclo: una linea");
        check(SanctuaryText.eventLabel("decision:wild_animal:hunt").contains("Cazaste"), "evento de decision traducido");
        check(SanctuaryText.eventLabel("algo:raro").length() > 0 && SanctuaryText.eventLabel(null).isEmpty(), "evento desconocido / nulo");
        check(SanctuaryText.pointLabel("punto_futuro").equals("Punto Futuro"), "punto desconocido no falla");
        java.util.List<SanctuaryText.Line> ml = SanctuaryText.memoryLines(ts);
        check(ml.stream().anyMatch(l -> l.text().startsWith("Lugares")) && ml.stream().anyMatch(l -> l.tone() == SanctuaryText.Tone.GOLD && l.text().startsWith("* ")), "memorias agrupadas y secreto en dorado");
        check(SanctuaryText.memoryLines(new SanctuarySnapshot()).size() == 1, "sin memorias: una linea");
        check(SanctuaryText.cell(ts, 1, "wild_animal") == 1 && SanctuaryText.cell(ts, 2, "wild_animal") == 2 && SanctuaryText.cell(ts, 3, "wild_animal") == 0, "celdas de la grilla");
        check(SanctuaryText.cellChanged(ts, 2, "wild_animal") && !SanctuaryText.cellChanged(ts, 1, "wild_animal"), "celda cambiada solo en el ciclo 2");

        System.out.println("30 ciclos consecutivos con guardado y recarga (logica pura, sin Minecraft)");
        MemoryBook lb = new MemoryBook();
        java.nio.file.Path dir = null;
        try {
            dir = java.nio.file.Files.createTempDirectory("zcs");
            com.mzcheckpoint.memory.MemoryStore st = new com.mzcheckpoint.memory.MemoryStore(dir);
            java.util.UUID id = java.util.UUID.randomUUID();
            String[][] plan = {{"villager_gift","kind"},{"villager_gift","threat"},{"wild_animal","hunt"},{"wild_animal","nurture"},{"death_echo","face"},{"death_echo","avoid"}};
            boolean ok = true;
            for (int i = 0; i < 30; i++) {
                lb.beginCycle(i * 100_000L, DIM, i, 64, i, i > 0);
                String[] p = plan[i % plan.length];
                lb.decide(p[0], p[1], p[1]);
                lb.learn(MemoryType.PLACE, "p" + (i % 7), "Lugar " + (i % 7), DIM, i, 64, i, true);
                lb.endCycleByDeath(i * 100_000L + 80_000, DIM, i, 64, i, "zombie");
                lb.addScent(60);
                SanctuarySnapshot snap = SanctuarySnapshot.decode(SanctuaryModel.build(lb).encode());
                if (snap.cycles.size() != Math.min(i + 1, 40) || snap.deaths != i + 1) ok = false;
            }
            check(ok, "tras cada una de las 30 muertes el snapshot es coherente");
            st.save(id, lb);
            MemoryBook re = st.load(id);
            SanctuarySnapshot s1 = SanctuaryModel.build(lb), b2 = SanctuaryModel.build(re);
            check(s1.encode().equals(b2.encode()), "el Santuario muestra lo mismo antes y despues de guardar y recargar");
            check(b2.cycles.size() == 30 && b2.deaths == 30 && b2.divergences == lb.divergences(), "30 ciclos, 30 muertes y divergencias intactas tras recargar");
        } catch (Exception ex) {
            check(false, "excepcion: " + ex);
        }

        System.out.println("Solo lectura");
        long d0 = big.deaths(), v0 = big.divergences(); int sc0 = big.scent(), n0 = big.cycles().size();
        SanctuaryModel.build(big);
        check(big.deaths() == d0 && big.divergences() == v0 && big.scent() == sc0 && big.cycles().size() == n0, "construir el snapshot no cambia el libro");

        System.out.println("Distorsion y formato");
        check(SanctuaryModel.distortion(0) == 0f && SanctuaryModel.distortion(149) == 0f, "nivel 0: sin distorsion");
        check(SanctuaryModel.distortion(150) > 0f, "nivel 1: hay distorsion");
        boolean mono = true; float prev = 0;
        for (int i = 0; i <= 1000; i += 10) { float d = SanctuaryModel.distortion(i); if (d < prev - 1e-6 || d < 0 || d > 1) mono = false; prev = d; }
        check(mono, "distorsion en 0..1 y nunca baja al subir el olor");
        check(SanctuaryModel.distortion(-5) == 0f && SanctuaryModel.distortion(99999) <= 1f, "valores fuera de rango");
        check(SanctuaryModel.duration(42_000).equals("42 s") && SanctuaryModel.duration(65_000).equals("1 min 05 s") && SanctuaryModel.duration(-1).equals("0 s"), "duraciones");

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
