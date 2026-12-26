package com.mzcheckpoint.worldgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Continua las laderas que quedaron cortadas en el borde del recorte exportado (sin clases de Minecraft).
 * Un punto de corte es una columna del borde del rectangulo cuyo suelo queda bastante por encima del suelo base de la construccion.
 * Desde cada uno baja una ladera hacia fuera; la montana es la mayor de todas. Solo sube terreno, nunca lo baja.
 */
final class MountainSlope {
    private MountainSlope() {}

    /** Alcance maximo en bloques, bajada por bloque, altura minima de un corte y ancho del borde que se mira. */
    static final int REACH = 96, BORDER = 3, MIN_HEIGHT = 12, CELL = 6;
    static final double SLOPE = 0.75;

    /** Posicion relativa a la construccion; ground es relativo al origen de la plantilla. */
    record Point(int x, int z, int ground) {}

    interface Ground {
        /** Suelo relativo al origen de la plantilla, o -1 si la columna no se coloca. */
        int at(int x, int z);
    }

    /** Puntos de corte: el mas alto de cada celda de CELL x CELL del borde. */
    static List<Point> cuts(int sx, int sz, int base, Ground ground) {
        Map<Long, Point> best = new HashMap<>();
        for (int z = 0; z < sz; z++)
            for (int x = 0; x < sx; x++) {
                if (x >= BORDER && x < sx - BORDER && z >= BORDER && z < sz - BORDER) continue;
                int g = ground.at(x, z);
                if (g < 0 || g - base <= MIN_HEIGHT) continue;
                long key = (long) (x / CELL) << 32 | (z / CELL);
                Point old = best.get(key);
                if (old == null || g > old.ground()) best.put(key, new Point(x, z, g));
            }
        return new ArrayList<>(best.values());
    }

    /**
     * Altura de la ladera en una columna, o MIN_VALUE si ningun corte llega. x, z relativos a la construccion; wx, wz son las del mundo (para el relieve);
     * y0 es la altura del origen de la plantilla.
     */
    static int height(List<Point> cuts, int y0, int x, int z, int wx, int wz) {
        double best = Double.NEGATIVE_INFINITY, stretch = 1 + 0.25 * noise(wx, wz, 37) + 0.08 * noise(wx, wz, 13);
        for (Point p : cuts) {
            double d = Math.hypot(x - p.x(), z - p.z());
            if (d >= REACH) continue;
            double h = y0 + p.ground() - SLOPE * d * stretch;
            // rugosidad que nace en cero en el corte, para que empalme con la plantilla
            h += Math.min(1, d / 16) * (4 * noise(wx, wz, 19) + 1.2 * noise(wx, wz, 7));
            // cerca del alcance maximo la ladera se apaga para no dejar un escalon
            h -= Math.max(0, d - (REACH - 32)) * 1.2;
            best = Math.max(best, h);
        }
        return best == Double.NEGATIVE_INFINITY ? Integer.MIN_VALUE : (int) Math.round(best);
    }

    /** Ruido de valor en [-1, 1], determinista. */
    static double noise(int x, int z, int scale) {
        int cx = Math.floorDiv(x, scale), cz = Math.floorDiv(z, scale);
        double tx = (double) Math.floorMod(x, scale) / scale, tz = (double) Math.floorMod(z, scale) / scale;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = value(cx, cz, scale), b = value(cx + 1, cz, scale), c = value(cx, cz + 1, scale), d = value(cx + 1, cz + 1, scale);
        return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz;
    }

    private static double value(int x, int z, int salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53 * 2 - 1;
    }
}
