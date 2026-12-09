package com.mzcheckpoint.map;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import com.mzcheckpoint.leviathan.LeviathanHitboxes;

/** (constants copied from FinaleReplica: SHIFT_X 12, LIFT 8, SQUASH 0.6) Pure check of the finale replica maths: rotated manifest (block counts, extents, inside the arena) and the voxelised whale (non-empty, plausible size, symmetric-ish). Mirrors FinaleReplica. */
public final class ReplicaSim {
    public static void main(String[] a) throws Exception {
        int fails = 0;
        byte[] raw; try (var in = ReplicaSim.class.getResourceAsStream(TreeManifest.RESOURCE)) { raw = in == null ? Files_read() : in.readAllBytes(); }
        TreeManifest man = TreeManifest.parse(raw);
        int wood = 0, leaf = 0, minX = 1 << 30, maxX = -(1 << 30), minY = 1 << 30, maxY = -(1 << 30);
        HashSet<Long> uniq = new HashSet<>();
        for (int sy = MapTree.Y0; sy <= MapTree.Y1; sy++) for (int sx = MapTree.X0; sx <= MapTree.X1; sx++) for (int sz = MapTree.Z0; sz <= MapTree.Z1; sz++) {
            boolean w = man.isWood(sx, sy, sz), l = !w && man.isLeaf(sx, sy, sz); if (!w && !l) continue;
            if (w) wood++; else leaf++;
            int nx = MapTree.AXIS_X + 12 + (sy - MapTree.Y0), dxs = sx - MapTree.AXIS_X;
            int ny = MapTree.BASE_Y + 8 + (dxs >= 0 ? (int) Math.floor(dxs * 0.6) : (int) Math.floor(dxs * (double) 8 / (MapTree.AXIS_X - MapTree.X0)));
            minX = Math.min(minX, nx); maxX = Math.max(maxX, nx); minY = Math.min(minY, ny); maxY = Math.max(maxY, ny);
            uniq.add(((long) nx << 40) ^ ((long) ny << 24) ^ (sz + 5000));
        }
        System.out.printf("arbol: manifiesto madera=%d hojas=%d -> replica unica %d bloques, X %d..%d (arena 152+-130), Y %d..%d%n", wood, leaf, uniq.size(), minX, maxX, minY, maxY);
        if (wood < 1000 || leaf < 1000) { fails++; System.out.println("FALLO: manifiesto vacio"); }
        if (maxX > MapTree.AXIS_X + 130 + 20 || minY < MapTree.BASE_Y) { fails++; System.out.println("FALLO: replica fuera de la arena o bajo tierra"); }
        // whale
        Map<Long, Integer> cells = new HashMap<>(); int mnz = 1 << 30, mxz = -(1 << 30), mxx = 0, mxy = 0;
        for (Object[] c : LeviathanHitboxes.replicaCubes()) {
            double[][] k = (double[][]) c[1]; double[] o = k[0]; double[][] e = new double[3][]; double[] len = new double[3];
            Integer[] idx = {1, 2, 3, 4, 5, 6, 7}; Arrays.sort(idx, (p, q) -> Double.compare(d(k[p], o), d(k[q], o)));
            for (int i = 0; i < 3; i++) { e[i] = new double[] {k[idx[i]][0] - o[0], k[idx[i]][1] - o[1], k[idx[i]][2] - o[2]}; len[i] = Math.max(1e-6, Math.sqrt(e[i][0] * e[i][0] + e[i][1] * e[i][1] + e[i][2] * e[i][2])); }
            double mnx = 1e9, mny = 1e9, mnzz = 1e9, mxX = -1e9, mxY = -1e9, mxZ = -1e9;
            for (double[] p : k) { mnx = Math.min(mnx, p[0]); mxX = Math.max(mxX, p[0]); mny = Math.min(mny, p[1]); mxY = Math.max(mxY, p[1]); mnzz = Math.min(mnzz, p[2]); mxZ = Math.max(mxZ, p[2]); }
            for (int fx = (int) Math.floor(mnx); fx <= Math.ceil(mxX); fx++) for (int fy = (int) Math.floor(mny); fy <= Math.ceil(mxY); fy++) for (int fz = (int) Math.floor(mnzz); fz <= Math.ceil(mxZ); fz++) {
                double px = fx + 0.5 - o[0], py = fy + 0.5 - o[1], pz = fz + 0.5 - o[2]; boolean in = true;
                for (int i = 0; i < 3 && in; i++) { double dd = (px * e[i][0] + py * e[i][1] + pz * e[i][2]) / len[i]; in = dd >= -0.25 && dd <= len[i] + 0.25; }
                if (!in) continue;
                int wy = (int) Math.floor(Math.max(0, fy) * 0.6);
                if (cells.putIfAbsent(((long) fx << 32) ^ ((long) wy << 16) ^ (fz + 1000), 1) == null) { mnz = Math.min(mnz, fz); mxz = Math.max(mxz, fz); mxx = Math.max(mxx, Math.abs(fx)); mxy = Math.max(mxy, wy); }
            }
        }
        System.out.printf("ballena: %d bloques, largo %d (Z %d..%d), ancho +-%d, alto %d%n", cells.size(), mxz - mnz + 1, mnz, mxz, mxx, mxy + 1);
        if (cells.size() < 1500 || mxz - mnz < 40) { fails++; System.out.println("FALLO: ballena de bloques demasiado pequena"); }
        System.out.println("ReplicaSim: " + fails + " fallos"); if (fails > 0) System.exit(1);
    }
    static double d(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
    static byte[] Files_read() throws Exception { return java.nio.file.Files.readAllBytes(java.nio.file.Path.of("src/main/resources/data/mzcheckpoint/great_tree.bin")); }
}
