package com.mzcheckpoint.forest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mzcheckpoint.barrier.BarrierGeometry;
import com.mzcheckpoint.forest.ForestModel.Tree;

/** Pure-logic checks of the forest (6.3b). NOT a test inside Minecraft: how it looks and the block placing are only verifiable in game. */
public final class ForestSim {
    static int ok, bad;
    static void check(String n, boolean c) { if (c) ok++; else bad++; System.out.println((c ? "  OK   " : "  FALLA ") + n); }

    public static void main(String[] a) {
        long seed = 123456789L; int cx = 1600, cz = -2000, barrier = 48;
        BarrierGeometry g = new BarrierGeometry(cx, cz, barrier, 24);
        double[] sx = new double[24], sz = new double[24];
        for (int i = 0; i < 24; i++) { sx[i] = g.slotX(i); sz[i] = g.slotZ(i); }

        int ccx = Math.floorDiv(cx, 16), ccz = Math.floorDiv(cz, 16), span = 14;
        int total = 0, inClear = 0, outside = 0, nearPillar = 0, badShape = 0, dupe = 0, minDist2 = Integer.MAX_VALUE, deadN = 0, inner = 0, dense = 0;
        Set<Long> seen = new HashSet<>();
        for (int i = -span; i <= span; i++) for (int j = -span; j <= span; j++) {
            int chx = ccx + i, chz = ccz + j;
            List<Tree> ts = ForestModel.treesIn(seed, chx, chz, cx, cz, barrier, sx, sz);
            List<Tree> again = ForestModel.treesIn(seed, chx, chz, cx, cz, barrier, sx, sz);
            if (!ts.equals(again)) { bad++; System.out.println("  FALLA no determinista"); }
            for (Tree t : ts) {
                total++;
                double d = Math.hypot(t.x() - cx, t.z() - cz);
                if (d < ForestModel.CLEAR) inClear++;
                if (d > ForestModel.RADIUS) outside++;
                if (d < barrier) inner++;
                if (d >= barrier && d <= ForestModel.DENSE_END) dense++;
                if (t.dead()) deadN++;
                if (Math.floorDiv(t.x(), 16) != chx || Math.floorDiv(t.z(), 16) != chz) dupe++;
                if (!seen.add(ForestDone.key(t.x(), t.z()))) dupe++;
                for (int k = 0; k < 24; k++) if (Math.hypot(t.x() - sx[k], t.z() - sz[k]) < ForestModel.PILLAR_KEEP_OUT) nearPillar++;
                if (t.height() < 9 || t.height() > 17 || (t.leanX() == 0 && t.leanZ() == 0) || t.canopy() < 3 || t.canopy() > 4 || t.roots() < 3 || t.roots() > 5 || t.leanEvery() < 3) badShape++;
            }
        }
        System.out.println("Bosque: " + total + " arboles, " + inner + " en el claro interior, " + dense + " en la zona densa, " + deadN + " muertos");
        check("hay un bosque de verdad (>1000 arboles en 29x29 chunks)", total > 1000);
        check("ninguno en el claro central (<30)", inClear == 0);
        check("ninguno fuera del radio 150", outside == 0);
        check("ninguno pegado a un pilar de la barrera", nearPillar == 0);
        check("cada arbol pertenece a UN solo chunk, sin duplicados", dupe == 0);
        check("formas validas (altura 9-17, inclinacion, copa, raices)", badShape == 0);
        check("arboles muertos ~12% (" + (100 * deadN / Math.max(1, total)) + "%)", deadN * 100 / total >= 7 && deadN * 100 / total <= 18);
        check("zona densa mucho mas poblada por bloque que el claro interior", dense / (Math.PI * (110.0 * 110 - 48 * 48)) > 3 * inner / (Math.PI * (48.0 * 48 - 30 * 30)));
        // spacing: no two trunks closer than 2 blocks
        Object[] arr = seen.toArray(); boolean spaced = true;
        java.util.List<int[]> pts = new java.util.ArrayList<>();
        for (int i = -span; i <= span; i++) for (int j = -span; j <= span; j++)
            for (Tree t : ForestModel.treesIn(seed, ccx + i, ccz + j, cx, cz, barrier, sx, sz)) pts.add(new int[] {t.x(), t.z()});
        outer:
        for (int i = 0; i < pts.size(); i++) for (int j = i + 1; j < pts.size(); j++) {
            int dx = pts.get(i)[0] - pts.get(j)[0], dz = pts.get(i)[1] - pts.get(j)[1];
            if (Math.abs(dx) < 10 && Math.abs(dz) < 10) { int d2 = dx * dx + dz * dz; minDist2 = Math.min(minDist2, d2); if (d2 < 4) { spaced = false; break outer; } }
        }
        check("troncos separados al menos 2 bloques (minimo " + (int) Math.sqrt(minDist2) + ")", spaced);
        check("otra semilla -> otro bosque", !ForestModel.treesIn(seed, ccx + 6, ccz, cx, cz, barrier, sx, sz).equals(ForestModel.treesIn(seed + 1, ccx + 6, ccz, cx, cz, barrier, sx, sz)));
        check("densidad: 0 en el claro, <1 siempre, decrece al final", ForestModel.density(10, 48) == 0 && ForestModel.density(60, 48) <= 0.85 && ForestModel.density(140, 48) < ForestModel.density(115, 48) && ForestModel.density(151, 48) == 0);
        check("chunk lejano: fuera de rango", !ForestModel.chunkInRange(ccx + 40, ccz, cx, cz) && ForestModel.chunkInRange(ccx, ccz, cx, cz));

        int[] kinds = new int[4], plants = new int[4];
        for (int x = cx - 140; x < cx + 140; x++) for (int z = cz - 140; z < cz + 140; z++) { kinds[ForestModel.groundKind(seed, x, z, cx, cz)]++; plants[ForestModel.plantKind(seed, x, z)]++; }
        System.out.println("Suelo: nada " + kinds[0] + " podzol " + kinds[1] + " tierra gruesa " + kinds[2] + " musgo " + kinds[3] + " | plantas: " + plants[1] + " helechos " + plants[2] + " arbustos secos " + plants[3] + " musgo");
        check("suelo variado: los 4 tipos aparecen y el natural no desaparece", kinds[0] > 0 && kinds[1] > 0 && kinds[2] > 0 && kinds[3] > 0 && kinds[0] < kinds[1] + kinds[2] + kinds[3]);
        check("plantas escasas pero presentes", plants[1] > 0 && plants[2] > 0 && plants[3] > 0 && plants[0] > plants[1] + plants[2] + plants[3]);
        check("fuera del radio no se toca el suelo", ForestModel.groundKind(seed, cx + 400, cz, cx, cz) == 0);

        System.out.println("Chunks ya hechos");
        ForestDone d = new ForestDone();
        d.mark(5, -7); d.mark(5, -7); d.mark(-2147483648, 2147483647); d.mark(0, 0);
        ForestDone r = ForestDone.read(d.write());
        check("guardar y leer conserva (incluye negativos y extremos) sin duplicar", r != null && r.size() == 3 && r.has(5, -7) && r.has(-2147483648, 2147483647) && r.has(0, 0) && !r.has(5, 7));
        check("texto basura -> null; lineas rotas se saltan", ForestDone.read("hola") == null && ForestDone.read(null) == null && ForestDone.read("ZCF1\nx y\n3 4\n\n5\n").size() == 1);
        ForestDone big = new ForestDone(); for (int i = 0; i < 30000; i++) big.mark(i, i);
        check("acotado a " + ForestDone.MAX, big.size() == ForestDone.MAX);
        System.out.println(ok + " comprobaciones, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
