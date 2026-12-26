package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Parcel;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lo que se levanta en la franja sobre el terreno de PriestellaTerrain (sin clases de Minecraft), como tramos verticales por columna.
 * Aspecto tomado de las capturas del anime aportadas por el usuario: tejados de teja a cuatro aguas, fachadas de colores, isla jardin central,
 * puentes y muralla blancos. Las medidas son criterio propio.
 */
public final class PriestellaBuild {
    private PriestellaBuild() {}

    public enum Material {
        MURO_BLANCO, MURO_CREMA, MURO_AMARILLO, MURO_ROSA, MURO_OCRE, MURO_CALIZA,
        TEJA_NARANJA, TEJA_ROJA, TEJA_GRANATE, TEJA_VIOLETA, TEJA_VERDE, REMATE, VENTANA, POSTIGO, PUERTA, CHIMENEA,
        MURALLA, BANDA, AGUJA, CRISTAL, PUENTE, BARANDA, MUELLE, COMPUERTA,
        CESPED, CAMINO, AGUA, TRONCO, HOJAS, SETO, POSTE_ROJO, POSTE, FAROL, TIERRA;

        public boolean wall() { return ordinal() <= MURO_CALIZA.ordinal(); }
        public boolean roof() { return ordinal() >= TEJA_NARANJA.ordinal() && ordinal() <= TEJA_VERDE.ordinal(); }
    }

    /** Hacia donde sube un peldano de tejado; NINGUNO es bloque entero. */
    public enum Facing { NINGUNO, NORTE, SUR, ESTE, OESTE }

    /** Bloques de y0 a y1, ambos incluidos. */
    public record Span(int y0, int y1, Material material, Facing facing) {
        Span(int y0, int y1, Material material) { this(y0, y1, material, Facing.NINGUNO); }
    }

    public static final int FLOOR_HEIGHT = 4;
    public static final int GATE_TOP = 73, WALL_TOP = PriestellaPlan.WALL_TOP, CASETA_TOP = 96, BASTION_TOP = 100, TOWER_TOP = 120;
    public static final int DECK = 65, DOCK = 63;
    public static final int CANAL_BRIDGE_X = 32;

    private static final Map<Long, List<Parcel>> ROWS = index();

    private static Map<Long, List<Parcel>> index() {
        Map<Long, List<Parcel>> rows = new HashMap<>();
        for (Parcel p : PriestellaPlan.parcels())
            if (fits(p)) rows.computeIfAbsent(key(p.zone(), p.row()), k -> new ArrayList<>()).add(p);
        return rows;
    }

    /** Huella rectangular de un edificio singular, bordes incluidos. */
    public record Lot(int x0, int x1, int z0, int z1) {
        public boolean has(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
    }

    /** Palacio con arcadas en el centro y castillo de torres redondas en el segundo anillo (posiciones propias). */
    public static final Lot PALACE = new Lot(-58, -18, 104, 128), CASTLE = new Lot(18, 56, 356, 390);
    /** Explanada delante del palacio para que se vea la arcada. */
    static final Lot PALACE_SQUARE = new Lot(-58, -18, 129, 146);

    /** Islas boscosas del lago: x, z, radio. */
    static final int[][] ISLANDS = {{-40, 880, 15}, {36, 925, 19}, {-32, 962, 13}};

    private static final Set<Parcel> CLEARED = cleared();

    private static Set<Parcel> cleared() {
        Set<Parcel> out = new HashSet<>();
        for (Lot lot : new Lot[] {PALACE, PALACE_SQUARE, CASTLE})
            for (int x = lot.x0 - 2; x <= lot.x1 + 2; x++)
                for (int z = lot.z0 - 2; z <= lot.z1 + 2; z++) {
                    Parcel p = parcelAt(x, z);
                    if (p != null) out.add(p);
                }
        return out;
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

    public static Parcel parcelAt(int x, int z) {
        Zone zone = PriestellaPlan.zoneAt(x, z);
        if (!zone.ring() && zone != Zone.CENTRO) return null;
        double r = PriestellaPlan.radius(x, z);
        for (int row = 0; row < PriestellaPlan.rows(zone); row++)
            for (Parcel p : ROWS.getOrDefault(key(zone, row), List.of()))
                if (r >= p.r0() && r < p.r1() && p.contains(x, z)) return p;
        return null;
    }

    public static int floors(Parcel p) {
        int min = switch (p.zone()) { case CENTRO -> 4; case ANILLO_1, ANILLO_2 -> 3; default -> 2; };
        int max = switch (p.zone()) { case CENTRO -> 5; case ANILLO_4 -> 3; default -> 4; };
        return min + pick(p, 1000, max - min + 1);
    }

    private static int pick(Parcel p, int salt, int n) {
        return Math.floorMod(PriestellaPlan.hash(p.zone().ordinal(), p.district(), p.row(), p.index() + salt), n);
    }

    public static int radialBridge(Zone zone) {
        if (zone == Zone.CENTRO) return 136;
        int rows = PriestellaPlan.rows(zone);
        double depth = (zone.r1 - zone.r0 - 2.0 * PriestellaPlan.QUAY - (rows - 1) * PriestellaPlan.STREET) / rows;
        int before = rows / 2;
        return (int) Math.round(zone.r0 + PriestellaPlan.QUAY + before * depth + (before - 0.5) * PriestellaPlan.STREET);
    }

    public static List<Span> column(int x, int z) {
        if (PriestellaTerrain.distance(x, z) != 0) return List.of();
        List<Span> out = new ArrayList<>(4);
        Zone zone = PriestellaPlan.zoneAt(x, z);
        // compuerta baja cerrada al generar; la alta queda abierta y la camara llena
        if (x >= PriestellaLocks.X0 && x <= PriestellaLocks.X1)
            for (PriestellaLocks.Lock l : PriestellaLocks.LOCKS)
                if (z == l.r0()) return List.of(new Span(l.bed() + 1, l.high() + 1, Material.COMPUERTA));
        double r = PriestellaPlan.radius(x, z);
        if (r >= Zone.ANILLO_4.r1 - 4 && r < Zone.MURALLA.r1 + 4 && fortification(x, z, r, out)) return out;
        switch (zone) {
            case CENTRO -> {
                if (r < PriestellaPlan.GARDEN) garden(x, z, r, out);
                else if (r < PriestellaPlan.MOAT) canalBridge(x, z, r, PriestellaPlan.GARDEN, PriestellaPlan.MOAT, zone.floor, 0, 2, out);
                else land(x, z, zone, r, out);
            }
            case ANILLO_1, ANILLO_2, ANILLO_3, ANILLO_4 -> land(x, z, zone, r, out);
            // sube 4 bloques, del suelo interior al exterior
            case CANAL_1, CANAL_2, CANAL_3, CANAL_4 -> canalBridge(x, z, r, zone.r0, zone.r1, zone.water + 3, 4, 0, out);
            case MUELLES, LAGO -> lake(x, z, out);
            default -> {}
        }
        return out;
    }

    private static void canalBridge(int x, int z, double r, int r0, int r1, int start, int rise, int arch, List<Span> out) {
        int off = Math.abs(Math.abs(x) - CANAL_BRIDGE_X);
        if (off > 2) return;
        double t = (r - r0) / (r1 - r0);
        int y = start + (int) Math.round(rise * t + arch * Math.sin(Math.PI * t));
        out.add(new Span(y, y, Material.PUENTE));
        if (off == 2) out.add(new Span(y + 1, y + 1, Material.BARANDA));
    }

    /** Suelo firme de un anillo o del centro: via radial (puente), calle junto a ella y parcelas. */
    private static void land(int x, int z, Zone zone, double r, List<Span> out) {
        double axis = PriestellaPlan.axisDistance(x, z);
        int bridge = radialBridge(zone), off = Math.abs(z - bridge), floor = zone.floor;
        if (axis < PriestellaPlan.RADIAL_HALF) {
            if (off <= 2) {
                out.add(new Span(floor + 1, floor + 1, Material.PUENTE));
                if (axis >= 9) out.add(new Span(floor, floor, Material.PUENTE));   // arranque del arco
                if (off == 2) out.add(new Span(floor + 2, floor + 2, Material.BARANDA));
            } else if (zone.ring() && axis < 1 && x >= 0 && z % 16 == 8 && off > 4) {   // farolas del paseo central
                out.add(new Span(zone.water + 2, zone.water + 4, Material.POSTE));
                out.add(new Span(zone.water + 5, zone.water + 5, Material.FAROL));
            }
            return;
        }
        if (axis < 16) {   // muelle junto a la via: postes rojos, seto y arboles
            int along = Math.floorMod(Math.max(Math.abs(x), z), 16);
            if (off <= 3) return;
            if (axis < 12 && along % 6 == 0) out.add(new Span(floor + 1, floor + 2, Material.POSTE_ROJO));
            else if (axis >= 12 && axis < 13 && along >= 3 && along < 9) out.add(new Span(floor + 1, floor + 1, Material.SETO));
            tree(Math.abs(Math.abs(x + 0.5) - 14), along - 12, floor, out);
            return;
        }
        double inner = zone == Zone.CENTRO ? PriestellaPlan.MOAT : zone.r0;
        double edge = Math.min(r - inner, zone == Zone.CENTRO ? 100 : zone.r1 - r);
        if (edge < 1 && Math.abs(Math.abs(x) - CANAL_BRIDGE_X) > 3 && Math.floorMod(x, 6) == 0)
            out.add(new Span(floor + 1, floor + 2, Material.POSTE_ROJO));
        if (PALACE.has(x, z)) { palace(x, z, floor, out); return; }
        if (PALACE_SQUARE.has(x, z)) { out.add(new Span(floor, floor, Material.CAMINO)); return; }
        if (CASTLE.has(x, z)) { castle(x, z, floor, out); return; }
        Parcel p = parcelAt(x, z);
        if (p == null || CLEARED.contains(p)) return;
        // las parcelas reservadas llevan casas provisionales; una de cada cuatro queda como plazoleta
        if (p.reserved() && pick(p, 5, 4) == 0) square(x, z, p, floor, out);
        else house(x, z, p, floor, r, out);
    }

    /** Plazoleta: cesped con un arbol en medio. */
    private static void square(int x, int z, Parcel p, int floor, List<Span> out) {
        out.add(new Span(floor, floor, Material.CESPED));
        double r = (p.r0() + p.r1()) / 2, a = (p.a0() + p.a1()) / 2;
        tree(x - (int) Math.floor(r * Math.cos(a)), z - (int) Math.floor(r * Math.sin(a)), floor, out);
    }

    /** Copa redonda; dx, dz: distancia al tronco. */
    private static void tree(double dx, double dz, int ground, List<Span> out) {
        double d = Math.hypot(dx, dz);
        if (d < 0.6) {
            out.add(new Span(ground + 1, ground + 3, Material.TRONCO));
            out.add(new Span(ground + 4, ground + 6, Material.HOJAS));
        } else if (d <= 1.5) out.add(new Span(ground + 3, ground + 6, Material.HOJAS));
        else if (d <= 2.3) out.add(new Span(ground + 4, ground + 5, Material.HOJAS));
    }

    private static void house(int x, int z, Parcel p, int floor, double r, List<Span> out) {
        double a = Math.atan2(z + 0.5, x + 0.5);
        double front = r - p.r0(), back = p.r1() - r, left = (a - p.a0()) * r, right = (p.a1() - a) * r;
        double dr = Math.min(front, back), da = Math.min(left, right), d = Math.min(dr, da);
        boolean facesStreet = dr <= da;
        int floors = floors(p), eaves = floor + floors * FLOOR_HEIGHT;
        Material wall = Material.values()[Material.MURO_BLANCO.ordinal() + pick(p, 1, 6)];
        Material roof = new Material[] {Material.TEJA_NARANJA, Material.TEJA_NARANJA, Material.TEJA_NARANJA,
            Material.TEJA_ROJA, Material.TEJA_ROJA, Material.TEJA_GRANATE, Material.TEJA_VIOLETA}[pick(p, 2, 7)];

        // muro, con ventanas y puerta solo en la cara exterior
        int y = floor + 1;
        if (d < 1) {
            double t = facesStreet ? left : front, width = facesStreet ? left + right : front + back;
            boolean door = facesStreet && front < back && Math.abs(t - width / 2) < 1;
            boolean window = t > 1.2 && t < width - 1.2 && (int) t % 2 == 1;
            Material glass = pick(p, 3, 3) == 0 ? Material.POSTIGO : Material.VENTANA;
            for (int f = 0; f < floors; f++) {
                int base = floor + 1 + f * FLOOR_HEIGHT;
                Material opening = f == 0 && door ? Material.PUERTA : f > 0 && window || f == 0 && window && !door ? glass : null;
                if (opening == null) continue;
                int from = opening == Material.PUERTA ? base : base + 1;
                if (from > y) out.add(new Span(y, from - 1, wall));
                out.add(new Span(from, base + (opening == Material.PUERTA ? 1 : 2), opening));
                y = base + (opening == Material.PUERTA ? 2 : 3);
            }
        }
        if (y < eaves) out.add(new Span(y, eaves - 1, wall));
        out.add(new Span(eaves, eaves, d < 1 ? Material.REMATE : wall));   // cornisa blanca

        // tejado a cuatro aguas: sube un bloque por cada bloque hacia dentro
        int h = (int) Math.min(4, d);
        if (h > 0) out.add(new Span(eaves + 1, eaves + h, roof));
        int top = eaves + h + 1;
        if (h > 0 && Math.abs(dr - da) < 0.5) out.add(new Span(top, top, Material.REMATE));   // limatesas
        else if (d < 4) {
            double ux, uz;   // direccion en que sube
            if (facesStreet) {
                double s = front < back ? 1 : -1;
                ux = s * Math.cos(a); uz = s * Math.sin(a);
            } else {
                double s = left < right ? 1 : -1;
                ux = -s * Math.sin(a); uz = s * Math.cos(a);
            }
            Facing facing = Math.abs(ux) > Math.abs(uz) ? ux > 0 ? Facing.ESTE : Facing.OESTE : uz > 0 ? Facing.SUR : Facing.NORTE;
            out.add(new Span(top, top, roof, facing));
        } else out.add(new Span(top, top, roof));
        if (left >= 1.5 && left < 2.5 && front >= 3 && front < 4 && pick(p, 4, 3) != 0) out.add(new Span(top + 1, top + 3, Material.CHIMENEA));
    }

    private static void palace(int x, int z, int floor, List<Span> out) {
        Lot l = PALACE;
        int dx = Math.min(x - l.x0(), l.x1() - x), dz = Math.min(z - l.z0(), l.z1() - z), d = Math.min(dx, dz);
        int eaves = floor + 14, along = dz <= dx ? x - l.x0() : z - l.z0();
        if (d == 0) {   // arcada abajo y dos filas de ventanas
            int m = along % 6;
            if (m == 0) out.add(new Span(floor + 1, floor + 5, Material.REMATE));
            else if (m == 1 || m == 5) out.add(new Span(floor + 5, floor + 5, Material.MURO_OCRE));
            out.add(new Span(floor + 6, floor + 7, Material.MURO_OCRE));
            if (m == 2 || m == 4) {
                out.add(new Span(floor + 8, floor + 9, Material.VENTANA));
                out.add(new Span(floor + 10, floor + 10, Material.MURO_OCRE));
                out.add(new Span(floor + 11, floor + 12, Material.VENTANA));
                out.add(new Span(floor + 13, eaves - 1, Material.MURO_OCRE));
            } else out.add(new Span(floor + 8, eaves - 1, Material.MURO_OCRE));
        } else if (d == 4) out.add(new Span(floor + 1, floor + 5, Material.MURO_OCRE));   // fondo de la galeria
        else if (d < 4) out.add(new Span(floor + 6, floor + 6, Material.MURO_OCRE));
        out.add(new Span(eaves, eaves, Material.REMATE));
        int h = Math.min(8, d);
        if (h > 0) out.add(new Span(eaves + 1, eaves + h, Material.TEJA_VERDE));
    }

    private static void castle(int x, int z, int floor, List<Span> out) {
        Lot l = CASTLE;
        int cx = (l.x0() + l.x1()) / 2, cz = (l.z0() + l.z1()) / 2;
        // torre mayor en el centro y cuatro en las esquinas
        if (round(x - cx, z - cz, 7, floor, floor + 34, out)) return;
        for (int tx : new int[] {l.x0() + 5, l.x1() - 5})
            for (int tz : new int[] {l.z0() + 5, l.z1() - 5})
                if (round(x - tx, z - tz, 5, floor, floor + 22, out)) return;
        int d = Math.min(Math.min(x - l.x0() - 4, l.x1() - 4 - x), Math.min(z - l.z0() - 4, l.z1() - 4 - z));
        if (d < 0) return;
        if (d == 0 && Math.floorMod(x + z, 4) == 0) {
            out.add(new Span(floor + 1, floor + 5, Material.MURO_CALIZA));
            out.add(new Span(floor + 6, floor + 8, Material.VENTANA));
            out.add(new Span(floor + 9, floor + 14, Material.MURO_CALIZA));
        } else out.add(new Span(floor + 1, floor + 14, Material.MURO_CALIZA));
        out.add(new Span(floor + 15, floor + 15 + Math.min(6, d), Material.TEJA_ROJA));
    }

    /** Torre redonda con ventanas y cono de teja; dx, dz: distancia al eje. */
    private static boolean round(int dx, int dz, int radius, int floor, int top, List<Span> out) {
        double d = Math.hypot(dx, dz);
        if (d > radius + 0.5) return false;
        if (d > radius - 0.5 && (dx == 0 || dz == 0)) {
            int y = floor + 1;
            for (int w = floor + 5; w + 2 < top; w += 7) {
                out.add(new Span(y, w - 1, Material.MURO_CALIZA));
                out.add(new Span(w, w + 2, Material.VENTANA));
                y = w + 3;
            }
            if (y < top) out.add(new Span(y, top - 1, Material.MURO_CALIZA));
        } else out.add(new Span(floor + 1, top - 1, Material.MURO_CALIZA));
        out.add(new Span(top, top, Material.REMATE));
        out.add(new Span(top + 1, top + 1 + (int) Math.round((radius + 0.5 - d) * 2), Material.TEJA_ROJA));
        return true;
    }

    /** Islas bajas con arboles. */
    private static void island(int x, int z, List<Span> out) {
        for (int[] i : ISLANDS) {
            double d = Math.hypot(x - i[0], z - i[1]);
            if (d > i[2]) continue;
            int top = PriestellaPlan.LAKE_Y + (d < i[2] - 3 ? 2 : 1);
            out.add(new Span(PriestellaTerrain.LAKE_BED + 1, top - 1, Material.TIERRA));
            out.add(new Span(top, top, Material.CESPED));
            int tx = Math.floorDiv(x, 5) * 5 + 2, tz = Math.floorDiv(z, 5) * 5 + 2;
            tx += Math.floorMod(PriestellaPlan.hash(tx, tz, 3, 0), 3) - 1;
            if (Math.hypot(tx - i[0], tz - i[1]) < i[2] - 3) tree(x - tx, z - tz, top, out);
            return;
        }
    }

    /** Isla central: paseos circulares y radiales, cesped, arboles, fuente y obelisco. */
    private static void garden(int x, int z, double r, List<Span> out) {
        int floor = Zone.CENTRO.floor;
        if (r < 9) {
            if (r >= 8) out.add(new Span(floor + 1, floor + 1, Material.PUENTE));   // brocal
            else if (r < 1.5) out.add(new Span(floor + 1, floor + 4, Material.PUENTE));
            else out.add(new Span(floor + 1, floor + 1, Material.AGUA));
            return;
        }
        int ox = Math.abs(x + 24), oz = Math.abs(z - 40);   // obelisco
        if (ox <= 2 && oz <= 2) {
            out.add(new Span(floor + 1, floor + 3, Material.PUENTE));
            if (ox <= 1 && oz <= 1) out.add(new Span(floor + 4, floor + 20, Material.REMATE));
            if (ox == 0 && oz == 0) out.add(new Span(floor + 21, floor + 24, Material.REMATE));
            return;
        }
        double step = Math.PI / 8, a = Math.atan2(z + 0.5, x + 0.5);
        double spoke = Math.abs(a - Math.round(a / step) * step) * r;
        double ring = Math.min(Math.abs(r - 26), Math.min(Math.abs(r - 50), Math.abs(r - 76)));
        boolean path = r < 13 || ring < 2 || spoke < 1.5;
        out.add(new Span(floor, floor, path ? Material.CAMINO : Material.CESPED));
        if (r >= 79 && Math.floorMod(x, 6) == 0) out.add(new Span(floor + 1, floor + 2, Material.POSTE_ROJO));
        // arboles en una reticula desplazada, lejos de los caminos
        int cx = Math.floorDiv(x, 13), cz = Math.floorDiv(z, 13);
        int tx = cx * 13 + 4 + Math.floorMod(PriestellaPlan.hash(cx, cz, 1, 0), 5), tz = cz * 13 + 4 + Math.floorMod(PriestellaPlan.hash(cx, cz, 2, 0), 5);
        double tr = Math.hypot(tx, tz), ta = Math.atan2(tz, tx);
        if (tr > 16 && tr < 72 && Math.abs(ta - Math.round(ta / step) * step) * tr > 3.5 && Math.abs(tr - 26) > 4 && Math.abs(tr - 50) > 4
            && Math.hypot(tx + 24, tz - 40) > 6)
            tree(x - tx, z - tz, floor, out);
    }

    /** Muralla blanca con casetas, y la puerta: dos bastiones y una torre con aguja y cristal sobre el arco. */
    private static boolean fortification(int x, int z, double r, List<Span> out) {
        double off = Math.abs(x + 0.5);
        boolean wall = r >= Zone.MURALLA.r0 && r < Zone.MURALLA.r1;
        boolean bastion = off >= 11 && off < 23 && r >= 796 && r < 820;
        boolean caseta = off >= 40 && off < 52 && r >= 797 && r < 819;
        if (!wall && !bastion && !caseta) return false;
        if (off < PriestellaPlan.RADIAL_HALF) {   // arco de la puerta
            int ceiling = GATE_TOP - (int) Math.max(0, off - 6);
            out.add(new Span(ceiling + 1, WALL_TOP, Material.MURALLA));
            if (off < 7) {
                out.add(new Span(WALL_TOP + 1, TOWER_TOP, Material.MURALLA));
                double inset = Math.min(7 - off, Math.min(r - Zone.MURALLA.r0, Zone.MURALLA.r1 - r));
                int spire = (int) Math.max(1, inset * 3);
                out.add(new Span(TOWER_TOP + 1, TOWER_TOP + spire, Material.AGUJA));
                if (off < 1.5 && Math.abs(r - 808) < 1.5) out.add(new Span(TOWER_TOP + spire + 1, TOWER_TOP + spire + 5, Material.CRISTAL));
            }
            return true;
        }
        int top = bastion ? BASTION_TOP : caseta ? CASETA_TOP : WALL_TOP;
        int base = PriestellaPlan.LAKE_Y - 9;
        if (r < Zone.MURALLA.r0) base = Zone.ANILLO_4.floor + 1;
        boolean face = r >= Zone.MURALLA.r1 - 1.5 || (bastion && r >= 818.5) || (caseta && r >= 817.5);
        if (face && Math.floorMod(x, 8) == 0) out.add(new Span(base, top, Material.BANDA));   // pilastra
        else {
            out.add(new Span(base, WALL_TOP - 6, Material.MURALLA));
            out.add(new Span(WALL_TOP - 5, WALL_TOP - 5, Material.BANDA));
            out.add(new Span(WALL_TOP - 4, top, Material.MURALLA));
        }
        if (Math.floorMod(x, 4) < 2) out.add(new Span(top + 1, top + 1, Material.MURALLA));   // almenas
        return true;
    }

    /** Puente blanco de arcos sobre el lago y muelles al pie de la muralla. */
    private static void lake(int x, int z, List<Span> out) {
        int start = Zone.MUELLES.r0, bed = PriestellaTerrain.LAKE_BED;
        if (z < start) return;
        island(x, z, out);
        double off = Math.abs(x + 0.5);
        // junto a la puerta solo sigue el paseo central, para que las barcas puedan salir por los cauces
        boolean narrow = z < start + 8;
        if (off < (narrow ? PriestellaPlan.WALK_HALF : PriestellaPlan.BRIDGE_HALF)) {
            int y = Math.min(DECK, DOCK + (z - start) / 4), m = Math.floorMod(z - start, 16);
            out.add(new Span(y, y, Material.PUENTE));
            if (!narrow && off > PriestellaPlan.BRIDGE_HALF - 1) out.add(new Span(y + 1, y + 1, Material.BARANDA));
            if (z >= start + 16 && (m < 4 || m > 13)) out.add(new Span(y - 1, y - 1, Material.PUENTE));
            if (off < 4 && z >= start + 16 && m < 2) out.add(new Span(bed + 1, y - 2, Material.PUENTE));
        } else if (off > PriestellaPlan.RADIAL_HALF + 2) {
            boolean quay = z < start + 4, jetty = z < start + 15 && Math.floorMod(x, 16) < 3;
            if (quay || jetty) out.add(new Span(bed + 1, DOCK, Material.MUELLE));
        }
    }
}
