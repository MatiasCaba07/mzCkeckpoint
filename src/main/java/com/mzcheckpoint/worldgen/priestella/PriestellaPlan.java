package com.mzcheckpoint.worldgen.priestella;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Modelo geometrico puro de Priestella (sin clases de Minecraft). Ver docs/priestella/diseno.md, secciones 5 y 16.
 * Coordenadas de bloque relativas al centro de la ciudad: +x este (puerta principal), +z sur. Cada columna se evalua en su centro (x+0.5, z+0.5).
 * Los radios son intervalos [r0, r1).
 */
public final class PriestellaPlan {
    private PriestellaPlan() {}

    /** Sin valor de cota en esa zona. */
    public static final int NONE = Integer.MIN_VALUE;
    public static final int CITY_RADIUS = 800, LAKE_RADIUS = 1500, WALL_TOP = 88, LAKE_Y = 62;
    /** Via radial: paseo central de 4 y dos cauces de 9 (22 en total). */
    public static final int WALK_HALF = 2, RADIAL_HALF = 11;
    /** Puente del lago: ancho dentro del rango 10-14 del diseno. */
    public static final int BRIDGE_HALF = 6, BRIDGE_END = 990;

    public enum Zone {
        CENTRO(0, 162, 49, 46), CANAL_1(162, 174, NONE, 46),
        ANILLO_1(174, 322, 53, 50), CANAL_2(322, 334, NONE, 50),
        ANILLO_2(334, 490, 57, 54), CANAL_3(490, 502, NONE, 54),
        ANILLO_3(502, 650, 61, 58), CANAL_4(650, 662, NONE, 58),
        ANILLO_4(662, 800, 65, 62), MURALLA(800, 816, WALL_TOP, NONE),
        MUELLES(816, 832, NONE, 62), LAGO(832, LAKE_RADIUS, NONE, 62),
        EXTERIOR(LAKE_RADIUS, Integer.MAX_VALUE, NONE, NONE);

        /** floor: cota del suelo (en la muralla, la coronacion); water: cota del agua de la zona y de sus vias radiales. */
        public final int r0, r1, floor, water;
        Zone(int r0, int r1, int floor, int water) { this.r0 = r0; this.r1 = r1; this.floor = floor; this.water = water; }
        public boolean ring() { return name().startsWith("ANILLO"); }
        public boolean canal() { return name().startsWith("CANAL"); }
    }

    /** Que hay en una columna. */
    public enum Surface { SUELO, CANAL_ANULAR, CAUCE_RADIAL, PASEO_CENTRAL, MURALLA, PUENTE, LAGO, EXTERIOR }

    public static double radius(int x, int z) { return Math.hypot(x + 0.5, z + 0.5); }

    public static Zone zoneAt(int x, int z) {
        double r = radius(x, z);
        for (Zone zone : Zone.values()) if (r < zone.r1) return zone;
        return Zone.EXTERIOR;
    }

    /** Distancia al eje cardinal mas cercano (los cuatro ejes llevan a las cuatro puertas). */
    public static double axisDistance(int x, int z) { return Math.min(Math.abs(x + 0.5), Math.abs(z + 0.5)); }

    public static Surface surfaceAt(int x, int z) {
        Zone zone = zoneAt(x, z);
        double axis = axisDistance(x, z);
        return switch (zone) {
            case EXTERIOR -> Surface.EXTERIOR;
            case MURALLA -> Surface.MURALLA;   // la puerta y la compuerta son construcciones de etapas posteriores
            case MUELLES, LAGO -> axis < BRIDGE_HALF && radius(x, z) < BRIDGE_END ? Surface.PUENTE : Surface.LAGO;
            default -> axis < WALK_HALF ? Surface.PASEO_CENTRAL : axis < RADIAL_HALF ? Surface.CAUCE_RADIAL
                : zone.canal() ? Surface.CANAL_ANULAR : Surface.SUELO;
        };
    }

    /**
     * Distrito 1..4 en sentido horario desde la puerta este: 1.o SE, 2.o SO, 3.o NO, 4.o NE.
     * Devuelve 1..4 para cualquier columna.
     */
    public static int districtAt(int x, int z) {
        boolean east = x >= 0, south = z >= 0;
        return south ? (east ? 1 : 2) : (east ? 4 : 3);
    }

    /** Franja del prototipo: x en [-64, 64), sobre el eje sur, hasta el final del puente. */
    public static boolean inPrototype(int x, int z) { return x >= -64 && x < 64 && z >= 0 && z < BRIDGE_END; }

    // ---- parcelas ----

    /** Muelle junto a cada canal, calle entre filas y junto a las vias radiales; callejon cada ALLEY_EVERY parcelas. */
    public static final int QUAY = 5, STREET = 5, ALLEY = 4, ALLEY_EVERY = 8;
    public static final int MIN_FRONT = 5, MAX_FRONT = 11;
    /** Parte de las parcelas de cada anillo y distrito que no lleva casa: plazas, parques, patios y emblematicos. */
    public static final double RESERVED = 0.40;

    /**
     * Parcela en forma de sector de corona: radios [r0, r1) y angulos [a0, a1) en radianes (0 = este, PI/2 = sur).
     * El frente se mide sobre el radio medio.
     */
    public record Parcel(Zone zone, int district, int row, int index, double r0, double r1, double a0, double a1, boolean reserved) {
        public double depth() { return r1 - r0; }
        public double front() { return (a1 - a0) * (r0 + r1) / 2; }
        public boolean contains(int x, int z) {
            double r = radius(x, z), a = Math.atan2(z + 0.5, x + 0.5);
            if (a < 0) a += 2 * Math.PI;
            return r >= r0 && r < r1 && a >= a0 && a < a1;
        }
    }

    /** Centro (capturas del anime): isla jardin hasta GARDEN, foso de agua hasta MOAT y tres filas de parcelas desde CENTER_GARDEN. */
    public static final int GARDEN = 80, MOAT = 96, CENTER_GARDEN = 101, CENTER_DEPTH = 14;

    /** Filas de parcelas de una zona: profundidad entre 12 y 16. */
    public static int rows(Zone ring) {
        if (ring == Zone.CENTRO) return 3;
        return (int) Math.round((ring.r1 - ring.r0 - 2.0 * QUAY + STREET) / (14 + STREET));
    }

    /** Todas las parcelas del centro y los anillos. Determinista. */
    public static List<Parcel> parcels() {
        List<Parcel> out = new ArrayList<>();
        for (Zone ring : Zone.values()) {
            if (!ring.ring() && ring != Zone.CENTRO) continue;
            int rows = rows(ring);
            double depth = ring == Zone.CENTRO ? CENTER_DEPTH : (ring.r1 - ring.r0 - 2.0 * QUAY - (rows - 1) * STREET) / rows;
            for (int row = 0; row < rows; row++) {
                double r0 = (ring == Zone.CENTRO ? CENTER_GARDEN : ring.r0 + QUAY) + row * (depth + STREET), r1 = r0 + depth, mid = (r0 + r1) / 2;
                double margin = Math.asin((RADIAL_HALF + STREET) / r0);   // del lado interior, el mas estrecho
                for (int district = 1; district <= 4; district++) {
                    double start = (district - 1) * Math.PI / 2 + margin;
                    double length = (Math.PI / 2 - 2 * margin) * mid;
                    fill(out, ring, district, row, r0, r1, mid, start, length);
                }
            }
        }
        return reserve(out);
    }

    /** Reserva manzanas enteras (tramos de ALLEY_EVERY parcelas de una fila), elegidas por hash, hasta llegar a RESERVED. */
    private static List<Parcel> reserve(List<Parcel> all) {
        Map<String, List<Integer>> blocks = new LinkedHashMap<>();
        Map<String, Integer> totals = new HashMap<>(), taken = new HashMap<>();
        for (int i = 0; i < all.size(); i++) {
            Parcel p = all.get(i);
            String sector = p.zone() + ":" + p.district();
            blocks.computeIfAbsent(sector + ":" + p.row() + ":" + p.index() / ALLEY_EVERY, k -> new ArrayList<>()).add(i);
            totals.merge(sector, 1, Integer::sum);
        }
        List<List<Integer>> order = new ArrayList<>(blocks.values());
        order.sort(Comparator.comparingInt((List<Integer> b) -> {
            Parcel p = all.get(b.get(0));
            return hash(p.zone().ordinal(), p.district(), p.row(), p.index() / ALLEY_EVERY);
        }));
        List<Parcel> out = new ArrayList<>(all);
        for (List<Integer> block : order) {
            Parcel first = all.get(block.get(0));
            String sector = first.zone() + ":" + first.district();
            if (taken.getOrDefault(sector, 0) >= RESERVED * totals.get(sector)) continue;
            taken.merge(sector, block.size(), Integer::sum);
            for (int i : block) {
                Parcel p = all.get(i);
                out.set(i, new Parcel(p.zone(), p.district(), p.row(), p.index(), p.r0(), p.r1(), p.a0(), p.a1(), true));
            }
        }
        return out;
    }

    private static void fill(List<Parcel> out, Zone ring, int district, int row, double r0, double r1, double mid, double start, double length) {
        double at = 0;
        int i = 0;
        while (length - at > MAX_FRONT + MIN_FRONT) {
            if (i > 0 && i % ALLEY_EVERY == 0 && length - at - ALLEY > MAX_FRONT + MIN_FRONT) at += ALLEY;
            double front = MIN_FRONT + Math.floorMod(hash(ring.ordinal(), district, row, i), MAX_FRONT - MIN_FRONT + 1);
            out.add(new Parcel(ring, district, row, i++, r0, r1, start + at / mid, start + (at + front) / mid, false));
            at += front;
        }
        double rest = length - at;   // queda en (MIN_FRONT, MAX_FRONT + MIN_FRONT]
        int last = rest <= MAX_FRONT ? 1 : 2;
        for (int k = 0; k < last; k++)
            out.add(new Parcel(ring, district, row, i++, r0, r1, start + (at + k * rest / last) / mid, start + (at + (k + 1) * rest / last) / mid, false));
    }

    static int hash(int a, int b, int c, int d) {
        long h = 0x9E3779B97F4A7C15L;
        for (int v : new int[] {a, b, c, d}) h = (h ^ v) * 0xBF58476D1CE4E5B9L;
        return (int) (h ^ (h >>> 31));
    }
}
