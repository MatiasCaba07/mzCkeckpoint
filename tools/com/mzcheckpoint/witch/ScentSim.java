package com.mzcheckpoint.witch;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryCodec;

/**
 * Pure tests of the two-layer Witch's scent (M1): ScentModel, MemoryBook layers, save format and migration of saves
 * written before the layers existed.  python3 tools/run_pure_tests.py ScentSim
 */
public final class ScentSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String what) {
        checks++;
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] a) {
        System.out.println("Capas");
        int[] sf = ScentModel.onDeath(0, 0);
        check(sf[0] == ScentModel.SEDIMENT_PER_DEATH && sf[1] == ScentModel.FRESH_ON_DEATH, "una muerte suma sedimento y olor fresco");
        int s = 0, f = 0;
        for (int i = 0; i < 100; i++) { sf = ScentModel.onDeath(s, f); s = sf[0]; f = sf[1]; }
        check(s == ScentModel.SEDIMENT_CAP, "el sedimento tiene tope " + ScentModel.SEDIMENT_CAP + " (" + s + ")");
        check(ScentModel.total(s, f) == ScentModel.MAX, "el total nunca pasa de " + ScentModel.MAX);
        check(WitchModel.levelOf(ScentModel.SEDIMENT_CAP) == 2, "solo con sedimento el nivel maximo es 2 (3 y 4 piden olor fresco)");

        System.out.println("Disipacion del olor fresco (solo la capa fresca)");
        int fresh = 400;
        for (int m = 0; m < ScentModel.DEFAULT_FRESH_HALF_LIFE_MIN; m++) fresh = ScentModel.decayFreshMinute(fresh);
        check(fresh >= 190 && fresh <= 205, "una vida media (" + ScentModel.DEFAULT_FRESH_HALF_LIFE_MIN + " min) deja ~la mitad (" + fresh + ")");
        int small = 3, mins = 0;
        while (small > 0 && mins < 100) { small = ScentModel.decayFreshMinute(small); mins++; }
        check(small == 0 && mins == 3, "valores pequenos llegan a 0 (" + mins + " min)");
        MemoryBook b = new MemoryBook();
        for (int i = 0; i < 10; i++) b.addScentOnDeath();
        int sed = b.scentSediment();
        for (int m = 0; m < 600; m++) b.decayScentMinute();
        check(b.scentFresh() == 0 && b.scentSediment() == sed && b.scent() == sed, "tras 10 h de vida solo queda el sedimento (" + b.scent() + ")");
        check(WitchModel.levelOf(b.scent()) == 1, "10 muertes dejan un rastro permanente de nivel 1");

        System.out.println("Vida media configurable (adaptacion)");
        int f30 = 400;
        for (int m = 0; m < 30; m++) f30 = ScentModel.decayFreshMinute(f30, 30);
        check(f30 >= 185 && f30 <= 205, "con vida media 30 min, 30 min dejan ~la mitad, con el redondeo hacia abajo de cada minuto (" + f30 + ")");
        check(ScentConfig.parse(null).freshHalfLifeMinutes == ScentModel.DEFAULT_FRESH_HALF_LIFE_MIN, "sin archivo: valor por defecto");
        check(ScentConfig.parse("freshHalfLifeMinutes=45").freshHalfLifeMinutes == 45, "lee el valor del archivo");
        check(ScentConfig.parse("freshHalfLifeMinutes=0").freshHalfLifeMinutes == 1
            && ScentConfig.parse("freshHalfLifeMinutes=999999").freshHalfLifeMinutes == 1440, "valores fuera de rango se recortan (1..1440)");
        check(ScentConfig.parse("freshHalfLifeMinutes=abc").freshHalfLifeMinutes == ScentModel.DEFAULT_FRESH_HALF_LIFE_MIN, "valor ilegible: por defecto");
        check(ScentConfig.parse(ScentConfig.parse("freshHalfLifeMinutes=20").toText()).freshHalfLifeMinutes == 20, "toText/parse ida y vuelta");
        ScentModel.setFreshHalfLifeMin(60);
        check(ScentModel.decayFreshMinute(400) > ScentModel.decayFreshMinute(400, 12), "la vida media configurada se aplica");
        ScentModel.setFreshHalfLifeMin(ScentModel.DEFAULT_FRESH_HALF_LIFE_MIN);

        System.out.println("Momento de mayor intensidad: justo despues de volver");
        MemoryBook c = new MemoryBook();
        for (int i = 0; i < 20; i++) { c.addScentOnDeath(); for (int m = 0; m < 120; m++) c.decayScentMinute(); }
        int calm = c.scent();
        c.addScentOnDeath();
        int justBack = c.scent();
        for (int m = 0; m < 30; m++) c.decayScentMinute();
        int later = c.scent();
        check(justBack > later && later > calm, "volver > 30 min despues > antes de morir (" + justBack + " > " + later + " > " + calm + ")");

        System.out.println("Cambios de otros sistemas (divergencias)");
        MemoryBook d = new MemoryBook();
        for (int i = 0; i < 5; i++) d.addScentOnDeath();
        int dsed = d.scentSediment();
        d.addScent(-80);
        check(d.scentSediment() == dsed, "un cambio negativo no toca el sedimento");
        d.addScent(50);
        check(d.scentSediment() == dsed, "un cambio positivo es olor fresco");

        System.out.println("Guardado y migracion");
        MemoryBook e = new MemoryBook();
        for (int i = 0; i < 7; i++) e.addScentOnDeath();
        e.decayScentMinute();
        MemoryBook re = MemoryCodec.read(MemoryCodec.write(e));
        check(re.scentSediment() == e.scentSediment() && re.scentFresh() == e.scentFresh(), "las dos capas sobreviven al guardado");
        String w = MemoryCodec.write(e);
        check(w.contains("\nw\t" + e.scent() + "\n"), "se sigue escribiendo el total \"w\" para versiones anteriores");
        MemoryBook old = MemoryCodec.read("ZCM1\nn\t9\ns\t8\t8\t0\nw\t500\nend\n");
        check(old.scent() == 500, "guardado antiguo: el total no cambia (" + old.scent() + ")");
        check(old.scentSediment() == 160 && old.scentFresh() == 340, "guardado antiguo: 8 muertes = 160 de sedimento, el resto fresco ("
            + old.scentSediment() + "/" + old.scentFresh() + ")");
        MemoryBook old2 = MemoryCodec.read("ZCM1\nw\t500\ns\t100\t100\t0\nend\n");
        check(old2.scentSediment() == ScentModel.SEDIMENT_CAP - 100 && old2.scent() == 500,
            "guardado antiguo con el total antes que las muertes: el sedimento no pasa del total (" + old2.scentSediment() + ")");
        MemoryBook none = MemoryCodec.read("ZCM1\nn\t1\ns\t0\t0\t0\nend\n");
        check(none.scent() == 0 && none.scentSediment() == 0, "guardado sin olor carga en 0");
        MemoryBook bad = MemoryCodec.read("ZCM1\nw2\t9999\t9999\nend\n");
        check(bad.scentSediment() == ScentModel.SEDIMENT_CAP && bad.scent() == ScentModel.MAX, "capas fuera de rango se recortan");
        MemoryBook both = MemoryCodec.read("ZCM1\ns\t3\t3\t0\nw\t999\nw2\t60\t40\nend\n");
        check(both.scentSediment() == 60 && both.scentFresh() == 40, "si hay capas, mandan sobre el total antiguo");

        System.out.println("Sombra visual: sutil y comoda (ShadowVeil)");
        check(ShadowVeil.target(1000, 800, 1F, 100, false) <= ShadowVeil.MAX_OPACITY + 1e-6, "opacidad maxima " + ShadowVeil.MAX_OPACITY + " incluso al maximo de olor y en oscuridad");
        check(ShadowVeil.target(1000, 800, 0F, 100, false) <= ShadowVeil.MAX_OPACITY * 0.55F, "de dia, como mucho ~la mitad (" + ShadowVeil.target(1000, 800, 0F, 100, false) + ")");
        check(ShadowVeil.target(ScentModel.SEDIMENT_CAP / 2, 0, 1F, 100, false) == 0F, "nivel 1 permanente: nada");
        check(ShadowVeil.target(1000, 800, 1F, 0, false) == 0F, "intensidad 0 = desactivada");
        check(Math.abs(ShadowVeil.target(1000, 800, 1F, 50, false) - ShadowVeil.target(1000, 800, 1F, 100, false) / 2) < 1e-6, "intensidad 50% = mitad");
        check(ShadowVeil.target(1000, 800, 1F, 100, true) == 0F, "suprimida (combate, cinematica, vision dificil) = 0");
        float o = 0F; int ticks = 0;
        while (o < ShadowVeil.MAX_OPACITY - 1e-4 && ticks < 10_000) { o = ShadowVeil.step(o, ShadowVeil.MAX_OPACITY); ticks++; }
        check(ticks >= 400, "aparece despacio: " + ticks / 20 + " s hasta el maximo");
        int fall = 0;
        while (o > 0F && fall < 1000) { o = ShadowVeil.step(o, 0F); fall++; }
        check(fall <= 22, "se retira rapido en combate: " + fall + " ticks");

        // sesion larga simulada: 4 h, ciclo dia/noche de 20 min, muertes cada ~25 min, combates de ~20 s cada ~3 min
        java.util.Random rnd = new java.util.Random(7);
        MemoryBook ses = new MemoryBook();
        for (int i = 0; i < 25; i++) ses.addScentOnDeath();
        for (int m = 0; m < 600; m++) ses.decayScentMinute();
        float cur = 0F, prevD = 0F, maxStep = 0F, peak = 0F; int reversals = 0, visible = 0, combatLeft = 0;
        int total4h = 4 * 60 * 60 * 20;
        for (int t = 0; t < total4h; t++) {
            if (t % 1200 == 0) ses.decayScentMinute();
            if (rnd.nextInt(30_000) == 0) ses.addScentOnDeath();
            if (rnd.nextInt(3_600) == 0) combatLeft = 400;
            if (combatLeft > 0) combatLeft--;
            float dark = (float) (0.5 + 0.5 * Math.sin(t * 2 * Math.PI / 24_000));
            float next = ShadowVeil.step(cur, ShadowVeil.target(ses.scent(), ses.scentFresh(), dark, 100, combatLeft > 0));
            float dd = next - cur;
            maxStep = Math.max(maxStep, Math.abs(dd));
            if (dd != 0F && prevD != 0F && Math.signum(dd) != Math.signum(prevD) && Math.abs(dd) > 1e-4F) reversals++;
            if (dd != 0F) prevD = dd;
            if (next > 0F) visible++;
            peak = Math.max(peak, next);
            cur = next;
        }
        System.out.println("  info sesion de 4 h: pico " + String.format("%.3f", peak) + ", visible " + (100 * visible / total4h)
            + "% del tiempo, cambios de sentido " + reversals + ", paso maximo por tick " + String.format("%.4f", maxStep));
        check(peak <= ShadowVeil.MAX_OPACITY + 1e-6, "sesion de 4 h: nunca pasa del maximo");
        check(maxStep <= ShadowVeil.FALL_PER_TICK + 0.001F, "sesion de 4 h: sin saltos (paso maximo " + String.format("%.4f", maxStep) + ")");
        check(reversals <= 4 * 60, "sesion de 4 h: sin parpadeos (" + reversals + " cambios de sentido, menos de 1 por minuto)");

        System.out.println("Sombra visual: capas y movimiento lento (rediseno)");
        check(Math.abs(ShadowVeil.W_RIM + ShadowVeil.W_FRONT + ShadowVeil.W_HAZE - 1F) < 1e-6,
            "los pesos de las capas suman 1: la composicion nunca supera la opacidad decidida (max " + ShadowVeil.MAX_OPACITY + ")");
        double wmin = 9, wmax = -9, maxDw = 0;
        for (int i = 0; i < 60 * 60 * 60; i++) {           // 1 h a 60 fps
            double t = i / 60.0, wv = ShadowVeil.wander(31L, t, 31.0);
            wmin = Math.min(wmin, wv); wmax = Math.max(wmax, wv);
            if (i > 0) maxDw = Math.max(maxDw, Math.abs(wv - ShadowVeil.wander(31L, t - 1 / 60.0, 31.0)));
        }
        check(wmin >= -1 && wmax <= 1 && wmax - wmin > 1.0, "la deriva cubre su rango [-1,1] (" + String.format("%.2f..%.2f", wmin, wmax) + ")");
        check(maxDw < 0.002, "la deriva es continua: cambio maximo por fotograma " + String.format("%.5f", maxDw));
        boolean periodic = true;
        for (int k = 1; k <= 40 && periodic; k++) {
            double lag = k * 31.0, diff = 0;
            for (int i = 0; i < 2000; i++) diff = Math.max(diff, Math.abs(ShadowVeil.wander(31L, i * 1.7, 31.0) - ShadowVeil.wander(31L, i * 1.7 + lag, 31.0)));
            periodic = diff < 0.05;
        }
        check(!periodic, "la deriva no se repite con un periodo multiplo de su celda");
        float sMin = 9, sMax = 0; double maxEdgeSpeed = 0;
        for (int i = 0; i < 60 * 60 * 30; i++) {
            double t = i / 60.0;
            float sc = ShadowVeil.layerScale(ShadowVeil.MAX_OPACITY, t, 21L, 23.0);
            sMin = Math.min(sMin, sc); sMax = Math.max(sMax, sc);
            if (i > 0) maxEdgeSpeed = Math.max(maxEdgeSpeed, Math.abs(sc - ShadowVeil.layerScale(ShadowVeil.MAX_OPACITY, t - 1 / 60.0, 21L, 23.0)) * 60 * 427 / 2);
        }
        check(sMin >= ShadowVeil.OVERSCAN, "la escala nunca baja de " + ShadowVeil.OVERSCAN + ": la sombra nunca entra en el centro despejado");
        check(maxEdgeSpeed < 1.5, "avance/repliegue lento: el frente se mueve como mucho " + String.format("%.2f", maxEdgeSpeed) + " px de GUI por segundo");
        check(ShadowVeil.layerScale(0.01F, 100, 21L, 23.0) > ShadowVeil.layerScale(ShadowVeil.MAX_OPACITY, 100, 21L, 23.0) + 0.1,
            "con poca presencia la sombra esta replegada; con mas, avanza");
        double[] fr = ShadowVeil.frame(17 * 1.9 - 1e-9, 17, 1.9);
        check((int) fr[0] == 16 && (int) fr[1] == 0, "el bucle de fotogramas enlaza el ultimo con el primero");
        double[] f2 = ShadowVeil.frame(5.0, 17, 1.9);
        check((int) f2[0] == 2 && Math.abs(f2[2] - (5.0 / 1.9 - 2)) < 1e-9, "fundido entre fotogramas continuo");

        check(!ScentConfig.parse("").ambientManifestations && !ScentConfig.defaults().ambientManifestations, "manifestaciones ambientales apagadas por defecto");
        check(ScentConfig.parse("ambientManifestations=true").ambientManifestations && !ScentConfig.parse(ScentConfig.defaults().toText()).ambientManifestations, "ambientManifestations se lee y se escribe");
        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
