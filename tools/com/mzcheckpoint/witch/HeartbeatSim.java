package com.mzcheckpoint.witch;

/** javac -d /tmp/h src/main/java/com/mzcheckpoint/witch/{Heartbeat,ShadowVeil,WitchModel}.java tools/com/mzcheckpoint/witch/HeartbeatSim.java && java -cp /tmp/h com.mzcheckpoint.witch.HeartbeatSim */
public final class HeartbeatSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String w) { checks++; System.out.println((ok ? "  OK   " : "  FAIL ") + w); if (!ok) failures++; }

    public static void main(String[] a) {
        float min = 9, max = -9, maxStep = 0, prev = Heartbeat.beat(0);
        for (int i = 1; i <= 2000; i++) {
            float b = Heartbeat.beat(i * 0.1F);
            min = Math.min(min, b); max = Math.max(max, b); maxStep = Math.max(maxStep, Math.abs(b - prev)); prev = b;
        }
        check(min >= 0F && max <= 1F, "el latido queda entre 0 y 1 (" + min + ".." + max + ")");
        check(max > 0.9F, "llega al maximo en el primer latido");
        check(maxStep < 0.12F, "sin saltos bruscos en pasos de 0,1 tick (max " + maxStep + ")");
        check(Math.abs(Heartbeat.beat(3.3F) - Heartbeat.beat(23.3F)) < 1e-4F, "periodo de 1 segundo (20 ticks)");
        check(Heartbeat.glow(10F) >= 0.6F && Heartbeat.glow(1.6F) <= 1.0001F, "el brillo va de 0,6 a 1,0");
        check(ShadowVeil.presence(1F, 100, false) <= ShadowVeil.MAX_OPACITY * 0.75F + 1e-6F, "la presencia no pasa del 75 % del maximo");
        check(ShadowVeil.presence(1F, 100, true) == 0F && ShadowVeil.presence(1F, 0, false) == 0F, "sin presencia si esta suprimido o desactivado");
        check(ShadowVeil.presence(0.5F, 100, false) < ShadowVeil.presence(1F, 100, false) && ShadowVeil.presence(0F, 100, false) == 0F, "crece con la cercania");
        check(ShadowVeil.presence(1F, 50, false) < ShadowVeil.presence(1F, 100, false), "respeta el porcentaje de intensidad");
        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
