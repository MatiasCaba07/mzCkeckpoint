package com.mzcheckpoint.garden;

import java.util.EnumMap;
import com.mzcheckpoint.garden.GardenPlan.Kind;

public class GardenPlanSim {
    static int fails = 0, ok = 0;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }
    public static void main(String[] a) {
        int A = GardenPlan.A;
        check(GardenPlan.surface(0, 0) == 0, "centro a dy 0");
        check(GardenPlan.surface(A + 1, 0) == Integer.MIN_VALUE, "fuera de la colina");
        boolean flat = true;
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) if (x * x + z * z <= 64 && GardenPlan.surface(x, z) != 0) flat = false;
        check(flat, "meseta plana radio 8");
        boolean cont = true, walk = true, sym = true;
        EnumMap<Kind, Integer> cnt = new EnumMap<>(Kind.class);
        for (int x = -A; x <= A; x++) for (int z = -A; z <= A; z++) {
            int s = GardenPlan.surface(x, z); if (s == Integer.MIN_VALUE) continue;
            if (GardenPlan.bottom(x, z) > s) cont = false;
            int s2 = GardenPlan.surface(x + 1, z); if (s2 != Integer.MIN_VALUE && Math.abs(s - s2) > 1) walk = false;
            if (s != GardenPlan.surface(z, x) || s != GardenPlan.surface(-x, -z)) sym = false;
            if (Math.abs(x) <= 4 && Math.abs(z) <= 4) {
                if (GardenPlan.kindAt(x, s, z) != Kind.GRASS) cont = false;
            }
            for (int y = GardenPlan.bottom(x, z); y <= Math.max(s, GardenPlan.SCENE_TOP); y++) cnt.merge(GardenPlan.kindAt(x, y, z), 1, Integer::sum);
        }
        check(cont, "columna continua con cesped arriba"); check(walk, "pendiente <= 1 bloque por paso (se puede caminar)"); check(sym, "simetria");
        check(GardenPlan.kindAt(0, 1, GardenPlan.TABLE_DZ) == Kind.TABLE && GardenPlan.kindAt(0, 2, GardenPlan.TABLE_DZ) == Kind.TEA_SET && GardenPlan.kindAt(0, 1, 0) == Kind.AIR && GardenPlan.kindAt(0, 4, 0) == Kind.AIR, "mesa y juego de te");
        check(GardenPlan.kindAt(-2, 1, 0) == Kind.CHAIR_EAST && GardenPlan.kindAt(2, 1, 0) == Kind.CHAIR_WEST, "sillas enfrentadas");
        check(cnt.get(Kind.CHAIR_EAST) == 1 && cnt.get(Kind.CHAIR_WEST) == 1 && cnt.get(Kind.TABLE) == 1 && cnt.get(Kind.TEA_SET) == 1, "una sola mesa/juego/silla por lado");
        check(cnt.get(Kind.POLE) == 3 && cnt.get(Kind.TIP) == 1, "mastil de 3 y remate");
        check(cnt.get(Kind.LACE) >= 40, "sombrilla de encaje (" + cnt.get(Kind.LACE) + ")");
        check(GardenPlan.kindAt(-2, 6, 0) == Kind.LACE && GardenPlan.kindAt(2, 6, 0) == Kind.LACE && GardenPlan.kindAt(0, 6, 3) == Kind.LACE, "la sombrilla cubre ambas sillas");
        check(GardenPlan.kindAt(-2, 2, 0) == Kind.AIR && GardenPlan.kindAt(-2, 5, 0) == Kind.AIR, "espacio libre bajo la sombrilla");
        int dz = (int) GardenPlan.ARRIVAL[2];
        check(GardenPlan.kindAt(0, 0, dz) == Kind.GRASS && GardenPlan.kindAt(0, 1, dz) == Kind.AIR && GardenPlan.kindAt(0, 2, dz) == Kind.AIR, "llegada sobre cesped con 2 de aire");
        check(GardenPlan.SURFACE_Y + GardenPlan.SCENE_TOP < 300 && GardenPlan.SURFACE_Y - GardenPlan.H - GardenPlan.DEPTH > -64, "cabe en la altura del tipo overworld");
        int total = cnt.entrySet().stream().filter(e -> e.getKey() != Kind.AIR).mapToInt(java.util.Map.Entry::getValue).sum();
        check(total < 150000, "bloques totales " + total);
        System.out.println(cnt + " total=" + total + " | " + ok + " OK, " + fails + " fallas");
        System.exit(fails == 0 ? 0 : 1);
    }
}
