package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Parcel;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Caja gris de la franja (sin clases de Minecraft): lo que se levanta sobre el terreno de PriestellaTerrain, como tramos verticales por columna.
 * Edificios macizos en las parcelas, muralla con puerta, una torre de control, puentes y muelles. Las medidas que no fija el diseno son criterio propio.
 */
public final class PriestellaBuild {
    private PriestellaBuild() {}

    public enum Material { MURO_A, MURO_B, MURO_C, TEJADO, MURALLA, TORRE, AGUJA, PUENTE, BARANDA, MUELLE, PLAZA, COMPUERTA }

    /** Bloques de y0 a y1, ambos incluidos. */
    public record Span(int y0, int y1, Material material) {}

    public static final int FLOOR_HEIGHT = 4;
    /** Puerta: la muralla queda abierta sobre la via radial hasta esta cota. */
    public static final int GATE_TOP = 73;
    /** Torre de control del sur: del lado del 2.o distrito (x negativa), junto a la puerta. */
    public static final int TOWER_X0 = -31, TOWER_X1 = -11, TOWER_R0 = 796, TOWER_R1 = 820, TOWER_TOP = 112, SPIRE = 16;
    public static final int DECK = 65, DOCK = 63;
    /** Pasarelas sobre los canales anulares, centradas en x = +-CANAL_BRIDGE_X. */
    public static final int CANAL_BRIDGE_X = 32;

    private static final Map<Long, List<Parcel>> ROWS = index();

    /** Parcelas que caben enteras en la franja, agrupadas por zona y fila. */
    private static Map<Long, List<Parcel>> index() {
        Map<Long, List<Parcel>> rows = new HashMap<>();
        for (Parcel p : PriestellaPlan.parcels())
            if (fits(p)) rows.computeIfAbsent(key(p.zone(), p.row()), k -> new ArrayList<>()).add(p);
        return rows;
    }

    private static long key(Zone zone, int row) { return zone.ordinal() * 100L + row; }

    static boolean fits(Parcel p) {
        for (double r : new double[] {p.r0(), p.r1()})
            for (double a : new double[] {p.a0(), p.a1()}) {
                double x = r * Math.cos(a), z = r * Math.sin(a);
                if (x < -64 || x > 63 || z < 0) return false;
            }
        return true;
    }

    /** Parcela de la franja que ocupa la columna, o null. */
    public static Parcel parcelAt(int x, int z) {
        Zone zone = PriestellaPlan.zoneAt(x, z);
        if (!zone.ring() && zone != Zone.CENTRO) return null;
        double r = PriestellaPlan.radius(x, z);
        for (int row = 0; row < PriestellaPlan.rows(zone); row++)
            for (Parcel p : ROWS.getOrDefault(key(zone, row), List.of()))
                if (r >= p.r0() && r < p.r1() && p.contains(x, z)) return p;
        return null;
    }

    /** Plantas de una parcela: alturas por zona (seccion 8: casas de 2-4, palacios de 4-5). */
    public static int floors(Parcel p) {
        int min = switch (p.zone()) { case CENTRO -> 4; case ANILLO_1, ANILLO_2 -> 3; default -> 2; };
        int max = switch (p.zone()) { case CENTRO -> 5; case ANILLO_4 -> 3; default -> 4; };
        return min + Math.floorMod(PriestellaPlan.hash(p.zone().ordinal(), p.district(), p.row(), p.index() + 1000), max - min + 1);
    }

    /** Centro (z) de la pasarela que cruza la via radial en una zona: la calle entre las filas centrales. */
    public static int radialBridge(Zone zone) {
        if (zone == Zone.CENTRO) return 140;
        int rows = PriestellaPlan.rows(zone);
        double depth = (zone.r1 - zone.r0 - 2.0 * PriestellaPlan.QUAY - (rows - 1) * PriestellaPlan.STREET) / rows;
        int before = rows / 2;
        return (int) Math.round(zone.r0 + PriestellaPlan.QUAY + before * depth + (before - 0.5) * PriestellaPlan.STREET);
    }

    public static List<Span> column(int x, int z) {
        if (PriestellaTerrain.distance(x, z) != 0) return List.of();
        List<Span> out = new ArrayList<>(3);
        Zone zone = PriestellaPlan.zoneAt(x, z);
        double r = PriestellaPlan.radius(x, z), axis = PriestellaPlan.axisDistance(x, z);
        boolean radial = axis < PriestellaPlan.RADIAL_HALF;
        if (tower(x, z, out)) return out;
        // compuerta baja cerrada al generar; la alta queda abierta y la camara llena
        if (x >= PriestellaLocks.X0 && x <= PriestellaLocks.X1)
            for (PriestellaLocks.Lock l : PriestellaLocks.LOCKS)
                if (z == l.r0()) return List.of(new Span(l.bed() + 1, l.high() + 1, Material.COMPUERTA));
        switch (zone) {
            case CENTRO, ANILLO_1, ANILLO_2, ANILLO_3, ANILLO_4 -> {
                if (radial) {
                    if (Math.abs(z - radialBridge(zone)) <= 2) out.add(new Span(zone.floor + 1, zone.floor + 1, Material.PUENTE));
                } else building(x, z, zone, out);
            }
            case CANAL_1, CANAL_2, CANAL_3, CANAL_4 -> {
                int off = Math.abs(Math.abs(x) - CANAL_BRIDGE_X);
                if (off <= 2) {
                    // sube 4 bloques, del suelo interior al exterior
                    int y = zone.water + 3 + (int) Math.round(4 * (r - zone.r0) / (zone.r1 - zone.r0));
                    out.add(new Span(y, y, Material.PUENTE));
                    if (off == 2) out.add(new Span(y + 1, y + 1, Material.BARANDA));
                }
            }
            case MURALLA -> {
                int top = PriestellaPlan.WALL_TOP;
                out.add(new Span(radial ? GATE_TOP + 1 : Zone.ANILLO_4.floor + 1, top, Material.MURALLA));
                if (r >= zone.r1 - 1.5 && Math.floorMod(x, 4) < 2) out.add(new Span(top + 1, top + 1, Material.MURALLA));
            }
            case MUELLES, LAGO -> lake(x, z, out);
            case EXTERIOR -> {}
        }
        return out;
    }

    private static void building(int x, int z, Zone zone, List<Span> out) {
        Parcel p = parcelAt(x, z);
        if (p == null) return;
        if (p.reserved()) {
            out.add(new Span(zone.floor, zone.floor, Material.PLAZA));
            return;
        }
        int eaves = zone.floor + floors(p) * FLOOR_HEIGHT;
        Material wall = Material.values()[Math.floorMod(PriestellaPlan.hash(p.district(), p.row(), p.index(), 7), 3)];
        double r = PriestellaPlan.radius(x, z);
        int slope = (int) Math.min(3, Math.min(r - p.r0(), p.r1() - r) / 2);   // tejado a dos aguas, cumbrera a lo largo de la fila
        out.add(new Span(zone.floor + 1, eaves + slope, wall));
        out.add(new Span(eaves + slope + 1, eaves + slope + 1, Material.TEJADO));
    }

    private static boolean tower(int x, int z, List<Span> out) {
        double r = PriestellaPlan.radius(x, z);
        if (x < TOWER_X0 || x >= TOWER_X1 || r < TOWER_R0 || r >= TOWER_R1) return false;
        out.add(new Span(PriestellaPlan.LAKE_Y - 9, TOWER_TOP, Material.TORRE));
        // aguja piramidal sobre la torre
        double inset = Math.min(Math.min(x - TOWER_X0, TOWER_X1 - 1 - x), Math.min(r - TOWER_R0, TOWER_R1 - 1 - r));
        int height = (int) Math.min(SPIRE, inset * 2);
        if (height > 0) out.add(new Span(TOWER_TOP + 1, TOWER_TOP + height, Material.AGUJA));
        return true;
    }

    /** Puente sobre el eje y muelles al pie de la muralla. */
    private static void lake(int x, int z, List<Span> out) {
        int start = PriestellaPlan.Zone.MUELLES.r0, bed = PriestellaTerrain.LAKE_BED;
        if (z < start) return;
        double off = Math.abs(x + 0.5);
        // junto a la puerta solo sigue el paseo central, para que las barcas puedan salir por los cauces
        boolean narrow = z < start + 8;
        if (off < (narrow ? PriestellaPlan.WALK_HALF : PriestellaPlan.BRIDGE_HALF)) {
            int y = Math.min(DECK, DOCK + (z - start) / 4);
            out.add(new Span(y, y, Material.PUENTE));
            if (!narrow && off > PriestellaPlan.BRIDGE_HALF - 1) out.add(new Span(y + 1, y + 1, Material.BARANDA));
            if (off < 4 && z >= start + 16 && Math.floorMod(z - start, 16) < 2) out.add(new Span(bed + 1, y - 1, Material.PUENTE));   // pilas
        } else if (off > PriestellaPlan.RADIAL_HALF + 2) {
            boolean quay = z < start + 4, jetty = z < start + 15 && Math.floorMod(x, 16) < 3;
            if (quay || jetty) out.add(new Span(bed + 1, DOCK, Material.MUELLE));
        }
    }
}
