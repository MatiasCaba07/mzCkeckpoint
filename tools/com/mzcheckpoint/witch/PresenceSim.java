package com.mzcheckpoint.witch;

import java.util.Random;

/** javac -d /tmp/p src/main/java/com/mzcheckpoint/witch/{WitchModel,PresenceModel}.java tools/com/mzcheckpoint/witch/PresenceSim.java && java -cp /tmp/p com.mzcheckpoint.witch.PresenceSim */
public final class PresenceSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String w) { checks++; System.out.println((ok ? "  OK   " : "  FAIL ") + w); if (!ok) failures++; }

    public static void main(String[] a) {
        Random r = new Random(1);
        PresenceModel.State st = new PresenceModel.State();
        long t0 = 0, later = t0 + 10_000_000L;
        int n = 0;
        for (int i = 0; i < 100000; i++) if (PresenceModel.decide(0, later + i * 10_000L, 1, t0, new PresenceModel.State(), 20F, false, r)) n++;
        check(n == 0, "nada con olor 0");
        n = 0; for (int i = 0; i < 100000; i++) if (PresenceModel.decide(699, later, 1, t0, new PresenceModel.State(), 20F, false, r)) n++;
        check(n == 0, "nada por debajo del nivel 3");
        n = 0; for (int i = 0; i < 100000; i++) if (PresenceModel.decide(900, later, 1, t0, new PresenceModel.State(), 20F, false, r)) n++;
        check(n > 1000 && n < 3000, "nivel 4 ~2% por comprobacion (" + n + "/100000)");
        check(!PresenceModel.decide(1000, t0 + 60_000L, 1, t0, new PresenceModel.State(), 20F, false, new Random(0) { public double nextDouble() { return 0; } }), "silencio tras un regreso");
        check(!PresenceModel.decide(1000, later, 1, t0, new PresenceModel.State(), 7F, false, new Random(0) { public double nextDouble() { return 0; } }), "nunca con poca vida");
        check(!PresenceModel.decide(1000, later, 1, t0, new PresenceModel.State(), 20F, true, new Random(0) { public double nextDouble() { return 0; } }), "nunca con hostiles cerca");
        Random always = new Random(0) { public double nextDouble() { return 0; } };
        PresenceModel.State s = new PresenceModel.State();
        check(PresenceModel.decide(1000, later, 5, t0, s, 20F, false, always), "ocurre");
        check(!PresenceModel.decide(1000, later + 1000, 5, t0, s, 20F, false, always), "enfriamiento");
        check(PresenceModel.decide(1000, later + PresenceModel.COOLDOWN_MS + 1, 5, t0, s, 20F, false, always), "segunda tras el enfriamiento");
        check(!PresenceModel.decide(1000, later + 3 * PresenceModel.COOLDOWN_MS, 5, t0, s, 20F, false, always), "tope por ciclo");
        check(PresenceModel.decide(1000, later + 3 * PresenceModel.COOLDOWN_MS, 6, t0, s, 20F, false, always), "ciclo nuevo reinicia el tope");
        float prev = 0, maxStep = 0, peak = 0;
        for (int t = 0; t <= PresenceModel.DURATION_TICKS; t++) { float e = PresenceModel.envelope(t, PresenceModel.DURATION_TICKS); maxStep = Math.max(maxStep, Math.abs(e - prev)); prev = e; peak = Math.max(peak, e); }
        check(PresenceModel.envelope(0, 100) == 0F && PresenceModel.envelope(100, 100) == 0F && peak == 1F, "la envolvente empieza y termina en 0 y llega a 1");
        check(maxStep < 0.08F, "sin saltos bruscos (max " + maxStep + ")");
        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
