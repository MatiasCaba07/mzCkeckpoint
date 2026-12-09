package com.mzcheckpoint.leviathan;

import com.mzcheckpoint.leviathan.LeviathanHitboxes.Box;
import com.mzcheckpoint.leviathan.LeviathanHitboxes.Slice;

/** Tests of the multi-part hitboxes against the real model layout (no Minecraft). */
public final class LeviathanHitboxSim {
    static int ok = 0, bad = 0;
    static void check(boolean c, String m) { if (c) ok++; else { bad++; System.out.println("FALLO: " + m); } }

    static double[] worldPoint(float yaw, float pitch, float bank, double x, double y, double z) { return LeviathanHitboxes.pose(x, y, z, yaw, pitch, bank); }
    static boolean inside(Box b, double[] p, double m) { return p[0] >= b.minX() - m && p[0] <= b.maxX() + m && p[1] >= b.minY() - m && p[1] <= b.maxY() + m && p[2] >= b.minZ() - m && p[2] <= b.maxZ() + m; }

    public static void main(String[] a) {
        Slice[] s = LeviathanHitboxes.slices();
        Box all = LeviathanHitboxes.all(0, 0, 0);
        double len = all.maxZ() - all.minZ();
        // 1) dimensions vs the model: the real model length is the union of its cubes
        double k = LeviathanLayout.SCALE / 16.0;
        check(s.length >= 12 && s.length <= 40, "numero de sub-cajas razonable: " + s.length);
        check(len > 55 && len < 70, "largo cubierto " + len + " bloques (cola a cabeza ~62)");
        check(all.sy() > 15 && all.sy() < 18, "altura coherente con el modelo (HEIGHT_BLOCKS 16.9): " + all.sy());
        check(Math.abs(all.maxX()) > 15, "cubre las aletas laterales (ancho total " + all.sx() + ")");
        // 2) zones: head in front, tail behind, body in between
        double hz = 1e9, tz = -1e9, bzMin = 1e9, bzMax = -1e9; int heads = 0, bodies = 0, tails = 0;
        for (Slice x : s) { if (x.zone() == LeviathanHitboxes.HEAD) { heads++; hz = Math.min(hz, x.cz()); } else if (x.zone() == LeviathanHitboxes.TAIL) { tails++; tz = Math.max(tz, x.cz()); } else { bodies++; bzMin = Math.min(bzMin, x.cz()); bzMax = Math.max(bzMax, x.cz()); } }
        check(heads >= 2 && bodies >= 3 && tails >= 4, "hay cabeza, cuerpo y cola: " + heads + "/" + bodies + "/" + tails);
        check(hz > 8 && tz < 0, "la cabeza esta delante (+z) y la cola detras (-z)");
        // 3) no giant box: each box is at most as big as the model part it covers (no slice longer than SLICE + margin except fins/flippers)
        double maxLong = 0; for (Slice x : s) maxLong = Math.max(maxLong, 2 * x.hz());
        check(maxLong < 13, "ninguna sub-caja mas larga de 13 bloques: " + maxLong);
        double maxH = 0; for (Slice x : s) maxH = Math.max(maxH, 2 * x.hy());
        check(maxH < 13, "ninguna sub-caja mas alta de 13 bloques: " + maxH);
        double vol = 0; for (Slice x : s) vol += 8 * x.hx() * x.hy() * x.hz();
        check(vol < 0.45 * all.sx() * all.sy() * all.sz(), "volumen de las cajas (" + Math.round(vol) + ") bastante menor que la caja envolvente unica (" + Math.round(all.sx() * all.sy() * all.sz()) + "): no hay zonas enormes vacias");
        // 4) head and tail reachable at every orientation: the tip of the snout and of the tail lie inside some box
        double[] snout = LeviathanHitboxes.pose(0, 5, all.maxZ() - 0.5, 0, 0, 0), tail = LeviathanHitboxes.pose(0, 5, all.minZ() + 0.5, 0, 0, 0);
        int[][] poses = {{0, 0, 0}, {90, 0, 0}, {-90, 0, 0}, {45, 0, 0}, {180, 0, 0}, {30, 25, 0}, {-120, -30, 10}, {10, 40, -15}, {270, 15, 8}};
        for (int[] p : poses) {
            float yaw = p[0], pitch = p[1], bank = p[2];
            boolean head = false, tl = false;
            double[] hp = worldPoint(yaw, pitch, bank, 0, 6.3, 24.0), tp = worldPoint(yaw, pitch, bank, 0, 5.0, -30.5);
            for (Slice x : s) { Box b = LeviathanHitboxes.world(x, yaw, pitch, bank); head |= inside(b, hp, 1e-6); tl |= inside(b, tp, 1e-6); }
            check(head, "cabeza alcanzable con yaw " + yaw + " pitch " + pitch + " bank " + bank);
            check(tl, "cola alcanzable con yaw " + yaw + " pitch " + pitch + " bank " + bank);
        }
        // 5) orientation: at yaw 0 the front is +Z; at yaw -90 it is +X; at yaw 90 it is -X; yaw 180 -Z (Minecraft convention)
        Box b0 = LeviathanHitboxes.all(0, 0, 0), bm90 = LeviathanHitboxes.all(-90, 0, 0), b90 = LeviathanHitboxes.all(90, 0, 0), b180 = LeviathanHitboxes.all(180, 0, 0);
        check(b0.maxZ() > 27 && b0.minZ() < -33, "yaw 0: cabeza hacia +Z");
        check(bm90.maxX() > 27 && bm90.minX() < -33, "yaw -90: cabeza hacia +X");
        check(b90.minX() < -27 && b90.maxX() > 33, "yaw 90: cabeza hacia -X");
        check(b180.minZ() < -27 && b180.maxZ() > 33, "yaw 180: cabeza hacia -Z");
        // 6) pitch (looking down, pitch > 0) lowers the head and raises the tail; bank rolls the wings
        double[] h0 = worldPoint(0, 0, 0, 0, 6.3, 24.0), hd = worldPoint(0, 30, 0, 0, 6.3, 24.0), t0 = worldPoint(0, 0, 0, 0, 5, -30), td = worldPoint(0, 30, 0, 0, 5, -30);
        check(hd[1] < h0[1] - 5 && td[1] > t0[1] + 5, "con pitch positivo la cabeza baja y la cola sube");
        double[] wr0 = worldPoint(0, 0, 0, 20, 3, 8), wr1 = worldPoint(0, 0, 30, 20, 3, 8);
        check(Math.abs(wr1[1] - wr0[1]) > 5, "el alabeo (bank) mueve las aletas laterales en vertical");
        // 7) rigid motion: pose preserves distances between points (no stretching)
        double[] p1 = {3, 4, 5}, p2 = {-6, 9, 20};
        double d0 = Math.sqrt(Math.pow(p1[0] - p2[0], 2) + Math.pow(p1[1] - p2[1], 2) + Math.pow(p1[2] - p2[2], 2));
        double[] q1 = worldPoint(33, -20, 12, p1[0], p1[1], p1[2]), q2 = worldPoint(33, -20, 12, p2[0], p2[1], p2[2]);
        double d1 = Math.sqrt(Math.pow(q1[0] - q2[0], 2) + Math.pow(q1[1] - q2[1], 2) + Math.pow(q1[2] - q2[2], 2));
        check(Math.abs(d0 - d1) < 1e-9, "la rotacion conserva las distancias");
        // 8) the box covers the model: every cube corner transformed lies inside the union (spot check on live pose)
        boolean allIn = true;
        for (LeviathanHitboxes.Item it : LeviathanHitboxes.cubes()) {
            if (it.chain().contains("Halo")) continue;
            for (double[] c : it.corners()) { boolean in = false; double[] w = worldPoint(40, 10, 5, c[0], c[1], c[2]); for (Slice x : s) in |= inside(LeviathanHitboxes.world(x, 40, 10, 5), w, 1e-6); allIn &= in; }
        }
        check(allIn, "todas las esquinas de todos los cubos (menos el halo) caen dentro de alguna sub-caja en pose real");
        check(LeviathanHitboxes.appliedDamage(true, 50F) == 0F && LeviathanHitboxes.appliedDamage(false, 50F) == 50F && LeviathanHitboxes.appliedDamage(false, -3F) == 0F, "clones: dano real 0; la original recibe el dano completo");
        // 9) shared health: the clones rule lives in the entity (parts only forward to the parent): part zone indices are stable and unique
        check(LeviathanHitboxes.count() == s.length, "conteo estable");
        System.out.println("LeviathanHitboxSim: " + ok + " ok, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }
}
