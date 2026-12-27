package com.mzcheckpoint.valdoria;

import java.util.ArrayList;
import java.util.List;

/**
 * Trazado de Valdoria y el Gran Bosque (sin clases de Minecraft). Coordenadas locales: x, z desde el pozo de la plaza (norte = -z);
 * y relativa al suelo del pueblo (0 = el bloque que se pisa). La historia todavia no usa estos lugares: quedan reservados.
 */
public final class ValdoriaModel {
    private ValdoriaModel() {}

    /** Radio del bosque, medio lado del pueblo y ancho de la transicion entre lo nivelado y el terreno natural. */
    public static final int RADIUS = 400, VILLAGE = 72, BLEND = 24;

    /** Lugares de interes para la historia: {x, z}. El primero es donde aparece el jugador en un mundo nuevo. */
    public record Poi(String id, String name, int x, int z) {}

    public static final Poi SPAWN = new Poi("arboles_gigantes", "Árboles gigantes", 20, -262);
    public static final List<Poi> POIS = List.of(SPAWN,
        new Poi("pueblo", "Plaza de Valdoria", 0, 8), new Poi("claro", "Claro de las flores", -190, -140),
        new Poi("arroyo", "Arroyo y puente", 65, 2), new Poi("cascada", "Cascada", 210, -192),
        new Poi("ruinas", "Ruinas antiguas", -300, 10), new Poi("campamento", "Campamento abandonado", -165, 26),
        new Poi("cueva", "Cueva natural", -170, 190), new Poi("bosque_oscuro", "Bosque oscuro", 60, 265),
        new Poi("mirador", "Mirador", 250, -232), new Poi("arena", "Arena (reservada)", -100, 0));

    public static final int HILL_X = 250, HILL_Z = -232, HILL_R = 80, HILL_H = 26, FALL_FACE = 34;
    public static final int CAVE_X = -192, CAVE_Z = 196, CAVE_R = 24;

    /** Camino o sendero: ancho y puntos x,z. */
    public record Path(double width, boolean trail, int[] pts) {}

    private static Path road(double w, int... p) { return new Path(w, false, p); }
    private static Path trail(int... p) { return new Path(2.2, true, p); }

    public static final List<Path> PATHS = List.of(
        // calles del pueblo
        road(5, -74, 2, -40, -2, -14, 0, 0, 0), road(4, 0, 0, 30, 3, 50, 9, 58, 4, 65, -4, 80, -12), road(4, 0, 0, -2, -24, 3, -52, 0, -74),
        road(4, 0, 0, 3, 24, -4, 45, 10, 74), road(2.5, -14, 0, -22, 20, -34, 26), road(2.5, 3, 24, 22, 26, 40, 22),
        road(2.5, -2, -24, 20, -28, 34, -30), road(2.5, -2, -24, -22, -34, -30, -37),
        // rutas de exploracion
        road(5, -72, 2, -130, 12, -170, 22, -230, 0, -292, 10), road(4, 0, -72, -10, -140, 20, -210, 20, -250),
        road(3.5, 80, -12, 125, -60, 170, -130, 205, -165, 232, -172, 262, -196, 252, -228), road(3.5, 10, 72, 20, 130, -10, 160, -46, 178),
        trail(-15, -125, -90, -150, -190, -140), trail(-46, 178, -80, 215, -130, 205, -172, 191), trail(20, 130, 70, 190, 60, 265),
        trail(20, -262, 120, -272, 215, -250, 248, -234), trail(-300, 10, -290, -90, -225, -130), trail(66, 40, 170, 60, 260, 140, 240, 205));

    /** Recorrido del agua, desde la cascada hasta el lago. */
    private static final int[] STREAM = {218, -200, 190, -175, 140, -135, 100, -90, 72, -62, 60, -30, 66, 0, 56, 40, 72, 66, 110, 110, 170, 170, 215, 215};
    /** Estanques y lago: {x, z, radio, profundidad}. */
    private static final int[][] PONDS = {{216, -198, 13, 3}, {225, 225, 34, 6}, {250, 212, 22, 4}, {-60, 185, 18, 3}};
    /** Zonas niveladas: {x0, z0, x1, z1}. */
    private static final int[][] FLAT = {{-VILLAGE, -VILLAGE, VILLAGE, VILLAGE}, {-122, -24, -78, 24}, {-182, 14, -150, 44}, {-322, -8, -280, 30}, {8, -274, 32, -250}};

    public static double distanceTo(int[] pts, double x, double z) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 3 < pts.length; i += 2) {
            double ax = pts[i], az = pts[i + 1], vx = pts[i + 2] - ax, vz = pts[i + 3] - az, len = vx * vx + vz * vz;
            double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * vx + (z - az) * vz) / len));
            best = Math.min(best, Math.hypot(x - ax - vx * t, z - az - vz * t));
        }
        return best;
    }

    public static int hash(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    public static double noise(double x, double z, double cell, int seed) {
        double fx = x / cell, fz = z / cell;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = (hash(ix, iz, seed) & 1023) / 1023.0, b = (hash(ix + 1, iz, seed) & 1023) / 1023.0;
        double c = (hash(ix, iz + 1, seed) & 1023) / 1023.0, d = (hash(ix + 1, iz + 1, seed) & 1023) / 1023.0;
        return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz;
    }

    /** Profundidad del agua en la columna (0 = seco). La superficie queda siempre en y = -1. */
    public static int water(int x, int z) {
        double wobble = 0.8 + 0.45 * noise(x, z, 7, 3);
        int depth = 0;
        for (int[] p : PONDS) {
            double d = Math.hypot(x - p[0], z - p[1]) / (p[2] * wobble);
            if (d < 1) depth = Math.max(depth, 1 + (int) Math.round((p[3] - 1) * (1 - d * d)));
        }
        double s = distanceTo(STREAM, x, z);
        if (s < 3.0 * wobble) depth = Math.max(depth, s < 1.6 ? 2 : 1);
        return depth;
    }

    private static double waterDistance(int x, int z) {
        double d = distanceTo(STREAM, x, z) - 4;
        for (int[] p : PONDS) d = Math.min(d, Math.hypot(x - p[0], z - p[1]) - p[2] * 1.3);
        return Math.max(0, d);
    }

    /** Altura que se suma por el cerro del mirador; la cara que mira a la cascada queda cortada a pique. */
    public static int hill(int x, int z) {
        double dx = x - HILL_X, dz = z - HILL_Z, d = Math.hypot(dx, dz);
        if (d >= HILL_R || (dz - dx) * 0.7071 > FALL_FACE) return 0;
        double t = 1 - d / HILL_R;
        return (int) Math.round(HILL_H * t * t * (3 - 2 * t) + (d > 10 ? 2 * noise(x, z, 9, 5) - 1 : 0));
    }

    /** Altura que se suma por el penasco de la cueva. */
    public static int mound(int x, int z) {
        double d = Math.hypot(x - CAVE_X, z - CAVE_Z) / (CAVE_R * (0.85 + 0.3 * noise(x, z, 6, 11)));
        return d >= 1 ? 0 : (int) Math.round(12 * Math.sqrt(1 - d * d) + 2 * noise(x, z, 3, 12));
    }

    /** Techo del hueco de la cueva natural (suelo en y = 0), o 0 si la columna es roca. */
    public static int caveCeiling(int x, int z) {
        double tunnel = distanceTo(new int[] {-166, 188, -180, 193, -188, 201}, x, z), room = Math.hypot(x + 196, z - 200);
        if (room < 8 + 2 * noise(x, z, 4, 13)) return 5 + (int) Math.round(2 * (1 - room / 10));
        return tunnel < 1.9 + noise(x, z, 4, 14) ? 4 : 0;
    }

    /** Altura final del suelo de la columna (sin contar el agua), dado el suelo natural relativo. */
    public static int height(int x, int z, int natural) {
        double flat = waterDistance(x, z) - 3;
        for (int[] r : FLAT) flat = Math.min(flat, Math.hypot(Math.max(0, Math.max(r[0] - x, x - r[2])), Math.max(0, Math.max(r[1] - z, z - r[3]))));
        flat = Math.max(0, flat);
        int h = flat >= BLEND ? natural : (int) Math.round(natural * flat / BLEND);
        int raised = Math.max(hill(x, z), mound(x, z));
        return raised > 0 && water(x, z) == 0 ? Math.max(h, raised) : h;
    }

    /** Bloque de superficie de la columna, o null si se conserva el del terreno. */
    public static String surface(int x, int z) {
        if (caveCeiling(x, z) > 0) return noise(x, z, 3, 21) < 0.5 ? "gravel" : "stone";
        int grain = hash(x, z, 22) % 10;
        for (Path p : PATHS) {
            double d = distanceTo(p.pts, x, z);
            if (d > p.width / 2) continue;
            if (p.trail) return grain < 5 ? "coarse_dirt" : grain < 7 ? "rooted_dirt" : null;
            return grain < 6 ? "dirt_path" : grain < 8 ? "coarse_dirt" : "gravel";
        }
        if (mound(x, z) > 2) return grain < 4 ? "stone" : grain < 7 ? "mossy_cobblestone" : grain < 8 ? "andesite" : "moss_block";
        if (hill(x, z) > 2 && Math.hypot(x - HILL_X, z - HILL_Z) < 12) return grain < 5 ? "stone" : grain < 7 ? "andesite" : "grass_block";
        if (darkForest(x, z) < 1) return grain < 5 ? "podzol" : grain < 7 ? "moss_block" : "grass_block";
        return null;
    }

    static double darkForest(int x, int z) { return Math.hypot((x - 60) / 140.0, (z - 265) / 95.0); }
    static double birchWood(int x, int z) { return Math.hypot((x + 250) / 120.0, (z + 170) / 90.0); }

    /** Si la columna debe quedar sin arboles (pueblo, caminos, agua, claros y sitios reservados). */
    public static boolean openGround(int x, int z, double margin) {
        if (Math.max(Math.abs(x), Math.abs(z)) < VILLAGE + 6 + margin) return true;
        if (water(x, z) > 0 || waterDistance(x, z) < margin) return true;
        for (Path p : PATHS) if (distanceTo(p.pts, x, z) < p.width / 2 + (p.trail ? 0.5 : margin)) return true;
        if (Math.hypot(x + 190, z + 140) < 44 + margin || Math.hypot(x - SPAWN.x, z - SPAWN.z) < 24 + margin) return true;
        if (Math.hypot(x - HILL_X, z - HILL_Z) < 16 + margin || mound(x, z) > 0) return true;
        for (int i = 1; i < FLAT.length; i++)
            if (x >= FLAT[i][0] - margin && x <= FLAT[i][2] + margin && z >= FLAT[i][1] - margin && z <= FLAT[i][3] + margin) return true;
        return Math.hypot(x - 222, z + 204) < 18;
    }

    /** Donde tambien se quita la vegetacion que trae el terreno. */
    public static boolean cleared(int x, int z) {
        if (Math.abs(x) <= VILLAGE && Math.abs(z) <= VILLAGE) return true;
        if (Math.hypot(x - SPAWN.x, z - SPAWN.z) < 24 || Math.hypot(x + 190, z + 140) < 44 || water(x, z) > 0) return true;
        for (Path p : PATHS) if (!p.trail && distanceTo(p.pts, x, z) < p.width / 2 + 1) return true;
        for (int i = 1; i < FLAT.length; i++) if (x >= FLAT[i][0] && x <= FLAT[i][2] && z >= FLAT[i][1] && z <= FLAT[i][3]) return true;
        return false;
    }

    /** Planta suelta sobre el cesped, o null. */
    public static String plant(int x, int z) {
        int h = hash(x, z, 31) % 100;
        if (Math.hypot(x + 190, z + 140) < 46)
            return h < 8 ? "dandelion" : h < 14 ? "poppy" : h < 19 ? "cornflower" : h < 24 ? "oxeye_daisy" : h < 28 ? "allium" : h < 50 ? "short_grass" : null;
        if (surface(x, z) != null && darkForest(x, z) >= 1) return null;
        if (Math.abs(x) <= VILLAGE && Math.abs(z) <= VILLAGE) return h < 3 ? "short_grass" : h == 3 ? "dandelion" : h == 4 ? "poppy" : null;
        if (darkForest(x, z) < 1) return h < 12 ? "fern" : h < 15 ? "brown_mushroom" : h < 17 ? "red_mushroom" : h < 20 ? "moss_carpet" : null;
        return h < 14 ? "short_grass" : h < 20 ? "fern" : h == 20 ? "lily_of_the_valley" : h == 21 ? "azure_bluet" : h == 22 ? "sweet_berry_bush[age=2]" : null;
    }

    /** Arboles comunes que podrian tocar este chunk: {x, z, tipo, semilla}. */
    public static List<int[]> trees(int chunkX, int chunkZ) {
        final int cell = 7, reach = 6;
        List<int[]> out = new ArrayList<>();
        int x0 = chunkX * 16 - reach, x1 = chunkX * 16 + 15 + reach, z0 = chunkZ * 16 - reach, z1 = chunkZ * 16 + 15 + reach;
        for (int i = Math.floorDiv(x0, cell); i <= Math.floorDiv(x1, cell); i++)
            for (int j = Math.floorDiv(z0, cell); j <= Math.floorDiv(z1, cell); j++) {
                int x = i * cell + hash(i, j, 41) % 5, z = j * cell + hash(i, j, 42) % 5;
                if (x < x0 || x > x1 || z < z0 || z > z1) continue;
                double d = Math.hypot(x, z), chance = 0.62;
                if (d > RADIUS) continue;
                if (d > 320) chance *= (RADIUS - d) / 80;
                if (Math.max(Math.abs(x), Math.abs(z)) < 130) chance = 0.18;   // transicion rala alrededor del pueblo
                if (darkForest(x, z) < 1) chance = 0.95;
                if (Math.hypot((x - 20) / 115.0, (z + 255) / 90.0) < 1) chance = 0.12;   // entre los gigantes
                if ((hash(i, j, 43) % 1000) / 1000.0 >= chance || openGround(x, z, 3)) continue;
                int kind = darkForest(x, z) < 1 ? Trees.DARK : birchWood(x, z) < 1 ? Trees.BIRCH : noise(x, z, 60, 44) < 0.35 ? Trees.SPRUCE
                    : hash(i, j, 45) % 9 == 0 ? Trees.BIRCH : hash(i, j, 45) % 23 == 0 ? Trees.ELDER : Trees.OAK;
                out.add(new int[] {x, z, kind, hash(i, j, 46)});
            }
        return out;
    }

    /** Arboles gigantes (posiciones fijas alrededor del claro donde aparece el jugador). */
    public static final List<int[]> GIANTS = giants();

    private static List<int[]> giants() {
        List<int[]> out = new ArrayList<>();
        for (int i = -5; i <= 5; i++)
            for (int j = -4; j <= 4; j++) {
                int x = 20 + i * 21 + hash(i, j, 51) % 9 - 4, z = -255 + j * 21 + hash(i, j, 52) % 9 - 4;
                if (Math.hypot((x - 20) / 115.0, (z + 255) / 90.0) >= 1 || Math.hypot(x - SPAWN.x, z - SPAWN.z) < 36) continue;
                boolean onPath = false;
                for (Path p : PATHS) onPath |= distanceTo(p.pts, x, z) < 7;
                if (!onPath) out.add(new int[] {x, z, Trees.GIANT, hash(i, j, 53)});
            }
        // dos ancianos fuera del bosquete
        out.add(new int[] {-236, -108, Trees.GIANT, 7});
        out.add(new int[] {40, 290, Trees.GIANT, 11});
        return List.copyOf(out);
    }
}
