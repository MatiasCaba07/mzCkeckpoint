package com.mzcheckpoint.witch;

import java.util.Random;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryCodec;

/**
 *   M=src/main/java/com/mzcheckpoint
 *   javac -d /tmp/w $M/memory/{MemoryType,CycleResult,MemoryEntry,CycleRecord,MemoryBook,MemoryCodec,MemoryStore,MemoryKeys}.java $M/witch/WitchModel.java tools/com/mzcheckpoint/witch/WitchSim.java
 *   java -cp /tmp/w com.mzcheckpoint.witch.WitchSim
 */
public final class WitchSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String what) {
        checks++;
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }

    /** Plays `minutes` of game time at a given scent, one director check every 10 s. Returns the events fired. */
    static int play(int scent, int minutes, long startMs, long cycleStart, int cycleId, WitchModel.State st, Random r, float health) {
        int fired = 0;
        for (long t = startMs; t < startMs + minutes * 60_000L; t += 10_000L) {
            if (WitchModel.decide(scent, t, cycleId, cycleStart, st, health, true, r) != null) fired++;
        }
        return fired;
    }

    public static void main(String[] a) {
        System.out.println("Niveles y olor");
        check(WitchModel.levelOf(0) == 0 && WitchModel.levelOf(149) == 0, "0..149 = nivel 0");
        check(WitchModel.levelOf(150) == 1 && WitchModel.levelOf(399) == 1, "150..399 = nivel 1");
        check(WitchModel.levelOf(400) == 2 && WitchModel.levelOf(700) == 3 && WitchModel.levelOf(900) == 4 && WitchModel.levelOf(1000) == 4, "umbrales 400/700/900");
        check(WitchModel.gainOnDeath(10_000) == 100 && WitchModel.gainOnDeath(600_000) == 60, "ganancia: 100 si muere rapido, 60 si no");

        System.out.println("Progresion gradual (muertes rapidas seguidas)");
        MemoryBook b = new MemoryBook();
        int[] firstLevelAt = new int[5];
        for (int d = 1; d <= 30; d++) {
            b.addScent(WitchModel.gainOnDeath(30_000));
            int lv = WitchModel.levelOf(b.scent());
            if (firstLevelAt[lv] == 0) firstLevelAt[lv] = d;
        }
        check(firstLevelAt[1] == 2, "nivel 1 en la muerte 2 (" + firstLevelAt[1] + ")");
        check(firstLevelAt[2] == 4 && firstLevelAt[3] == 7 && firstLevelAt[4] == 9, "niveles 2/3/4 en las muertes 4/7/9 (" + firstLevelAt[2] + "/" + firstLevelAt[3] + "/" + firstLevelAt[4] + ")");
        check(b.scent() == MemoryBook.MAX_SCENT, "el olor esta acotado a " + MemoryBook.MAX_SCENT);
        b.addScent(-5000);
        check(b.scent() == 0, "no baja de 0");
        // decay: 5 per minute alive
        b.setScent(400);
        for (int m = 0; m < 20; m++) b.addScent(-WitchModel.DECAY_PER_MINUTE);
        check(b.scent() == 300, "20 min vivo restan 100 (" + b.scent() + ")");

        System.out.println("Persistencia del olor");
        b.setScent(777);
        MemoryBook re = MemoryCodec.read(MemoryCodec.write(b));
        check(re.scent() == 777, "olor sobrevive al guardado");
        check(MemoryCodec.read("ZCM1\nn\t1\ns\t0\t0\t0\n").scent() == 0, "archivo de la Etapa 2 (sin olor) carga con olor 0");
        check(MemoryCodec.read("ZCM1\nw\t99999\n").scent() == MemoryBook.MAX_SCENT, "valor fuera de rango se recorta");

        System.out.println("Justicia de los eventos (simulacion)");
        Random r = new Random(42);
        check(play(100, 600, 1_000_000, 0, 1, new WitchModel.State(), r, 20) == 0, "nivel 0: ningun evento en 10 horas");
        for (int lv = 1; lv <= 4; lv++) {
            int scent = WitchModel.LEVEL_AT[lv];
            int total = 0, maxPerCycle = 0;
            for (int cyc = 1; cyc <= 200; cyc++) {
                int f = play(scent, 60, 1_000_000, 0, cyc, new WitchModel.State(), r, 20);
                total += f; maxPerCycle = Math.max(maxPerCycle, f);
            }
            check(maxPerCycle <= WitchModel.MAX_EVENTS_PER_CYCLE, "nivel " + lv + ": maximo " + maxPerCycle + " eventos por ciclo (tope " + WitchModel.MAX_EVENTS_PER_CYCLE + ")");
            System.out.println("  info nivel " + lv + ": media " + String.format("%.2f", total / 200.0) + " eventos por hora");
        }
        // cooldown
        WitchModel.State st = new WitchModel.State();
        long last = -1; boolean ok = true;
        Random r2 = new Random(1);
        for (long t = 100_000; t < 100_000 + 3_600_000L; t += 10_000) {
            if (WitchModel.decide(900, t, 1, 0, st, 20, true, r2) != null) {
                if (last >= 0 && t - last < WitchModel.cooldownMs(4)) ok = false;
                last = t;
            }
        }
        check(ok, "nunca dos eventos dentro del enfriamiento");
        // quiet window
        int quiet = 0;
        for (long t = 0; t < WitchModel.QUIET_AFTER_CYCLE_MS; t += 1000) {
            if (WitchModel.decide(1000, t, 9, 0, new WitchModel.State(), 20, true, new Random(t)) != null) quiet++;
        }
        check(quiet == 0, "nada en los primeros 30 s tras volver");
        // low health
        check(play(1000, 600, 1_000_000, 0, 1, new WitchModel.State(), new Random(3), 5.0F) == 0, "nada con poca vida");
        // new cycle resets per-cycle counter
        WitchModel.State s3 = new WitchModel.State();
        int c1 = play(1000, 600, 1_000_000, 0, 1, s3, new Random(5), 20);
        int c2 = play(1000, 600, 100_000_000, 99_000_000, 2, s3, new Random(6), 20);
        check(c1 == WitchModel.MAX_EVENTS_PER_CYCLE && c2 > 0, "el tope se reinicia con cada ciclo (" + c1 + ", " + c2 + ")");
        // event kinds by level
        boolean badKind = false;
        Random r4 = new Random(9);
        for (int i = 0; i < 20000; i++) {
            WitchModel.Event e1 = WitchModel.pick(1, true, r4);
            if (e1 != WitchModel.Event.WHISPER) badKind = true;
            WitchModel.Event e2 = WitchModel.pick(2, true, r4);
            if (e2 == WitchModel.Event.APPARITION_VISITED || e2 == WitchModel.Event.MESSAGE) badKind = true;
            if (WitchModel.pick(3, false, r4) == WitchModel.Event.APPARITION_VISITED) badKind = true;
        }
        check(!badKind, "nivel 1 solo susurros; sombra en lugar conocido solo desde nivel 3 y con lugar disponible");

        System.out.println("Silueta y colocacion");
        boolean sane = true, moves = false;
        double[][] prev = null;
        for (int age = 0; age < 200; age++) {
            double[][] pts = WitchModel.silhouette(age, 1.3, 0.6, 0.8);
            if (pts.length < 20 || pts.length > 80) sane = false;
            for (double[] p : pts) {
                if (p[1] < 0 || p[1] > 2.5 || Math.abs(p[0]) > 1.0 || Math.abs(p[2]) > 1.0) sane = false;
                for (double v : p) if (Double.isNaN(v)) sane = false;
            }
            if (prev != null && prev.length == pts.length) for (int i = 0; i < pts.length; i++) if (prev[i][0] != pts[i][0]) moves = true;
            prev = pts;
        }
        check(sane, "silueta: 20-80 particulas, altura 0-2.5, ancho < 1, sin NaN durante 200 pasos");
        check(moves, "la silueta se mueve (no es una estatua)");
        double[] o = WitchModel.peripheralOffset(0, 90, 10);
        check(Math.abs(Math.hypot(o[0], o[1]) - 10) < 1e-9, "desplazamiento periferico a la distancia pedida");
        double[] ahead = WitchModel.peripheralOffset(0, 0, 10);
        check(Math.abs(ahead[0]) < 1e-9 && Math.abs(ahead[1] - 10) < 1e-9, "angulo 0 = justo al frente (+Z con yaw 0, como Minecraft)");
        double[] side = WitchModel.peripheralOffset(0, 90, 10);
        check(Math.abs(side[1]) < 1e-9 && Math.abs(side[0] + 10) < 1e-9, "angulo 90 = lado (-X con yaw 0)");

        System.out.println("\n" + checks + " comprobaciones, " + failures + " fallos");
        System.exit(failures == 0 ? 0 : 1);
    }
}
