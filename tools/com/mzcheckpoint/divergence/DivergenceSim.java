package com.mzcheckpoint.divergence;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.mzcheckpoint.memory.CycleRecord;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryBook.DecisionKind;
import com.mzcheckpoint.memory.MemoryBook.DecisionResult;
import com.mzcheckpoint.memory.MemoryCodec;
import com.mzcheckpoint.memory.MemoryStore;
import com.mzcheckpoint.memory.MemoryType;

/**
 *   M=src/main/java/com/mzcheckpoint
 *   javac -d /tmp/d $M/memory/{MemoryType,CycleResult,MemoryEntry,CycleRecord,MemoryBook,MemoryCodec,MemoryStore,MemoryKeys}.java $M/divergence/DivergenceRules.java tools/com/mzcheckpoint/divergence/DivergenceSim.java
 *   java -cp /tmp/d com.mzcheckpoint.divergence.DivergenceSim
 */
public final class DivergenceSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String what) {
        checks++;
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }
    static final String V = DivergenceRules.VILLAGER;

    static MemoryBook fresh() {
        MemoryBook b = new MemoryBook();
        b.beginCycle(0, "minecraft:overworld", 0, 64, 0, false);
        return b;
    }

    public static void main(String[] a) throws Exception {
        System.out.println("Decisiones basicas");
        MemoryBook b = new MemoryBook();
        check(b.decide(V, "kind", "x") == null, "sin ciclo abierto no se registra nada");
        b = fresh();
        DecisionResult r = b.decide(V, "kind", "Fuiste amable");
        check(r != null && r.kind() == DecisionKind.FIRST && r.previous() == null, "primera vez = FIRST");
        check(b.decide(V, "threat", "x") == null && b.decide(V, "kind", "x") == null, "una sola decision por punto y ciclo");
        check(b.decidedThisCycle(V) && !b.decidedThisCycle(DivergenceRules.ANIMAL), "decidedThisCycle por punto");
        check(b.memory(MemoryType.DECISION, V + ":kind") != null, "la decision queda como memoria DECISION");
        check(b.hasFlag("path:" + V + ":kind") && b.current().events.contains("decision:" + V + ":kind"), "queda bandera de camino y evento del ciclo");

        System.out.println("Misma decision / decision distinta");
        b.endCycleByDeath(10, "minecraft:overworld", 5, 64, 5, "x");
        b.beginCycle(20, "minecraft:overworld", 0, 64, 0, true);
        check("kind".equals(b.previousOption(V)), "previousOption = kind");
        r = b.decide(V, "kind", "k");
        check(r.kind() == DecisionKind.SAME && b.divergences() == 0, "igual que el ciclo anterior = SAME, sin divergencia");
        b.endCycleByDeath(30, "minecraft:overworld", 5, 64, 5, "x");
        b.beginCycle(40, "minecraft:overworld", 0, 64, 0, true);
        r = b.decide(V, "threat", "t");
        check(r.kind() == DecisionKind.CHANGED && "kind".equals(r.previous()) && b.divergences() == 1, "distinta = CHANGED y cuenta divergencia");
        check(b.hasFlag("path:" + V + ":kind") && b.hasFlag("path:" + V + ":threat"), "ambos caminos conocidos (banderas)");
        b.endCycleByDeath(50, "minecraft:overworld", 5, 64, 5, "x");
        b.beginCycle(60, "minecraft:overworld", 0, 64, 0, true);
        check("threat".equals(b.previousOption(V)), "la referencia es siempre el ciclo anterior mas reciente");
        check(b.decide(V, "kind", "k").kind() == DecisionKind.CHANGED && b.divergences() == 2, "volver a cambiar = otra divergencia");

        System.out.println("Resultados por ciclo (comparacion entre ciclos)");
        int perCycle = 0;
        for (MemoryBook.Decision d : b.decisions()) if (d.point.equals(V)) perCycle++;
        check(perCycle == 4, "4 ciclos con decision registrada, uno por ciclo (" + perCycle + ")");

        System.out.println("30+ ciclos alternando decisiones, con guardado y recarga");
        Path tmp = Files.createTempDirectory("zcd");
        MemoryStore store = new MemoryStore(tmp);
        UUID id = UUID.randomUUID();
        b = fresh();
        long t = 1000;
        int expectedChanges = 0;
        String last = null;
        for (int i = 1; i <= 36; i++) {
            String opt = (i % 3 == 0) ? "kind" : (i % 2 == 0 ? "threat" : "kind");
            DecisionResult dr = b.decide(V, opt, opt);
            DecisionKind exp = last == null ? DecisionKind.FIRST : last.equals(opt) ? DecisionKind.SAME : DecisionKind.CHANGED;
            if (exp == DecisionKind.CHANGED) expectedChanges++;
            if (dr == null || dr.kind() != exp) check(false, "ciclo " + i + ": tipo esperado " + exp);
            // 2nd call, same cycle: ignored
            if (b.decide(V, opt, opt) != null) check(false, "ciclo " + i + ": duplicado aceptado");
            last = opt;
            b.endCycleByDeath(t += 1000, "minecraft:overworld", 1, 1, 1, "c");
            if (i % 6 == 0) { store.save(id, b); String w = MemoryCodec.write(b); b = store.load(id); if (!w.equals(MemoryCodec.write(b))) check(false, "recarga distinta en ciclo " + i); }
            b.beginCycle(t += 1000, "minecraft:overworld", 0, 0, 0, true);
        }
        check(b.divergences() == expectedChanges, "divergencias contadas = esperadas (" + b.divergences() + ")");
        check(b.memoryCount(MemoryType.DECISION) == 2, "memorias de decision sin duplicar: 2");
        check(failures == 0, "36 ciclos sin errores de secuencia");
        Path f = tmp.resolve(id + ".zcm");
        MemoryBook re = new MemoryStore(tmp).load(id);
        check(re.divergences() == b.divergences() && re.decisions().size() == b.decisions().size(), "decisiones y divergencias sobreviven al reinicio");
        check("kind".equals(re.previousOption(V)) || "threat".equals(re.previousOption(V)), "previousOption disponible tras reiniciar");

        System.out.println("Archivos antiguos y limites");
        MemoryBook old = MemoryCodec.read("ZCM1\nn\t1\ns\t0\t0\t0\nw\t10\n");
        check(old != null && old.decisions().isEmpty() && old.flags().isEmpty(), "archivo de etapas 2/3 carga sin decisiones");
        MemoryBook big = fresh();
        for (int i = 0; i < 1000; i++) { big.decide("p" + i, "o", "l"); big.endCycleByDeath(i, "d", 0, 0, 0, "x"); big.beginCycle(i, "d", 0, 0, 0, true); }
        check(big.decisions().size() <= MemoryBook.MAX_DECISIONS && big.flags().size() <= MemoryBook.MAX_FLAGS, "decisiones y banderas acotadas (" + big.decisions().size() + "/" + big.flags().size() + ")");
        MemoryBook junk = MemoryCodec.read("ZCM1\nd\tNaN\tp\to\tFIRST\nd\t1\t\to\nf\t\nd\t1\tp\to\tRARO\nv\tx\n");
        check(junk != null && junk.decisions().size() == 1 && junk.flags().isEmpty(), "lineas de decision danadas se saltan");

        System.out.println("previousDeath");
        MemoryBook pd = fresh();
        check(pd.previousDeath() == null, "sin muertes: null");
        pd.endCycleByDeath(5, "minecraft:overworld", 100, 70, -40, "fall");
        pd.beginCycle(6, "minecraft:overworld", 0, 64, 0, true);
        CycleRecord d = pd.previousDeath();
        check(d != null && d.endX == 100 && d.endZ == -40, "devuelve la ultima muerte");

        System.out.println("Reglas del eco y resultados");
        check(DivergenceRules.echoArmed("a", 0, 0, "a", 30, 0), "eco armado a 30 bloques");
        check(!DivergenceRules.echoArmed("a", 0, 0, "a", 10, 0), "no armado si murio junto al checkpoint");
        check(!DivergenceRules.echoArmed("a", 0, 0, "b", 100, 0), "no armado en otra dimension");
        check(DivergenceRules.echoReached(100.5, 70, 100.5, 100, 70, 100) && !DivergenceRules.echoReached(120, 70, 100, 100, 70, 100) && !DivergenceRules.echoReached(100, 90, 100, 100, 70, 100), "alcance horizontal 6 y vertical 10");
        boolean bounded = true, altDiffers = true;
        for (DivergenceRules.Point p : DivergenceRules.all()) for (DivergenceRules.Option o : p.options()) {
            for (DecisionKind k : DecisionKind.values()) {
                DivergenceRules.Outcome oc = DivergenceRules.outcome(p.id(), o.id(), k);
                if (Math.abs(oc.scentDelta()) > 50 || oc.heroTicks() > 12000 || oc.glowTicks() > 600 || oc.heroTicks() < 0) bounded = false;
            }
            if (!o.id().equals(DivergenceRules.AVOID)
                && DivergenceRules.outcome(p.id(), o.id(), DecisionKind.CHANGED).equals(DivergenceRules.outcome(p.id(), o.id(), DecisionKind.FIRST))) altDiffers = false;
        }
        check(bounded, "ningun resultado excede los limites (olor +-50, heroe 10 min, brillo 30 s)");
        check(altDiffers, "el resultado alternativo (CHANGED) siempre difiere del base");
        check(DivergenceRules.outcome(DivergenceRules.ECHO, DivergenceRules.AVOID, DecisionKind.FIRST).message().isEmpty(), "evitar el eco no tiene efecto (silencioso)");
        check(DivergenceRules.outcome("nope", "x", DecisionKind.FIRST).message().isEmpty() && DivergenceRules.option("nope", "x") == null, "punto desconocido -> sin resultado, sin excepcion");

        System.out.println("Secreto de conocer ambos destinos");
        MemoryBook sb = fresh();
        sb.decide(V, "kind", "k");
        check(!(sb.hasFlag("path:" + V + ":kind") && sb.hasFlag("path:" + V + ":threat")), "con un solo camino no hay secreto");
        sb.endCycleByDeath(1, "d", 0, 0, 0, "x"); sb.beginCycle(2, "d", 0, 0, 0, true);
        sb.decide(V, "threat", "t");
        check(sb.hasFlag("path:" + V + ":kind") && sb.hasFlag("path:" + V + ":threat"), "con ambos caminos se cumple la condicion del secreto");

        System.out.println("\n" + checks + " comprobaciones, " + failures + " fallos");
        System.exit(failures == 0 ? 0 : 1);
    }
}
