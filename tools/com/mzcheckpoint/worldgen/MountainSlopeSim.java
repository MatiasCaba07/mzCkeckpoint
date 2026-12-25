package com.mzcheckpoint.worldgen;

import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.File;
import java.util.List;
import java.util.zip.GZIPInputStream;
import javax.imageio.ImageIO;

/**
 * Pruebas puras de MountainSlope con los datos reales del templo de Petelgeuse, sobre un terreno natural plano.
 * Con un argumento (carpeta) guarda ademas una vista sombreada antes/despues.
 */
public final class MountainSlopeSim {
    private static int ok, fail;

    private static void check(boolean condition, String what) {
        if (condition) ok++; else if (fail++ < 10) System.err.println("FALLA: " + what);
    }

    public static void main(String[] args) throws Exception {
        int sx, sz;
        short[] ground, core;
        try (var in = new DataInputStream(new GZIPInputStream(new java.io.FileInputStream("src/main/resources/data/mzcheckpoint/regions/terrain/petelgeuse_temple.col.gz")))) {
            sx = in.readInt(); sz = in.readInt();
            short[] all = new short[6 * sx * sz];
            for (int i = 0; i < all.length; i++) all[i] = in.readShort();
            ground = java.util.Arrays.copyOfRange(all, 2 * sx * sz, 3 * sx * sz);
            core = java.util.Arrays.copyOfRange(all, 4 * sx * sz, 5 * sx * sz);
        }
        int w = sx, base = 7;
        MountainSlope.Ground g = (x, z) -> core[z * w + x] == 0 ? -1 : ground[z * w + x];
        List<MountainSlope.Point> cuts = MountainSlope.cuts(sx, sz, base, g);
        check(!cuts.isEmpty(), "el templo tiene cortes");
        for (var p : cuts) {
            check(p.x() < 3 || p.z() < 3 || p.x() >= sx - 3 || p.z() >= sz - 3, "corte en el borde");
            // en el propio corte la ladera empalma con la altura de la plantilla
            check(MountainSlope.height(cuts, 0, p.x(), p.z(), p.x(), p.z()) >= p.ground(), "empalme " + p);
        }
        int m = MountainSlope.REACH + 8, flat = base;
        int[][] now = new int[sz + 2 * m][sx + 2 * m];
        for (int z = -m; z < sz + m; z++)
            for (int x = -m; x < sx + m; x++) {
                boolean inside = x >= 0 && z >= 0 && x < sx && z < sz && g.at(x, z) >= 0;
                int h = MountainSlope.height(cuts, 0, x, z, x, z);
                now[z + m][x + m] = inside ? g.at(x, z) : Math.max(flat, h);
            }
        int worst = 0;
        for (int z = -m; z < sz + m - 1; z++)
            for (int x = -m; x < sx + m - 1; x++) {
                if (x >= -1 && z >= -1 && x <= sx && z <= sz) continue;   // solo fuera del recorte
                int a = now[z + m][x + m];
                worst = Math.max(worst, Math.max(Math.abs(a - now[z + m][x + m + 1]), Math.abs(a - now[z + m + 1][x + m])));
            }
        check(worst <= 5, "sin paredes fuera del recorte, peor escalon " + worst);
        check(now[0][0] == flat && now[sz + 2 * m - 1][0] == flat, "a REACH+8 vuelve al terreno natural");
        if (args.length > 0) {
            for (boolean after : new boolean[] {false, true}) {
                var img = new BufferedImage(sx + 2 * m, sz + 2 * m, BufferedImage.TYPE_INT_RGB);
                for (int z = 0; z < sz + 2 * m; z++)
                    for (int x = 0; x < sx + 2 * m; x++) {
                        int h = height(now, x, z, after, m, sx, sz, g, flat), l = height(now, Math.max(0, x - 1), Math.max(0, z - 1), after, m, sx, sz, g, flat);
                        int v = Math.max(0, Math.min(255, 70 + h * 2 + (h - l) * 22));
                        img.setRGB(x, z, v << 16 | v << 8 | v);
                    }
                ImageIO.write(img, "png", new File(args[0], after ? "despues.png" : "antes.png"));
            }
        }
        System.out.println("MountainSlopeSim: " + ok + " ok, " + fail + " fallos (" + cuts.size() + " puntos de corte, peor escalon " + worst + ")");
        if (fail > 0) System.exit(1);
    }

    /** "Antes": la rampa de 48 bloques desde la columna mas cercana de la plantilla. */
    private static int height(int[][] now, int x, int z, boolean after, int m, int sx, int sz, MountainSlope.Ground g, int flat) {
        int rx = x - m, rz = z - m;
        if (after || rx >= 0 && rz >= 0 && rx < sx && rz < sz) return now[z][x];
        int ex = Math.max(0, Math.min(sx - 1, rx)), ez = Math.max(0, Math.min(sz - 1, rz));
        int edge = Math.max(flat, g.at(ex, ez));
        return RegionTerrainRamp.at(edge, flat, Math.hypot(rx - ex, rz - ez));
    }

    /** Copia de la formula de RegionTerrain.ramp (esa clase necesita Minecraft). */
    private static final class RegionTerrainRamp {
        static int at(int edge, int natural, double d) {
            double t = Math.max(0, Math.min(1, d / 48));
            t = t * t * (3 - 2 * t);
            return (int) Math.round(edge + (natural - edge) * t);
        }
    }
}
