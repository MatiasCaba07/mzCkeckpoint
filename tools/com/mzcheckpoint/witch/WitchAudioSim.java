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
        check(up > 120 && up < 400, "entrada suave (~10 s) (" + up / 20 + " s)");
        check(down > 40 && down < 140, "salida suave (~4 s) (" + down / 20.0 + " s)");

        // silencios
        int heard = 0, windows = 0, run = 0, maxLen = 0; long N = 4800L * 100;
        for (long t = 0; t < N; t++) {
            boolean on = !WitchAudioMix.silence(t, 900, 7);
            if (on) { heard++; run++; maxLen = Math.max(maxLen, run); } else { if (run > 0) windows++; run = 0; }
        }
        check(windows >= 95 && windows <= 101, "una ventana (swell) por epoca de 4 min (" + windows + "/100)");
        check(maxLen == WitchAudioMix.swellLen(900), "ventana maxima (~81 s a 900) (" + maxLen / 20.0 + " s)");
        check(heard < N * 0.4 && heard > N * 0.3, "con olor maximo suena ~37 % del tiempo (" + heard * 100 / N + " %)");
        int heardLow = 0; for (long t = 0; t < N; t++) if (!WitchAudioMix.silence(t, 350, 7)) heardLow++;
        check(heardLow < N * 0.15, "con olor bajo suena menos del 15 % (" + heardLow * 100 / N + " %)");
        boolean differ = false; for (long t = 0; t < 4800L * 20; t++) if (WitchAudioMix.silence(t, 900, 7) != WitchAudioMix.silence(t, 900, 8)) differ = true;
        check(differ, "la semilla cambia los momentos (no se repite igual entre jugadores)");

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
