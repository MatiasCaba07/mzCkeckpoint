package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Facing;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Material;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Span;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Parcel;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;
import java.util.List;

/**
 * Lo que no son casas (sin clases de Minecraft): las parcelas reservadas se reparten entre fuentes, jardines, mercados, terrazas,
 * torres, galerias, almacenes, monumentos, patios, huertos y juegos, segun el distrito; farolas en las calles y gondolas en los canales.
 */
final class PriestellaVariety {
    private PriestellaVariety() {}

    private enum Kind { FUENTE, JARDIN, MERCADO, TERRAZA, TORRE, GALERIA, ALMACEN, MONUMENTO, PATIO, HUERTO, JUEGOS }

    /** 1.º posadas y comercio; 2.º comercio y oficinas; 3.º y 4.º residenciales. */
    private static final Kind[][] KINDS = {
        {Kind.MERCADO, Kind.TERRAZA, Kind.FUENTE, Kind.TORRE, Kind.GALERIA, Kind.JARDIN, Kind.TERRAZA, Kind.MERCADO},
        {Kind.MERCADO, Kind.ALMACEN, Kind.GALERIA, Kind.TORRE, Kind.MONUMENTO, Kind.TERRAZA, Kind.ALMACEN, Kind.FUENTE},
        {Kind.PATIO, Kind.JARDIN, Kind.FUENTE, Kind.MONUMENTO, Kind.TORRE, Kind.HUERTO, Kind.PATIO, Kind.JARDIN},
        {Kind.JARDIN, Kind.JUEGOS, Kind.FUENTE, Kind.PATIO, Kind.HUERTO, Kind.TORRE, Kind.JARDIN, Kind.JUEGOS}};

    private static final Material[] FLOWERS = {Material.FLOR_ROJA, Material.FLOR_AMARILLA, Material.FLOR_AZUL};

    static void parcel(int x, int z, Parcel p, int floor, double r, double a, List<Span> out) {
        int hash = Math.floorMod(PriestellaPlan.hash(p.zone().ordinal(), p.district(), p.row(), p.index() + 77), 1 << 16);
        Kind kind = KINDS[p.district() - 1][hash % 8];
        double front = r - p.r0(), back = p.r1() - r, left = (a - p.a0()) * r, right = (p.a1() - a) * r;
        double edge = Math.min(Math.min(front, back), Math.min(left, right));
        double cx = (left - right) / 2, cz = (front - back) / 2;   // desde el centro, a lo largo de la calle y en fondo
        double halfW = (left + right) / 2, halfD = (front + back) / 2;
        double cr = (p.r0() + p.r1()) / 2, ca = (p.a0() + p.a1()) / 2;
        int dx = x - (int) Math.floor(cr * Math.cos(ca)), dz = z - (int) Math.floor(cr * Math.sin(ca));   // para piezas sueltas
        if (kind == Kind.TORRE && p.front() < 8) kind = Kind.JARDIN;
        int color = hash / 8 % 3;
        switch (kind) {
            case FUENTE -> {
                double d = Math.hypot(cx, cz), radius = Math.min(halfW, halfD) - 1.6;
                out.add(new Span(floor, floor, Material.PLAZA));
                if (d < 0.8) {
                    out.add(new Span(floor + 1, floor + 3, Material.REMATE));
                    out.add(new Span(floor + 4, floor + 4, Material.LUZ));
                } else if (d < radius) out.add(new Span(floor + 1, floor + 1, Material.AGUA));
                else if (d < radius + 1.2) out.add(new Span(floor + 1, floor + 1, Material.PUENTE));
                else if (Math.abs(cz) > radius + 2.5 && Math.abs(cz) < radius + 3.5) out.add(new Span(floor + 1, floor + 1, FLOWERS[color]));
            }
            case JARDIN -> {
                boolean path = Math.abs(cx) < 1;
                out.add(new Span(floor, floor, path ? Material.GRAVA : Material.CESPED));
                if (path) return;
                if (edge < 1) out.add(new Span(floor + 1, floor + 1, Material.SETO));
                else if (edge < 2.2) out.add(new Span(floor + 1, floor + 1, FLOWERS[(int) (front / 2) % 3]));
                else tree(Math.abs(cx) - Math.min(2.5, halfW - 1.5), Math.abs(cz) - halfD / 2, floor, out);
            }
            case MERCADO -> {
                out.add(new Span(floor, floor, Material.PLAZA));
                int row = (int) Math.floor(front) % 5;
                if (Math.abs(cx) < 0.8 || edge < 0.5 || front > halfD * 2 - 1) return;   // pasillo
                Material awning = color == 0 ? Material.TOLDO_ROJO : color == 1 ? Material.TOLDO_AZUL : Material.LANA;
                if (row == 1) out.add(new Span(floor + 1, floor + 1, Material.MADERA));   // mostrador
                else if (row == 3) out.add(new Span(floor + 1, floor + 1 + Math.floorMod(x + z, 2), Material.MADERA_OSCURA));   // cajones
                if (row >= 1 && row <= 3) {
                    if (row == 2 && edge < 1.5) out.add(new Span(floor + 1, floor + 3, Material.POSTE));
                    out.add(new Span(floor + 4, floor + 4, (int) Math.floor(left) % 2 == 0 ? awning : Material.LANA));
                }
            }
            case TERRAZA -> {
                out.add(new Span(floor, floor, Material.MADERA_CLARA));
                if (edge < 1) {
                    if (front >= 1 && Math.floorMod(x + z, 2) == 0) out.add(new Span(floor + 1, floor + 1, Material.SETO));
                    return;
                }
                int mx = Math.floorMod(dx, 4), mz = Math.floorMod(dz, 4);
                if (mx == 1 && mz == 1) out.add(new Span(floor + 1, floor + 1, Material.LOSA));   // mesa
                else if (mz == 1 && (mx == 0 || mx == 2)) out.add(new Span(floor + 1, floor + 1, Material.SILLA, mx == 0 ? Facing.OESTE : Facing.ESTE));
                if (Math.abs(mx - 1) <= 1 && Math.abs(mz - 1) <= 1)
                    out.add(new Span(floor + 4, floor + 4, color == 0 ? Material.TOLDO_ROJO : color == 1 ? Material.TOLDO_AZUL : Material.LANA));
                if (mx == 1 && mz == 1) out.add(new Span(floor + 2, floor + 3, Material.POSTE));
            }
            case TORRE -> tower(dx, dz, floor, 17 + hash / 24 % 9, -Math.cos(ca), -Math.sin(ca), color, out);
            case GALERIA -> {
                out.add(new Span(floor, floor, Material.CAMINO));
                boolean column = edge < 1 && (int) Math.floor(front + left) % 3 == 0;
                if (column) out.add(new Span(floor + 1, floor + 4, Material.REMATE));
                else if (Math.abs(cx) < 1 && Math.abs(cz) < halfD - 3 && (int) Math.floor(front) % 4 < 2)
                    out.add(new Span(floor + 1, floor + 1, Material.MADERA));
                int rise = (int) Math.min(3, Math.floor(Math.min(left, right)));
                out.add(new Span(floor + 5 + rise, floor + 5 + rise, color == 0 ? Material.TEJA_VERDE : color == 1 ? Material.TEJA_GRANATE : Material.TEJA_VIOLETA));
                if (edge < 1) out.add(new Span(floor + 5, floor + 5, Material.REMATE));
            }
            case ALMACEN -> {   // cobertizo abierto a la calle, con pilas de carga
                out.add(new Span(floor, floor, Material.GRAVA));
                boolean wall = (back < 1 || Math.min(left, right) < 1) && front > 2;
                if (wall) out.add(new Span(floor + 1, floor + 5, Material.MADERA_OSCURA));
                else if (front < 1) {
                    if (Math.min(left, right) < 1) out.add(new Span(floor + 1, floor + 5, Material.TRONCO));
                } else if (front > 3 && Math.abs(cx) > 0.8)
                    out.add(new Span(floor + 1, floor + 1 + Math.floorMod(PriestellaPlan.hash(x / 2, z / 2, 3, 0), 3),
                        Math.floorMod(x / 2 + z / 2, 2) == 0 ? Material.MADERA_CLARA : Material.MADERA));
                out.add(new Span(floor + 6, floor + 6, Material.TEJA_OSCURA));
            }
            case MONUMENTO -> {
                out.add(new Span(floor, floor, edge < 1.5 ? Material.CESPED : Material.PLAZA));
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                if (m == 0) {
                    out.add(new Span(floor + 1, floor + 9, Material.REMATE));
                    out.add(new Span(floor + 10, floor + 10, Material.CRISTAL));
                } else if (m == 1) out.add(new Span(floor + 1, floor + 2, Material.PUENTE));
                else if (edge < 1) out.add(new Span(floor + 1, floor + 1, FLOWERS[color]));
                else if (m == 3 && Math.abs(dx) == Math.abs(dz)) {
                    out.add(new Span(floor + 1, floor + 3, Material.POSTE_VERDE));
                    out.add(new Span(floor + 4, floor + 4, Material.FAROL));
                }
            }
            case PATIO -> {   // pozo, barriles y ropa tendida
                out.add(new Span(floor, floor, Material.ARENA));
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                if (m <= 1) {
                    if (m == 1) out.add(new Span(floor + 1, floor + 1, Material.BANDA));
                    else out.add(new Span(floor, floor, Material.AGUA));
                    if (m == 1 && Math.abs(dx) == 1 && Math.abs(dz) == 1) out.add(new Span(floor + 2, floor + 3, Material.POSTE));
                    out.add(new Span(floor + 4, floor + 4, Material.TEJA_ROJA));
                } else if (Math.abs(Math.abs(cz) - (halfD - 3)) < 0.5 && edge >= 1) {
                    if (Math.min(left, right) < 2) out.add(new Span(floor + 1, floor + 3, Material.POSTE));
                    else out.add(new Span(floor + 3, floor + 3, (int) left % 3 == 0 ? Material.TOLDO_ROJO : (int) left % 3 == 1 ? Material.LANA : Material.TOLDO_AZUL));
                } else if (edge < 1 && front > 2 && Math.floorMod(x * 3 + z, 4) == 0) out.add(new Span(floor + 1, floor + 1, Material.MADERA_OSCURA));
            }
            case HUERTO -> {
                if (edge < 1) {
                    out.add(new Span(floor, floor, Material.CAMINO));
                    if (front > 1) out.add(new Span(floor + 1, floor + 1, Material.POSTE));
                } else if ((int) Math.floor(left) % 3 == 0) out.add(new Span(floor, floor, Material.AGUA));
                else {
                    out.add(new Span(floor, floor, Material.TIERRA));
                    if ((int) Math.floor(front) % 4 != 0) out.add(new Span(floor + 1, floor + 1, (int) Math.floor(front) % 4 == 2 ? Material.SETO : FLOWERS[color]));
                }
            }
            case JUEGOS -> {
                boolean sand = Math.abs(cx) < 2.5 && cz > 1 && cz < halfD - 1.5;
                out.add(new Span(floor, floor, sand ? Material.ARENA : Material.CESPED));
                if (edge < 1) {
                    if (Math.abs(cx) > 1) out.add(new Span(floor + 1, floor + 1, Material.SETO));
                } else if (dz == -3 && Math.abs(dx) <= 2) {   // columpios
                    if (Math.abs(dx) == 2) out.add(new Span(floor + 1, floor + 3, Material.POSTE));
                    else out.add(new Span(floor + 1, floor + 1, Material.LOSA));
                    out.add(new Span(floor + 4, floor + 4, Material.MADERA));
                } else if (edge < 2 && (int) front % 4 == 2) out.add(new Span(floor + 1, floor + 1, Material.SILLA, Facing.SUR));
            }
        }
    }

    /** Torre de 5 x 5 con puerta, escalera de mano y mirador con farol; corta la linea de tejados. */
    private static void tower(int dx, int dz, int floor, int height, double ux, double uz, int color, List<Span> out) {
        int m = Math.max(Math.abs(dx), Math.abs(dz)), top = floor + height;
        out.add(new Span(floor, floor, m <= 2 ? Material.MADERA : Material.PLAZA));
        if (m > 2) return;
        // puerta al oeste, norte o sur (al este esta la escalera)
        Facing door = Math.abs(uz) > Math.abs(ux) ? uz > 0 ? Facing.SUR : Facing.NORTE : ux < 0 ? Facing.OESTE : uz > 0 ? Facing.SUR : Facing.NORTE;
        boolean atDoor = door == Facing.OESTE ? dx == -2 && dz == 0 : door == Facing.SUR ? dz == 2 && dx == 0 : dz == -2 && dx == 0;
        if (m == 2) {
            Material wall = color == 0 ? Material.MURO_CALIZA : color == 1 ? Material.MURO_CREMA : Material.MURO_OCRE;
            boolean slit = dx == 0 || dz == 0;
            int y = floor + 1;
            if (atDoor) {
                out.add(new Span(y, y, Material.PUERTA, door));
                out.add(new Span(y + 1, y + 1, Material.PUERTA_ALTA, door));
                y += 2;
            }
            for (int w = floor + 6; slit && w + 2 < top - 5; w += 6) {
                out.add(new Span(y, w - 1, wall));
                out.add(new Span(w, w + 1, Material.VENTANA));
                y = w + 2;
            }
            out.add(new Span(y, top - 4, wall));
            if (Math.abs(dx) == 2 && Math.abs(dz) == 2) out.add(new Span(top - 3, top, Material.REMATE));
            else out.add(new Span(top, top, Material.REMATE));   // arcos del mirador
            if (Math.abs(dx) != 2 || Math.abs(dz) != 2) out.add(new Span(top - 3, top - 3, Material.BARANDA));
        } else if (dx == 1 && dz == 0) out.add(new Span(floor + 1, top - 3, Material.ESCALERA_MANO, Facing.OESTE));
        else {
            out.add(new Span(top - 4, top - 4, Material.MADERA));
            if (m == 0) out.add(new Span(top - 1, top - 1, Material.FAROL));
        }
        if (dx == -1 && dz == -1) out.add(new Span(floor, floor, Material.LUZ));
        Material roof = color == 0 ? Material.TEJA_VERDE : color == 1 ? Material.TEJA_GRANATE : Material.TEJA_VIOLETA;
        out.add(new Span(top + 1, top + 1 + (2 - m) * 3, roof));
        if (m == 0) out.add(new Span(top + 8, top + 9, Material.REMATE));
    }

    /** Farolas en el medio de las calles entre filas de casas. */
    static void street(int x, int z, Zone zone, double r, double a, List<Span> out) {
        int rows = PriestellaPlan.rows(zone);
        double first = zone == Zone.CENTRO ? PriestellaPlan.CENTER_GARDEN : zone.r0 + PriestellaPlan.QUAY;
        double depth = zone == Zone.CENTRO ? PriestellaPlan.CENTER_DEPTH
            : (zone.r1 - zone.r0 - 2.0 * PriestellaPlan.QUAY - (rows - 1) * PriestellaPlan.STREET) / rows;
        double step = depth + PriestellaPlan.STREET;
        for (int row = 1; row < rows; row++) {
            double mid = first + row * step - PriestellaPlan.STREET / 2.0, along = a * mid;
            if (Math.abs(r - mid) >= 0.6 || Math.abs(along - 16 * Math.round(along / 16)) >= 0.6) continue;
            for (var s : PriestellaShelters.ALL) if (Math.abs(x - s.x()) < 14 && Math.abs(z - s.z()) < 6) return;
            out.add(new Span(zone.floor + 1, zone.floor + 3, Material.POSTE));
            out.add(new Span(zone.floor + 4, zone.floor + 4, Material.FAROL));
            return;
        }
    }

    /** Gondolas amarradas a las orillas de los canales, una cada 34 bloques. */
    static void gondola(int u, double r, double a, Zone zone, List<Span> out) {
        if (Math.abs(u) < PriestellaBuild.CANAL_BRIDGE_X + 8) return;
        boolean inner = r - zone.r0 < zone.r1 - r;
        double off = Math.abs(r - (inner ? zone.r0 + 2.5 : zone.r1 - 2.5));
        double along = a * r + (inner ? 0 : 17), s = Math.abs(along - 34 * Math.round(along / 34) );
        if (s > 4 || off > (s > 2.5 ? 0.6 : 1.3)) return;
        int y = zone.water;
        out.add(new Span(y, y, Material.MADERA_OSCURA));
        if (s > 3) out.add(new Span(y + 1, y + 1, Material.MADERA_OSCURA));   // proa y popa levantadas
        else if (s < 0.6) out.add(new Span(y + 1, y + 1, Material.TOLDO_ROJO));   // asiento
    }

    private static void tree(double dx, double dz, int ground, List<Span> out) {
        double d = Math.hypot(dx, dz);
        if (d < 0.6) {
            out.add(new Span(ground + 1, ground + 3, Material.TRONCO));
            out.add(new Span(ground + 4, ground + 6, Material.HOJAS));
        } else if (d <= 1.5) out.add(new Span(ground + 3, ground + 6, Material.HOJAS));
        else if (d <= 2.3) out.add(new Span(ground + 4, ground + 5, Material.HOJAS));
    }
}
