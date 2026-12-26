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
                    case MURO_BLANCO, MURO_CREMA, MURO_AMARILLO, MURO_ROSA, MURO_OCRE, MURO_CALIZA -> {
                        check(c.water() == PriestellaTerrain.NONE && c.spill() == PriestellaTerrain.NONE && s.y0() >= c.top() + 1, "edificio fuera del suelo " + x + "," + z);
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
                    if (PriestellaBuild.column(x, z).stream().noneMatch(s -> s.material().wall())
                        && PriestellaBuild.column(x, z + 1).stream().allMatch(s -> s.material() == Material.PUENTE))
                        check(Math.abs(walk(x, z + 1) - walk(x, z)) <= 1, "pasarela x=" + x + " z=" + z + ": " + walk(x, z) + " -> " + walk(x, z + 1));
        // puerta abierta sobre la via; muralla, bastiones a los dos lados y torre con aguja sobre el arco
        for (int y = 64; y <= PriestellaBuild.GATE_TOP; y++) check(!solid(5, y, 808), "puerta cerrada y=" + y);
        check(solid(30, 88, 808) && !solid(30, 90, 808), "coronacion");
        check(solid(-18, 100, 808) && solid(17, 100, 808) && !solid(30, 100, 808), "bastiones");
        check(solid(0, PriestellaBuild.TOWER_TOP, 808), "torre sobre la puerta");
        // palacio, castillo e islas; los edificios singulares no pisan las vias ni las calzadas de los puentes
        for (var lot : new PriestellaBuild.Lot[] {PriestellaBuild.PALACE, PriestellaBuild.CASTLE})
            for (int x = lot.x0(); x <= lot.x1(); x++)
                for (int z = lot.z0(); z <= lot.z1(); z++) {
                    check(PriestellaPlan.axisDistance(x, z) >= 16, "singular sobre la via " + x + "," + z);
                    var zone = PriestellaPlan.zoneAt(x, z);
                    check(!zone.canal() && Math.abs(z - PriestellaBuild.radialBridge(zone)) > 3, "singular mal puesto " + x + "," + z);
                }
        check(solid(-38, 68, 116), "palacio");
        check(solid(37, 105, 373), "castillo");
        check(solid(36, 63, 925) && !solid(20, 63, 990 - 1), "isla");
        // cada casa tiene tejado y ventanas
        var materials = new HashSet<Material>();
        for (int x = -64; x < 64; x++) for (int z = 0; z < 800; z++) for (Span s : PriestellaBuild.column(x, z)) materials.add(s.material());
        for (Material m : new Material[] {Material.TEJA_NARANJA, Material.TEJA_ROJA, Material.VENTANA, Material.PUERTA, Material.CHIMENEA, Material.HOJAS, Material.FAROL, Material.AGUA})
            check(materials.contains(m), "falta " + m);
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
        int k = 6, z0 = 0, z1 = 345, margin = 90 * k;
        var img = new BufferedImage(128 * k, (z1 - z0) * k * 2 / 3 + margin, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(new java.awt.Color(0x9fd0ff));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int z = z0; z < z1; z++)
            for (int x = -64; x < 64; x++) {
                Column c = PriestellaTerrain.column(x, z, 70);
                int ground = c.water() != PriestellaTerrain.NONE ? c.water() : c.top();
                box(g, x, z - z0, 40, ground, c.water() != PriestellaTerrain.NONE ? 0x1eb3c8 : c.cover() == PriestellaTerrain.Cover.PASEO ? 0xece8e0 : 0xb4b4ae, k, margin);
                for (Span s : PriestellaBuild.column(x, z))
                    box(g, x, z - z0, s.y0() - 1, s.y1(), switch (s.material()) {
                        case MURO_BLANCO -> 0xdfe0e0; case MURO_CREMA -> 0xe6d8a8; case MURO_AMARILLO -> 0xd8c255; case MURO_ROSA -> 0xe5b5ae;
                        case MURO_OCRE -> 0xc08a2a; case MURO_CALIZA, MURALLA -> 0xe0e1dc; case TEJA_NARANJA -> 0xc4632f; case TEJA_ROJA -> 0xa3503f;
                        case TEJA_GRANATE -> 0x7b3a35; case TEJA_VERDE -> 0x3f7a66; case TIERRA -> 0x6b4a2a; case TEJA_VIOLETA -> 0x6b344a; case REMATE, PUENTE -> 0xf2efe8; case VENTANA -> 0x6aa8d8;
                        case POSTIGO -> 0x34705c; case PUERTA -> 0x6f5031; case CHIMENEA -> 0xd8c0b4; case BANDA -> 0x8a8a8a; case AGUJA -> 0x39404c;
                        case CRISTAL -> 0x9a6ad0; case BARANDA, MUELLE -> 0xcfcfcf; case COMPUERTA -> 0x3f2a14; case CESPED -> 0x8ccf4d;
                        case CAMINO -> 0x85878a; case AGUA -> 0x1eb3c8; case TRONCO -> 0x6b5030; case HOJAS, SETO -> 0x4f9a36;
                        case POSTE_ROJO -> 0x9a3328; case POSTE -> 0x3a3020; case FAROL -> 0xffd060;
                    }, k, margin);
            }
        ImageIO.write(img, "png", new File(file));
    }

    private static void box(java.awt.Graphics2D g, int x, int z, int y0, int y1, int color, int k, int margin) {
        int px = (x + 64) * k, base = margin + z * k * 2 / 3;
        g.setColor(new java.awt.Color(color).darker());
        g.fillRect(px, base - (y1 - 40) * k * 3 / 4, k, Math.max(1, (y1 - y0) * k * 3 / 4));
        g.setColor(new java.awt.Color(color));
        g.fillRect(px, base - (y1 - 40) * k * 3 / 4, k, k * 2 / 3);
    }
}
