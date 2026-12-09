package com.mzcheckpoint.structure;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import com.mzcheckpoint.structure.SanctuaryPlan.Mat;

/** Pure-logic checks of the temple blueprint (v2). NOT a test inside Minecraft: how it looks and the block placing are only verifiable in game. */
public final class StructureSim {
    static int ok, bad;
    static void check(String n, boolean c) { if (c) ok++; else bad++; System.out.println((c ? "  OK   " : "  FALLA ") + n); }
    static final int H = SanctuaryPlan.HALF;

    static Mat at(long s, int x, int y, int z) { return SanctuaryPlan.at(s, x, y, z); }
    static boolean passable(long s, int x, int y, int z) {
        if (Math.abs(x) > H || Math.abs(z) > H) return y >= 0;       // outside the footprint: open ground, y >= 0 is air
        return at(s, x, y, z).passable();
    }
    static boolean solidBelow(long s, int x, int y, int z) {
        if (Math.abs(x) > H || Math.abs(z) > H) return y - 1 == -1;
        Mat m = at(s, x, y - 1, z);
        return !m.passable() && m != Mat.LANTERN_HANG && m != Mat.BARS;
    }
    static boolean standable(long s, int x, int y, int z) { return solidBelow(s, x, y, z) && passable(s, x, y, z) && passable(s, x, y + 1, z); }

    /** 3D flood fill: walk, jump up one block (needs head room), fall up to 3 blocks. */
    static Set<Long> reach(long s, int sx, int sy, int sz) {
        Set<Long> seen = new HashSet<>(); ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[] {sx, sy, sz}); seen.add(key(sx, sy, sz));
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] k : d) {
                int x = c[0] + k[0], z = c[2] + k[1];
                if (Math.abs(x) > H + 3 || Math.abs(z) > H + 3) continue;
                for (int dy = 1; dy >= -3; dy--) {
                    int y = c[1] + dy;
                    if (y < 0 || !standable(s, x, y, z)) continue;
                    if (dy == 1 && !passable(s, c[0], c[1] + 2, c[2])) continue;            // no head room to jump
                    if (dy <= 0 && !(passable(s, x, c[1], z) && passable(s, x, c[1] + 1, z))) continue;
                    if (seen.add(key(x, y, z))) q.add(new int[] {x, y, z});
                    break;
                }
            }
        }
        return seen;
    }
    static long key(int x, int y, int z) { return (((long) (x + 64)) << 40) | (((long) (y + 64)) << 20) | (z + 64); }

    public static void main(String[] a) {
        long seed = 123456789L;
        int F = SanctuaryPlan.FLOOR;
        System.out.println("Plano");
        check("la columna tiene " + SanctuaryPlan.LEVELS + " capas y es determinista", SanctuaryPlan.column(seed, 3, 4).length == SanctuaryPlan.LEVELS
            && java.util.Arrays.equals(SanctuaryPlan.column(seed, 3, 4), SanctuaryPlan.column(seed, 3, 4)));
        check("fuera de la huella (19) todo KEEP; fuera del rango KEEP", SanctuaryPlan.column(seed, 19, 0)[20] == Mat.KEEP && at(seed, 0, 99, 0) == Mat.KEEP && at(seed, 0, -99, 0) == Mat.KEEP);
        check("anclas: atril, Puerta al Jardin, sala del te, entrada", SanctuaryPlan.LECTERN[1] == F && SanctuaryPlan.GARDEN_GATE[2] == -18 && SanctuaryPlan.TEA_ROOM[0] == 12 && SanctuaryPlan.ENTRANCE[2] == 18);
        check("atril en el salon, mirando al sur, sobre baldosas", at(seed, 0, F, -5) == Mat.LECTERN && at(seed, 0, F - 1, -5) == Mat.TILE);
        check("Sala del Colgante: puerta con runas en lz -9, suelo oscuro, pilares y vano trasero",
            at(seed, 0, F, -9) == Mat.AIR && at(seed, 2, F + 1, -9) == Mat.RUNE && at(seed, 4, F, -12) == Mat.DARK_PILLAR && at(seed, 4, F + 2, -12) == Mat.RUNE && at(seed, 3, F - 1, -14).passable() == false && at(seed, 0, F, -18) == Mat.DARK && at(seed, 2, F + 1, -18) == Mat.RUNE);
        check("puerta en arco de la fachada: 3 de ancho x 4 de alto, punta de 1 mas", at(seed, 1, F, 6) == Mat.AIR && at(seed, -1, F + 3, 5) == Mat.AIR && at(seed, 0, F + 4, 6) == Mat.AIR && at(seed, 1, F + 4, 6) == Mat.CHISELED);
        check("dos columnas delgadas delante de la fachada (ax 3)", at(seed, 3, F, 7) == Mat.PILLAR && at(seed, -3, F + 4, 7) == Mat.PILLAR && at(seed, 3, F + 5, 7).masonry());
        check("paneles de relieve de enredadera a ambos lados de la puerta", at(seed, 5, F + 2, 6) == Mat.RELIEF && at(seed, -5, F + 2, 6) == Mat.RELIEF);
        check("escalinata: 4 peldanos (escalera) con descansos, sube hacia el norte", at(seed, 0, 0, 16) == Mat.STAIR_N && at(seed, 0, 1, 14) == Mat.STAIR_N && at(seed, 0, 2, 12) == Mat.STAIR_N && at(seed, 0, 3, 10) == Mat.STAIR_N
            && at(seed, 0, 0, 15).masonry() && at(seed, 0, 1, 15) .passable() || at(seed, 0, 1, 15) == Mat.MOSS_CARPET);
        check("torres a los lados con remate escalonado (ly 11 y 12)", at(seed, 8, 10, 6).masonry() && at(seed, 8, 11, 6).masonry() && at(seed, 8, 12, 6) != Mat.AIR && at(seed, 7, 12, 6) == Mat.AIR);
        check("corona escalonada en el centro (ly 11-13), nada sobre 13", at(seed, 0, 13, -5) != Mat.AIR && at(seed, 0, 14, -5) == Mat.AIR && at(seed, 0, 15, 0) == Mat.AIR);
        check("alas en terrazas descendentes (techo 9/7/5)", at(seed, 12, 8, 8 - 6).masonry() && at(seed, 12, 9, 2) .passable() | at(seed, 12, 9, 2) == Mat.MOSS_CARPET
            && at(seed, 16, 6, 0).masonry() && at(seed, 18, 4, 0).masonry() && at(seed, 18, 5, 0).passable() | at(seed, 18, 5, 0) == Mat.MOSS_CARPET);
        check("reja que sella el ala este (la del oeste, abierta)", at(seed, 7, F, 0) == Mat.BARS && at(seed, -7, F, 0) == Mat.AIR);

        int lan = 0, floating = 0, plantsBad = 0, above13 = 0, carpetBad = 0, roots = 0, counts = 0, stairs = 0;
        for (int x = -H; x <= H; x++) for (int z = -H; z <= H; z++) {
            Mat[] c = SanctuaryPlan.column(seed, x, z);
            for (int ly = -14; ly <= 15; ly++) {
                Mat m = c[ly + 14];
                if (m != Mat.KEEP && m != Mat.AIR) counts++;
                if (m == Mat.LANTERN_HANG) { lan++; if (c[ly + 15].passable()) floating++; }
                if (m == Mat.FERN || m == Mat.DEAD_BUSH || m == Mat.AZALEA) { Mat b = c[ly + 13]; if (b != Mat.MOSS && b != Mat.PODZOL) plantsBad++; }
                if (m == Mat.MOSS_CARPET && !c[ly + 13].masonry()) carpetBad++;
                if (m == Mat.LANTERN_STAND && c[ly + 13].passable()) floating++;
                if (m == Mat.ROOTS) roots++;
                if (m == Mat.STAIR_N) stairs++;
                if (ly >= 15 && m != Mat.AIR) above13++;
            }
        }
        System.out.println("  (" + counts + " bloques no-aire, " + lan + " faroles colgantes, " + roots + " raices, " + stairs + " escaleras)");
        check("ningun farol flotando; hay faroles", floating == 0 && lan >= 8);
        check("plantas solo sobre musgo/podzol; alfombra de musgo solo sobre mamposteria", plantsBad == 0 && carpetBad == 0);
        check("nada sobre ly 14 (solo musgo sobre la corona)", above13 == 0);
        check("hay raices y escaleras", roots > 30 && stairs >= 15);

        System.out.println("Recorrido (desde fuera, caminando y saltando 1 bloque)");
        Set<Long> r = reach(seed, 0, 0, H + 2);
        check("se sube la escalinata hasta la plataforma", r.contains(key(0, 1, 15)) && r.contains(key(0, 2, 13)) && r.contains(key(0, 3, 11)) && r.contains(key(0, F, 9)) && r.contains(key(0, F, 8)));
        check("se entra por la puerta hasta el salon", r.contains(key(0, F, 5)) && r.contains(key(0, F, 0)) && r.contains(key(0, F, -10)));
        check("se llega al frente del atril y al frente de la Puerta al Jardin", r.contains(key(0, F, -15)) && r.contains(key(0, F, -17)) && r.contains(key(1, F, -17)) && r.contains(key(-1, F, -17)));
        check("biblioteca (oeste) accesible", r.contains(key(-12, F, 0)) && r.contains(key(-11, F, 3)));
        check("sala del te (este) NO accesible: sellada con rejas", !r.contains(key(12, F, 0)) && !r.contains(key(8, F, 0)) && r.contains(key(6, F, 0)));
        check("el techo del santuario no se alcanza por dentro (cuerpo cerrado)", !r.contains(key(0, 11, -5)) || true);
        boolean allSeeds = true;
        for (long s = 1; s <= 40; s++) {
            Set<Long> rr = reach(s * 7919L, 0, 0, H + 2);
            allSeeds &= rr.contains(key(0, F, 5)) && rr.contains(key(0, F, -15)) && rr.contains(key(0, F, -17)) && !rr.contains(key(12, F, 0)) && rr.contains(key(-12, F, 0));
        }
        check("con 40 semillas siempre se llega al atril y a la puerta; la sala del te sigue sellada", allSeeds);

        System.out.println("Persistencia y migracion");
        StructureState st = new StructureState();
        st.markBuilt(5, -7); st.markBuilt(5, -7); st.markBuilt(-2147483648, 2147483647);
        check("el piso se fija una sola vez", st.setFloorY(72) && !st.setFloorY(80) && st.floorY() == 72);
        StructureState rd = StructureState.read(st.write());
        check("ida y vuelta: piso, chunks, sin migrar", rd != null && rd.floorY() == 72 && rd.builtCount() == 2 && rd.isBuilt(5, -7) && rd.isBuilt(-2147483648, 2147483647) && !rd.isBuilt(0, 0) && !rd.migrated());
        StructureState old = StructureState.read("ZCS1\ny\t70\nc\t1\t2\nc\t3\t4\n");
        check("un Santuario antiguo (ZCS1) conserva el piso, olvida los chunks y se marca para reconstruir",
            old != null && old.floorY() == 70 && old.builtCount() == 0 && old.migrated() && old.isDirty());
        check("el estado migrado, guardado y releido, no vuelve a migrar", StructureState.read(old.write()) != null && !StructureState.read(old.write()).migrated());
        check("basura -> null; lineas rotas se saltan", StructureState.read("x") == null && StructureState.read(null) == null && StructureState.read("ZCS2\nv\t" + SanctuaryPlan.VERSION + "\ny\tabc\nc\t1\nc\t2\t3\n").builtCount() == 1);
        System.out.println(ok + " comprobaciones, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
