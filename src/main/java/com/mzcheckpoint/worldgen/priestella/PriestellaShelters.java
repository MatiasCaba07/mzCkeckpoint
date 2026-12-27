package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Facing;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Material;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Span;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Refugios contra inundaciones: 25 por distrito, bajo el suelo de los anillos (sin clases de Minecraft).
 * Sus tramos se agregan despues de los de la superficie, asi que solo tocan lo que hay bajo el suelo y la boca de la escalera.
 */
public final class PriestellaShelters {
    private PriestellaShelters() {}

    public record Shelter(int x, int z, int floor) {}

    /** Radios (lejos de canales) y angulos dentro de cada distrito. */
    private static final int[][] RINGS = {{300, 53}, {390, 57}, {455, 57}, {600, 61}, {730, 65}};
    private static final double[] ANGLES = {12, 29, 45, 61, 78};

    public static final List<Shelter> ALL = all();
    private static final Map<Long, List<Span>> COLUMNS = columns();

    private static List<Shelter> all() {
        List<Shelter> out = new ArrayList<>();
        for (int district = 0; district < 4; district++)
            for (int[] ring : RINGS)
                for (double angle : ANGLES) {
                    double a = Math.toRadians(district * 90 + angle);
                    out.add(new Shelter((int) Math.floor(ring[0] * Math.cos(a)), (int) Math.floor(ring[0] * Math.sin(a)), ring[1]));
                }
        return out;
    }

    static List<Span> column(int x, int z) { return COLUMNS.getOrDefault(key(x, z), List.of()); }

    private static long key(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }

    private static void fill(Map<Long, List<Span>> out, int x0, int x1, int y0, int y1, int z0, int z1, Material m, Facing f) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) out.computeIfAbsent(key(x, z), k -> new ArrayList<>()).add(new Span(y0, y1, m, f));
    }

    private static void fill(Map<Long, List<Span>> out, int x0, int x1, int y0, int y1, int z0, int z1, Material m) {
        fill(out, x0, x1, y0, y1, z0, z1, m, Facing.NINGUNO);
    }

    private static Map<Long, List<Span>> columns() {
        Map<Long, List<Span>> out = new HashMap<>();
        for (Shelter s : ALL) {
            int x = s.x(), z = s.z(), f = s.floor(), ground = f - 6;
            // sala de 9 x 9: paredes, suelo, techo y hueco
            fill(out, x - 5, x + 5, ground, f - 1, z - 5, z + 5, Material.BANDA);
            fill(out, x - 4, x + 4, ground, ground, z - 4, z + 4, Material.MADERA);
            fill(out, x - 4, x + 4, ground + 1, f - 2, z - 4, z + 4, Material.AIRE);
            // escalera desde la calle, por el este
            for (int i = 0; i < 5; i++) {
                int sx = x + 9 - i, step = f - 1 - i;
                fill(out, sx, sx, ground, step - 1, z, z + 1, Material.BANDA);
                fill(out, sx, sx, step, step, z, z + 1, Material.PELDANO, Facing.ESTE);
                fill(out, sx, sx, step + 1, Math.min(f, step + 3), z, z + 1, Material.AIRE);
            }
            // baranda de la boca y farol de aviso
            fill(out, x + 6, x + 9, f + 1, f + 1, z - 1, z - 1, Material.BARANDA);
            fill(out, x + 6, x + 9, f + 1, f + 1, z + 2, z + 2, Material.BARANDA);
            fill(out, x + 6, x + 6, f + 1, f + 1, z, z + 1, Material.BARANDA);
            fill(out, x + 10, x + 10, f + 1, f + 3, z - 1, z - 1, Material.POSTE_VERDE);
            fill(out, x + 10, x + 10, f + 4, f + 4, z - 1, z - 1, Material.FAROL);
            // bancos, camastros, provisiones y luz
            fill(out, x - 4, x + 2, ground + 1, ground + 1, z - 4, z - 4, Material.SILLA, Facing.NORTE);
            fill(out, x - 4, x + 2, ground + 1, ground + 1, z + 4, z + 4, Material.SILLA, Facing.SUR);
            for (int bz = -2; bz <= 2; bz += 2) fill(out, x - 4, x - 3, ground + 1, ground + 1, z + bz, z + bz, Material.LANA);
            fill(out, x + 3, x + 4, ground + 1, ground + 2, z - 4, z - 3, Material.MADERA_OSCURA);
            fill(out, x - 2, x - 2, ground, ground, z, z, Material.LUZ);
            fill(out, x + 2, x + 2, ground, ground, z, z, Material.LUZ);
            fill(out, x + 8, x + 8, f - 4, f - 4, z - 1, z - 1, Material.LUZ);
        }
        return out;
    }
}
