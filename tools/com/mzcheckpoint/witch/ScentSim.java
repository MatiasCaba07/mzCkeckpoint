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
        for (int m = 0; m < ScentModel.FRESH_HALF_LIFE_MIN; m++) fresh = ScentModel.decayFreshMinute(fresh);
        check(fresh >= 190 && fresh <= 205, "una vida media (" + ScentModel.FRESH_HALF_LIFE_MIN + " min) deja ~la mitad (" + fresh + ")");
        int small = 3, mins = 0;
        while (small > 0 && mins < 100) { small = ScentModel.decayFreshMinute(small); mins++; }
        check(small == 0 && mins == 3, "valores pequenos llegan a 0 (" + mins + " min)");
        MemoryBook b = new MemoryBook();
        for (int i = 0; i < 10; i++) b.addScentOnDeath();
        int sed = b.scentSediment();
        for (int m = 0; m < 600; m++) b.decayScentMinute();
        check(b.scentFresh() == 0 && b.scentSediment() == sed && b.scent() == sed, "tras 10 h de vida solo queda el sedimento (" + b.scent() + ")");
        check(WitchModel.levelOf(b.scent()) == 1, "10 muertes dejan un rastro permanente de nivel 1");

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

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
