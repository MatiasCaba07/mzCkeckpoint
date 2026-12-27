package com.mzcheckpoint.cave;

import com.mzcheckpoint.cave.CaveModel.Item;
import com.mzcheckpoint.cave.CaveModel.Prop;
import com.mzcheckpoint.cave.CaveModel.Room;
import com.mzcheckpoint.cave.CaveModel.Tunnel;
import java.util.ArrayList;
import java.util.List;

/**
 * Ampliacion de la cueva (sin clases de Minecraft): prision, santuario, biblioteca, lago, galeria de puentes, camara secreta y
 * cuartos de apoyo. Solo agrega piezas; la geometria original de CaveModel (y la arena) no cambia. Son ampliaciones propias.
 */
public final class CaveExpansion {
    private CaveExpansion() {}

    public static final Room PRISON = new Room("prision", -2, 80, 17, 11, -22, 6),
        SANCTUARY = new Room("santuario", 118, 118, 15, 13, -30, 13),
        LIBRARY = new Room("biblioteca", 126, 66, 15, 11, -24, 11),
        LAKE = new Room("lago", -8, 162, 26, 22, -44, 22),
        RIFT = new Room("grieta", 8, 118, 11, 23, -43, 30),
        SECRET = new Room("secreta", 134, 155, 9, 8, -34, 7);

    static final Room[] ROOMS = {PRISON, SANCTUARY, LIBRARY, LAKE, RIFT, SECRET,
        new Room("dormitorio1", -28, 62, 6, 5, -18, 4), new Room("deposito2", 26, 64, 5, 4, -22, 4),
        new Room("cocina", 104, 44, 6, 5, -20, 5), new Room("taller", 98, 76, 5, 4, -22, 4), new Room("dormitorio2", 96, 140, 6, 5, -30, 4)};

    static final Tunnel[] TUNNELS = {
        // prision: desde la camara lateral, desde el deposito y hacia sus cuartos
        CaveModel.tunnel(1.9, 4, -4, 31, -10, -20, 50, -16, -19, 66, -20, -18, 80, -22),
        CaveModel.tunnel(2.0, 4, 36, 84, -22, 15, 80, -22),
        CaveModel.tunnel(1.7, 4, -20, 50, -16, -27, 61, -18), CaveModel.tunnel(1.7, 4, 14, 80, -22, 26, 66, -22),
        // galeria de puentes: arriba desde la prision, al medio desde el descenso a la camara, abajo al lago
        CaveModel.tunnel(1.8, 4, -2, 80, -22, -2, 90, -22, -7, 97, -19, 2, 103, -16),
        CaveModel.tunnel(1.9, 4, 58, 88, -25, 38, 101, -26, 14, 119, -28),
        CaveModel.tunnel(2.2, 4, 8, 139, -43, -4, 150, -43),
        // lago -> paso de la arena (sin tocar la arena)
        CaveModel.tunnel(1.9, 4, 12, 162, -43, 34, 158, -43, 56, 150, -43),
        // biblioteca y cuartos del este
        CaveModel.tunnel(2.0, 4, 84, 62, -22, 112, 66, -24), CaveModel.tunnel(1.7, 4, 84, 62, -22, 98, 48, -20, 104, 44, -20),
        CaveModel.tunnel(1.6, 4, 96, 65, -23, 98, 74, -22),
        // santuario: desde la camara, el estudio y la biblioteca
        CaveModel.tunnel(2.2, 5, 74, 115, -30, 104, 118, -30), CaveModel.tunnel(1.9, 4, 80, 92, -22, 100, 104, -27, 110, 114, -30),
        CaveModel.tunnel(2.0, 4, 126, 74, -24, 118, 96, -27, 116, 108, -30), CaveModel.tunnel(1.7, 4, 106, 120, -30, 96, 136, -30),
        // paso oculto, angosto y con recodo, a la camara secreta
        CaveModel.tunnel(1.3, 3, 122, 123, -30, 138, 136, -32, 130, 142, -33, 134, 150, -34)};

    /** Huecos rectos (las celdas): {x0, z0, x1, z1, suelo, altura}. */
    static final int[][] BOXES = {
        {-15, 72, -10, 77, -22, 4}, {-8, 72, -4, 77, -22, 4}, {-2, 71, 2, 77, -22, 4}, {4, 73, 7, 77, -22, 4},
        {-15, 83, -10, 89, -22, 4}, {-8, 83, -5, 88, -22, 4}, {2, 83, 7, 88, -22, 4}};

    /** Pasarela o puente de madera entre dos puntos {x, z, y}; rail = lleva barandas. */
    public record Deck(int x0, int z0, int y0, int x1, int z1, int y1, double half, boolean rail) {}

    static final Deck[] DECKS = {
        new Deck(2, 103, -16, 14, 103, -16, 1.6, true), new Deck(14, 103, -16, 14, 119, -28, 1.4, false),
        new Deck(14, 119, -28, 2, 119, -28, 1.6, true), new Deck(2, 119, -28, 2, 133, -36, 1.4, false),
        new Deck(2, 133, -36, 14, 133, -36, 1.6, true), new Deck(14, 133, -36, 8, 140, -43, 1.3, false),
        // biblioteca: escalera y galeria alta
        new Deck(114, 59, -24, 121, 58, -19, 1.2, false), new Deck(121, 58, -19, 136, 58, -19, 1.6, false)};

    /** Cascadas: {x, z}. Caen sobre el lago. */
    static final int[][] FALLS = {{-22, 166}, {-21, 167}, {-12, 156}, {-9, 175}, {-10, 175}};

    /** Profundidad del agua del lago en la columna (0 = seco). Orillas irregulares, mas hondo al centro. */
    public static int water(int x, int z) {
        double d = Math.hypot((x + 12) / 15.0, (z - 165) / 12.0) / (0.82 + 0.36 * CaveModel.noise(x, z, 6, 900));
        return d >= 1 ? 0 : 1 + (int) Math.round(6 * (1 - d) * (0.6 + 0.6 * CaveModel.noise(x, z, 5, 901)));
    }

    /** Sector construido al que pertenece la columna, para elegir materiales; null = roca natural. */
    public static Room sector(int x, int z) {
        for (Room r : new Room[] {PRISON, SANCTUARY, LIBRARY, SECRET})
            if (Math.hypot((x - r.x()) / r.rx(), (z - r.z()) / r.rz()) < 1.25) return r;
        return null;
    }

    public static final List<Item> ITEMS = items();
    public static final List<int[]> LIGHTS = lights();

    private static void add(List<Item> l, double x, double z, int up, Prop p) { l.add(new Item((int) Math.round(x), (int) Math.round(z), up, p)); }
    private static void add(List<Item> l, int x, int z, int up, Prop p, int dir) { l.add(new Item(x, z, up, p, dir)); }

    private static List<Item> items() {
        List<Item> l = new ArrayList<>();
        prison(l);
        sanctuary(l);
        library(l);
        secret(l);
        support(l);
        // galeria: postes, cadenas colgando y un rincon de descanso abajo
        for (Deck d : DECKS)
            if (d.rail()) { add(l, (d.x0() + d.x1()) / 2, d.z0() + 4, 0, Prop.CADENAS); add(l, (d.x0() + d.x1()) / 2, d.z0() - 4, 0, Prop.CADENAS); }
        add(l, 5, 110, 1, Prop.FAROL); add(l, 10, 126, 1, Prop.FAROL); add(l, 4, 108, 1, Prop.BARRIL); add(l, 11, 109, 1, Prop.PAJA);
        // lago: formaciones de roca en la orilla y velas
        for (int[] p : new int[][] {{11, 152}, {8, 176}, {-24, 150}, {-4, 181}, {-30, 170}, {14, 169}}) {
            add(l, p[0], p[1], 1, Prop.ESTALAGMITA);
            add(l, p[0] + 2, p[1], 1, Prop.VELAS);
        }
        // tuneles nuevos: velas espaciadas
        for (int[] p : new int[][] {{-12, 40}, {-20, 58}, {24, 82}, {46, 95}, {26, 110}, {36, 158}, {48, 153}, {96, 64}, {92, 54}, {88, 115},
                {96, 117}, {92, 98}, {104, 108}, {122, 86}, {118, 100}, {101, 128}})
            add(l, p[0], p[1], 1, Prop.VELAS);
        return List.copyOf(l);
    }

    private static void prison(List<Item> l) {
        // paredes entre celdas y frentes con rejas y una puerta de hierro cada uno
        int[][] north = {{-15, -10, 72, -13}, {-8, -4, 72, -6}, {-2, 2, 71, 0}, {4, 7, 73, 5}};
        int[][] south = {{-15, -10, 89, -12}, {-8, -5, 88, -7}, {2, 7, 88, 4}};
        for (int[][] side : new int[][][] {north, south}) {
            boolean up = side == north;
            for (int[] c : side) {
                int front = up ? 77 : 83;
                for (int x = c[0] - 1; x <= c[1] + 1; x++) {
                    if (x == c[3]) add(l, x, front, 1, Prop.PUERTA, up ? 0 : 2);
                    else add(l, x, front, 1, Prop.REJA);
                }
                for (int z = up ? c[2] : 84; z <= (up ? 76 : c[2]); z++) { add(l, c[0] - 1, z, 1, Prop.MURO); add(l, c[1] + 1, z, 1, Prop.MURO); }
                // cama contra el fondo, mesa o barril segun la celda
                int back = c[2], toward = up ? 0 : 2;
                add(l, c[0], back, 1, Prop.CAMA, toward);
                add(l, c[0], back + (up ? 1 : -1), 1, Prop.CAMA_CABECERA, toward);
                if ((c[0] & 1) == 0) add(l, c[1], back, 1, Prop.BARRIL);
                else add(l, c[1], back, 1, Prop.MESA);
                add(l, c[1], back, 0, Prop.CADENAS);
            }
        }
        // guardia
        add(l, 12, 76, 1, Prop.MESA); add(l, 12, 77, 1, Prop.SILLA); add(l, 13, 76, 1, Prop.VELAS); add(l, 13, 85, 1, Prop.BARRIL);
        add(l, 12, 85, 1, Prop.BARRIL); add(l, 11, 85, 1, Prop.ARCA); add(l, 13, 85, 2, Prop.BARRIL);
        for (int x : new int[] {-13, -3, 6}) add(l, x, 80, 0, Prop.FAROL_COLGANTE);
    }

    private static void sanctuary(List<Item> l) {
        int cx = 118, cz = 118;
        add(l, cx, cz, 1, Prop.ALTAR);
        add(l, cx - 1, cz, 1, Prop.ALTAR); add(l, cx + 1, cz, 1, Prop.ALTAR);
        add(l, cx - 1, cz, 2, Prop.VELAS_ROJAS); add(l, cx + 1, cz, 2, Prop.VELAS_ROJAS); add(l, cx, cz, 2, Prop.ATRIL);
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(new int[] {-45, 10, 90, 140}[k]);
            for (int ox = 0; ox <= 1; ox++)
                for (int oz = 0; oz <= 1; oz++) add(l, cx + ox + 10 * Math.cos(a), cz + oz + 9 * Math.sin(a), 1, Prop.COLUMNA);
        }
        for (int k = 0; k < 8; k++) add(l, cx + 5 * Math.cos(k * Math.PI / 4), cz + 5 * Math.sin(k * Math.PI / 4), 1, Prop.CANDELABRO);
        add(l, cx + 12, cz - 3, 1, Prop.ESTANDARTE); add(l, cx + 12, cz + 3, 1, Prop.ESTANDARTE); add(l, cx + 11, cz, 1, Prop.ALTAR);
        add(l, cx + 11, cz, 2, Prop.VELAS); add(l, cx - 4, cz - 10, 1, Prop.ESTANDARTE); add(l, cx + 4, cz - 10, 1, Prop.ESTANDARTE);
        for (int x = -1; x <= 1; x++) { add(l, cx + x * 3, cz - 8, 1, Prop.ASIENTO); add(l, cx + x * 3, cz + 8, 1, Prop.ASIENTO); }
        // pantalla de roca que esconde el paso secreto
        for (int k = -2; k <= 2; k++) add(l, 123 - k, 124 + k, 1, Prop.CONTRAFUERTE);
    }

    private static void library(List<Item> l) {
        // estantes exentos con pasillos; el pasillo central (x 125-127) y el de entrada (z 66) quedan libres
        for (int z : new int[] {62, 69, 72})
            for (int x = 117; x <= 133; x++)
                if (x < 125 || x > 127) add(l, x, z, 1, Prop.ESTANTE);
        for (int x = 122; x <= 135; x += 1) add(l, x, 57, 6, Prop.ESTANTE);
        // documentos: mesas de lectura con velas y atriles
        for (int x : new int[] {118, 122, 130}) { add(l, x, 66 - 1, 1, Prop.MESA); add(l, x + 1, 65, 1, Prop.MESA); add(l, x, 65, 2, Prop.VELAS); add(l, x, 64, 1, Prop.SILLA); }
        add(l, 119, 68, 1, Prop.ATRIL); add(l, 132, 67, 1, Prop.ATRIL); add(l, 123, 75, 1, Prop.MESA_TRABAJO);
        // archivo al este
        for (int z = 62; z <= 71; z++) add(l, 138, z, 1, z % 3 == 0 ? Prop.ARCA : Prop.ESTANTE_CERRADO);
        add(l, 136, 66, 1, Prop.ATRIL); add(l, 135, 73, 1, Prop.BARRIL); add(l, 134, 73, 1, Prop.ARCA);
        for (int x : new int[] {117, 126, 135}) { add(l, x, 66, 0, Prop.FAROL_COLGANTE); add(l, x, 75, 1, Prop.VELAS); }
    }

    private static void secret(List<Item> l) {
        for (int x = 130; x <= 138; x++) add(l, x, 161, 1, Prop.ESTANTE);
        for (int z = 152; z <= 158; z++) add(l, 141, z, 1, Prop.ESTANTE_CERRADO);
        add(l, 133, 156, 1, Prop.MESA); add(l, 134, 156, 1, Prop.MESA); add(l, 135, 156, 1, Prop.MESA); add(l, 134, 156, 2, Prop.VELAS);
        add(l, 134, 155, 1, Prop.SILLA); add(l, 128, 154, 1, Prop.ALTAR); add(l, 128, 154, 2, Prop.VELAS_ROJAS);
        add(l, 129, 159, 1, Prop.ATRIL); add(l, 139, 151, 1, Prop.ARCA); add(l, 131, 151, 1, Prop.ESTANDARTE); add(l, 138, 159, 0, Prop.FAROL_COLGANTE);
    }

    private static void support(List<Item> l) {
        // dormitorios
        for (int[] d : new int[][] {{-31, 61}, {-29, 59}, {-25, 60}, {-31, 64}, {93, 139}, {96, 142}, {99, 139}}) {
            add(l, d[0], d[1], 1, Prop.CAMA, 0);
            add(l, d[0], d[1] + 1, 1, Prop.CAMA_CABECERA, 0);
        }
        add(l, -27, 65, 1, Prop.ARCA); add(l, -26, 64, 1, Prop.VELAS); add(l, 94, 137, 1, Prop.BARRIL); add(l, 98, 143, 1, Prop.VELAS);
        // deposito
        for (int[] d : new int[][] {{24, 62}, {25, 62}, {24, 63}, {28, 65}}) add(l, d[0], d[1], 1, Prop.BARRIL);
        add(l, 24, 62, 2, Prop.BARRIL); add(l, 28, 63, 1, Prop.CAJON); add(l, 28, 62, 1, Prop.CAJON); add(l, 27, 66, 1, Prop.TELARANA);
        // cocina
        add(l, 105, 42, 1, Prop.HOGAR); add(l, 107, 44, 1, Prop.CALDERO); add(l, 102, 42, 1, Prop.MESA); add(l, 101, 43, 1, Prop.MESA);
        add(l, 106, 47, 1, Prop.BARRIL); add(l, 105, 47, 1, Prop.PAJA); add(l, 102, 46, 1, Prop.VELAS);
        // taller
        add(l, 99, 77, 1, Prop.MESA_TRABAJO); add(l, 100, 76, 1, Prop.CAJON); add(l, 96, 77, 1, Prop.ALQUIMIA); add(l, 100, 75, 1, Prop.VELAS);
    }

    private static List<int[]> lights() {
        List<int[]> l = new ArrayList<>();
        for (int x = -26; x <= 10; x += 9)
            for (int z = 148; z <= 176; z += 9) l.add(new int[] {x, z, 7, 9});
        for (int z = 104; z <= 134; z += 10) { l.add(new int[] {8, z, 8, 9}); l.add(new int[] {8, z, 18, 9}); }
        for (int x = 112; x <= 124; x += 12)
            for (int z = 112; z <= 124; z += 12) l.add(new int[] {x, z, 7, 7});
        l.add(new int[] {120, 66, 5, 8}); l.add(new int[] {132, 66, 5, 8});
        return List.copyOf(l);
    }
}
