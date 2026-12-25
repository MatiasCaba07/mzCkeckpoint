package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Material;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Span;
import com.mzcheckpoint.worldgen.priestella.PriestellaTerrain.Column;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;

/**
 * Pruebas puras de la caja gris: edificios solo sobre suelo, puentes transitables y con paso para la barca, muralla y puerta.
 * Con un argumento (archivo .png) guarda ademas una vista oblicua de la franja.
 */
public final class PriestellaBuildSim {
    private static int ok, fail;

    private static void check(boolean condition, String what) {
        if (condition) ok++; else if (fail++ < 20) System.err.println("FALLA: " + what);
    }

    private static boolean solid(int x, int y, int z) {
        for (Span s : PriestellaBuild.column(x, z)) if (y >= s.y0() && y <= s.y1()) return true;
        return y <= PriestellaTerrain.column(x, z, 70).top();
    }

    public static void main(String[] args) throws Exception {
        var buildings = new HashSet<Object>();
        int tallest = 0;
        for (int x = -64; x < 64; x++) for (int z = 0; z < 990; z++) {
            Column c = PriestellaTerrain.column(x, z, 70);
            for (Span s : PriestellaBuild.column(x, z)) {
                check(s.y0() <= s.y1() && s.y1() < 200, "tramo " + x + "," + z + " " + s);
                switch (s.material()) {
                    case MURO_A, MURO_B, MURO_C -> {
                        check(c.water() == PriestellaTerrain.NONE && c.spill() == PriestellaTerrain.NONE && s.y0() == c.top() + 1, "edificio fuera del suelo " + x + "," + z);
                        check(PriestellaPlan.axisDistance(x, z) >= 16, "edificio sobre la calle junto a la via " + x + "," + z);
                        buildings.add(PriestellaBuild.parcelAt(x, z));
                        tallest = Math.max(tallest, s.y1() - c.top());
                    }
                    case PUENTE, BARANDA -> {
                        // si cruza agua, quedan al menos 2 bloques libres para la barca (las pilas bajan hasta el fondo)
                        boolean walkway = Math.abs(x + 0.5) < PriestellaPlan.WALK_HALF && z < 824;   // prolongacion del paseo central
                        if (c.water() != PriestellaTerrain.NONE && s.y0() > PriestellaTerrain.LAKE_BED + 1 && !walkway)
                            check(s.y0() >= c.water() + 2, "puente bajo " + x + "," + z + " " + s);
                    }
                    default -> {}
                }
            }
        }
        // puente del lago y pasarelas: ningun escalon de mas de un bloque al recorrerlos
        for (int z = 817; z < 990; z++) check(Math.abs(deck(0, z) - deck(0, z - 1)) <= 1, "escalon del puente z=" + z);
        int[][] canals = {{162, 174}, {322, 334}, {490, 502}, {650, 662}};
        for (int[] canal : canals)
            for (int x : new int[] {-32, 32})
                for (int z = canal[0] - 16; z < canal[1] + 4; z++)
                    if (PriestellaBuild.column(x, z).stream().noneMatch(s -> s.material() == Material.MURO_A || s.material() == Material.MURO_B || s.material() == Material.MURO_C)
                        && PriestellaBuild.column(x, z + 1).stream().allMatch(s -> s.material() == Material.PUENTE || s.material() == Material.PLAZA))
                        check(Math.abs(walk(x, z + 1) - walk(x, z)) <= 1, "pasarela x=" + x + " z=" + z + ": " + walk(x, z) + " -> " + walk(x, z + 1));
        // puerta abierta sobre la via, muralla a Y=88 a los lados
        for (int y = 64; y <= PriestellaBuild.GATE_TOP; y++) check(!solid(5, y, 808), "puerta cerrada y=" + y);
        check(solid(40, 88, 808) && !solid(40, 90, 808), "coronacion");
        check(solid(-20, PriestellaBuild.TOWER_TOP, 808) && !solid(20, PriestellaBuild.TOWER_TOP, 808), "torre");
        check(buildings.size() > 150, "edificios en la franja " + buildings.size());
        if (args.length > 0) picture(args[0]);
        System.out.println("PriestellaBuildSim: " + ok + " ok, " + fail + " fallos (" + buildings.size() + " edificios en la franja, el mas alto " + tallest + " bloques)");
        if (fail > 0) System.exit(1);
    }

    private static int deck(int x, int z) {
        for (Span s : PriestellaBuild.column(x, z)) if (s.material() == Material.PUENTE && s.y1() >= 63) return s.y1();
        return PriestellaTerrain.column(x, z, 70).top();
    }

    /** Altura por la que se camina: la pasarela si la hay, o el suelo. */
    private static int walk(int x, int z) {
        for (Span s : PriestellaBuild.column(x, z)) if (s.material() == Material.PUENTE) return s.y1();
        return PriestellaTerrain.column(x, z, 70).top();
    }

    /** Vista oblicua desde el sur: cada columna se dibuja de atras adelante, con su altura hacia arriba. */
    private static void picture(String file) throws Exception {
        int k = 4, z0 = 560, z1 = 900, margin = 130 * k;
        var img = new BufferedImage(128 * k, (z1 - z0) * k / 2 + margin, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        for (int z = z0; z < z1; z++)
            for (int x = -64; x < 64; x++) {
                Column c = PriestellaTerrain.column(x, z, 70);
                int ground = c.water() != PriestellaTerrain.NONE ? c.water() : c.top();
                box(g, x, z - z0, 40, ground, c.water() != PriestellaTerrain.NONE ? 0x3b6fb0 : 0x8d8d8d, k, margin);
                for (Span s : PriestellaBuild.column(x, z))
                    box(g, x, z - z0, s.y0() - 1, s.y1(), switch (s.material()) {
                        case MURO_A -> 0xd8d8d8; case MURO_B -> 0xbdbdbd; case MURO_C -> 0xa8a8a8; case TEJADO -> 0x6e6e6e;
                        case MURALLA -> 0xe8e8e8; case TORRE -> 0xcfcfcf; case AGUJA -> 0x55606e; case PUENTE, MUELLE -> 0x9a9284;
                        case BARANDA -> 0xeeeeee; case PLAZA -> 0x9fae8f; case COMPUERTA -> 0x6b4a2b;
                    }, k, margin);
            }
        ImageIO.write(img, "png", new File(file));
    }

    private static void box(java.awt.Graphics2D g, int x, int z, int y0, int y1, int color, int k, int margin) {
        int px = (x + 64) * k, base = margin + z * k / 2;
        g.setColor(new java.awt.Color(color).darker());
        g.fillRect(px, base - (y1 - 40) * k, k, Math.max(1, (y1 - y0) * k));
        g.setColor(new java.awt.Color(color));
        g.fillRect(px, base - (y1 - 40) * k, k, k / 2);
    }
}
