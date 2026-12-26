package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Facing;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Lot;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Material;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Span;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * P6: los dos edificios con interior recorrible (sin clases de Minecraft): la puerta con su torre de control y la Compañia Muse.
 * Se dibujan bloque a bloque y se entregan como tramos por columna; en su huella sustituyen a lo generico.
 */
public final class PriestellaInteriors {
    private PriestellaInteriors() {}

    /** Las cuatro puertas (marco local): dos bastiones con escalera y la torre sobre el arco. */
    public static final Lot GATE = new Lot(-23, 22, 796, 815);
    /** Compañia Muse, en el tercer anillo, del lado del 2.º distrito. */
    public static final Lot MUSE = PriestellaBuild.MUSE_LOT;
    /** Alturas del bloque de suelo de cada planta. */
    public static final int[] TOWER_FLOORS = {88, 96, 104, 112};
    public static final int[] MUSE_FLOORS = {61, 67, 73, 79};
    public static final int MUSE_ROOF = 85;

    private record Cell(Material material, Facing facing) {}

    private static final Map<Long, List<Span>> GATE_COLUMNS = new HashMap<>(), MUSE_COLUMNS = new HashMap<>();
    static {
        gate().into(GATE_COLUMNS);
        company().into(MUSE_COLUMNS);
    }

    /** Tramos de la puerta en el marco local de cualquiera de las cuatro vias, o null. */
    static List<Span> gate(int u, int v) { return GATE_COLUMNS.get(key(u, v)); }

    /** Tramos de la Compañia Muse en coordenadas del mundo, o null. */
    static List<Span> company(int x, int z) { return MUSE_COLUMNS.get(key(x, z)); }

    private static long key(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }

    /** Lienzo de bloques de una huella. */
    private static final class Canvas {
        private final Map<Long, Map<Integer, Cell>> cells = new HashMap<>();
        private final boolean mirror;

        Canvas(Lot lot, boolean mirror) {
            this.mirror = mirror;
            for (int x = lot.x0(); x <= lot.x1(); x++)
                for (int z = lot.z0(); z <= lot.z1(); z++) cells.put(key(x, z), new HashMap<>());
        }

        private Canvas(Map<Long, Map<Integer, Cell>> shared) {
            mirror = false;
            shared.forEach(cells::put);
        }

        Canvas unmirrored() { return new Canvas(cells); }

        void fill(int x0, int x1, int y0, int y1, int z0, int z1, Material m, Facing f) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++)
                    for (int side = 0; side < (mirror ? 2 : 1); side++) {
                        var column = cells.get(key(side == 0 ? x : -1 - x, z));
                        for (int y = y0; y <= y1; y++) {
                            if (m == null) column.remove(y);
                            else column.put(y, new Cell(m, f));
                        }
                    }
        }

        void fill(int x0, int x1, int y0, int y1, int z0, int z1, Material m) { fill(x0, x1, y0, y1, z0, z1, m, Facing.NINGUNO); }

        void clear(int x0, int x1, int y0, int y1, int z0, int z1) { fill(x0, x1, y0, y1, z0, z1, null); }

        void put(int x, int y, int z, Material m) { fill(x, x, y, y, z, z, m); }

        void into(Map<Long, List<Span>> out) {
            cells.forEach((k, column) -> {
                List<Span> spans = new ArrayList<>();
                Cell last = null;
                int from = 0, to = 0;
                for (int y : column.keySet().stream().sorted().toList()) {
                    Cell c = column.get(y);
                    if (last != null && c.equals(last) && y == to + 1) { to = y; continue; }
                    if (last != null) spans.add(new Span(from, to, last.material(), last.facing()));
                    last = c;
                    from = to = y;
                }
                if (last != null) spans.add(new Span(from, to, last.material(), last.facing()));
                out.put(k, List.copyOf(spans));
            });
        }
    }

    /** Se dibuja la mitad este (x >= 0) y se refleja. */
    private static Canvas gate() {
        Canvas c = new Canvas(GATE, true);
        int walk = TOWER_FLOORS[0], street = Zone.ANILLO_4.floor, top = PriestellaBuild.BASTION_TOP;

        // arco sobre los cauces y macizo hasta el adarve
        for (int x = 0; x <= 10; x++) c.fill(x, x, PriestellaBuild.GATE_TOP - Math.max(0, x - 6) + 1, walk, 800, 815, Material.MURALLA);

        // bastion: cascara, escalera de dos tramos hasta el adarve, sala y terraza
        c.fill(11, 22, street + 1, top, 796, 815, Material.MURALLA);
        c.fill(11, 22, walk - 5, walk - 5, 815, 815, Material.BANDA);
        c.clear(13, 20, street + 1, top - 1, 798, 813);
        c.fill(13, 20, walk, walk, 798, 813, Material.MURALLA);
        for (int i = 0; i < 12; i++) {
            c.fill(13, 15, street + 1, street + i, 801 + i, 801 + i, Material.MURALLA);
            c.fill(13, 15, street + 1 + i, street + 1 + i, 801 + i, 801 + i, Material.PELDANO, Facing.SUR);
        }
        int landing = street + 12;
        c.fill(13, 20, landing, landing, 813, 813, Material.MURALLA);
        c.clear(18, 20, walk, walk, 802, 812);
        for (int i = 0; i < walk - landing; i++)
            c.fill(18, 20, landing + 1 + i, landing + 1 + i, 812 - i, 812 - i, Material.PELDANO, Facing.NORTE);
        c.clear(17, 19, street + 1, street + 3, 796, 797);      // entrada desde la calle
        c.clear(21, 22, walk + 1, walk + 3, 810, 813);          // salida al adarve
        for (int z = 799; z <= 813; z += 6) {
            c.put(20, landing, z, Material.LUZ);
            c.put(12, street + 4, z, Material.LUZ);
            c.put(12, street + 10, z, Material.LUZ);
            c.put(12, walk - 4, z, Material.LUZ);
            c.put(21, walk - 4, z, Material.LUZ);
            c.put(14, walk, z, Material.LUZ);
            c.put(21, street + 4, z, Material.LUZ);
            c.put(16, top, z, Material.LUZ);
        }
        for (int x = 14; x <= 20; x += 6) c.fill(x, x, walk + 4, walk + 5, 796, 797, Material.VENTANA);
        c.fill(13, 13, walk + 1, walk + 3, 812, 813, Material.LIBRERO);
        for (int x = 11; x <= 22; x++)
            if (x % 4 < 2) {
                c.fill(x, x, top + 1, top + 1, 796, 796, Material.MURALLA);
                c.fill(x, x, top + 1, top + 1, 815, 815, Material.MURALLA);
            }

        // torre: cuatro plantas sobre el arco, con la sala de los cristales arriba
        int roof = PriestellaBuild.TOWER_TOP;
        c.fill(0, 10, walk + 1, roof, 800, 815, Material.MURALLA);
        c.clear(0, 8, walk + 1, roof - 1, 802, 813);
        for (int f = 1; f < TOWER_FLOORS.length; f++) c.fill(0, 8, TOWER_FLOORS[f], TOWER_FLOORS[f], 802, 813, Material.MADERA);
        for (int f = 0; f < TOWER_FLOORS.length; f++) {
            int y = TOWER_FLOORS[f];
            for (int x = 1; x <= 6; x += 5) {
                c.fill(x, x + 1, y + 3, y + 5, 800, 801, Material.VENTANA);
                c.fill(x, x + 1, y + 3, y + 5, 814, 815, Material.VENTANA);
            }
            for (int z = 804; z <= 812; z += 8) {
                c.put(9, y + 3, z, Material.LUZ);
                c.put(3, y, z, Material.LUZ);
            }
        }
        c.clear(9, 12, walk + 1, walk + 4, 806, 809);           // puerta hacia el bastion
        for (int z = 803; z <= 815; z += 4)
            for (int x = 2; x <= 10; x += 4) c.put(x, roof, z, Material.LUZ);

        // agujas y cristal
        for (int x = 0; x <= 10; x++)
            for (int z = 800; z <= 815; z++) {
                int inset = Math.min(10 - x, Math.min(z - 800, 815 - z));
                c.fill(x, x, roof + 1, roof + 1 + inset * 3, z, z, Material.AGUJA);
            }
        c.fill(0, 0, roof + 23, roof + 27, 807, 808, Material.CRISTAL);

        // escaleras de la torre: no van reflejadas
        Canvas whole = c.unmirrored();
        for (int f = 0; f + 1 < TOWER_FLOORS.length; f++) {
            int base = TOWER_FLOORS[f];
            boolean north = f % 2 == 0;
            int z0 = north ? 802 : 812, z1 = z0 + 1;
            for (int i = 0; i < 8; i++) {
                int x = north ? -8 + i : 7 - i;
                if (i < 7) whole.clear(x, x, base + 8, base + 8, z0, z1);
                whole.fill(x, x, base + 1 + i, base + 1 + i, z0, z1, Material.PELDANO, north ? Facing.ESTE : Facing.OESTE);
            }
        }
        // mesa de mapas, estantes y el gran cristal que regula las compuertas
        whole.fill(-3, 2, walk + 1, walk + 1, 807, 808, Material.MADERA);
        whole.fill(-9, -9, TOWER_FLOORS[1] + 1, TOWER_FLOORS[1] + 3, 805, 810, Material.LIBRERO);
        whole.fill(-3, 2, TOWER_FLOORS[1] + 1, TOWER_FLOORS[1] + 1, 807, 808, Material.MADERA);
        whole.fill(-2, 1, TOWER_FLOORS[2] + 1, TOWER_FLOORS[2] + 1, 806, 809, Material.ALFOMBRA);
        int crystal = TOWER_FLOORS[3];
        whole.fill(-2, 1, crystal + 1, crystal + 1, 806, 809, Material.BANDA);
        whole.fill(-1, 0, crystal + 2, crystal + 5, 807, 808, Material.CRISTAL);
        whole.put(-2, crystal + 2, 806, Material.LUZ);
        whole.put(1, crystal + 2, 809, Material.LUZ);
        return c;
    }

    private static Canvas company() {
        Canvas c = new Canvas(MUSE, false);
        int x0 = MUSE.x0(), x1 = MUSE.x1(), z0 = MUSE.z0(), z1 = MUSE.z1(), street = MUSE_FLOORS[0];

        // masa de piedra con pilastras, cornisas y ventanas
        c.fill(x0, x1, street + 1, MUSE_ROOF, z0, z1, Material.MURO_CALIZA);
        c.clear(x0 + 2, x1 - 2, street + 1, MUSE_ROOF - 1, z0 + 2, z1 - 2);
        for (int f = 1; f < MUSE_FLOORS.length; f++) c.fill(x0 + 2, x1 - 2, MUSE_FLOORS[f], MUSE_FLOORS[f], z0 + 2, z1 - 2, Material.MADERA);
        for (int y : new int[] {MUSE_FLOORS[1], MUSE_FLOORS[2], MUSE_FLOORS[3], MUSE_ROOF}) {
            c.fill(x0, x1, y, y, z0, z0, Material.BANDA);
            c.fill(x0, x1, y, y, z1, z1, Material.BANDA);
            c.fill(x0, x0, y, y, z0, z1, Material.BANDA);
            c.fill(x1, x1, y, y, z0, z1, Material.BANDA);
        }
        for (int floor : MUSE_FLOORS) {
            for (int x = x0 + 4; x <= x1 - 5; x += 6) {
                c.fill(x, x + 1, floor + 2, floor + 4, z0, z0 + 1, Material.VENTANA);
                c.fill(x, x + 1, floor + 2, floor + 4, z1 - 1, z1, Material.VENTANA);
            }
            for (int z = z0 + 4; z <= z1 - 5; z += 6) c.fill(x1 - 1, x1, floor + 2, floor + 4, z, z + 1, Material.VENTANA);
            // luz en el suelo y en los muros
            for (int x = x0 + 3; x <= x1 - 3; x += 7)
                for (int z = z0 + 3; z <= z1 - 3; z += 7) c.put(x, floor == street ? MUSE_FLOORS[1] : floor, z, Material.LUZ);
            for (int z = z0 + 5; z <= z1 - 5; z += 7) c.put(x0 + 1, floor + 3, z, Material.LUZ);
        }
        for (int x = x0 + 3; x <= x1 - 3; x += 7)
            for (int z = z0 + 3; z <= z1 - 3; z += 7) c.put(x, MUSE_ROOF, z, Material.LUZ);
        // tejado a cuatro aguas
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                int h = Math.min(6, Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z)));
                if (h > 0) c.fill(x, x, MUSE_ROOF + 1, MUSE_ROOF + h, z, z, Material.TEJA_GRANATE);
            }

        // puerta grande hacia el canal
        int mid = (z0 + z1) / 2;
        c.clear(x1 - 1, x1, street + 1, street + 4, mid - 2, mid + 1);
        c.fill(x1, x1, street + 5, street + 5, mid - 3, mid + 2, Material.REMATE);

        c.fill(x1 - 1, x1 - 1, street + 5, street + 5, mid, mid, Material.LUZ);
        c.put(x1 - 2, street, mid, Material.LUZ);
        c.put(x1 - 2, street, mid - 8, Material.LUZ);
        c.put(x1 - 2, street, mid + 7, Material.LUZ);

        for (int z = z0 + 5; z <= z1 - 3; z += 5)
            for (int x = x0 + 5; x <= x1 - 4; x += 4) c.put(x, street, z, Material.LUZ);
        c.put(x1 - 9, street, z1 - 2, Material.LUZ);
        c.put(x1 - 9, street, z1 - 4, Material.LUZ);

        // planta baja: recepcion, bancos de espera, columnas y mercancia
        int y = street + 1;
        c.fill(x1 - 12, x1 - 12, y, y, mid - 6, mid + 5, Material.MADERA);
        c.fill(x1 - 14, x1 - 14, y, y, mid - 3, mid - 3, Material.SILLA, Facing.OESTE);
        c.fill(x1 - 14, x1 - 14, y, y, mid + 2, mid + 2, Material.SILLA, Facing.OESTE);
        c.fill(x1 - 7, x1 - 3, y, y, z0 + 2, z0 + 2, Material.SILLA, Facing.NORTE);
        c.fill(x1 - 7, x1 - 3, y, y, z1 - 2, z1 - 2, Material.SILLA, Facing.SUR);
        c.fill(x1 - 11, x1 - 3, y, y, mid - 2, mid + 1, Material.ALFOMBRA);
        for (int x : new int[] {x0 + 14, x1 - 9})
            for (int z : new int[] {z0 + 7, z1 - 7}) c.fill(x, x, y, MUSE_FLOORS[1] - 1, z, z, Material.REMATE);
        c.fill(x0 + 16, x0 + 19, y, y + 1, z0 + 2, z0 + 3, Material.MADERA);
        c.fill(x0 + 16, x0 + 17, y, y, z1 - 3, z1 - 2, Material.MADERA);

        // primera: oficinas con escritorio, silla y estante
        y = MUSE_FLOORS[1] + 1;
        for (int x = x0 + 14; x <= x1 - 5; x += 7)
            for (int z : new int[] {z0 + 6, z0 + 13, z1 - 11, z1 - 5}) {
                c.fill(x, x + 2, y, y, z, z, Material.MADERA);
                c.fill(x + 1, x + 1, y, y, z + 1, z + 1, Material.SILLA, Facing.SUR);
                c.put(x, y + 1, z, Material.FAROL);
            }
        c.fill(x1 - 2, x1 - 2, y, y + 2, z0 + 2, z0 + 3, Material.LIBRERO);

        // segunda: archivo y sala de reuniones
        y = MUSE_FLOORS[2] + 1;
        for (int x = x0 + 14; x <= x0 + 23; x += 3) {
            c.fill(x, x, y, y + 2, z0 + 3, mid - 3, Material.LIBRERO);
            c.fill(x, x, y, y + 2, mid + 2, z1 - 3, Material.LIBRERO);
        }
        c.fill(x1 - 9, x1 - 7, y, y, mid - 6, mid + 5, Material.MADERA);
        c.fill(x1 - 11, x1 - 11, y, y, mid - 5, mid + 4, Material.SILLA, Facing.OESTE);
        c.fill(x1 - 5, x1 - 5, y, y, mid - 5, mid + 4, Material.SILLA, Facing.ESTE);

        // tercera: despacho del dueño y salon
        y = MUSE_FLOORS[3] + 1;
        c.fill(x0 + 20, x1 - 3, y, y, z0 + 3, z1 - 3, Material.ALFOMBRA);
        c.fill(x1 - 7, x1 - 7, y, y, mid - 3, mid + 2, Material.MADERA);
        c.fill(x1 - 5, x1 - 5, y, y, mid, mid, Material.SILLA, Facing.ESTE);
        c.put(x1 - 7, y + 1, mid - 3, Material.FAROL);
        c.fill(x1 - 2, x1 - 2, y, y + 3, mid - 8, mid - 4, Material.LIBRERO);
        c.fill(x1 - 2, x1 - 2, y, y + 3, mid + 3, mid + 7, Material.LIBRERO);
        c.fill(x0 + 22, x0 + 25, y, y, z0 + 4, z0 + 4, Material.SILLA, Facing.NORTE);
        c.fill(x0 + 22, x0 + 25, y, y, z0 + 7, z0 + 7, Material.SILLA, Facing.SUR);
        c.fill(x0 + 23, x0 + 24, y, y, z0 + 5, z0 + 6, Material.LANA);

        // escalera al oeste, alternando los dos huecos
        int zs = z0 + 6;
        for (int f = 0; f + 1 < MUSE_FLOORS.length; f++) {
            int base = MUSE_FLOORS[f];
            boolean south = f % 2 == 0;
            int ax = south ? x0 + 3 : x0 + 7, bx = ax + 2;
            for (int i = 0; i < 6; i++) {
                int z = south ? zs + i : zs + 7 - i;
                if (i < 5) c.clear(ax, bx, base + 6, base + 6, z, z);
                c.fill(ax, bx, base + 1 + i, base + 1 + i, z, z, Material.PELDANO, south ? Facing.SUR : Facing.NORTE);
            }
        }
        return c;
    }
}
