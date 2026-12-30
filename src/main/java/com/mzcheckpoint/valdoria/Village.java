package com.mzcheckpoint.valdoria;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Todo lo construido a mano: edificios con su interior, plaza, pozo, faroles, puentes, huertas, corrales, ruinas, campamento y mirador
 * (sin clases de Minecraft). Coordenadas locales de ValdoriaModel; el texto de cada bloque es el de los comandos del juego.
 */
public final class Village {
    private Village() {}

    public record Block(int x, int y, int z, String state) {}

    private static final Map<Long, String> WORLD = new LinkedHashMap<>();

    /** Va despues de las tablas que usa al construirse. */
    private static Map<Long, List<Block>> built;

    /** Bloques que caen en el chunk local (x >> 4, z >> 4). */
    public static synchronized List<Block> chunk(int cx, int cz) {
        if (built == null) built = index();
        return built.getOrDefault(chunkKey(cx, cz), List.of());
    }
    /** Si aqui va un bloque propio (para no podarlo al quitar arboles del terreno). */
    public static synchronized boolean has(int x, int y, int z) {
        if (built == null) built = index();
        return WORLD.containsKey(key(x, y, z));
    }

    private static long chunkKey(int cx, int cz) { return (long) cx << 32 ^ (cz & 0xffffffffL); }
    private static long key(int x, int y, int z) { return ((long) (x + 1024) << 30) | ((long) (z + 1024) << 12) | (y + 256); }

    private static void set(int x, int y, int z, String s) { WORLD.put(key(x, y, z), s); }
    private static String get(int x, int y, int z) { return WORLD.get(key(x, y, z)); }

    private static void fill(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(x, y, z, s);
    }

    private static Map<Long, List<Block>> index() {
        plaza();
        buildings();
        yards();
        lamps();
        bridges();
        outskirts();
        connect();
        Map<Long, List<Block>> map = new HashMap<>();
        for (var e : WORLD.entrySet()) {
            long k = e.getKey();
            int x = (int) (k >> 30) - 1024, z = (int) ((k >> 12) & 0x3ffff) - 1024, y = (int) (k & 0xfff) - 256;
            map.computeIfAbsent(chunkKey(x >> 4, z >> 4), i -> new java.util.ArrayList<>()).add(new Block(x, y, z, e.getValue()));
        }
        return map;
    }

    // ---- plaza --------------------------------------------------------------------------------------------

    private static void plaza() {
        for (int x = -16; x <= 16; x++)
            for (int z = -14; z <= 14; z++) {
                double d = Math.hypot(x / 16.0, z / 14.0);
                if (d > 1) continue;
                int g = ValdoriaModel.hash(x, z, 61) % 10;
                set(x, 0, z, d > 0.9 ? "stone_bricks" : g < 5 ? "cobblestone" : g < 7 ? "andesite" : g < 9 ? "stone" : "mossy_cobblestone");
                fill(x, 1, z, x, 6, z, "air");
            }
        // pozo con techo
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z) == 2;
                set(x, 1, z, rim ? "stone_bricks" : "water");
                set(x, 0, z, rim ? "stone_bricks" : "water");
                set(x, -1, z, "mossy_stone_bricks");
            }
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) fill(x, 2, z, x, 4, z, "spruce_fence");
        for (int x = -3; x <= 3; x++) {
            set(x, 5, -3, "spruce_stairs[facing=south]"); set(x, 5, 3, "spruce_stairs[facing=north]");
            set(x, 6, -2, "spruce_stairs[facing=south]"); set(x, 6, 2, "spruce_stairs[facing=north]");
            fill(x, 6, -1, x, 6, 1, "spruce_planks");
            set(x, 7, 0, "spruce_slab");
        }
        set(0, 5, 0, "lantern[hanging=true]");
        // bancos y macetas
        for (int x = -10; x <= -7; x++) { set(x, 1, -8, "oak_stairs[facing=north]"); set(-x, 1, -8, "oak_stairs[facing=north]"); set(x, 1, 8, "oak_stairs[facing=south]"); }
        for (int[] p : new int[][] {{-6, -8}, {6, -8}, {-11, -8}, {11, -8}, {-6, 8}}) { set(p[0], 1, p[1], "spruce_planks"); set(p[0], 2, p[1], "potted_poppy"); }
        // puesto de mercado
        for (int x : new int[] {7, 11}) for (int z : new int[] {6, 9}) fill(x, 1, z, x, 3, z, "oak_fence");
        for (int x = 6; x <= 12; x++) for (int z = 5; z <= 10; z++) set(x, 4, z, (x & 1) == 0 ? "red_wool" : "white_wool");
        set(8, 1, 6, "barrel"); set(9, 1, 6, "composter"); set(10, 1, 6, "barrel"); set(10, 2, 6, "potted_dandelion");
    }

    // ---- edificios ----------------------------------------------------------------------------------------

    /** Estilo de una casa: zocalo, pared, esquinas, suelo y tejado (nombre base de escalera). */
    private record Style(String base, String wall, String post, String floor, String roof, String roofFill) {}

    private static final Style[] STYLES = {
        new Style("cobblestone", "white_terracotta", "stripped_oak_log", "oak_planks", "dark_oak", "dark_oak_planks"),
        new Style("stone_bricks", "spruce_planks", "spruce_log", "spruce_planks", "brick", "bricks"),
        new Style("cobblestone", "oak_planks", "dark_oak_log", "spruce_planks", "spruce", "spruce_planks"),
        new Style("mossy_cobblestone", "mud_bricks", "stripped_spruce_log", "oak_planks", "mangrove", "mangrove_planks"),
        new Style("andesite", "birch_planks", "stripped_dark_oak_log", "dark_oak_planks", "cobbled_deepslate", "cobbled_deepslate")};

    /**
     * Casa con entramado, tejado a dos aguas, ventanas, puerta y piso alto si tiene dos plantas. La puerta va en el lado "door"
     * (0 norte, 1 sur, 2 oeste, 3 este).
     */
    private static void house(int x0, int z0, int w, int d, int floors, Style s, int door) {
        int x1 = x0 + w - 1, z1 = z0 + d - 1, top = floors * 4;
        fill(x0 - 1, 1, z0 - 1, x1 + 1, top + Math.min(w, d) / 2 + 3, z1 + 1, "air");
        fill(x0, -2, z0, x1, -1, z1, "cobblestone");
        fill(x0, 0, z0, x1, 0, z1, s.floor());
        for (int y = 1; y <= top; y++)
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
                    if (!ex && !ez) continue;
                    String b = y == 1 ? s.base() : ex && ez ? s.post() : y % 4 == 0 ? s.post() + "[axis=" + (ez ? "x" : "z") + "]" : s.wall();
                    int along = ez ? x - x0 : z - z0, len = ez ? w : d;
                    if (!(ex && ez) && (y % 4 == 2 || y % 4 == 3) && along % 3 == 2 && along < len - 2) b = "glass_pane";
                    set(x, y, z, b);
                }
        for (int f = 1; f < floors; f++) fill(x0 + 1, f * 4, z0 + 1, x1 - 1, f * 4, z1 - 1, s.floor());
        for (int f = 1; f < floors; f++) {   // escalera de mano hasta el piso alto
            for (int y = 1; y <= f * 4; y++) set(x1 - 1, y, z0 + 1, "ladder[facing=west]");
        }
        // puerta, con su farol y un escalon de piedra
        int dx = door == 2 ? x0 : door == 3 ? x1 : x0 + w / 2, dz = door == 0 ? z0 : door == 1 ? z1 : z0 + d / 2;
        int ox = door == 2 ? -1 : door == 3 ? 1 : 0, oz = door == 0 ? -1 : door == 1 ? 1 : 0;
        String facing = door == 0 ? "south" : door == 1 ? "north" : door == 2 ? "east" : "west";
        set(dx, 1, dz, "spruce_door[facing=" + facing + ",half=lower]");
        set(dx, 2, dz, "spruce_door[facing=" + facing + ",half=upper]");
        set(dx, 3, dz, s.wall());
        set(dx + ox, 0, dz + oz, "stone_bricks");
        set(dx + ox + Math.abs(oz), 3, dz + oz + Math.abs(ox), "lantern");
        set(dx + ox + Math.abs(oz), 2, dz + oz + Math.abs(ox), "oak_fence");
        set(dx + ox + Math.abs(oz), 1, dz + oz + Math.abs(ox), "oak_fence");
        roof(x0, z0, x1, z1, top + 1, s);
        // luz interior en cada planta
        for (int f = 0; f < floors; f++) set((x0 + x1) / 2, f * 4 + 3, (z0 + z1) / 2, "lantern[hanging=true]");
    }

    private static void roof(int x0, int z0, int x1, int z1, int y, Style s) {
        boolean alongX = x1 - x0 >= z1 - z0;
        int span = alongX ? z1 - z0 + 3 : x1 - x0 + 3;
        fill(x0 + 1, y - 1, z0 + 1, x1 - 1, y - 1, z1 - 1, s.floor());
        for (int i = 0; i <= (span - 1) / 2; i++) {
            boolean ridge = i == span - 1 - i;
            if (alongX) {
                for (int x = x0 - 1; x <= x1 + 1; x++) {
                    set(x, y + i, z0 - 1 + i, ridge ? s.roofFill() : s.roof() + "_stairs[facing=south]");
                    if (!ridge) set(x, y + i, z1 + 1 - i, s.roof() + "_stairs[facing=north]");
                }
                for (int z = z0 + i; z <= z1 - i; z++) { set(x0, y + i, z, s.wall()); set(x1, y + i, z, s.wall()); }
            } else {
                for (int z = z0 - 1; z <= z1 + 1; z++) {
                    set(x0 - 1 + i, y + i, z, ridge ? s.roofFill() : s.roof() + "_stairs[facing=east]");
                    if (!ridge) set(x1 + 1 - i, y + i, z, s.roof() + "_stairs[facing=west]");
                }
                for (int x = x0 + i; x <= x1 - i; x++) { set(x, y + i, z0, s.wall()); set(x, y + i, z1, s.wall()); }
            }
        }
    }

    private static void chimney(int x, int z, int height) {
        fill(x, 1, z, x, height, z, "bricks");
        set(x, height + 1, z, "campfire");
    }

    private static void bed(int x, int y, int z, String color) {   // cabecera hacia el norte
        set(x, y, z, color + "_bed[facing=north,part=foot]");
        set(x, y, z - 1, color + "_bed[facing=north,part=head]");
    }

    private static void table(int x, int y, int z) {
        set(x, y, z, "oak_fence");
        set(x, y + 1, z, "oak_pressure_plate");
    }

    private static void buildings() {
        inn();
        herbalist();
        smithy();
        library();
        guard();
        homes();
        store(40, -24, 11, 9, 2);
        store(20, 46, 10, 9, 0);
        barn(34, 48, 14, 11);
        barn(-54, 30, 13, 11);
    }

    /** Posada: tres plantas, salon con mostrador y chimenea, cocina y habitaciones. */
    private static void inn() {
        int x0 = 17, z0 = -21, w = 20, d = 15;
        house(x0, z0, w, d, 3, new Style("stone_bricks", "white_terracotta", "stripped_dark_oak_log", "spruce_planks", "brick", "bricks"), 2);
        // salon: mesas con banquetas
        for (int x : new int[] {21, 26, 31}) for (int z : new int[] {-17, -11}) {
            table(x, 1, z);
            set(x - 1, 1, z, "spruce_stairs[facing=west]");
            set(x + 1, 1, z, "spruce_stairs[facing=east]");
        }
        for (int x = 22; x <= 30; x++) set(x, 1, -19, "barrel[facing=up]");
        set(31, 1, -19, "crafting_table"); set(32, 1, -19, "smoker[facing=south]"); set(33, 1, -19, "water_cauldron[level=3]");   // libre el paso a la escalera
        set(23, 2, -19, "potted_allium"); set(28, 2, -19, "candle[candles=3,lit=true]");
        // chimenea del salon
        fill(34, 1, -9, 35, 3, -8, "bricks"); set(34, 1, -9, "campfire"); set(34, 2, -9, "air"); chimney(35, -8, 19);
        // habitaciones en las dos plantas altas
        for (int f = 1; f <= 2; f++) {
            int y = f * 4 + 1;
            for (int x = 22; x <= 32; x += 5) {
                if (x + 3 < x0 + w - 2) fill(x + 3, y, -20, x + 3, y + 2, -16, "spruce_planks");   // sin tapar la escalera (x0 + w - 2)
                bed(x, y, -18, f == 1 ? "red" : "blue");
                set(x + 1, y, -19, "barrel[facing=up]"); set(x + 1, y + 1, -19, "candle[candles=2,lit=true]");
                bed(x, y, -8, f == 1 ? "red" : "blue");
                set(x + 1, y, -9, "chest[facing=north]");
            }
            set(19, y + 2, -14, "lantern"); set(19, y + 1, -14, "oak_fence"); set(19, y, -14, "oak_fence");
        }
        // cartel: barril colgando sobre la entrada
        set(16, 4, -12, "dark_oak_fence"); set(15, 4, -12, "dark_oak_fence"); set(15, 3, -12, "barrel[facing=west]");
    }

    private static void herbalist() {
        house(-36, -50, 13, 11, 1, STYLES[3], 1);
        for (int x = -34; x <= -28; x++) set(x, 1, -49, x % 2 == 0 ? "composter" : "barrel[facing=up]");
        set(-35, 1, -47, "brewing_stand"); set(-35, 1, -45, "water_cauldron[level=3]"); set(-25, 1, -48, "bookshelf"); set(-25, 2, -48, "potted_blue_orchid");
        table(-30, 1, -45);
        String[] pots = {"potted_fern", "potted_azure_bluet", "potted_allium", "potted_oxeye_daisy"};
        for (int i = 0; i < 4; i++) { set(-34 + i * 2, 1, -42, "spruce_planks"); set(-34 + i * 2, 2, -42, pots[i]); }
        bed(-26, 1, -43, "green");
        // jardin de hierbas cercado
        fence(-52, -56, -40, -39, "oak_fence");
        set(-40, 1, -47, "oak_fence_gate[facing=east]");
        String[] herbs = {"allium", "azure_bluet", "cornflower", "poppy", "fern", "oxeye_daisy"};
        for (int x = -51; x <= -41; x++)
            for (int z = -55; z <= -40; z++) {
                fill(x, 2, z, x, 3, z, "air");
                if (Math.floorMod(x, 3) == 0) { set(x, 0, z, "dirt_path"); continue; }
                set(x, 0, z, "grass_block");
                set(x, 1, z, herbs[Math.floorMod(x, herbs.length)]);
            }
    }

    private static void smithy() {
        house(40, 8, 10, 11, 1, new Style("stone_bricks", "cobblestone", "dark_oak_log", "stone_bricks", "cobbled_deepslate", "cobbled_deepslate"), 2);
        set(48, 1, 10, "barrel[facing=up]"); set(48, 2, 10, "barrel[facing=up]"); set(48, 1, 12, "chest[facing=west]"); set(48, 1, 16, "smithing_table"); set(45, 1, 9, "chest[facing=south]");
        bed(42, 1, 12, "gray");
        // cobertizo de trabajo abierto, con la fragua
        fill(31, 0, 8, 39, 0, 18, "cobblestone");
        fill(31, 1, 8, 39, 5, 18, "air");
        for (int x : new int[] {31, 35}) for (int z : new int[] {8, 18}) fill(x, 1, z, x, 3, z, "dark_oak_fence");
        for (int x = 30; x <= 39; x++) for (int z = 7; z <= 19; z++) set(x, 4, z, "cobbled_deepslate_slab");
        set(33, 1, 10, "blast_furnace[facing=south]"); set(34, 1, 10, "furnace[facing=south]"); set(32, 1, 10, "lava_cauldron");
        chimney(35, 9, 9);
        set(34, 1, 13, "anvil[facing=east]"); set(33, 1, 15, "grindstone[face=floor,facing=north]"); set(36, 1, 16, "water_cauldron[level=3]");
        set(32, 1, 16, "crafting_table"); set(37, 1, 9, "barrel[facing=up]"); set(38, 1, 9, "barrel[facing=up]");
        set(35, 3, 13, "lantern[hanging=true]");
    }

    private static void library() {
        house(24, -46, 15, 12, 2, STYLES[4], 1);
        for (int y = 1; y <= 2; y++) {
            for (int x = 25; x <= 36; x++) set(x, y, -45, "bookshelf");
            for (int z = -43; z <= -37; z++) { set(25, y, z, "bookshelf"); set(37, y, z, "bookshelf"); }
            for (int x : new int[] {28, 34}) for (int z = -42; z <= -39; z++) set(x, y, z, "bookshelf");
        }
        set(31, 1, -40, "lectern[facing=south]");
        for (int y = 5; y <= 6; y++) for (int x = 25; x <= 35; x++) set(x, y, -45, x % 4 == 0 ? "chiseled_bookshelf[facing=south]" : "bookshelf");
        for (int x : new int[] {28, 33}) { table(x, 5, -40); set(x - 1, 5, -40, "spruce_stairs[facing=west]"); set(x, 5, -38, "lectern[facing=north]"); }
        set(27, 5, -36, "cartography_table"); set(35, 5, -36, "chest[facing=north]");
        set(26, 1, -36, "candle[candles=3,lit=true]");
    }

    private static void guard() {
        house(-56, -17, 9, 9, 1, new Style("stone_bricks", "oak_planks", "spruce_log", "stone_bricks", "spruce", "spruce_planks"), 1);
        set(-55, 1, -16, "chest[facing=south]"); set(-54, 1, -16, "barrel[facing=up]"); set(-49, 1, -16, "smithing_table");
        bed(-55, 1, -11, "brown"); table(-51, 1, -13);
        // torre de vigia
        int x0 = -55, z0 = 7;
        fill(x0, -2, z0, x0 + 6, 0, z0 + 6, "cobblestone");
        for (int y = 1; y <= 14; y++)
            for (int x = x0; x <= x0 + 6; x++)
                for (int z = z0; z <= z0 + 6; z++) {
                    boolean edge = x == x0 || x == x0 + 6 || z == z0 || z == z0 + 6;
                    boolean corner = (x == x0 || x == x0 + 6) && (z == z0 || z == z0 + 6);
                    String b = !edge ? "air" : corner ? "spruce_log" : y <= 8 ? (ValdoriaModel.hash(x + y, z, 62) % 5 == 0 ? "mossy_stone_bricks" : "stone_bricks") : "spruce_planks";
                    if (edge && !corner && y % 4 == 3 && (x == x0 + 3 || z == z0 + 3)) b = "glass_pane";
                    set(x, y, z, b);
                }
        set(x0 + 3, 1, z0, "spruce_door[facing=south,half=lower]"); set(x0 + 3, 2, z0, "spruce_door[facing=south,half=upper]");
        fill(x0 - 1, 15, z0 - 1, x0 + 7, 15, z0 + 7, "spruce_planks");
        for (int y = 1; y <= 15; y++) set(x0 + 5, y, z0 + 2, "ladder[facing=west]");
        fence(x0 - 1, z0 - 1, x0 + 7, z0 + 7, "spruce_fence", 16);
        for (int x : new int[] {x0, x0 + 6}) for (int z : new int[] {z0, z0 + 6}) fill(x, 16, z, x, 18, z, "spruce_fence");
        for (int i = 0; i <= 4; i++) fill(x0 - 1 + i, 19 + i, z0 - 1 + i, x0 + 7 - i, 19 + i, z0 + 7 - i, "dark_oak_planks");
        set(x0 + 3, 18, z0 + 3, "lantern[hanging=true]"); set(x0 + 2, 16, z0 + 2, "bell[attachment=floor]");
        set(x0 + 2, 1, z0 + 2, "lantern");
    }

    private static void homes() {
        // x, z, ancho, fondo, plantas, estilo, puerta
        int[][] h = {{-38, 12, 10, 9, 2, 0, 0}, {-26, 30, 9, 11, 1, 1, 3}, {-13, 30, 8, 8, 1, 2, 3}, {9, 32, 11, 9, 2, 3, 2}, {24, 28, 9, 8, 1, 4, 0},
            {-42, -28, 9, 8, 1, 2, 1}, {-24, -20, 10, 9, 2, 1, 1}, {8, -52, 9, 10, 2, 0, 2}, {-16, -52, 10, 8, 1, 4, 3}, {-12, 50, 8, 9, 1, 3, 3}};
        String[] beds = {"red", "yellow", "light_blue", "lime", "orange", "purple", "white", "cyan", "pink", "brown"};
        for (int i = 0; i < h.length; i++) {
            int x = h[i][0], z = h[i][1], w = h[i][2], d = h[i][3], floors = h[i][4];
            house(x, z, w, d, floors, STYLES[h[i][5]], h[i][6]);
            int up = floors == 2 ? 5 : 1;
            bed(x + 1, up, z + 2, beds[i]);
            set(x + 2, up, z + 1, "chest[facing=south]");
            if (i % 2 == 0) bed(x + 3, up, z + 2, beds[i]);
            table(x + w / 2, 1, z + d / 2);
            set(x + w / 2 - 1, 1, z + d / 2, "oak_stairs[facing=west]");
            set(x + 1, 1, z + d - 2, i % 3 == 0 ? "furnace[facing=east]" : i % 3 == 1 ? "crafting_table" : "loom[facing=east]");
            set(x + 2, 1, z + d - 2, "barrel[facing=up]");
            set(x + w - 2, 1, z + d - 2, i % 2 == 0 ? "bookshelf" : "composter");
            set(x + w - 2, 2, z + d - 2, "potted_cornflower");
            if (i % 3 != 2) chimney(x + w - 4, z + 1, floors * 4 + Math.min(w, d) / 2 + 2);
            for (int k = 1; k < w - 1; k += 3) { set(x + k, 1, z - 1, "oak_leaves[persistent=true]"); }
        }
    }

    private static void store(int x0, int z0, int w, int d, int door) {
        house(x0, z0, w, d, 1, STYLES[2], door);
        for (int x = x0 + 1; x < x0 + w - 1; x += 2)
            for (int z = z0 + 1; z < z0 + d - 1; z += 3) {
                set(x, 1, z, ValdoriaModel.hash(x, z, 63) % 3 == 0 ? "composter" : "barrel[facing=up]");
                if (ValdoriaModel.hash(x, z, 64) % 2 == 0) set(x, 2, z, "barrel[facing=up]");
            }
    }

    private static void barn(int x0, int z0, int w, int d) {
        house(x0, z0, w, d, 2, new Style("cobblestone", "mangrove_planks", "stripped_spruce_log", "coarse_dirt", "dark_oak", "dark_oak_planks"), 0);
        for (int x = x0 + 1; x <= x0 + w - 3; x++)
            for (int z = z0 + 1; z <= z0 + d - 2; z++) {
                if (x < x0 + 4) fill(x, 1, z, x, 1 + ValdoriaModel.hash(x, z, 65) % 3, z, "hay_block");
                else if (z > z0 + d - 4) set(x, 5, z, "hay_block");
            }
        fill(x0 + w / 2 - 1, 1, z0, x0 + w / 2 + 1, 3, z0, "air");   // porton abierto
    }

    // ---- huertas y corrales -------------------------------------------------------------------------------

    private static void fence(int x0, int z0, int x1, int z1, String fence) { fence(x0, z0, x1, z1, fence, 1); }

    private static void fence(int x0, int z0, int x1, int z1, String fence, int y) {
        for (int x = x0; x <= x1; x++) { set(x, y, z0, fence); set(x, y, z1, fence); }
        for (int z = z0; z <= z1; z++) { set(x0, y, z, fence); set(x1, y, z, fence); }
    }

    private static void yards() {
        farm(-40, 48, 20, 14);
        farm(14, 60, 18, 10);
        corral(-70, 46, -56, 62);
        corral(50, 46, 54, 62);
    }

    private static void farm(int x0, int z0, int w, int d) {
        fence(x0 - 1, z0 - 1, x0 + w, z0 + d, "oak_fence");
        set(x0 + w / 2, 1, z0 - 1, "oak_fence_gate[facing=north]");
        String[] crops = {"wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]"};
        for (int x = x0; x < x0 + w; x++)
            for (int z = z0; z < z0 + d; z++) {
                fill(x, 1, z, x, 3, z, "air");
                if ((x - x0) % 5 == 2) { set(x, 0, z, "water"); set(x, -1, z, "dirt"); continue; }
                set(x, 0, z, "farmland[moisture=7]");
                set(x, 1, z, crops[(x - x0) / 5 % crops.length]);
            }
    }

    private static void corral(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { fill(x, 1, z, x, 3, z, "air"); set(x, 0, z, ValdoriaModel.hash(x, z, 66) % 3 == 0 ? "coarse_dirt" : "grass_block"); }
        fence(x0, z0, x1, z1, "spruce_fence");
        set((x0 + x1) / 2, 1, z0, "spruce_fence_gate[facing=north]");
        set(x0 + 1, 1, z1 - 1, "hay_block"); set(x0 + 1, 1, z1 - 2, "water_cauldron[level=3]");
    }

    // ---- faroles y puentes --------------------------------------------------------------------------------

    private static void lamps() {
        for (ValdoriaModel.Path p : ValdoriaModel.PATHS) {
            if (p.trail()) continue;
            double carry = 7;
            int[] v = p.pts();
            for (int i = 0; i + 3 < v.length; i += 2) {
                double vx = v[i + 2] - v[i], vz = v[i + 3] - v[i + 1], len = Math.hypot(vx, vz);
                for (; carry < len; carry += 15) {
                    double side = p.width() / 2 + 1.2;
                    int x = (int) Math.round(v[i] + vx * carry / len - vz / len * side), z = (int) Math.round(v[i + 1] + vz * carry / len + vx / len * side);
                    // solo en terreno llano: dentro del pueblo y en la salida hacia la arena
                    if (Math.max(Math.abs(x), Math.abs(z)) > ValdoriaModel.VILLAGE || get(x, 0, z) != null || get(x, 1, z) != null || ValdoriaModel.water(x, z) > 0) continue;
                    set(x, 1, z, "cobblestone_wall"); set(x, 2, z, "spruce_fence"); set(x, 3, z, "spruce_fence"); set(x, 4, z, "lantern");
                }
                carry -= len;
            }
        }
    }

    /** Puente de madera en cada tramo de camino que cruza agua, con barandas en los bordes. */
    private static void bridges() {
        for (int x = -340; x <= 290; x++)
            for (int z = -300; z <= 260; z++) {
                if (ValdoriaModel.water(x, z) == 0) continue;
                for (ValdoriaModel.Path p : ValdoriaModel.PATHS) {
                    double d = ValdoriaModel.distanceTo(p.pts(), x, z), half = Math.max(1.5, p.width() / 2);
                    if (d > half) continue;
                    set(x, 0, z, "spruce_planks");
                    if (d > half - 0.9 && !p.trail()) set(x, 1, z, "spruce_fence");
                }
            }
    }

    // ---- fuera del pueblo ---------------------------------------------------------------------------------

    private static void outskirts() {
        // ruinas: muros caidos, columnas y un altar con simbolo
        int[][] walls = {{-318, -4, -308, -4}, {-318, -4, -318, 12}, {-300, -2, -292, -2}, {-292, 8, -292, 18}, {-312, 20, -300, 20}};
        for (int[] w : walls)
            for (int x = w[0]; x <= w[2]; x++)
                for (int z = w[1]; z <= w[3]; z++) {
                    int height = 1 + ValdoriaModel.hash(x, z, 71) % 5;
                    for (int y = 1; y <= height; y++) {
                        int g = ValdoriaModel.hash(x + y, z, 72) % 4;
                        set(x, y, z, g == 0 ? "mossy_stone_bricks" : g == 1 ? "cracked_stone_bricks" : "stone_bricks");
                    }
                    set(x, height + 1, z, "moss_carpet");
                }
        for (int x : new int[] {-310, -296}) for (int z : new int[] {2, 14}) { fill(x, 1, z, x, 4 + (x + z & 1), z, "mossy_stone_bricks"); set(x, 6, z, "chiseled_stone_bricks"); }
        fill(-305, 0, 6, -301, 0, 10, "mossy_stone_bricks");
        set(-303, 1, 8, "chiseled_stone_bricks"); set(-303, 2, 8, "crying_obsidian");
        // campamento abandonado: tres lonas, fogata apagada y restos
        for (int[] t : new int[][] {{-176, 20}, {-163, 18}, {-170, 34}})
            for (int z = t[1]; z <= t[1] + 4; z++) {
                set(t[0], 1, z, "brown_wool"); set(t[0] + 4, 1, z, "brown_wool");
                set(t[0] + 1, 2, z, "brown_wool"); set(t[0] + 3, 2, z, "brown_wool");
                set(t[0] + 2, 3, z, "brown_wool");
            }
        set(-166, 1, 28, "campfire[lit=false]"); set(-165, 1, 30, "barrel[facing=up]"); set(-168, 1, 26, "chest[facing=south]"); set(-162, 1, 28, "oak_log[axis=z]");
        set(-172, 1, 29, "cobweb");
        // arena reservada: solo cuatro mojones
        for (int x : new int[] {-121, -79}) for (int z : new int[] {-23, 23}) { set(x, 1, z, "mossy_cobblestone"); set(x, 2, z, "mossy_cobblestone_wall"); }
        // mirador: tarima, baranda, banco y farol en la cima
        int hx = ValdoriaModel.HILL_X, hz = ValdoriaModel.HILL_Z, top = ValdoriaModel.HILL_H;
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) {
                fill(hx + x, top - 4, hz + z, hx + x, top, hz + z, "stone_bricks");
                set(hx + x, top + 1, hz + z, "spruce_planks");
                if ((Math.abs(x) == 5 || Math.abs(z) == 5) && x != 0 && z != 0) set(hx + x, top + 2, hz + z, "spruce_fence");
            }
        for (int x = -2; x <= 2; x++) set(hx + x, top + 2, hz - 3, "oak_stairs[facing=north]");
        set(hx + 3, top + 2, hz + 3, "spruce_fence"); set(hx + 3, top + 3, hz + 3, "lantern");
        // cascada: cortina de agua sobre la cara cortada del cerro
        for (int x = 218; x <= 236; x++)
            for (int z = -220; z <= -196; z++) {
                double face = ((z - hz) - (x - hx)) * 0.7071, across = ((x - hx) + (z - hz)) * 0.7071;
                if (face <= ValdoriaModel.FALL_FACE || face > ValdoriaModel.FALL_FACE + 1.5 || Math.abs(across) > 2.2) continue;
                double t = 1 - ValdoriaModel.FALL_FACE / (double) ValdoriaModel.HILL_R;
                fill(x, -1, z, x, (int) Math.round(top * t * t * (3 - 2 * t)), z, "water");
            }
        // senales en los cruces
        for (int[] s : new int[][] {{-69, 6}, {6, -68}, {70, -13}, {13, 68}}) { set(s[0], 1, s[1], "oak_fence"); set(s[0], 2, s[1], "oak_fence"); set(s[0], 3, s[1], "lantern"); }
    }

    /** Las cercas, muros y vidrios se unen con lo que tienen al lado (el juego no lo recalcula al generar). */
    private static void connect() {
        for (var e : WORLD.entrySet()) {
            String s = e.getValue();
            boolean fence = s.endsWith("_fence"), pane = s.equals("glass_pane"), wall = s.endsWith("_wall");
            if (!fence && !pane && !wall) continue;
            long k = e.getKey();
            int x = (int) (k >> 30) - 1024, z = (int) ((k >> 12) & 0x3ffff) - 1024, y = (int) (k & 0xfff) - 256;
            StringBuilder out = new StringBuilder(s).append('[');
            int[][] sides = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
            String[] names = {"north", "south", "west", "east"};
            for (int i = 0; i < 4; i++) {
                String n = get(x + sides[i][0], y, z + sides[i][1]);
                boolean join = n != null && (n.startsWith(s) || (!n.startsWith("air") && !n.startsWith("water") && solid(n)));
                out.append(i > 0 ? "," : "").append(names[i]).append('=').append(wall ? (join ? "low" : "none") : join ? "true" : "false");
            }
            e.setValue(out.append(']').toString());
        }
    }

    private static boolean solid(String n) {
        return n.endsWith("_planks") || n.contains("bricks") && !n.contains("stairs") || n.contains("_log") || n.endsWith("cobblestone") || n.endsWith("terracotta");
    }
}
