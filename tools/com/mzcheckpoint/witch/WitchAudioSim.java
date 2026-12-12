package com.mzcheckpoint.witch;

/** javac -d /tmp/a src/main/java/com/mzcheckpoint/witch/WitchAudioMix.java tools/com/mzcheckpoint/witch/WitchAudioSim.java && java -cp /tmp/a com.mzcheckpoint.witch.WitchAudioSim */
public final class WitchAudioSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String w) { checks++; System.out.println((ok ? "  OK   " : "  FAIL ") + w); if (!ok) failures++; }

    public static void main(String[] a) {
        check(WitchAudioMix.lowTarget(0) == 0F && WitchAudioMix.lowTarget(300) == 0F, "sin olor (o muy bajo) no suena nada");
        check(WitchAudioMix.highTarget(649) == 0F && WitchAudioMix.highTarget(0) == 0F, "el coro solo con olor alto");
        check(Math.abs(WitchAudioMix.lowTarget(1000) - WitchAudioMix.LOW_MAX) < 1e-6 && Math.abs(WitchAudioMix.highTarget(1000) - WitchAudioMix.HIGH_MAX) < 1e-6, "tope de volumen en 1000");
        boolean mono = true; float p = -1;
        for (int t = 0; t <= 1000; t++) { float v = WitchAudioMix.lowTarget(t); if (v < p) mono = false; p = v; }
        check(mono, "el volumen crece de forma monotona con el olor");
        check(WitchAudioMix.LOW_MAX + WitchAudioMix.HIGH_MAX < 0.85F, "capas bajas: nunca compiten con el mundo");

        // suavizado: sube lento, baja rapido, sin saltos
        float v = 0; int up = 0; while (v < 0.5F) { v = WitchAudioMix.step(v, 0.5F); up++; }
        int down = 0; while (v > 0F) { v = WitchAudioMix.step(v, 0F); down++; }
        check(up > 600 && up < 1200, "entrada lenta (" + up / 20 + " s)");
        check(down <= 30, "salida rapida (" + down / 20.0 + " s)");

        // silencios
        int silent = 0, windows = 0; boolean was = false; int maxLen = 0, run = 0;
        for (long t = 0; t < 3600L * 200; t++) {
            boolean s = WitchAudioMix.silence(t, 900, 7);
            if (s) { silent++; run++; } else { if (run > 0) { windows++; maxLen = Math.max(maxLen, run); } run = 0; }
        }
        check(windows > 90 && windows < 150, "~60 % de las epocas de 3 min tienen un silencio (" + windows + "/200)");
        check(maxLen <= 400 && maxLen >= 240 - 1, "silencios de 12-20 s (max " + maxLen / 20.0 + " s)");
        boolean none = true; for (long t = 0; t < 3600L * 50; t++) if (WitchAudioMix.silence(t, 699, 7)) none = false;
        check(none, "sin silencios por debajo del nivel 3");
        boolean det = true; for (long t = 0; t < 20000; t++) if (WitchAudioMix.silence(t, 900, 7) != WitchAudioMix.silence(t, 900, 7)) det = false;
        check(det, "deterministico (no depende de azar entre llamadas)");
        boolean differ = false; for (long t = 0; t < 3600L * 20; t++) if (WitchAudioMix.silence(t, 900, 7) != WitchAudioMix.silence(t, 900, 8)) differ = true;
        check(differ, "la semilla cambia los momentos (no se repite igual entre jugadores)");

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
