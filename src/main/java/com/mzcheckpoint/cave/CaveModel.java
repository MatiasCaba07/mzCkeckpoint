package com.mzcheckpoint.cave;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometria de la cueva de Petelgeuse (sin clases de Minecraft). Coordenadas locales: x, z desde la boca (la cueva avanza hacia +z);
 * y relativa al suelo de la entrada (0). El "suelo" es el bloque que se pisa; el aire empieza uno mas arriba.
 * Sectores: A entrada, B tuneles, C sector del Culto, D camara de Petelgeuse, E arena.
 * La disposicion de las zonas que el anime no muestra (B, C, E) es una ampliacion propia.
 */
public final class CaveModel {
    private CaveModel() {}

    /** Caja local que contiene todo, con la roca que envuelve. */
    public static final int MIN_X = -16, MAX_X = 108, MIN_Z = -16, MAX_Z = 236;
    /** Lo mismo con la ampliacion (CaveExpansion). */
    public static final int WIDE_MIN_X = -40, WIDE_MAX_X = 148;
    /** Grosor de roca alrededor del hueco: tapa cuevas, agua y lava naturales. */
    public static final int SHELL = 3;

    public record Room(String name, double x, double z, double rx, double rz, int floor, int height) {}
    record Node(double x, double z, double y) {}
    record Tunnel(double radius, int height, Node[] path) {}

    public static final Room MEETING = new Room("reunion", 60, 70, 11, 9, -22, 8),
        REST = new Room("descanso", 84, 62, 7, 6, -22, 5), STORE = new Room("deposito", 36, 84, 7, 6, -22, 5),
        STUDY = new Room("estudio", 80, 92, 7, 6, -22, 5), CHAMBER = new Room("camara", 60, 115, 16, 13, -30, 11),
        ARENA = new Room("arena", 66, 196, 33, 33, -52, 28);
    private static final Room[] ROOMS = {MEETING, REST, STORE, STUDY, CHAMBER, ARENA,
        new Room("lateral1", -4, 31, 6, 5, -10, 5), new Room("lateral2", 45, 30, 5, 6, -14, 5)};

    private static final Tunnel[] TUNNELS = {
        tunnel(2.6, 4, 0, -10, 0, 0, 3, 0, 14, 11, -6, 8, 25, -10, 24, 33, -14, 22, 45, -18, 44, 53, -21, 56, 68, -22),
        tunnel(1.8, 4, 8, 25, -10, -4, 31, -10), tunnel(1.8, 4, 24, 33, -14, 45, 30, -14),
        tunnel(2.0, 4, 60, 70, -22, 84, 62, -22), tunnel(2.0, 4, 60, 70, -22, 36, 84, -22), tunnel(2.0, 4, 60, 70, -22, 80, 92, -22),
        tunnel(2.8, 5, 60, 70, -22, 58, 88, -25, 60, 106, -30),
        tunnel(3.0, 6, 60, 118, -30, 70, 138, -36, 56, 150, -43, 66, 164, -52, 66, 172, -52)};

    static Tunnel tunnel(double radius, int height, double... v) {
        Node[] n = new Node[v.length / 3];
        for (int i = 0; i < n.length; i++) n[i] = new Node(v[i * 3], v[i * 3 + 1], v[i * 3 + 2]);
        return new Tunnel(radius, height, n);
    }

    /** Columnas de la arena: {x, z, radio} respecto de su centro; el centro queda despejado. */
    private static final double[][] PILLARS = {{-18, -15, 3.4}, {21, -7, 4}, {-12, 20, 2.8}, {16, 18, 2.4}, {-24, 4, 2}, {8, -23, 2.2}};
    /** Repisas elevadas escalonadas: {x, z, radio}. */
    private static final double[][] LEDGES = {{21, -20, 9}, {-22, 19, 9}};

    /** Hueco de una columna: aire de y0 a y1 (inclusive), ambos relativos. */
    public record Gap(int y0, int y1) {}

    public static int hash(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    /** Ruido suave 0..1 en una rejilla de paso "cell". */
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

    /** Huecos de la columna, unidos. inflate = 0 es el aire; inflate = SHELL, la envoltura de roca. */
    public static List<Gap> gaps(int x, int z, int inflate, boolean wide) {
        List<Gap> out = new ArrayList<>(3);
        for (int i = 0; i < ROOMS.length; i++) room(ROOMS[i], i, x, z, inflate, out);
        for (int i = 0; i < TUNNELS.length; i++) tunnel(TUNNELS[i], i, x, z, inflate, out);
        if (wide) {
            for (int i = 0; i < CaveExpansion.ROOMS.length; i++) room(CaveExpansion.ROOMS[i], 20 + i, x, z, inflate, out);
            for (int i = 0; i < CaveExpansion.TUNNELS.length; i++) tunnel(CaveExpansion.TUNNELS[i], 20 + i, x, z, inflate, out);
            for (int[] b : CaveExpansion.BOXES)
                if (x >= b[0] - inflate && x <= b[2] + inflate && z >= b[1] - inflate && z <= b[3] + inflate)
                    out.add(new Gap(b[4] + 1 - inflate, b[4] + b[5] + inflate));
        }
        if (out.size() < 2) return out;
        out.sort((a, b) -> Integer.compare(a.y0, b.y0));
        List<Gap> merged = new ArrayList<>(out.size());
        Gap last = out.get(0);
        for (int i = 1; i < out.size(); i++) {
            Gap g = out.get(i);
            if (g.y0 <= last.y1 + 1) last = new Gap(last.y0, Math.max(last.y1, g.y1));
            else {
                merged.add(last);
                last = g;
            }
        }
        merged.add(last);
        return merged;
    }

    private static void room(Room r, int id, int x, int z, int inflate, List<Gap> out) {
        double dx = x - r.x, dz = z - r.z;
        if (Math.abs(dx) > r.rx * 1.3 + inflate || Math.abs(dz) > r.rz * 1.3 + inflate) return;
        double wobble = 0.86 + 0.28 * noise(x, z, r == ARENA ? 9 : 5, 100 + id);   // paredes irregulares
        double d = Math.hypot(dx / (r.rx + inflate), dz / (r.rz + inflate)) / wobble;
        if (d >= 1) return;
        int height = Math.max(3, (int) Math.round(r.height * Math.sqrt(1 - d * d * d)));
        height += (int) Math.round(noise(x, z, 4, 200 + id) * 3) - 1;
        boolean rift = r == CaveExpansion.RIFT, lake = r == CaveExpansion.LAKE;
        if (rift) height = d > 0.9 ? r.height - 6 : r.height;   // grieta de paredes altas
        int floor = r.floor + (!lake && d > 0.82 && inflate == 0 && noise(x, z, 3, 300 + id) > 0.62 ? 1 : 0);
        if (r == CaveExpansion.SANCTUARY && inflate == 0) {   // estrado de tres escalones bajo el altar
            double a = Math.hypot(x - r.x, z - r.z);
            if (a < 7) floor = r.floor + (a < 2.5 ? 3 : a < 4.5 ? 2 : 1);
        }
        if (r == ARENA && inflate == 0) {
            double cx = x - r.x, cz = z - r.z;
            for (double[] l : LEDGES) {
                double edge = l[2] - Math.hypot(cx - l[0], cz - l[1]);
                if (edge > 0) floor = r.floor + Math.min(4, (int) Math.ceil(edge));   // escalones de 1
            }
            if (Math.hypot(cx, cz) > 13 && hash(x, z, 41) % 19 == 0) height -= 1 + hash(x, z, 42) % 5;   // estalactitas
        }
        int top = Math.max(floor + 3, r.floor + Math.max(3, height));
        if (r == ARENA && inflate == 0 && pillar(x, z, top)) return;
        out.add(new Gap(floor + 1 - inflate, top + inflate));
    }

    /** Si la columna de la arena esta dentro de una formacion de roca (mas ancha abajo y arriba). */
    private static boolean pillar(int x, int z, int top) {
        for (double[] p : PILLARS) {
            double d = Math.hypot(x - ARENA.x - p[0], z - ARENA.z - p[1]);
            if (d < p[2] * (0.75 + 0.6 * noise(x, z, 3, 55))) return true;
        }
        return false;
    }

    private static void tunnel(Tunnel t, int id, int x, int z, int inflate, List<Gap> out) {
        double best = Double.MAX_VALUE, y = 0;
        for (int i = 0; i + 1 < t.path.length; i++) {
            Node a = t.path[i], b = t.path[i + 1];
            double vx = b.x - a.x, vz = b.z - a.z, len = vx * vx + vz * vz;
            double s = len == 0 ? 0 : Math.max(0, Math.min(1, ((x - a.x) * vx + (z - a.z) * vz) / len));
            double d = Math.hypot(x - a.x - vx * s, z - a.z - vz * s);
            if (d < best) {
                best = d;
                y = a.y + (b.y - a.y) * s;
            }
        }
        double radius = t.radius * (0.8 + 0.5 * noise(x, z, 5, 400 + id));
        if (best >= radius + inflate) return;
        int floor = (int) Math.round(y);
        int height = t.height + (int) Math.round(noise(x, z, 6, 500 + id) * 3) - (best > radius * 0.7 ? 1 : 0);
        out.add(new Gap(floor + 1 - inflate, floor + Math.max(3, height) + inflate));
    }

    // ---- decoracion ---------------------------------------------------------------------------------------

    public enum Prop { VELAS, VELAS_ROJAS, BARRIL, COFRE, CAJON, ATRIL, MESA_TRABAJO, CALDERO, ALQUIMIA, LIBRERO, ALFOMBRA_ROJA, CAMASTRO,
        PAJA, ESTANDARTE, FAROL_COLGANTE, CADENA, HUESO, TELARANA, ASIENTO, CONTRAFUERTE,
        MURO, REJA, PUERTA, CAMA, CAMA_CABECERA, MESA, SILLA, ARCA, ESTANTE, ESTANTE_CERRADO, COLUMNA, ALTAR, CANDELABRO, HOGAR, FAROL,
        ESTALAGMITA, CADENAS }

    /** Cosa puesta en una columna, "up" bloques sobre el suelo (1 = apoyada). */
    public record Item(int x, int z, int up, Prop prop, int dir) {
        public Item(int x, int z, int up, Prop prop) { this(x, z, up, prop, 0); }
    }

    public static final List<Item> ITEMS = build();
    /** Luz indirecta invisible de la arena y la camara: {x, z, altura sobre el suelo, nivel}. */
    public static final List<int[]> LIGHTS = lights();

    private static List<Item> build() {
        List<Item> l = new ArrayList<>();
        // tuneles: una vela cada tanto pegada a la pared
        for (Tunnel t : TUNNELS) {
            double carry = 4;
            for (int i = 0; i + 1 < t.path.length; i++) {
                Node a = t.path[i], b = t.path[i + 1];
                double vx = b.x - a.x, vz = b.z - a.z, len = Math.hypot(vx, vz);
                for (; carry < len; carry += 13) {
                    double px = a.x + vx * carry / len - vz / len * (t.radius - 1), pz = a.z + vz * carry / len + vx / len * (t.radius - 1);
                    if (pz > 4) add(l, px, pz, 1, Prop.VELAS);
                }
                carry -= len;
            }
        }
        // C reunion: ronda de asientos, mesa con atril y estandartes
        for (int k = 0; k < 8; k++) add(l, 60 + 5 * Math.cos(k * Math.PI / 4 + 0.4), 70 + 4 * Math.sin(k * Math.PI / 4 + 0.4), 1, Prop.ASIENTO);
        add(l, 63, 73, 1, Prop.ATRIL); add(l, 62, 73, 1, Prop.VELAS_ROJAS); add(l, 64, 73, 1, Prop.VELAS_ROJAS);
        add(l, 52, 66, 1, Prop.ESTANDARTE); add(l, 68, 65, 1, Prop.ESTANDARTE); add(l, 54, 75, 1, Prop.VELAS); add(l, 67, 68, 1, Prop.VELAS);
        add(l, 55, 64, 0, Prop.FAROL_COLGANTE);
        // descanso
        for (int k = 0; k < 4; k++) { add(l, 82 + k * 2, 59, 1, Prop.CAMASTRO); add(l, 82 + k * 2, 60, 1, Prop.CAMASTRO); }
        add(l, 81, 66, 1, Prop.PAJA); add(l, 88, 63, 1, Prop.VELAS); add(l, 86, 66, 1, Prop.BARRIL);
        // deposito
        for (int[] b : new int[][] {{32, 81}, {33, 81}, {32, 82}, {32, 86}, {34, 88}, {35, 88}}) add(l, b[0], b[1], 1, Prop.BARRIL);
        add(l, 32, 81, 2, Prop.BARRIL); add(l, 39, 87, 1, Prop.CAJON); add(l, 40, 87, 1, Prop.CAJON); add(l, 40, 87, 2, Prop.CAJON);
        add(l, 37, 88, 1, Prop.COFRE); add(l, 31, 84, 1, Prop.COFRE); add(l, 39, 80, 1, Prop.TELARANA); add(l, 36, 85, 1, Prop.VELAS);
        // estudio y preparacion
        add(l, 84, 89, 1, Prop.LIBRERO); add(l, 84, 89, 2, Prop.LIBRERO); add(l, 84, 90, 1, Prop.LIBRERO); add(l, 84, 91, 1, Prop.LIBRERO);
        add(l, 83, 94, 1, Prop.MESA_TRABAJO); add(l, 82, 95, 1, Prop.CALDERO); add(l, 78, 96, 1, Prop.ALQUIMIA); add(l, 80, 89, 1, Prop.ATRIL);
        add(l, 79, 89, 1, Prop.VELAS); add(l, 76, 94, 1, Prop.COFRE); add(l, 81, 92, 1, Prop.ALFOMBRA_ROJA); add(l, 80, 92, 1, Prop.ALFOMBRA_ROJA);
        // D camara: contrafuerte de roca, cadenas y asiento del cautivo; velas alrededor; centro despejado
        for (int z = 111; z <= 119; z++) { add(l, 47, z, 1, Prop.CONTRAFUERTE); if (z % 3 != 0) add(l, 46, z, 1, Prop.CONTRAFUERTE); }
        for (int up = 1; up <= 5; up++) { add(l, 48, 113, up, Prop.CADENA); add(l, 48, 117, up, Prop.CADENA); }
        add(l, 48, 115, 1, Prop.ASIENTO);
        for (int[] v : new int[][] {{49, 111}, {50, 110}, {49, 119}, {51, 121}, {70, 106}, {72, 108}, {72, 122}, {69, 124}, {56, 125}})
            add(l, v[0], v[1], 1, (v[0] + v[1]) % 3 == 0 ? Prop.VELAS_ROJAS : Prop.VELAS);
        add(l, 71, 115, 1, Prop.ATRIL); add(l, 71, 111, 1, Prop.ESTANDARTE); add(l, 71, 119, 1, Prop.ESTANDARTE);
        add(l, 52, 106, 1, Prop.HUESO); add(l, 66, 125, 1, Prop.TELARANA); add(l, 54, 108, 0, Prop.FAROL_COLGANTE); add(l, 66, 122, 0, Prop.FAROL_COLGANTE);
        // E arena: velas al pie de las paredes y las columnas, faroles de alma colgando lejos del centro
        for (int k = 0; k < 20; k++) add(l, ARENA.x + 27 * Math.cos(k * Math.PI / 10), ARENA.z + 27 * Math.sin(k * Math.PI / 10), 1, k % 4 == 0 ? Prop.VELAS_ROJAS : Prop.VELAS);
        for (double[] p : PILLARS) add(l, ARENA.x + p[0] + p[2] + 2, ARENA.z + p[1], 1, Prop.VELAS);
        for (int k = 0; k < 8; k++) add(l, ARENA.x + 20 * Math.cos(k * Math.PI / 4 + 0.2), ARENA.z + 20 * Math.sin(k * Math.PI / 4 + 0.2), 0, Prop.FAROL_COLGANTE);
        return List.copyOf(l);
    }

    private static void add(List<Item> l, double x, double z, int up, Prop p) { l.add(new Item((int) Math.round(x), (int) Math.round(z), up, p)); }

    private static List<int[]> lights() {
        List<int[]> l = new ArrayList<>();
        for (int x = -27; x <= 27; x += 9)
            for (int z = -27; z <= 27; z += 9)
                if (Math.hypot(x, z) <= 30) l.add(new int[] {(int) ARENA.x + x, (int) ARENA.z + z, 7, 11});
        for (int x = -8; x <= 8; x += 8)
            for (int z = -6; z <= 6; z += 12) l.add(new int[] {(int) CHAMBER.x + x, (int) CHAMBER.z + z, 5, 7});
        return List.copyOf(l);
    }

    /** Suelo (relativo) de la columna: el del hueco mas bajo; Integer.MIN_VALUE si no hay hueco. */
    public static int floor(int x, int z, boolean wide) {
        List<Gap> g = gaps(x, z, 0, wide);
        return g.isEmpty() ? Integer.MIN_VALUE : g.get(0).y0 - 1;
    }

    /** Roca que se amontona sobre el terreno alrededor de la boca: altura sobre la entrada, o 0 fuera. */
    public static int outcrop(int x, int z) {
        double d = Math.hypot(x / (9.0 + 3 * noise(x, z, 4, 7)), (z - 2) / (7.0 + 3 * noise(x, z, 4, 8)));
        return d >= 1 ? 0 : 2 + (int) Math.round(7 * Math.sqrt(1 - d * d) + 2 * noise(x, z, 3, 9));
    }
}
