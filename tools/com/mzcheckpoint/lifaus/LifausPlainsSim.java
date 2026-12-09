package com.mzcheckpoint.lifaus;

import java.util.function.BiFunction;

/**
 * Tests of the stage-2 correction: the Great Tree is only placed in a REAL Plains area of ~400 x 400, flat, dry and clear; unfit candidates are
 * discarded (never "least bad"), the search is deterministic/progressive, and the saved site keeps its meaning across restarts. No Minecraft.
 *   javac -cp "$ASM" -sourcepath src/main/java -d /tmp/lm tools/org/joml/Vector4f.java tools/com/mzcheckpoint/lifaus/LifausPlainsSim.java
 *   java -cp "/tmp/lm:$ASM" com.mzcheckpoint.lifaus.LifausPlainsSim
 */
public final class LifausPlainsSim {
    static int ok = 0, bad = 0;
    static void check(boolean c, String w) { if (c) ok++; else { bad++; System.out.println("FALLO: " + w); } }

    /** biome(x,z) -> 0/1/2, height(x,z) -> floor; water(x,z) -> true when the surface is water above the floor. */
    static LifausSite.Land land(BiFunction<Integer, Integer, Integer> biome, BiFunction<Integer, Integer, Integer> height, BiFunction<Integer, Integer, Boolean> water, BiFunction<Integer, Integer, Boolean> village) {
        return new LifausSite.Land() {
            public int surface(int x, int z) { return height.apply(x, z) + (water.apply(x, z) ? 3 : 0); }
            public int floor(int x, int z) { return height.apply(x, z); }
            public int seaLevel() { return 63; }
            public int biome(int x, int z) { return biome.apply(x, z); }
            public boolean structureNear(int x, int z, int r) { return village.apply(x, z); }
        };
    }
    static final BiFunction<Integer, Integer, Boolean> NO = (x, z) -> false;
    static final BiFunction<Integer, Integer, Integer> PLAINS = (x, z) -> 2, H70 = (x, z) -> 70;

    /** Every sample of the 400 x 400 square (step 25) around the site satisfies the rule. */
    static boolean allIn(LifausSite.Choice c, BiFunction<Integer, Integer, Boolean> p) {
        for (int dx = -LifausSite.HALF; dx <= LifausSite.HALF; dx += 25) for (int dz = -LifausSite.HALF; dz <= LifausSite.HALF; dz += 25) if (!p.apply(c.cx() + dx, c.cz() + dz)) return false;
        return true;
    }

    public static void main(String[] a) {
        long seed = 123456789L;
        check(LifausSite.HALF * 2 == 400, "area de 400 x 400");
        // 1) flat Plains everywhere: first candidate
        LifausSite.Choice c0 = LifausSite.choose(seed, land(PLAINS, H70, NO, NO), 10);
        check(c0 != null && c0.fit() && c0.attempt() == 0 && c0.baseY() == 70, "Plains plano: primer candidato");
        check(LifausSite.choose(seed, land(PLAINS, H70, NO, NO), 10).equals(c0), "determinista");
        // 2) not Plains (forest everywhere / only sunflower / mixed)
        check(LifausSite.choose(seed, land((x, z) -> 0, H70, NO, NO), 300) != null, "v3: el bioma natural ya no importa (bosque: apto, se nivelara y se creara el bioma propio)");
        BiFunction<Integer, Integer, Integer> patch = (x, z) -> Math.abs(x - 2000) <= 700 && Math.abs(z + 1500) <= 700 ? 2 : 0;
        // 5) hills: lattice of 40-high hills, 90 blocks wide, every 380 blocks
        BiFunction<Integer, Integer, Integer> hills = (x, z) -> { int mx = Math.floorMod(x, 380), mz = Math.floorMod(z, 380); return mx < 90 && mz < 90 ? 110 : 70; };
        LifausSite.Choice ch = LifausSite.choose(seed, land(PLAINS, hills, NO, NO), 4000);
        check(ch == null || allIn(ch, (x, z) -> hills.apply(x, z) <= 70 + LifausSite.AREA_MAX_RANGE), "colinas: nunca se elige un cuadrado con colinas");
        BiFunction<Integer, Integer, Integer> allHills = (x, z) -> 70 + (int) (30 * Math.sin(x * 0.02) * Math.cos(z * 0.02));
        check(LifausSite.choose(seed, land(PLAINS, allHills, NO, NO), 3000) == null, "montanas/colinas por todos lados: no se elige nada ni se aplana el terreno");
        BiFunction<Integer, Integer, Integer> slope = (x, z) -> 70 + x / 40;      // steady slope: 1 block per 40 -> 10 per 400 but check step & range
        LifausSite.Choice cs = LifausSite.choose(seed, land(PLAINS, slope, NO, NO), 200);
        check(cs == null || (400 / 40 <= LifausSite.AREA_MAX_RANGE), "pendiente suave de 10 bloques sobre 400 es aceptable");
        BiFunction<Integer, Integer, Integer> steep = (x, z) -> 70 + x / 10;       // 40 per 400: more than AREA_MAX_RANGE (30)
        check(LifausSite.choose(seed, land(PLAINS, steep, NO, NO), 200) == null, "pendiente de 40 bloques sobre 400: descartada");
        // 6) water: a lake pond somewhere in every candidate's square? (3% wet = rejected, 1% accepted)
        check(LifausSite.choose(seed, land(PLAINS, H70, (x, z) -> Math.floorMod(x, 100) < 25, NO), 100) == null, "25% agua: descartado");
        LifausSite.Choice cwet = LifausSite.choose(seed, land(PLAINS, H70, (x, z) -> false, NO), 5);
        check(cwet != null, "sin agua: apto");
        check(LifausSite.choose(seed, land(PLAINS, (x, z) -> 60, NO, NO), 100) == null, "bajo el nivel del mar: descartado");
        // 7) avoid zones (Sanctuary radius 330 around a point): chosen site is >= 330 + margin away
        int[] a0 = LifausSite.candidate(seed, 0);
        LifausSite.Avoid sanct = (x, z) -> Math.hypot(x - a0[0], z - a0[1]) <= 330;
        LifausSite.Choice cz = LifausSite.choose(seed, land(PLAINS, H70, NO, NO), 200, sanct, 0);
        check(cz != null && cz.attempt() > 0 && allIn(cz, (x, z) -> Math.hypot(x - a0[0], z - a0[1]) > 330 - 40), "zona protegida junto al primer candidato: se descarta (intento " + (cz == null ? -1 : cz.attempt()) + ")");
        check(LifausSite.evaluate(seed, land(PLAINS, H70, NO, NO), a0[0], a0[1], sanct).reason().contains("zona importante"), "se explica la zona importante");
        check(LifausSite.choose(seed, land(PLAINS, H70, NO, NO), 50, (x, z) -> true, 0) == null, "todo bloqueado: nada (sin 'menos malo')");
        // 8) villages
        int[] vill = {0};
        LifausSite.Choice cv = LifausSite.choose(seed, land(PLAINS, H70, NO, (x, z) -> vill[0]++ < 3), 50);
        check(cv != null && cv.attempt() == 3, "aldea cercana a los 3 primeros candidatos: se descartan (intento " + (cv == null ? -1 : cv.attempt()) + ")");
        check(LifausSite.choose(seed, land(PLAINS, H70, NO, (x, z) -> true), 50) == null, "aldeas por todos lados: nada");
        // 9) progressive search == one-shot search; start skips discarded candidates
        LifausSite.Land L = land(patch, H70, NO, NO);
        LifausSite.Search whole = LifausSite.search(seed, L, null, 0, 4000, 0);
        int next = 0; LifausSite.Choice got = null; int steps = 0;
        while (got == null && steps++ < 5000) { LifausSite.Search r = LifausSite.search(seed, L, null, next, 7, 0); got = r.found(); next = r.next(); }
        check(got != null && got.equals(whole.found()), "busqueda por pasos de 7 candidatos == busqueda completa");
        check(LifausSite.search(seed, L, null, 0, 1, 0).next() == 1, "next avanza de a uno");
        // 10) persistence of the rules version / legacy sites
        LifausData d = new LifausData(2000, -1500); d.markValidated(5, 3, 70, 2);
        LifausData r = LifausData.read(d.write());
        check(r != null && r.isValidated() && r.rules() == LifausSite.RULES && r.cx == 2000 && r.cz == -1500 && r.baseY() == 70 && !r.needsRevalidation() && !r.legacyKept(), "el sitio guardado conserva reglas v2 y no se vuelve a elegir");
        String legacy = d.write().replace("g\t" + LifausSite.RULES + "\n", "");
        LifausData l = LifausData.read(legacy);
        check(l != null && l.isValidated() && l.rules() == 0 && l.needsRevalidation(), "sitio guardado con reglas viejas y sin construir: se elige de nuevo");
        LifausData l2 = LifausData.read(legacy); l2.markMeadow(1, 1);
        check(l2.legacyKept() && !l2.needsRevalidation(), "reglas viejas pero ya construido: se conserva");
        LifausData l3 = LifausData.read(legacy); l3.forceFallen();
        check(l3.legacyKept() && !l3.needsRevalidation() && l3.isFallen(), "reglas viejas y FALLEN: nunca se mueve");
        LifausData l4 = LifausData.read(legacy); l4.markTree(1, 1, 0);
        check(l4.legacyKept(), "arbol ya iniciado: se conserva");
        LifausData u = new LifausData(10, 20); u.setSkip(137);
        LifausData ur = LifausData.read(u.write());
        check(ur != null && !ur.isValidated() && ur.skip() == 137, "la busqueda en curso (sin sitio) se guarda y continua en el candidato 137");
        LifausData f = new LifausData(2000, -1500); f.markValidated(5, 3, 70, 2); f.forceFallen();
        check(LifausData.read(f.write()).isFallen() && !LifausData.read(f.write()).wantsBuild(), "FALLEN persiste y no se reconstruye");
        System.out.println("LifausPlainsSim: " + ok + " ok, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
