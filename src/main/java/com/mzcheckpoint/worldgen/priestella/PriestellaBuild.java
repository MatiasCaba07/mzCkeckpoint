package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Parcel;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lo que se levanta en la ciudad sobre el terreno de PriestellaTerrain (sin clases de Minecraft), como tramos verticales por columna.
 * Aspecto tomado de las capturas del anime aportadas por el usuario: tejados de teja a cuatro aguas, fachadas de colores, isla jardin central,
 * puentes y muralla blancos. Las medidas son criterio propio.
 */
public final class PriestellaBuild {
    private PriestellaBuild() {}

    public enum Material {
        MURO_BLANCO, MURO_CREMA, MURO_AMARILLO, MURO_ROSA, MURO_OCRE, MURO_CALIZA,
        TEJA_NARANJA, TEJA_ROJA, TEJA_GRANATE, TEJA_VIOLETA, TEJA_VERDE, REMATE, VENTANA, POSTIGO, PUERTA, CHIMENEA,
        MURALLA, BANDA, AGUJA, CRISTAL, PUENTE, BARANDA, MUELLE, COMPUERTA,
        CESPED, CAMINO, AGUA, TRONCO, HOJAS, SETO, POSTE_ROJO, POSTE, FAROL, TIERRA,
        LUZ, ALFOMBRA, LANA, LIBRERO, SILLA, MADERA, PELDANO,
        AIRE, CUPULA, CRISTAL_VERDE, LOSA, GRAVA, ARENA, ROCA, MADERA_CLARA, MADERA_OSCURA, PAPEL, TEJA_OSCURA, COJIN, PLAZA, PLAZA_BANDA, POSTE_VERDE,
        FLOR_ROJA, FLOR_AMARILLA, FLOR_AZUL, ESCALERA_MANO, PUERTA_ALTA, TOLDO_ROJO, TOLDO_AZUL;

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
        for (Parcel p : PriestellaPlan.parcels()) rows.computeIfAbsent(key(p.zone(), p.row()), k -> new ArrayList<>()).add(p);
        rows.values().forEach(row -> row.sort(Comparator.comparingDouble(Parcel::a0)));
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
    static final int[][] ISLANDS = islands();

    private static int[][] islands() {
        List<int[]> out = new ArrayList<>(List.of(new int[] {-40, 880, 15}, new int[] {36, 925, 19}, new int[] {-32, 962, 13}));
        for (int i = 0; i < 40; i++) {
            double a = (i + 0.5) * Math.PI / 20;
            int far = 920 + Math.floorMod(PriestellaPlan.hash(i, 7, 0, 0), 500), size = 12 + Math.floorMod(PriestellaPlan.hash(i, 8, 0, 0), 20);
            int x = (int) Math.round(far * Math.cos(a)), z = (int) Math.round(far * Math.sin(a));
            if (Math.min(Math.abs(x), Math.abs(z)) > size + 40) out.add(new int[] {x, z, size});   // lejos de los puentes
        }
        return out.toArray(int[][]::new);
    }

    /** Huella de la Compañia Muse (aqui y no en PriestellaInteriors para que las dos clases puedan cargarse en cualquier orden). */
    static final Lot MUSE_LOT = new Lot(-56, -18, radialBridge(Zone.ANILLO_3) + 8, radialBridge(Zone.ANILLO_3) + 38);

    /** Emblematicos (posiciones propias, en el distrito que dice el diseño). */
    static final Lot CITY_HALL = new Lot(-16, 15, -16, 15), CHURCH = new Lot(-70, -38, -250, -206), INN = new Lot(700, 744, 20, 68);
    /** Torres del Tiempo, una por distrito, en el primer anillo; la primera es la de la plaza principal. */
    static final Lot[] TIME_TOWERS = {new Lot(47, 61, 191, 205), new Lot(-61, -47, 191, 205), new Lot(-95, -81, -212, -198), new Lot(47, 61, -205, -191)};
    static final Lot SHIPYARD = new Lot(716, 740, -440, -412);
    static final Lot[] PLAZA_PALACES = {new Lot(20, 46, 228, 244), new Lot(50, 76, 228, 244), new Lot(77, 89, 196, 208)};

    /** Plaza principal (1.er distrito) y plaza de la iglesia (3.er distrito), contra el primer canal. */
    static boolean plaza(int x, int z) { return x >= 18 && x <= 90 && z > 0 && inPlazaRing(x, z); }
    static boolean churchPlaza(int x, int z) { return x >= -100 && x <= -18 && z < 0 && inPlazaRing(x, z); }

    /** Parque de la Ciudad (4.º distrito, primer anillo) y centro de su fuente. */
    static boolean park(int x, int z) { return x >= 68 && x <= 150 && z < 0 && inPlazaRing(x, z); }
    public static final int PARK_X = 108, PARK_Z = -188;

    private static boolean inPlazaRing(int x, int z) {
        double r = PriestellaPlan.radius(x, z);
        return r >= 175 && r < 262;
    }

    private static final Set<Parcel> CLEARED = cleared();

    private static Set<Parcel> cleared() {
        Set<Parcel> out = new HashSet<>();
        for (Lot lot : new Lot[] {PALACE, PALACE_SQUARE, CASTLE, MUSE_LOT})
            for (int x = lot.x0 - 2; x <= lot.x1 + 2; x++)
                for (int z = lot.z0 - 2; z <= lot.z1 + 2; z++) {
                    Parcel p = parcelAt(x, z);
                    if (p != null) out.add(p);
                }
        List<Lot> lots = new ArrayList<>(List.of(CHURCH, INN));
        for (var s : PriestellaShelters.ALL) lots.add(new Lot(s.x() + 6, s.x() + 10, s.z() - 1, s.z() + 2));
        lots.addAll(List.of(TIME_TOWERS));
        for (Lot lot : lots)
            for (int x = lot.x0() - 2; x <= lot.x1() + 2; x++)
                for (int z = lot.z0() - 2; z <= lot.z1() + 2; z++) {
                    Parcel p = parcelAt(x, z);
                    if (p != null) out.add(p);
                }
        for (int x = -102; x <= 152; x++)
            for (int z = -264; z <= 264; z++)
                if (plaza(x, z) || churchPlaza(x, z) || park(x, z)) {
                    Parcel p = parcelAt(x, z);
                    if (p != null) out.add(p);
                }
        return out;
    }

    private static long key(Zone zone, int row) { return zone.ordinal() * 100L + row; }

    public static Parcel parcelAt(int x, int z) {
        Zone zone = PriestellaPlan.zoneAt(x, z);
        if (!zone.ring() && zone != Zone.CENTRO) return null;
        double r = PriestellaPlan.radius(x, z), a = angle(x, z);
        for (int row = 0; row < PriestellaPlan.rows(zone); row++) {
            List<Parcel> list = ROWS.getOrDefault(key(zone, row), List.of());
            int low = 0, high = list.size() - 1, found = -1;   // ultima parcela con a0 <= a
            while (low <= high) {
                int mid = (low + high) >>> 1;
                if (list.get(mid).a0() <= a) { found = mid; low = mid + 1; } else high = mid - 1;
            }
            if (found < 0) continue;
            Parcel p = list.get(found);
            if (r >= p.r0() && r < p.r1() && a < p.a1()) return p;
        }
        return null;
    }

    private static double angle(int x, int z) {
        double a = Math.atan2(z + 0.5, x + 0.5);
        return a < 0 ? a + 2 * Math.PI : a;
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
        List<Span> surface = surface(x, z), under = PriestellaShelters.column(x, z);
        if (under.isEmpty()) return surface;
        List<Span> out = new ArrayList<>(surface);
        out.addAll(under);   // los refugios van al final: mandan sobre lo anterior
        return out;
    }

    private static List<Span> surface(int x, int z) {
        PriestellaFrame frame = PriestellaFrame.of(x, z);
        int u = frame.u(x, z), v = frame.v(x, z);
        List<Span> inside = PriestellaInteriors.gate(u, v);
        if (inside != null) return frame == PriestellaFrame.SUR ? inside
            : inside.stream().map(s -> new Span(s.y0(), s.y1(), s.material(), frame.turn(s.facing()))).toList();
        inside = PriestellaInteriors.company(x, z);
        if (inside != null) return inside;
        inside = PriestellaLandmarks.column(x, z);
        if (inside != null) return inside;
        List<Span> out = new ArrayList<>(4);
        Zone zone = PriestellaPlan.zoneAt(x, z);
        // compuerta baja cerrada al generar; la alta queda abierta y la camara llena
        if (u >= PriestellaLocks.X0 && u <= PriestellaLocks.X1)
            for (PriestellaLocks.Lock l : PriestellaLocks.LOCKS)
                if (v == l.r0()) return List.of(new Span(l.bed() + 1, l.high() + 1, Material.COMPUERTA));
        double r = PriestellaPlan.radius(x, z);
        if (r >= Zone.ANILLO_4.r1 - 4 && r < Zone.MURALLA.r1 + 4 && fortification(u, v, r, out)) return out;
        switch (zone) {
            case CENTRO -> {
                if (r < PriestellaPlan.GARDEN) garden(x, z, r, out);
                else if (r < PriestellaPlan.MOAT) canalBridge(u, r, PriestellaPlan.GARDEN, PriestellaPlan.MOAT, zone.floor, 0, 2, out);
                else land(x, z, u, v, zone, r, out);
            }
            case ANILLO_1, ANILLO_2, ANILLO_3, ANILLO_4 -> land(x, z, u, v, zone, r, out);
            // sube 4 bloques, del suelo interior al exterior
            case CANAL_1, CANAL_2, CANAL_3, CANAL_4 -> canalBridge(u, r, zone.r0, zone.r1, zone.water + 3, 4, 0, out);
            case MUELLES, LAGO -> lake(x, z, u, v, r, out);
            default -> {}
        }
        return out;
    }

    private static void canalBridge(int u, double r, int r0, int r1, int start, int rise, int arch, List<Span> out) {
        int off = Math.abs(Math.abs(u) - CANAL_BRIDGE_X);
        if (off > 2) return;
        double t = (r - r0) / (r1 - r0);
        int y = start + (int) Math.round(rise * t + arch * Math.sin(Math.PI * t));
        out.add(new Span(y, y, Material.PUENTE));
        if (off == 2) out.add(new Span(y + 1, y + 1, Material.BARANDA));
    }

    /** Suelo firme de un anillo o del centro: via radial (puente), calle junto a ella y parcelas. */
    private static void land(int x, int z, int u, int v, Zone zone, double r, List<Span> out) {
        double axis = PriestellaPlan.axisDistance(x, z);
        int bridge = radialBridge(zone), off = Math.abs(v - bridge), floor = zone.floor;
        if (axis < PriestellaPlan.RADIAL_HALF) {
            if (off <= 2) {
                out.add(new Span(floor + 1, floor + 1, Material.PUENTE));
                if (axis >= 9) out.add(new Span(floor, floor, Material.PUENTE));   // arranque del arco
                if (off == 2) out.add(new Span(floor + 2, floor + 2, Material.BARANDA));
            } else if (zone.ring() && axis < 1 && u >= 0 && v % 16 == 8 && off > 4) {   // farolas del paseo central
                out.add(new Span(zone.water + 2, zone.water + 4, Material.POSTE));
                out.add(new Span(zone.water + 5, zone.water + 5, Material.FAROL));
            }
            return;
        }
        if (axis < 16) {   // muelle junto a la via: postes rojos, seto y arboles
            int along = Math.floorMod(v, 16);
            if (off <= 3) return;
            if (axis < 12 && along % 6 == 0) out.add(new Span(floor + 1, floor + 2, Material.POSTE_ROJO));
            else if (axis >= 12 && axis < 13 && along >= 3 && along < 9) out.add(new Span(floor + 1, floor + 1, Material.SETO));
            tree(Math.abs(Math.abs(u + 0.5) - 14), along - 12, floor, out);
            return;
        }
        double inner = zone == Zone.CENTRO ? PriestellaPlan.MOAT : zone.r0;
        double edge = Math.min(r - inner, zone == Zone.CENTRO ? 100 : zone.r1 - r);
        if (edge < 1 && Math.abs(Math.abs(u) - CANAL_BRIDGE_X) > 3 && Math.floorMod(u, 6) == 0)
            out.add(new Span(floor + 1, floor + 2, Material.POSTE_ROJO));
        if (plaza(x, z) || churchPlaza(x, z)) { paving(x, z, r, floor, out); return; }
        if (park(x, z)) { garden(x, z, r, floor, out, true); return; }
        if (PALACE.has(x, z)) { palace(x, z, floor, out); return; }
        if (PALACE_SQUARE.has(x, z)) { out.add(new Span(floor, floor, Material.CAMINO)); return; }
        if (CASTLE.has(x, z)) { castle(x, z, floor, out); return; }
        Parcel p = parcelAt(x, z);
        if (p == null || CLEARED.contains(p)) return;
        // las parcelas reservadas llevan casas provisionales; una de cada cuatro queda como plazoleta
        if (p.reserved() && pick(p, 5, 4) == 0) square(x, z, p, floor, out);
        else house(x, z, p, floor, r, out);
    }

    /** Gran cesped, canteros de flores, senderos, arboles, bancos y una fuente de dos tazas en el centro. */
    private static void garden(int x, int z, double r, int floor, List<Span> out, boolean park) {
        int dx = x - PARK_X, dz = z - PARK_Z;
        double d = Math.hypot(dx, dz), a = Math.atan2(dz, dx);
        if (d < 11) {   // fuente
            out.add(new Span(floor, floor, Material.REMATE));
            if (d < 1.5) {
                out.add(new Span(floor + 1, floor + 6, Material.REMATE));
                out.add(new Span(floor + 7, floor + 8, Material.CRISTAL));
                out.add(new Span(floor + 9, floor + 9, Material.LUZ));
            } else if (d < 3.6) {
                if (d < 2.6) out.add(new Span(floor + 1, floor + 3, Material.PUENTE));
                else out.add(new Span(floor + 1, floor + 1, Material.AGUA));
                if (d < 2.6) out.add(new Span(floor + 4, floor + 4, Material.PUENTE));
            } else if (d < 9.5) out.add(new Span(floor + 1, floor + 1, Material.AGUA));
            else out.add(new Span(floor + 1, floor + 1, Material.PUENTE));
            return;
        }
        double edge = Math.min(Math.min(x - 68, 150 - x), Math.min(r - 175, 262 - r));
        boolean path = d < 14 || Math.abs(d - 27) < 1.5 || Math.abs(Math.sin(a * 2)) * d < 2.2;
        if (path) { out.add(new Span(floor, floor, Material.CAMINO)); return; }
        out.add(new Span(floor, floor, Material.CESPED));
        if (edge < 1) out.add(new Span(floor + 1, floor + 1, Material.SETO));
        else if (d >= 14 && d < 18 || Math.abs(d - 31) < 2) {   // canteros
            Material flower = new Material[] {Material.FLOR_ROJA, Material.FLOR_AMARILLA, Material.FLOR_AZUL}[(int) Math.floor((a + Math.PI) / (Math.PI / 6)) % 3];
            out.add(new Span(floor + 1, floor + 1, flower));
        } else if (d >= 23 && d < 24 && Math.floorMod(dx + dz, 5) == 0) out.add(new Span(floor + 1, floor + 1, Material.SILLA, Facing.SUR));
        else if (d > 36) tree(x - (Math.floorDiv(x, 11) * 11 + 5), z - (Math.floorDiv(z, 11) * 11 + 5), floor, out);
    }

    /** Losas claras con una banda oscura entre dos filetes blancos, como en la captura, y farolas verdes. */
    private static void paving(int x, int z, double r, int floor, List<Span> out) {
        int sx = Math.abs(x);
        double side = z > 0 ? Math.min(sx - 18, 90 - sx) : Math.min(sx - 18, 100 - sx);
        int d = (int) Math.floor(Math.min(side, Math.min(r - 175, 262 - r)));
        Material m = d == 0 || d == 6 || d == 11 ? Material.REMATE : d > 6 && d < 11 ? Material.PLAZA_BANDA : Material.PLAZA;
        out.add(new Span(floor, floor, m));
        if (d == 3 && Math.floorMod(x + z, 14) == 0) {
            out.add(new Span(floor + 1, floor + 4, Material.POSTE_VERDE));
            out.add(new Span(floor + 5, floor + 5, Material.FAROL));
        }
    }

    /** Plazoleta: en los distritos comerciales (1.º y 2.º) un puesto de mercado; en los residenciales, cesped con un arbol. */
    private static void square(int x, int z, Parcel p, int floor, List<Span> out) {
        double r = (p.r0() + p.r1()) / 2, a = (p.a0() + p.a1()) / 2;
        int dx = x - (int) Math.floor(r * Math.cos(a)), dz = z - (int) Math.floor(r * Math.sin(a));
        if (p.district() > 2) {
            out.add(new Span(floor, floor, Material.CESPED));
            tree(dx, dz, floor, out);
            return;
        }
        if (Math.abs(dx) > 2 || Math.abs(dz) > 2) return;
        if (Math.abs(dx) == 2 && Math.abs(dz) == 2) out.add(new Span(floor + 1, floor + 3, Material.POSTE));
        else if (dz == 1 && Math.abs(dx) < 2) out.add(new Span(floor + 1, floor + 1, Material.MADERA));   // mostrador
        else if (dz == -1 && dx == -1) out.add(new Span(floor + 1, floor + 2, Material.MADERA_OSCURA));   // cajones
        else if (dz == -1 && dx == 1) out.add(new Span(floor + 1, floor + 1, Material.MADERA_OSCURA));
        out.add(new Span(floor + 4, floor + 4, Math.floorMod(dx, 2) == 0 ? (p.district() == 1 ? Material.TOLDO_ROJO : Material.TOLDO_AZUL) : Material.LANA));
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
        double a = angle(x, z);
        double front = r - p.r0(), back = p.r1() - r, left = (a - p.a0()) * r, right = (p.a1() - a) * r;
        double dr = Math.min(front, back), da = Math.min(left, right), d = Math.min(dr, da);
        boolean facesStreet = dr <= da;
        int floors = floors(p), eaves = floor + floors * FLOOR_HEIGHT;
        int district = p.district();
        boolean wafuu = district == 1 && pick(p, 9, 14) == 0;   // posadas y tiendas de estilo Kararagi en el 1.º
        Material wall = wafuu ? Material.MADERA_OSCURA : WALLS[district - 1][pick(p, 1, WALLS[district - 1].length)];
        Material roof = wafuu ? Material.TEJA_OSCURA : ROOFS[district - 1][pick(p, 2, ROOFS[district - 1].length)];

        if (d < 1) {   // muro con ventanas, puerta y, en los distritos comerciales, toldo
            int y = floor + 1;
            double t = facesStreet ? left : front, width = facesStreet ? left + right : front + back;
            boolean door = facesStreet && front < back && Math.abs(t - width / 2) < 0.75;
            boolean window = t > 1.2 && t < width - 1.2 && (int) t % 2 == 1;
            Material glass = wafuu ? Material.PAPEL : pick(p, 3, 3) == 0 ? Material.POSTIGO : Material.VENTANA;
            for (int f = 0; f < floors; f++) {
                int base = floor + 1 + f * FLOOR_HEIGHT;
                if (f == 0 && door) {
                    out.add(new Span(base, base, Material.PUERTA, towards(Math.cos(a), Math.sin(a))));
                    out.add(new Span(base + 1, base + 1, Material.PUERTA_ALTA, towards(Math.cos(a), Math.sin(a))));
                    y = base + 2;
                } else if (window) {
                    if (base + 1 > y) out.add(new Span(y, base, wall));
                    out.add(new Span(base + 1, base + 2, glass));
                    y = base + 3;
                }
                if (f == 0 && district <= 2 && facesStreet && front < back && t > 1 && t < width - 1) {
                    if (y <= floor + 3) out.add(new Span(y, floor + 3, wall));
                    out.add(new Span(floor + 4, floor + 4, Math.floorMod((int) t, 2) == 0 ? (district == 1 ? Material.TOLDO_ROJO : Material.TOLDO_AZUL) : Material.LANA));
                    y = floor + 5;
                }
            }
            if (y < eaves) out.add(new Span(y, eaves - 1, wall));
            out.add(new Span(eaves, eaves, Material.REMATE));   // cornisa blanca
        } else {
            double cr = (p.r0() + p.r1()) / 2, ca = (p.a0() + p.a1()) / 2;
            interior(x - (int) Math.floor(cr * Math.cos(ca)), z - (int) Math.floor(cr * Math.sin(ca)), floor, floors, district <= 2, out);
        }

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
            Facing facing = towards(ux, uz);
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

    private static final Material[][] WALLS = {
        {Material.MURO_OCRE, Material.MURO_CREMA, Material.MURO_BLANCO, Material.MURO_CALIZA},
        {Material.MURO_OCRE, Material.MURO_CREMA, Material.MURO_AMARILLO, Material.MURO_ROSA},
        {Material.MURO_ROSA, Material.MURO_BLANCO, Material.MURO_CALIZA, Material.MURO_CREMA},
        {Material.MURO_CREMA, Material.MURO_AMARILLO, Material.MURO_BLANCO, Material.MURO_CALIZA}};
    private static final Material[][] ROOFS = {
        {Material.TEJA_NARANJA, Material.TEJA_NARANJA, Material.TEJA_ROJA, Material.TEJA_ROJA, Material.TEJA_GRANATE},
        {Material.TEJA_ROJA, Material.TEJA_ROJA, Material.TEJA_GRANATE, Material.TEJA_VIOLETA, Material.TEJA_NARANJA},
        {Material.TEJA_NARANJA, Material.TEJA_VERDE, Material.TEJA_VERDE, Material.TEJA_VIOLETA, Material.TEJA_ROJA},
        {Material.TEJA_NARANJA, Material.TEJA_NARANJA, Material.TEJA_OSCURA, Material.TEJA_ROJA, Material.TEJA_GRANATE}};

    private static Facing towards(double ux, double uz) {
        return Math.abs(ux) > Math.abs(uz) ? ux > 0 ? Facing.ESTE : Facing.OESTE : uz > 0 ? Facing.SUR : Facing.NORTE;
    }

    /**
     * Interior de una casa: pilar central con luz, escalera de mano apoyada en el, un piso de madera por planta y muebles.
     * dx, dz: posicion respecto al pilar.
     */
    private static void interior(int dx, int dz, int floor, int floors, boolean shop, List<Span> out) {
        int eaves = floor + floors * FLOOR_HEIGHT;
        boolean ladder = dx == 1 && dz == 0;
        for (int f = 0; f < floors; f++) {
            int slab = floor + f * FLOOR_HEIGHT;
            if (f == 0 || !ladder) out.add(new Span(slab, slab, Material.MADERA));
            if (f == 0) {
                if (shop && dx == -2 && Math.abs(dz) <= 1) out.add(new Span(slab + 1, slab + 1, Material.MADERA));   // mostrador
                else if (shop && dx == -1 && dz == -2) out.add(new Span(slab + 1, slab + 2, Material.MADERA_OSCURA));
                else if (!shop && dx == -2 && dz == 0) out.add(new Span(slab + 1, slab + 1, Material.LOSA));
                else if (!shop && dx == -2 && dz == 1) out.add(new Span(slab + 1, slab + 1, Material.SILLA, Facing.SUR));
            } else {
                if (dx == -2 && (dz == 0 || dz == 1)) out.add(new Span(slab + 1, slab + 1, dz == 0 ? Material.LANA : Material.COJIN));   // cama
                else if (dx == 0 && dz == -2) out.add(new Span(slab + 1, slab + 2, Material.LIBRERO));
                else if (dx == 0 && dz == 2) out.add(new Span(slab + 1, slab + 1, Material.LOSA));
            }
        }
        out.add(new Span(eaves, eaves, Material.MADERA));
        if (dx == 0 && dz == 0) {
            out.add(new Span(floor + 1, eaves - 1, Material.MADERA_OSCURA));
            for (int f = 0; f < floors; f++) out.add(new Span(floor + f * FLOOR_HEIGHT + 3, floor + f * FLOOR_HEIGHT + 3, Material.LUZ));
        } else if (ladder) out.add(new Span(floor + 1, floor + (floors - 1) * FLOOR_HEIGHT + 1, Material.ESCALERA_MANO, Facing.ESTE));
    }

    /** Isla central: paseos circulares y radiales, cesped, arboles y obelisco; en medio esta el Ayuntamiento. */
    private static void garden(int x, int z, double r, List<Span> out) {
        int floor = Zone.CENTRO.floor;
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
        boolean path = r < 24 || ring < 2 || spoke < 1.5;
        out.add(new Span(floor, floor, path ? Material.CAMINO : Material.CESPED));
        if (r >= 79 && Math.floorMod(x, 6) == 0) out.add(new Span(floor + 1, floor + 2, Material.POSTE_ROJO));
        // arboles en una reticula desplazada, lejos de los caminos
        int cx = Math.floorDiv(x, 13), cz = Math.floorDiv(z, 13);
        int tx = cx * 13 + 4 + Math.floorMod(PriestellaPlan.hash(cx, cz, 1, 0), 5), tz = cz * 13 + 4 + Math.floorMod(PriestellaPlan.hash(cx, cz, 2, 0), 5);
        double tr = Math.hypot(tx, tz), ta = Math.atan2(tz, tx);
        if (tr > 27 && tr < 72 && Math.abs(ta - Math.round(ta / step) * step) * tr > 3.5 && Math.abs(tr - 26) > 4 && Math.abs(tr - 50) > 4
            && Math.hypot(tx + 24, tz - 40) > 6)
            tree(x - tx, z - tz, floor, out);
    }

    /** Muralla blanca con casetas; las puertas estan en PriestellaInteriors. arc: avance a lo largo de la muralla. */
    private static boolean fortification(int u, int v, double r, List<Span> out) {
        double off = Math.abs(u + 0.5);
        int arc = (int) Math.floor(Math.atan2(v + 0.5, u + 0.5) * (Zone.MURALLA.r0 + 8));
        boolean wall = r >= Zone.MURALLA.r0 && r < Zone.MURALLA.r1;
        boolean caseta = r >= 797 && r < 819 && (off >= 40 && off < 52 || off >= 80 && Math.floorMod(arc, 157) < 12);
        if (!wall && !caseta) return false;
        int top = caseta ? CASETA_TOP : WALL_TOP;
        int base = PriestellaPlan.LAKE_Y - 9;
        if (r < Zone.MURALLA.r0) base = Zone.ANILLO_4.floor + 1;
        boolean face = r >= Zone.MURALLA.r1 - 1.5 || (caseta && r >= 817.5);
        if (face && Math.floorMod(arc, 8) == 0) out.add(new Span(base, top, Material.BANDA));   // pilastra
        else {
            out.add(new Span(base, WALL_TOP - 6, Material.MURALLA));
            out.add(new Span(WALL_TOP - 5, WALL_TOP - 5, Material.BANDA));
            out.add(new Span(WALL_TOP - 4, top, Material.MURALLA));
        }
        boolean edge = r < Zone.MURALLA.r0 + 1 || r >= Zone.MURALLA.r1 - 1 || caseta;   // almenas, dejando libre el adarve
        if (edge && Math.floorMod(arc, 4) < 2) out.add(new Span(top + 1, top + 1, Material.MURALLA));
        return true;
    }

    /** Puentes blancos de arcos hasta la orilla, muelles al pie de la muralla e islas. */
    private static void lake(int x, int z, int u, int v, double r, List<Span> out) {
        int start = Zone.MUELLES.r0, bed = PriestellaTerrain.LAKE_BED;
        if (r < start) return;
        double off = Math.abs(u + 0.5);
        island(x, z, out);
        // junto a la puerta solo sigue el paseo central, para que las barcas puedan salir por los cauces
        boolean narrow = v < start + 8;
        if (off < (narrow ? PriestellaPlan.WALK_HALF : PriestellaPlan.BRIDGE_HALF)) {
            int y = Math.min(DECK, DOCK + Math.min(v - start, PriestellaPlan.BRIDGE_END - 1 - v) / 4), m = Math.floorMod(v - start, 16);
            out.add(new Span(y, y, Material.PUENTE));
            if (!narrow && off > PriestellaPlan.BRIDGE_HALF - 1) out.add(new Span(y + 1, y + 1, Material.BARANDA));
            if (v >= start + 16 && (m < 4 || m > 13)) out.add(new Span(y - 1, y - 1, Material.PUENTE));
            if (off < 4 && v >= start + 16 && m < 2) out.add(new Span(bed + 1, y - 2, Material.PUENTE));
        } else if (off > PriestellaPlan.RADIAL_HALF + 2) {
            int arc = (int) Math.floor(Math.atan2(v + 0.5, u + 0.5) * start);
            boolean quay = r < start + 4, jetty = r < start + 15 && Math.floorMod(arc, 16) < 3;
            if (quay || jetty) out.add(new Span(bed + 1, DOCK, Material.MUELLE));
        }
    }
}
