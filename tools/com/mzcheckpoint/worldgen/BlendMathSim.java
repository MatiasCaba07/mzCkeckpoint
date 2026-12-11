package com.mzcheckpoint.worldgen;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Pure checks of RegionBlending's logic: determinism, no repeating patterns, gradual transitions, distance field, leaf reach, packing. */
public class BlendMathSim {
    static int fails;
    static void check(boolean ok, String what) { if (!ok) { fails++; System.out.println("FALLA: " + what); } else System.out.println("ok: " + what); }

    public static void main(String[] a) {
        long seed = 12345L;
        // determinism and range
        boolean det = true, range = true;
        for (int x = -50; x < 50; x++) for (int z = -50; z < 50; z++) {
            double v = BlendMath.fbm(seed, x, z, 7), w = BlendMath.hash01(seed, x, z, 1);
            det &= v == BlendMath.fbm(seed, x, z, 7) && w == BlendMath.hash01(seed, x, z, 1);
            range &= v >= 0 && v < 1 && w >= 0 && w < 1;
        }
        check(det && range, "ruido determinista y en [0,1)");
        check(BlendMath.hash01(seed, 5, 9, 1) != BlendMath.hash01(seed + 1, 5, 9, 1), "otra semilla, otro ruido");

        // transition across a straight sand|grass border: share of converted columns grows smoothly toward the border, no abrupt step
        int W = 40; double[] conv = new double[W];
        int rows = 400;
        for (int cx = 0; cx < W; cx++) {                       // columns left of the border (x<20) are grass, right are sand
            int n = 0;
            for (int z = 0; z < rows; z++) {
                int x = cx;
                int[] counts = new int[BlendMath.CLASSES]; int total = 0;
                for (int dx = -6; dx <= 6; dx += 2) for (int dz = -6; dz <= 6; dz += 2) { counts[(x + dx) < 20 ? BlendMath.GRASS : BlendMath.SAND]++; total++; }
                int own = x < 20 ? BlendMath.GRASS : BlendMath.SAND;
                var d = BlendMath.decide(own, counts, total, 1.0, BlendMath.hash01(seed, x, z, 1), BlendMath.fbm(seed, x, z, 2), BlendMath.hash01(seed, x, z, 3));
                if (d.kind() != BlendMath.KEEP) n++;
            }
            conv[cx] = n / (double) rows;
        }
        check(conv[0] == 0 && conv[W - 1] == 0, "lejos del borde no cambia nada");
        double max = 0; int at = -1; for (int i = 0; i < W; i++) if (conv[i] > max) { max = conv[i]; at = i; }
        check(max > 0.3 && max < 0.9 && at >= 16 && at <= 23, "maximo de mezcla pegado al borde: " + String.format("%.2f", max) + " en x=" + at);
        boolean smooth = true;
        for (int i = 1; i < W; i++) if (Math.abs(conv[i] - conv[i - 1]) > 0.35) smooth = false;
        check(smooth, "sin escalones bruscos entre columnas contiguas");
        int widthBand = 0; for (double c : conv) if (c > 0.05) widthBand++;
        check(widthBand >= 8, "la franja de transicion mide " + widthBand + " bloques (>= 8)");

        // strength falls with distance, zero outside the zone
        check(BlendMath.strength(0, 24) == 1 && BlendMath.strength(24, 24) == 0 && BlendMath.strength(12, 24) > 0.4 && BlendMath.strength(12, 24) < 0.6, "fuerza 1 en la huella y 0 al borde de la zona");
        int[] none = new int[BlendMath.CLASSES]; none[BlendMath.GRASS] = 10;
        check(BlendMath.decide(BlendMath.GRASS, none, 10, 1, 0, 0.5, 0).kind() == BlendMath.KEEP, "sin vecinos distintos se mantiene");
        int[] st = new int[BlendMath.CLASSES]; st[BlendMath.STONE] = 10;
        check(BlendMath.decide(BlendMath.GRASS, st, 10, 1, 0, 0.5, 0).kind() == BlendMath.KEEP && BlendMath.decide(BlendMath.OTHER, st, 10, 1, 0, 0.5, 0).kind() == BlendMath.KEEP, "nunca mezcla con piedra ni con superficies desconocidas");

        // no geometric repetition: autocorrelation of the "convert" mask at lags 8/16/32 and the lattice period stays near chance
        int S = 256; boolean[][] m = new boolean[S][S]; int cnt = 0;
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) { m[x][z] = BlendMath.hash01(seed, x, z, 1) < 0.5 * (0.6 + 0.8 * BlendMath.fbm(seed, x, z, 2)); if (m[x][z]) cnt++; }
        double p = cnt / (double) (S * S);
        for (int lag : new int[] {4, 8, 16, 21, 32}) {
            int same = 0, tot = 0;
            for (int x = 0; x + lag < S; x++) for (int z = 0; z < S; z++) { if (m[x][z] && m[x + lag][z]) same++; tot++; }
            double joint = same / (double) tot;
            check(joint < p * p * 1.5, "autocorrelacion a lag " + lag + " baja (" + String.format("%.3f", joint) + " vs " + String.format("%.3f", p * p) + ")");
        }

        // distance field vs brute force
        Random r = new Random(3); int n = 48; boolean[][] mask = new boolean[n][n];
        for (int k = 0; k < 6; k++) mask[r.nextInt(n)][r.nextInt(n)] = true;
        float[][] d = BlendMath.distance(mask); double worst = 0;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            double best = 1e9; for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) if (mask[x][z]) best = Math.min(best, Math.hypot(x - i, z - j));
            worst = Math.max(worst, Math.abs(best - d[i][j]) / Math.max(1, best));
        }
        check(worst < 0.09, "distancia aproximada a menos de 9 % del valor exacto (peor " + String.format("%.3f", worst) + ")");

        // pack/unpack incl. negatives
        boolean pk = true;
        for (int[] c : new int[][] {{0, 0, 0}, {-5, -64, 7}, {1234567, 319, -7654321}, {-33554432, -64, 33554431}}) { long q = BlendMath.pack(c[0], c[1], c[2]); pk &= BlendMath.ux(q) == c[0] && BlendMath.uy(q) == c[1] && BlendMath.uz(q) == c[2]; }
        check(pk, "pack/unpack de posiciones");

        // leaf reach: only what vanilla would keep (<= 6 steps from a log through candidate cells)
        Set<Long> src = new HashSet<>(); src.add(BlendMath.pack(0, 0, 0));
        Set<Long> cand = new HashSet<>();
        for (int x = 1; x <= 9; x++) cand.add(BlendMath.pack(x, 0, 0));            // a row of leaves
        cand.add(BlendMath.pack(100, 0, 0));                                       // disconnected
        Set<Long> got = BlendMath.reach(src, cand::contains, 6);
        check(got.size() == 6 && got.contains(BlendMath.pack(6, 0, 0)) && !got.contains(BlendMath.pack(7, 0, 0)) && !got.contains(BlendMath.pack(100, 0, 0)), "alcance de hojas: 6 pasos, nada desconectado");
        check(BlendMath.moundOk(70, 70, 71, 70, 72) && !BlendMath.moundOk(70, 69, 70, 70, 70), "monticulo solo en un labio (vecinos a igual altura o mas)");
        System.out.println(fails == 0 ? "BlendMathSim OK" : "BlendMathSim FALLOS: " + fails);
        if (fails > 0) System.exit(1);
    }
}
