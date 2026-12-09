package com.mzcheckpoint.lifaus;

/** Tests of the exclusive biome geometry and its persistence (no Minecraft). */
public final class LifausTerrainSim {
    static int ok = 0, bad = 0;
    static void check(boolean c, String m) { if (c) ok++; else { bad++; System.out.println("FALLO: " + m); } }

    public static void main(String[] a) {
        int H = LifausTerrain.HALF, S = LifausTerrain.SKIRT;
        check(LifausTerrain.inBiome(-H, -H) && LifausTerrain.inBiome(H - 1, H - 1) && !LifausTerrain.inBiome(H, 0) && !LifausTerrain.inBiome(0, -H - 1), "cuadrado de 400 x 400 exacto");
        int n = 0; for (int x = -H - 2; x <= H + 2; x++) if (LifausTerrain.inBiome(x, 0)) n++;
        check(n == 400, "400 columnas en una fila: " + n);
        // levelling: inside = baseY always; beyond skirt = natural; skirt monotone and continuous (max step 1 per block for a 30-block difference)
        boolean flatIn = true; for (int x = -H; x < H; x += 7) for (int z = -H; z < H; z += 7) flatIn &= LifausTerrain.target(70, 95, x, z) == 70;
        check(flatIn, "dentro del cuadrado el terreno queda a baseY");
        check(LifausTerrain.target(70, 95, H + S, 0) == 95 && LifausTerrain.target(70, 95, H + S + 50, 0) == 95, "pasada la falda queda el terreno natural");
        int prev = 70, worst = 0; boolean mono = true;
        for (int e = 0; e <= S + 2; e++) { int t = LifausTerrain.target(70, 100, H - 1 + e, 0); worst = Math.max(worst, Math.abs(t - prev)); mono &= t >= prev; prev = t; }
        check(mono && worst <= 3, "falda suave y monotona (salto maximo " + worst + ")");
        check(LifausTerrain.target(70, 40, H + 10, 5) < 70 && LifausTerrain.target(70, 40, H + 10, 5) > 40, "falda hacia abajo tambien suave");
        // symmetric corners
        check(LifausTerrain.target(70, 99, H, H) == LifausTerrain.target(70, 99, -H - 1, -H - 1), "simetria de las esquinas");
        // chunks
        check(LifausTerrain.chunkInRegion(0, 0, 0, 0) && !LifausTerrain.chunkInRegion(40, 0, 0, 0) && LifausTerrain.chunkInRegion(14, 0, 0, 0), "chunks de la region");
        int chunks = 0; for (int cx = -30; cx <= 30; cx++) for (int cz = -30; cz <= 30; cz++) if (LifausTerrain.chunkInRegion(cx, cz, 0, 0)) chunks++;
        check(chunks >= 625 && chunks <= 31 * 31, "cantidad de chunks " + chunks);
        // biome cells: exactly the square, in multiples of 4
        int cells = 0; for (int x = -60; x <= 60; x++) for (int z = -60; z <= 60; z++) if (LifausTerrain.biomeCell(x, z, 0, 0)) cells++;
        check(cells == 100 * 100, "100 x 100 celdas de 4 bloques = 400 x 400: " + cells);
        check(LifausTerrain.biomeCell(0, 0, 0, 0) && !LifausTerrain.biomeCell(50, 0, 0, 0) && !LifausTerrain.biomeCell(-51, 0, 0, 0), "celdas de borde");
        // mist
        check(LifausTerrain.ambientFog(0, 0) == LifausTerrain.AMBIENT && LifausTerrain.ambientFog(H + 30, 0) == 0 && LifausTerrain.ambientFog(H + 10, 0) > 0, "niebla ambiental: dentro, fuera, borde");
        check(LifausTerrain.AMBIENT <= 0.5, "la niebla ambiental no impide pelear (la del encuentro es mayor)");
        // persistence
        LifausData d = new LifausData(1000, 2000); d.markValidated(1, 0, 70, 0);
        check(d.levels() && d.canRelocate(), "reglas v3: nivela, puede moverse mientras no se haya hecho nada");
        d.markTerrain(5, 6); d.markBiome(5, 6); d.markTerrain(-3, 4);
        LifausData r = LifausData.read(d.write());
        check(r != null && r.hasTerrain(5, 6) && r.hasBiome(5, 6) && r.hasTerrain(-3, 4) && !r.hasBiome(-3, 4) && r.terrainDone() == 2 && r.biomeDone() == 1, "progreso de terreno y bioma persistente (negativos incluidos)");
        check(!r.canRelocate() && !r.canRevalidate(), "tras tocar el terreno el sitio ya no se mueve");
        LifausData old = LifausData.read(new LifausData(1, 2).write());
        check(old != null && !old.levels(), "sitio sin validar o de reglas viejas: no nivela");
        String legacy = d.write().replace("g\t" + LifausSite.RULES + "\n", "g\t2\n");
        check(!LifausData.read(legacy).levels(), "sitio de reglas v2 ya construido: nunca se nivela");
        // never duplicates: marking twice keeps one entry
        LifausData e = new LifausData(0, 0); e.markValidated(0, 0, 64, 0); e.markTerrain(1, 1); e.markTerrain(1, 1);
        check(e.terrainDone() == 1, "marcar dos veces no duplica");
        System.out.println("LifausTerrainSim: " + ok + " ok, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
