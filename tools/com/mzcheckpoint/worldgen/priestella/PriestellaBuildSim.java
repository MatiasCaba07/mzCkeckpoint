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
        for (Span s : PriestellaBuild.column(x, z)) if (y >= s.y0() && y <= s.y1()) return s.material() != Material.AIRE;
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
        for (var lot : new PriestellaBuild.Lot[] {PriestellaBuild.PALACE, PriestellaBuild.CASTLE, PriestellaInteriors.MUSE})
            for (int x = lot.x0(); x <= lot.x1(); x++)
                for (int z = lot.z0(); z <= lot.z1(); z++) {
                    check(PriestellaPlan.axisDistance(x, z) >= 16, "singular sobre la via " + x + "," + z);
                    var zone = PriestellaPlan.zoneAt(x, z);
                    check(!zone.canal() && Math.abs(z - PriestellaBuild.radialBridge(zone)) > 3, "singular mal puesto " + x + "," + z);
                }
        check(solid(-38, 68, 116), "palacio");
        check(solid(37, 105, 373), "castillo");
        check(solid(36, 63, 925) && !solid(20, 63, 990 - 1), "isla");
        walkable();
        // las cuatro puertas y sus puentes: mismos materiales girados, y las escaleras giradas con ellos
        for (PriestellaFrame f : PriestellaFrame.values()) {
            for (int u = -23; u <= 22; u++)
                for (int v = 796; v < 816; v++) {
                    var a = PriestellaBuild.column(u, v);
                    var b = PriestellaBuild.column(f.x(u, v), f.z(u, v));
                    check(a.size() == b.size(), "puerta " + f + " " + u + "," + v);
                    for (int i = 0; i < Math.min(a.size(), b.size()); i++)
                        check(b.get(i).material() == a.get(i).material() && b.get(i).facing() == f.turn(a.get(i).facing()), "puerta girada " + f + " " + u + "," + v);
                }
            for (int v : new int[] {900, 1200, 1499}) check(at(f.x(0, v), v == 1499 ? 63 : 65, f.z(0, v)) == Material.PUENTE, "puente " + f + " v=" + v);
        }
        // hay casas en los cuatro distritos
        for (int[] s : new int[][] {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}}) {
            int houses = 0;
            for (int i = 100; i < 560; i += 3)
                for (int j = 100; j < 560; j += 3)
                    if (at(s[0] * i, PriestellaPlan.zoneAt(s[0] * i, s[1] * j).floor + 2, s[1] * j) != null) houses++;
            check(houses > 1000, "distrito vacio " + s[0] + "," + s[1] + ": " + houses);
        }
        landmarks();
        homes();
        // cada casa tiene tejado y ventanas
        var materials = new HashSet<Material>();
        for (int x = -64; x < 64; x++) for (int z = 0; z < 800; z++) for (Span s : PriestellaBuild.column(x, z)) materials.add(s.material());
        for (Material m : new Material[] {Material.TEJA_NARANJA, Material.TEJA_ROJA, Material.VENTANA, Material.PUERTA, Material.CHIMENEA, Material.HOJAS, Material.FAROL, Material.CUPULA, Material.PLAZA, Material.CRISTAL_VERDE})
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

    /** Se entra desde la calle y se llega andando (subiendo de uno en uno) a todas las plantas, y todo queda iluminado. */
    private static void walkable() {
        var muse = PriestellaInteriors.MUSE;
        int mid = (muse.z0() + muse.z1()) / 2;
        var company = reach(muse, muse.x1() + 1, PriestellaInteriors.MUSE_FLOORS[0] + 1, mid);
        for (int floor : PriestellaInteriors.MUSE_FLOORS)
            check(company.contains(pos(muse.x1() - 3, floor + 1, mid + 8)), "Muse: no se llega a la planta " + floor);
        var gate = reach(PriestellaInteriors.GATE, 18, 66, 795);
        for (int floor : PriestellaInteriors.TOWER_FLOORS)
            check(gate.contains(pos(5, floor + 1, 808)), "torre: no se llega a la planta " + floor);
        check(gate.contains(pos(30, 89, 814)), "no se sale al adarve");
        check(gate.contains(pos(-18, 66, 795)) , "el otro bastion no tiene salida a la calle");
        lit(company, muse);
        lit(gate, PriestellaInteriors.GATE);
    }

    /** Se entra andando desde la calle en cada emblematico y se llega a sus plantas, iluminadas. */
    private static void landmarks() {
        for (PriestellaBuild.Lot t : PriestellaBuild.TIME_TOWERS) {
            int cx = (t.x0() + t.x1()) / 2, cz = (t.z0() + t.z1()) / 2;
            var seen = reach(t, cx, 54, t.z1() + 1);
            check(seen.contains(pos(cx + 1, 54 + PriestellaLandmarks.TOWER_ROOM, cz)), "Torre del Tiempo: no se llega arriba " + cx + "," + cz);
            lit(seen, t);
        }
        var h = PriestellaBuild.CITY_HALL;
        var hall = reach(h, 0, 50, h.z1() + 1);
        for (int floor : PriestellaLandmarks.HALL_FLOORS) check(hall.contains(pos(5, floor + 1, 9)), "Ayuntamiento: no se llega a la planta " + floor);
        check(hall.contains(pos(5, PriestellaLandmarks.CRYPT + 1, 0)), "no se baja al templo");
        lit(hall, h);
        var ch = PriestellaBuild.CHURCH;
        var church = reach(ch, -54, 54, ch.z1() + 1);
        check(church.contains(pos(-54, 55, ch.z0() + 5)), "no se llega al altar");
        lit(church, ch);
        var in = PriestellaBuild.INN;
        var inn = reach(in, 722, 66, in.z0() - 1);
        check(inn.contains(pos(722, 67, in.z0() + 20)), "no se entra a la posada");
        check(inn.contains(pos(715, 72, in.z0() + 26)), "no se sube en la posada");
        check(inn.contains(pos(722, 66, in.z0() + 40)), "no se llega al jardin zen");
        lit(inn, in);
    }

    /** Todas las casas tienen puerta y se llega a su ultima planta; los 100 refugios se bajan andando; la fuente no se derrama. */
    private static void homes() {
        int houses = 0, closed = 0;
        String example = "";
        for (var p : PriestellaPlan.parcels()) {
            double r = (p.r0() + p.r1()) / 2, a = (p.a0() + p.a1()) / 2;
            int cx = (int) Math.floor(r * Math.cos(a)), cz = (int) Math.floor(r * Math.sin(a));
            if (at(cx + 1, p.zone().floor + 1, cz) != Material.ESCALERA_MANO || at(cx, p.zone().floor + 1, cz) != Material.MADERA_OSCURA) continue;
            houses++;
            // desde la calle interior, delante de la fachada
            double sr = p.r0() - 1.5;
            var lot = new PriestellaBuild.Lot(cx - 12, cx + 12, cz - 12, cz + 12);
            int sx = (int) Math.floor(sr * Math.cos(a)), sz = (int) Math.floor(sr * Math.sin(a)), y = p.zone().floor + 1;
            // si justo ahi hay una farola se la rodea: se empieza en la casilla de al lado donde se pueda estar
            var seen = java.util.Set.<Long>of();
            for (int[] n : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                if (stand(sx + n[0], y, sz + n[1])) { seen = reachQuiet(lot, sx + n[0], y, sz + n[1]); break; }
            int top = p.zone().floor + (PriestellaBuild.floors(p) - 1) * PriestellaBuild.FLOOR_HEIGHT + 1;
            boolean up = false;
            for (int[] s : new int[][] {{2, 0}, {1, 1}, {1, -1}}) up |= seen.contains(pos(cx + s[0], top, cz + s[1]));
            if (!up) { closed++; example = cx + "," + cz; }
        }
        check(houses > 3000, "casas con interior: " + houses);
        check(closed == 0, "casas sin paso hasta arriba: " + closed + " de " + houses + ", como " + example);
        check(PriestellaShelters.ALL.size() == 100, "refugios");
        for (var s : PriestellaShelters.ALL) {
            var lot = new PriestellaBuild.Lot(s.x() - 6, s.x() + 11, s.z() - 6, s.z() + 6);
            var seen = reach(lot, s.x() + 11, s.floor() + 1, s.z());
            check(seen.contains(pos(s.x() - 1, s.floor() - 5, s.z())), "no se baja al refugio " + s);
            seen.removeIf(c -> (int) (c & 0xffff) > s.floor());   // solo bajo tierra: la calle de arriba es exterior
            lit(seen, lot);
        }
        for (int x = PriestellaBuild.PARK_X - 12; x <= PriestellaBuild.PARK_X + 12; x++)
            for (int z = PriestellaBuild.PARK_Z - 12; z <= PriestellaBuild.PARK_Z + 12; z++)
                for (int y = 54; y <= 60; y++)
                    if (at(x, y, z) == Material.AGUA) {
                        check(at(x, y - 1, z) != null || y - 1 <= 53, "fuente sin fondo " + x + "," + z);
                        for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) check(at(x + s[0], y, z + s[1]) != null, "fuente abierta " + x + "," + z);
                    }
    }

    private static long pos(int x, int y, int z) { return ((x + 4096L) << 40) | ((z + 4096L) << 16) | y; }

    private static Material at(int x, int y, int z) {
        Material found = null;
        for (Span s : PriestellaBuild.column(x, z)) if (y >= s.y0() && y <= s.y1()) found = s.material();
        return found;
    }

    private static boolean open(int x, int y, int z) {
        Material m = at(x, y, z);
        if (m == Material.ALFOMBRA || m == Material.COJIN || m == Material.AIRE || m == Material.PUERTA || m == Material.PUERTA_ALTA || m == Material.ESCALERA_MANO) return true;
        if (m != null) return false;
        Column c = PriestellaTerrain.column(x, z, 70);
        return y > c.top() && y > c.highest();
    }

    private static boolean floor(int x, int y, int z) {
        Material m = at(x, y, z);
        if (m != null) return m != Material.ALFOMBRA && m != Material.COJIN && m != Material.AIRE && m != Material.PUERTA && m != Material.PUERTA_ALTA
            && m != Material.ESCALERA_MANO;
        Column c = PriestellaTerrain.column(x, z, 70);
        return c.water() == PriestellaTerrain.NONE && y <= c.top();
    }

    private static boolean stand(int x, int y, int z) {
        return (floor(x, y - 1, z) || at(x, y, z) == Material.ESCALERA_MANO) && open(x, y, z) && open(x, y + 1, z);
    }

    private static java.util.Set<Long> reachQuiet(PriestellaBuild.Lot lot, int sx, int sy, int sz) { return reach(lot, sx, sy, sz); }

    private static java.util.Set<Long> reach(PriestellaBuild.Lot lot, int sx, int sy, int sz) {
        var seen = new HashSet<Long>();
        var queue = new java.util.ArrayDeque<int[]>();
        check(stand(sx, sy, sz), "no se puede estar en la entrada " + sx + "," + sy + "," + sz);
        seen.add(pos(sx, sy, sz));
        queue.add(new int[] {sx, sy, sz});
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            if (at(p[0], p[1], p[2]) == Material.ESCALERA_MANO)   // trepar
                for (int y : new int[] {p[1] - 1, p[1] + 1})
                    if (stand(p[0], y, p[2]) && seen.add(pos(p[0], y, p[2]))) queue.add(new int[] {p[0], y, p[2]});
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                for (int dy = -1; dy <= 1; dy++) {
                    int x = p[0] + d[0], y = p[1] + dy, z = p[2] + d[1];
                    if (x < lot.x0() - 10 || x > lot.x1() + 10 || z < lot.z0() - 3 || z > lot.z1() + 3) continue;
                    if (dy > 0 && !open(p[0], p[1] + 2, p[2])) continue;
                    if (dy < 0 && !open(x, p[1] + 1, z)) continue;
                    if (stand(x, y, z) && seen.add(pos(x, y, z))) queue.add(new int[] {x, y, z});
                }
        }
        return seen;
    }

    /** Ningun punto interior queda a mas de 10 bloques de una luz. */
    private static void lit(java.util.Set<Long> cells, PriestellaBuild.Lot lot) {
        var lights = new java.util.ArrayList<int[]>();
        for (int x = lot.x0(); x <= lot.x1(); x++)
            for (int z = lot.z0(); z <= lot.z1(); z++)
                for (Span s : PriestellaBuild.column(x, z))
                    if (s.material() == Material.LUZ || s.material() == Material.FAROL)
                        for (int y = s.y0(); y <= s.y1(); y++) lights.add(new int[] {x, y, z});
        int dark = 0;
        String example = "";
        for (long p : cells) {
            int x = (int) (p >> 40) - 4096, z = (int) ((p >> 16) & 0xffffff) - 4096, y = (int) (p & 0xffff);
            if (x <= lot.x0() || x >= lot.x1() || z <= lot.z0() || z >= lot.z1()) continue;
            boolean roofed = false;
            for (int up = y + 2; up < y + 30 && !roofed; up++) roofed = at(x, up, z) != null;
            if (!roofed) continue;
            if (lights.stream().noneMatch(l -> Math.abs(l[0] - x) + Math.abs(l[1] - y) + Math.abs(l[2] - z) <= 10)) {
                dark++;
                example = x + "," + y + "," + z;
            }
        }
        check(dark == 0, "puntos oscuros: " + dark + " como " + example);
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
                        case CAMINO -> 0x85878a; case AIRE -> 0x202020; case CUPULA -> 0x9fc4e8; case CRISTAL_VERDE -> 0x60e070; case LOSA -> 0xb08c50; case GRAVA -> 0x9a9490;
                        case ARENA -> 0xe4d8a8; case ROCA -> 0x6f7a60; case MADERA_CLARA -> 0xd0b060; case MADERA_OSCURA -> 0x3f2a14; case PAPEL -> 0xeef4f4; case TEJA_OSCURA -> 0x38383e;
                        case COJIN -> 0x4a6a2a; case PLAZA -> 0xf0c478; case PLAZA_BANDA -> 0x9a6a48; case FLOR_ROJA -> 0xd83030; case FLOR_AMARILLA -> 0xf0d030; case FLOR_AZUL -> 0x4060e0; case ESCALERA_MANO -> 0xa07830; case PUERTA_ALTA -> 0x6f5031; case TOLDO_ROJO -> 0xb02828; case TOLDO_AZUL -> 0x2848a8; case POSTE_VERDE -> 0x1f6a5a; case LUZ -> 0xe8fff0; case ALFOMBRA -> 0xaa3030; case LANA -> 0xf0f0f0; case LIBRERO -> 0x9a7a40; case SILLA, MADERA -> 0x7a5a34; case PELDANO -> 0x808080; case AGUA -> 0x1eb3c8; case TRONCO -> 0x6b5030; case HOJAS, SETO -> 0x4f9a36;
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
