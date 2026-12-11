package com.mzcheckpoint.mabeast;

import java.util.List;
import java.util.UUID;

/** Pure checks of MabeastRules + the generated layout (no Minecraft). Run: javac MabeastRules MabeastLayout MabeastSim; java com.mzcheckpoint.mabeast.MabeastSim */
public final class MabeastSim {
    static int fails;
    static void check(boolean ok, String m) { if (!ok) { fails++; System.out.println("FALLA: " + m); } }

    public static void main(String[] a) {
        for (int l = 1; l <= 4; l++) check(MabeastRules.wolgarmDetect(l) > MabeastRules.wolgarmDetect(l - 1), "deteccion crece con el olor " + l);
        check(MabeastRules.wolgarmDetect(-5) == 14 && MabeastRules.wolgarmDetect(99) == 50, "clamp del olor");
        check(!MabeastRules.wolgarmTracks(2) && MabeastRules.wolgarmTracks(3), "rastro desde nivel 3");
        check(MabeastRules.ratAlarmRadius(2) == 0 && MabeastRules.ratAlarmRadius(3) > 0, "alarma de la rata solo con olor alto (adaptacion)");
        check(MabeastRules.ratCuriosity(1) == 0 && MabeastRules.ratCuriosity(2) > 0 && MabeastRules.ratCuriosity(4) > MabeastRules.ratCuriosity(2), "curiosidad de la rata");
        UUID lo = new UUID(0, 1), hi = new UUID(0, 9);
        check(MabeastRules.isLeader(lo, List.of(hi)) && !MabeastRules.isLeader(hi, List.of(lo)) && MabeastRules.isLeader(lo, List.of()), "lider de manada determinista");
        int[] texH = {MabeastLayout.WOLGARM_TEX_H, MabeastLayout.BLACK_WINGED_RAT_TEX_H, MabeastLayout.WAGPIG_TEX_H}; int ti = 0;
        for (var parts : List.of(MabeastLayout.WOLGARM, MabeastLayout.BLACK_WINGED_RAT, MabeastLayout.WAGPIG)) { int th = texH[ti++];
            java.util.Set<String> names = new java.util.HashSet<>();
            for (var p : parts) { check(names.add(p.name()), "parte duplicada " + p.name()); check(p.parent().isEmpty() || names.contains(p.parent()), "padre antes del hijo " + p.name());
                for (var c : p.cubes()) check(c.u() >= 0 && c.u() + 2 * (c.d() + c.w()) <= 64.5 && c.v() + c.d() + c.h() <= th + .5, "UV dentro de la textura " + p.name()); }
        }
        check(MabeastLayout.BLACK_WINGED_RAT_TEX_H >= 32, "altura de textura rata");
        // v8: legacy part names kept (animation/references) and no UV overlap between cubes (2 px per unit)
        String[][] legacy = {{"body", "head", "ear_r", "ear_l", "horn", "tail", "leg_fl", "leg_fr", "leg_bl", "leg_br"}, {"body", "head", "ear_r", "ear_l", "tail", "wing_r", "wing_l"}, {"body", "head", "tail", "leg_fl", "leg_fr", "leg_bl", "leg_br"}};
        int li = 0; ti = 0;
        for (var parts : List.of(MabeastLayout.WOLGARM, MabeastLayout.BLACK_WINGED_RAT, MabeastLayout.WAGPIG)) {
            java.util.Set<String> names = new java.util.HashSet<>(); for (var p : parts) names.add(p.name());
            for (String n : legacy[li++]) check(names.contains(n), "se conserva la pieza " + n);
            int th = texH[ti++]; int[][] own = new int[128][th * 2]; int id = 0, clash = 0;
            for (var p : parts) for (var c : p.cubes()) {
                id++; float u = c.u(), v = c.v(), w = c.w(), h = c.h(), d = c.d();
                float[][] r = {{u + d, v, w, d}, {u + d + w, v, w, d}, {u, v + d, d, h}, {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + 2 * d + w, v + d, w, h}};
                for (float[] f : r) for (int x = Math.round(f[0] * 2); x < Math.round((f[0] + f[2]) * 2); x++) for (int y = Math.round(f[1] * 2); y < Math.round((f[1] + f[3]) * 2); y++) {
                    if (x >= 128 || y >= th * 2) { clash++; continue; } if (own[x][y] != 0 && own[x][y] != id) clash++; own[x][y] = id; }
            }
            check(clash == 0, "UV sin solapes ni fuera de la textura: " + clash);
        }
        System.out.println(fails == 0 ? "MabeastSim: todo OK" : "MabeastSim: " + fails + " fallas");
    }
}
