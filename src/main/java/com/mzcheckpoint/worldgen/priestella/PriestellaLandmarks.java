package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Facing;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Lot;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Material;
import com.mzcheckpoint.worldgen.priestella.PriestellaBuild.Span;
import com.mzcheckpoint.worldgen.priestella.PriestellaInteriors.Canvas;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Edificios emblematicos en coordenadas del mundo (sin clases de Minecraft): Torres del Tiempo, Ayuntamiento, iglesia, posada Pluma de Agua
 * y los palacios de la plaza. Aspecto segun las capturas y descripciones del usuario; medidas propias.
 */
public final class PriestellaLandmarks {
    private PriestellaLandmarks() {}

    private static final Map<Long, List<Span>> COLUMNS = new HashMap<>();
    static List<Span> column(int x, int z) { return COLUMNS.get(((long) x << 32) | (z & 0xffffffffL)); }

    /** Columna cuadrada centrada: cascara de grosor 1 o maciza. */
    private static void square(Canvas c, int cx, int cz, int half, int y0, int y1, Material m, boolean hollow) {
        if (!hollow) { c.fill(cx - half, cx + half, y0, y1, cz - half, cz + half, m); return; }
        c.fill(cx - half, cx + half, y0, y1, cz - half, cz - half, m);
        c.fill(cx - half, cx + half, y0, y1, cz + half, cz + half, m);
        c.fill(cx - half, cx - half, y0, y1, cz - half, cz + half, m);
        c.fill(cx + half, cx + half, y0, y1, cz - half, cz + half, m);
    }

    /** Bloque en el centro de cada cara, o desplazado a lo largo de ella. */
    private static void faces(Canvas c, int cx, int cz, int half, int off, int y0, int y1, Material m) {
        c.fill(cx + off, cx + off, y0, y1, cz - half, cz - half, m);
        c.fill(cx + off, cx + off, y0, y1, cz + half, cz + half, m);
        c.fill(cx - half, cx - half, y0, y1, cz + off, cz + off, m);
        c.fill(cx + half, cx + half, y0, y1, cz + off, cz + off, m);
    }

    private static void crenels(Canvas c, int cx, int cz, int half, int y) {
        for (int i = -half; i <= half; i += 2) faces(c, cx, cz, half, i, y, y, Material.MURO_CREMA);
    }

    /** Altura del suelo de la sala alta sobre la plaza. */
    public static final int TOWER_ROOM = 40;

    private static Canvas timeTower(Lot lot) {
        Canvas c = new Canvas(lot, false);
        int cx = (lot.x0() + lot.x1()) / 2, cz = (lot.z0() + lot.z1()) / 2, base = Zone.ANILLO_1.floor;
        // zocalo, fuste, cuerpo volado con arcos apuntados y cuerpo del reloj
        for (int h = 5; h <= 7; h++) square(c, cx, cz, h, base + 1, base + 6, Material.MURO_CREMA, true);
        square(c, cx, cz, 7, base + 6, base + 6, Material.REMATE, true);
        for (int off = -4; off <= 4; off += 4) faces(c, cx, cz, 7, off, base + 2, base + 4, Material.MURO_CALIZA);
        square(c, cx, cz, 5, base + 1, base + 29, Material.MURO_CREMA, true);
        square(c, cx, cz, 5, base + 30, base + TOWER_ROOM, Material.MURO_CREMA, true);
        square(c, cx, cz, 6, base + 31, base + TOWER_ROOM, Material.MURO_CREMA, true);
        for (int off = -4; off <= 4; off += 2) faces(c, cx, cz, 6, off, base + 33, base + 38, off % 4 == 0 ? Material.MURO_OCRE : Material.MURO_CREMA);
        crenels(c, cx, cz, 6, base + TOWER_ROOM + 1);
        square(c, cx, cz, 4, base + TOWER_ROOM + 1, base + 48, Material.MURO_CREMA, true);
        for (int off = -1; off <= 1; off++) faces(c, cx, cz, 4, off, base + 43, base + 45, Material.CRISTAL_VERDE);   // reloj de cristal
        faces(c, cx, cz, 4, 0, base + 44, base + 44, Material.LUZ);
        crenels(c, cx, cz, 4, base + 49);
        square(c, cx, cz, 4, base + 48, base + 48, Material.REMATE, false);
        // linterna y cupula
        for (int dx = -2; dx <= 2; dx += 2)
            for (int dz = -2; dz <= 2; dz += 2)
                if (dx != 0 || dz != 0) c.fill(cx + dx, cx + dx, base + 49, base + 53, cz + dz, cz + dz, Material.REMATE);
        c.fill(cx, cx, base + 49, base + 53, cz, cz, Material.CRISTAL_VERDE);
        square(c, cx, cz, 3, base + 54, base + 54, Material.REMATE, false);
        int[] dome = {2, 3, 3, 3, 2, 2, 1};
        for (int i = 0; i < dome.length; i++)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    if (Math.hypot(dx, dz) <= dome[i] + 0.3) c.put(cx + dx, base + 55 + i, cz + dz, Material.CUPULA);
        c.fill(cx, cx, base + 62, base + 66, cz, cz, Material.REMATE);

        // escalera: dos vueltas por dentro del fuste
        c.fill(cx - 3, cx + 3, base + TOWER_ROOM, base + TOWER_ROOM, cz - 3, cz + 3, Material.MADERA);
        for (int loop = 0; loop < 2; loop++) {
            int y = base + loop * 20;
            for (int i = 0; i < 5; i++) {
                int t = -2 + i;
                c.fill(cx + t, cx + t, y + 1 + i, y + 1 + i, cz - 4, cz - 3, Material.PELDANO, Facing.ESTE);
                c.fill(cx + 3, cx + 4, y + 6 + i, y + 6 + i, cz + t, cz + t, Material.PELDANO, Facing.SUR);
                c.fill(cx - t, cx - t, y + 11 + i, y + 11 + i, cz + 3, cz + 4, Material.PELDANO, Facing.OESTE);
                c.fill(cx - 4, cx - 3, y + 16 + i, y + 16 + i, cz - t, cz - t, Material.PELDANO, Facing.NORTE);
            }
            c.fill(cx + 3, cx + 4, y + 5, y + 5, cz - 4, cz - 3, Material.MADERA);
            c.fill(cx + 3, cx + 4, y + 10, y + 10, cz + 3, cz + 4, Material.MADERA);
            c.fill(cx - 4, cx - 3, y + 15, y + 15, cz + 3, cz + 4, Material.MADERA);
            c.fill(cx - 4, cx - 3, y + 20, y + 20, cz - 4, cz - 3, Material.MADERA);
        }
        c.clear(cx - 3, cx - 3, base + TOWER_ROOM, base + TOWER_ROOM, cz - 1, cz + 2);
        for (int y = base + 3; y <= base + TOWER_ROOM; y += 6) {
            faces(c, cx, cz, 5, 0, y, y, Material.LUZ);
            faces(c, cx, cz, 5, -3, y + 3, y + 3, Material.LUZ);
            faces(c, cx, cz, 5, 3, y + 3, y + 3, Material.LUZ);
        }
        c.fill(cx, cx, base + TOWER_ROOM + 1, base + TOWER_ROOM + 2, cz, cz, Material.CRISTAL_VERDE);
        c.put(cx, base + TOWER_ROOM + 3, cz, Material.LUZ);
        c.clear(cx - 1, cx + 1, base + 1, base + 3, cz + 5, cz + 7);   // puerta al sur
        return c;
    }

    /** Suelos del Ayuntamiento, de la planta baja a la quinta. */
    public static final int[] HALL_FLOORS = {49, 55, 61, 67, 73};
    public static final int HALL_ROOF = 79, CRYPT = 40;

    private static Canvas cityHall() {
        Lot l = PriestellaBuild.CITY_HALL;
        Canvas c = new Canvas(l, false);
        int x0 = l.x0(), x1 = l.x1(), z0 = l.z0(), z1 = l.z1(), ground = HALL_FLOORS[0];
        c.fill(x0, x1, ground + 1, HALL_ROOF, z0, z1, Material.MURALLA);
        c.clear(x0 + 2, x1 - 2, ground + 1, HALL_ROOF - 1, z0 + 2, z1 - 2);
        for (int f = 1; f < HALL_FLOORS.length; f++) c.fill(x0 + 2, x1 - 2, HALL_FLOORS[f], HALL_FLOORS[f], z0 + 2, z1 - 2, Material.MADERA);
        for (int floor : new int[] {55, 61, 67, 73, HALL_ROOF}) {
            c.fill(x0, x1, floor, floor, z0, z0, Material.REMATE);
            c.fill(x0, x1, floor, floor, z1, z1, Material.REMATE);
            c.fill(x0, x0, floor, floor, z0, z1, Material.REMATE);
            c.fill(x1, x1, floor, floor, z0, z1, Material.REMATE);
        }
        for (int floor : HALL_FLOORS) {
            for (int i = 4; i <= x1 - x0 - 5; i += 5) {
                c.fill(x0 + i, x0 + i + 1, floor + 2, floor + 4, z0, z0 + 1, Material.VENTANA);
                c.fill(x0 + i, x0 + i + 1, floor + 2, floor + 4, z1 - 1, z1, Material.VENTANA);
                c.fill(x0, x0 + 1, floor + 2, floor + 4, z0 + i, z0 + i + 1, Material.VENTANA);
                c.fill(x1 - 1, x1, floor + 2, floor + 4, z0 + i, z0 + i + 1, Material.VENTANA);
            }
            for (int x = x0 + 3; x <= x1 - 2; x += 6)
                for (int z = z0 + 3; z <= z1 - 2; z += 6) c.put(x, floor, z, Material.LUZ);
            for (int x : new int[] {-8, 7})
                for (int z : new int[] {-8, 7}) c.fill(x, x, floor + 1, floor + 5, z, z, Material.REMATE);   // columnas de soporte
        }
        for (int x = x0 + 3; x <= x1 - 2; x += 6)
            for (int z = z0 + 3; z <= z1 - 2; z += 6) c.put(x, HALL_ROOF, z, Material.LUZ);
        // cuatro puertas
        c.clear(-2, 1, ground + 1, ground + 4, z0, z0 + 1);
        c.clear(-2, 1, ground + 1, ground + 4, z1 - 1, z1);
        c.clear(x0, x0 + 1, ground + 1, ground + 4, -2, 1);
        c.clear(x1 - 1, x1, ground + 1, ground + 4, -2, 1);
        // cupula y antena del aparato de difusion
        for (int y = 0; y <= 10; y++)
            for (int x = -11; x <= 10; x++)
                for (int z = -11; z <= 10; z++) {
                    double d = Math.hypot(x + 0.5, z + 0.5), radius = 11 * Math.cos(y / 10.0 * Math.PI / 2);
                    if (d <= radius && d > radius - 2) c.put(x, HALL_ROOF + 1 + y, z, Material.CUPULA);
                }
        c.fill(-1, 0, HALL_ROOF + 11, HALL_ROOF + 16, -1, 0, Material.REMATE);
        c.fill(-1, 0, HALL_ROOF + 17, HALL_ROOF + 21, -1, 0, Material.CRISTAL);
        // planta baja: mostradores; tercera: mesa del Consejo de los Diez; quinta: el aparato
        c.fill(-6, 5, ground + 1, ground + 1, -6, -6, Material.MADERA);
        c.fill(-6, 5, HALL_FLOORS[2] + 1, HALL_FLOORS[2] + 1, -2, 1, Material.MADERA);
        for (int x = -6; x <= 4; x += 2) {
            c.fill(x, x, HALL_FLOORS[2] + 1, HALL_FLOORS[2] + 1, -4, -4, Material.SILLA, Facing.NORTE);
            c.fill(x, x, HALL_FLOORS[2] + 1, HALL_FLOORS[2] + 1, 3, 3, Material.SILLA, Facing.SUR);
        }
        c.fill(8, 12, HALL_FLOORS[1] + 1, HALL_FLOORS[1] + 3, -13, -13, Material.LIBRERO);
        c.fill(8, 12, HALL_FLOORS[3] + 1, HALL_FLOORS[3] + 3, -13, -13, Material.LIBRERO);
        c.fill(-3, 2, HALL_FLOORS[4] + 1, HALL_FLOORS[4] + 1, -3, 2, Material.BANDA);
        c.fill(-1, 0, HALL_FLOORS[4] + 2, HALL_FLOORS[4] + 5, -1, 0, Material.CRISTAL);
        for (int x : new int[] {-3, 2})
            for (int z : new int[] {-3, 2}) c.fill(x, x, HALL_FLOORS[4] + 2, HALL_FLOORS[4] + 3, z, z, Material.CRISTAL);
        // escaleras al oeste, alternando los dos huecos
        for (int f = 0; f + 1 < HALL_FLOORS.length; f++) {
            int base = HALL_FLOORS[f], ax = f % 2 == 0 ? x0 + 2 : x0 + 6, zs = z0 + 6;
            for (int i = 0; i < 6; i++) {
                int z = f % 2 == 0 ? zs + i : zs + 7 - i;
                if (i < 5) c.clear(ax, ax + 2, base + 6, base + 6, z, z);
                c.fill(ax, ax + 2, base + 1 + i, base + 1 + i, z, z, Material.PELDANO, f % 2 == 0 ? Facing.SUR : Facing.NORTE);
            }
        }
        // templo subterraneo con la tumba de Typhon (sin trampas ni criaturas)
        c.fill(-13, 12, CRYPT, CRYPT, -13, 12, Material.BANDA);
        c.fill(-13, 12, CRYPT + 1, CRYPT + 6, -13, 12, Material.AIRE);
        for (int x : new int[] {-9, 8})
            for (int z = -9; z <= 8; z += 17 / 2) c.fill(x, x, CRYPT + 1, CRYPT + 6, z, z, Material.ROCA);
        c.fill(-3, 2, CRYPT + 1, CRYPT + 1, -6, -3, Material.ROCA);
        c.fill(-2, 1, CRYPT + 2, CRYPT + 2, -5, -4, Material.REMATE);
        for (int x = -12; x <= 12; x += 6)
            for (int z = -12; z <= 12; z += 6) c.put(Math.min(x, 11), CRYPT, Math.min(z, 11), Material.LUZ);
        for (int i = 0; i < 9; i++) {
            int x = -6 + i, step = ground - 1 - i;
            c.fill(x, x, step + 1, Math.min(ground, step + 4), 5, 7, Material.AIRE);
            if (step > CRYPT) {
                if (step > CRYPT + 1) c.fill(x, x, CRYPT + 1, step - 1, 5, 7, Material.BANDA);
                c.fill(x, x, step, step, 5, 7, Material.PELDANO, Facing.OESTE);
            }
        }
        return c;
    }

    private static Canvas church() {
        Lot l = PriestellaBuild.CHURCH;
        Canvas c = new Canvas(l, false);
        int x0 = l.x0(), x1 = l.x1(), z0 = l.z0(), z1 = l.z1(), base = Zone.ANILLO_1.floor, mid = (x0 + x1) / 2;
        int wall = base + 14;
        // nave
        c.fill(x0 + 3, x1 - 3, base + 1, wall, z0, z1 - 2, Material.MURO_CALIZA);
        c.clear(x0 + 4, x1 - 4, base + 1, wall, z0 + 1, z1 - 3);
        for (int z = z0 + 5; z <= z1 - 10; z += 6) {
            c.fill(x0 + 3, x0 + 3, base + 3, base + 10, z, z + 1, Material.VENTANA);
            c.fill(x1 - 3, x1 - 3, base + 3, base + 10, z, z + 1, Material.VENTANA);
            c.fill(x0 + 3, x0 + 3, base + 6, base + 7, z, z + 1, Material.CRISTAL_VERDE);
            c.fill(x1 - 3, x1 - 3, base + 6, base + 7, z, z + 1, Material.CRISTAL_VERDE);
            c.fill(x0 + 2, x0 + 2, base + 1, base + 9, z + 3, z + 3, Material.REMATE);   // contrafuertes
            c.fill(x1 - 2, x1 - 2, base + 1, base + 9, z + 3, z + 3, Material.REMATE);
            c.fill(x0 + 7, x0 + 7, base + 1, wall, z + 3, z + 3, Material.REMATE);   // columnas
            c.fill(x1 - 7, x1 - 7, base + 1, wall, z + 3, z + 3, Material.REMATE);
        }
        // tejado a dos aguas de cobre verde
        for (int x = x0 + 2; x <= x1 - 2; x++) {
            int h = Math.min(x - (x0 + 2), (x1 - 2) - x);
            c.fill(x, x, wall + 1 + h, wall + 1 + h, z0, z1 - 2, Material.TEJA_VERDE);
            if (h > 0 && x > x0 + 2 && x < x1 - 2) {
                c.fill(x, x, wall + 1, wall + h, z0, z0, Material.MURO_CALIZA);
                c.fill(x, x, wall + 1, wall + h, z1 - 2, z1 - 2, Material.MURO_CALIZA);
            }
        }
        // fachada: porton abierto, rosetón y dos campanarios
        c.clear(mid - 2, mid + 2, base + 1, base + 6, z1 - 2, z1 - 2);
        c.fill(mid - 3, mid + 3, base + 7, base + 7, z1 - 1, z1 - 1, Material.REMATE);
        c.fill(mid - 4, mid - 4, base + 1, base + 6, z1 - 1, z1 - 1, Material.REMATE);
        c.fill(mid + 4, mid + 4, base + 1, base + 6, z1 - 1, z1 - 1, Material.REMATE);
        for (int dx = -4; dx <= 4; dx++)
            for (int dy = -4; dy <= 4; dy++) {
                double d = Math.hypot(dx, dy);
                if (d <= 4.3) c.put(mid + dx, base + 13 + dy, z1 - 2, d > 3.2 ? Material.REMATE : (dx == 0 || dy == 0) ? Material.CRISTAL : Material.VENTANA);
            }
        for (int tx : new int[] {x0 + 4, x1 - 4}) {
            int tz = z1 - 4;
            square(c, tx, tz, 4, base + 1, base + 30, Material.MURO_CALIZA, true);
            square(c, tx, tz, 4, base + 20, base + 20, Material.REMATE, true);
            square(c, tx, tz, 4, base + 30, base + 30, Material.REMATE, false);
            for (int off = -1; off <= 1; off++) faces(c, tx, tz, 4, off, base + 23, base + 27, Material.VENTANA);
            for (int i = 0; i <= 4; i++) square(c, tx, tz, 4 - i, base + 31 + i * 2, base + 32 + i * 2, Material.TEJA_VERDE, i < 4);
        }
        // interior: alfombra, bancos, altar
        c.fill(mid - 1, mid + 1, base + 1, base + 1, z0 + 7, z1 - 3, Material.ALFOMBRA);
        for (int z = z0 + 12; z <= z1 - 12; z += 3) {
            c.fill(mid - 7, mid - 3, base + 1, base + 1, z, z, Material.SILLA, Facing.SUR);
            c.fill(mid + 3, mid + 7, base + 1, base + 1, z, z, Material.SILLA, Facing.SUR);
        }
        c.fill(mid - 6, mid + 6, base + 1, base + 1, z0 + 1, z0 + 6, Material.REMATE);
        c.fill(mid - 2, mid + 2, base + 2, base + 2, z0 + 3, z0 + 3, Material.BANDA);
        c.put(mid - 2, base + 3, z0 + 3, Material.FAROL);
        c.put(mid + 2, base + 3, z0 + 3, Material.FAROL);
        c.fill(mid - 2, mid + 2, base + 5, base + 12, z0, z0, Material.VENTANA);
        c.fill(mid, mid, base + 6, base + 11, z0, z0, Material.CRISTAL);
        c.fill(mid - 1, mid + 1, base + 9, base + 9, z0, z0, Material.CRISTAL);
        for (int z = z0 + 3; z <= z1 - 3; z += 6) {
            for (int x : new int[] {x0 + 3, x1 - 3}) c.put(x, base + 2, z, Material.LUZ);
            for (int x = mid - 8; x <= mid + 8; x += 8) c.put(x, base, z, Material.LUZ);
        }
        return c;
    }

    private static Canvas inn() {
        Lot l = PriestellaBuild.INN;
        Canvas c = new Canvas(l, false);
        int x0 = l.x0(), x1 = l.x1(), z0 = l.z0(), street = Zone.ANILLO_4.floor, mid = (x0 + x1) / 2;
        int hx0 = x0 + 6, hx1 = x1 - 6, hz0 = z0 + 12, hz1 = z0 + 34, floor = street + 1, up = floor + 5, eaves = up + 5;
        // jardin delantero: cesped, sendero de grava y setos podados
        c.fill(x0, x1, street, street, z0, l.z1(), Material.CESPED);
        c.fill(mid - 1, mid + 1, street, street, z0, hz0 - 2, Material.GRAVA);
        for (int x : new int[] {mid - 3, mid + 3}) c.fill(x, x, street + 1, street + 1, z0 + 1, hz0 - 3, Material.SETO);
        c.fill(x0, mid - 4, street + 1, street + 2, z0, z0, Material.SETO);
        c.fill(mid + 4, x1, street + 1, street + 2, z0, z0, Material.SETO);
        for (int x : new int[] {mid - 5, mid + 5}) { c.put(x, street + 1, hz0 - 4, Material.ROCA); c.put(x, street + 2, hz0 - 4, Material.FAROL); }
        // casa: tarima, postes oscuros y paneles de vidrio en las dos plantas
        c.fill(hx0 - 1, hx1 + 1, floor, floor, hz0 - 1, hz1 + 1, Material.MADERA_CLARA);
        for (int x = hx0; x <= hx1; x++)
            for (int z = hz0; z <= hz1; z++) {
                if (x != hx0 && x != hx1 && z != hz0 && z != hz1) continue;
                boolean post = (x == hx0 || x == hx1) ? Math.floorMod(z - hz0, 4) == 0 || z == hz1 : Math.floorMod(x - hx0, 4) == 0 || x == hx1;
                c.fill(x, x, floor + 1, eaves, z, z, post ? Material.MADERA_OSCURA : Material.PAPEL);
                c.put(x, up, z, Material.MADERA_OSCURA);
                c.put(x, eaves, z, Material.MADERA_OSCURA);
            }
        c.clear(mid - 2, mid + 1, floor + 1, floor + 3, hz0, hz0);   // puertas correderas abiertas
        c.clear(mid - 2, mid + 1, floor + 1, floor + 3, hz1, hz1);
        c.fill(hx0 + 1, hx1 - 1, up, up, hz0 + 1, hz1 - 1, Material.MADERA_CLARA);
        // alero y tejado oscuro a cuatro aguas
        for (int x = hx0 - 2; x <= hx1 + 2; x++)
            for (int z = hz0 - 2; z <= hz1 + 2; z++) {
                int h = Math.min(Math.min(x - (hx0 - 2), (hx1 + 2) - x), Math.min(z - (hz0 - 2), (hz1 + 2) - z));
                c.fill(x, x, eaves + 1 + Math.min(h, 6) / 2 + h / 4, eaves + 1 + Math.min(h, 7), z, z, Material.TEJA_OSCURA);
            }
        // alero entre plantas
        c.fill(hx0 - 1, hx1 + 1, up, up, hz0 - 1, hz0 - 1, Material.TEJA_OSCURA);
        c.fill(hx0 - 1, hx1 + 1, up, up, hz1 + 1, hz1 + 1, Material.TEJA_OSCURA);
        // gran salon: mesas bajas con cojines y escritorio largo
        for (int x = mid - 9; x <= mid + 6; x += 5)
            for (int z = hz0 + 5; z <= hz1 - 8; z += 6) {
                c.fill(x, x + 2, floor + 1, floor + 1, z, z + 1, Material.LOSA);
                for (int i = 0; i <= 2; i += 2) {
                    c.put(x + i, floor + 1, z - 1, Material.COJIN);
                    c.put(x + i, floor + 1, z + 2, Material.COJIN);
                }
            }
        c.fill(hx0 + 3, hx0 + 14, floor + 1, floor + 1, hz1 - 3, hz1 - 3, Material.MADERA_OSCURA);
        // escalera al fondo a la derecha y habitaciones arriba con futones
        for (int i = 0; i < 5; i++) {
            int x = hx1 - 8 + i;
            if (i < 4) c.clear(x, x, up, up, hz1 - 3, hz1 - 1);
            c.fill(x, x, floor + 1 + i, floor + 1 + i, hz1 - 3, hz1 - 1, Material.PELDANO, Facing.ESTE);
        }
        for (int x = hx0 + 8; x <= hx1 - 8; x += 8) c.fill(x, x, up + 1, eaves - 1, hz0 + 1, hz0 + 9, Material.PAPEL);
        for (int x = hx0 + 2; x <= hx1 - 5; x += 8) {
            c.fill(x, x + 1, up + 1, up + 1, hz0 + 2, hz0 + 4, Material.LANA);
            c.put(x + 3, up + 1, hz0 + 2, Material.FAROL);
        }
        for (int x = hx0 + 3; x <= hx1 - 3; x += 6)
            for (int z = hz0 + 3; z <= hz1 - 3; z += 6) {
                c.put(x, floor, z, Material.LUZ);
                c.put(x, up, z, Material.LUZ);
            }
        // luces bajo el alero, en el suelo
        for (int x = hx0 - 2; x <= hx1 + 2; x += 6)
            for (int z : new int[] {hz0 - 2, hz1 + 2}) c.put(x, street, z, Material.LUZ);
        for (int z = hz0 - 2; z <= hz1 + 2; z += 6)
            for (int x : new int[] {hx0 - 2, hx1 + 2}) c.put(x, street, z, Material.LUZ);
        c.put(hx1 + 2, street, hz1 + 2, Material.LUZ);
        c.put(hx1, up + 2, hz1 - 1, Material.LUZ);
        // jardin zen en la parte trasera
        c.fill(hx0, hx1, street, street, hz1 + 3, l.z1() - 2, Material.ARENA);
        for (int[] rock : new int[][] {{hx0 + 6, hz1 + 7}, {mid + 4, hz1 + 9}, {hx1 - 5, hz1 + 5}}) {
            c.fill(rock[0], rock[0] + 1, street + 1, street + 1, rock[1], rock[1], Material.ROCA);
            c.put(rock[0], street + 2, rock[1], Material.ROCA);
        }
        c.put(mid - 6, street + 1, hz1 + 6, Material.ROCA);
        c.put(mid - 6, street + 2, hz1 + 6, Material.FAROL);
        c.fill(x0, x1, street + 1, street + 2, l.z1(), l.z1(), Material.MADERA_OSCURA);
        return c;
    }

    /** Astillero sobre el lago, en el 4.º distrito: plataforma, cobertizo, dos cascos en construccion y madera apilada. */
    private static Canvas shipyard() {
        Lot l = PriestellaBuild.SHIPYARD;
        Canvas c = new Canvas(l, false);
        int deck = PriestellaBuild.DOCK, x0 = l.x0(), x1 = l.x1(), z0 = l.z0(), z1 = l.z1();
        c.fill(x0, x1, PriestellaTerrain.LAKE_BED + 1, deck, z0, z1, Material.MUELLE);
        c.fill(x0, x1, deck, deck, z0, z1, Material.MADERA);
        // tres gradas con barcos en distinto grado de avance y mastiles
        for (int i = 0; i < 3; i++) {
            int z = z0 + 12 + i * 20, from = x0 + 24, to = x1 - 5;
            c.fill(from, to, deck + 1, deck + 1, z, z, Material.MADERA_OSCURA);
            for (int x = from + 1; x <= to - 1; x++) {
                int half = x < from + 5 || x > to - 5 ? 2 : 4;
                if (i == 0 && x % 3 != 0) continue;   // el primero, solo cuadernas
                c.fill(x, x, deck + 1, deck + 2 + i, z - half, z - half, Material.MADERA_CLARA);
                c.fill(x, x, deck + 1, deck + 2 + i, z + half, z + half, Material.MADERA_CLARA);
                c.fill(x, x, deck + 1, deck + 1, z - half + 1, z + half - 1, Material.MADERA_CLARA);
            }
            if (i == 2) for (int x = from + 9; x < to - 6; x += 12) {
                c.fill(x, x, deck + 2, deck + 16, z, z, Material.TRONCO);
                c.fill(x, x, deck + 8, deck + 14, z - 3, z + 3, Material.LANA);
                c.put(x, deck + 17, z, Material.TOLDO_ROJO);
            }
        }
        // dos galpones, gruas y pilas de troncos en el lado de la ciudad
        for (int z = z0 + 3; z <= z1 - 24; z += 40) {
            for (int x : new int[] {x0 + 2, x0 + 8, x0 + 15})
                for (int dz : new int[] {0, 9, 18}) c.fill(x, x, deck + 1, deck + 6, z + dz, z + dz, Material.MADERA_OSCURA);
            for (int k = 0; k < 5; k++)
                c.fill(x0 + 1 + k * 2, x0 + 16 - k * 2, deck + 7 + k, deck + 7 + k, z, z + 18, k % 2 == 0 ? Material.TEJA_ROJA : Material.TEJA_OSCURA);
        }
        for (int z = z0 + 26; z <= z1 - 10; z += 20) {
            c.fill(x0 + 20, x0 + 20, deck + 1, deck + 12, z, z, Material.TRONCO);
            c.fill(x0 + 20, x0 + 30, deck + 12, deck + 12, z, z, Material.MADERA_OSCURA);
            c.fill(x0 + 30, x0 + 30, deck + 8, deck + 11, z, z, Material.POSTE);
            c.fill(x0 + 3, x0 + 14, deck + 1, deck + 2, z - 2, z - 1, Material.TRONCO);
        }
        for (int x = x0 + 3; x <= x1; x += 7)
            for (int z = z0 + 3; z <= z1; z += 7) c.put(x, deck, z, Material.LUZ);
        return c;
    }

    /** Palacio de la plaza: arcada abajo, plantas con ventanas en arco y tejado rojo. La fachada de la galeria mira al norte, hacia la plaza. */
    private static Canvas palace(Lot l, Material wall, int floors) {
        Canvas c = new Canvas(l, false);
        int base = Zone.ANILLO_1.floor, eaves = base + 1 + floors * 5;
        c.fill(l.x0(), l.x1(), base + 1, eaves, l.z0(), l.z1(), wall);
        c.clear(l.x0() + 1, l.x1() - 1, base + 1, eaves - 1, l.z0() + 1, l.z1() - 1);
        c.clear(l.x0() + 1, l.x1() - 1, base + 1, base + 4, l.z0(), l.z0());
        for (int x = l.x0(); x <= l.x1(); x += 4) c.fill(x, x, base + 1, base + 4, l.z0(), l.z0(), Material.REMATE);
        c.fill(l.x0() + 1, l.x1() - 1, base + 1, base + 5, l.z0() + 4, l.z0() + 4, wall);   // fondo de la galeria
        for (int x = l.x0() + 2; x <= l.x1() - 2; x += 4) c.put(x, base, l.z0() + 2, Material.LUZ);
        for (int f = 0; f < floors; f++) {
            int y = base + 1 + f * 5;
            c.fill(l.x0(), l.x1(), y + 4, y + 4, l.z0(), l.z0(), Material.REMATE);
            if (f == 0) continue;
            for (int x = l.x0() + 2; x <= l.x1() - 2; x += 3) {
                c.fill(x, x, y + 1, y + 2, l.z0(), l.z0(), Material.VENTANA);
                c.fill(x, x, y + 1, y + 2, l.z1(), l.z1(), Material.VENTANA);
            }
        }
        c.fill(l.x0(), l.x1(), eaves, eaves, l.z0(), l.z1(), Material.REMATE);
        for (int x = l.x0(); x <= l.x1(); x++)
            for (int z = l.z0(); z <= l.z1(); z++) {
                int h = Math.min(5, Math.min(Math.min(x - l.x0(), l.x1() - x), Math.min(z - l.z0(), l.z1() - z)));
                c.put(x, eaves + 1 + h, z, Material.TEJA_ROJA);
            }
        return c;
    }

    // al final: las constantes de arriba deben existir antes de dibujar
    static {
        for (Lot lot : PriestellaBuild.TIME_TOWERS) timeTower(lot).into(COLUMNS);
        cityHall().into(COLUMNS);
        church().into(COLUMNS);
        inn().into(COLUMNS);
        shipyard().into(COLUMNS);
        palace(PriestellaBuild.PLAZA_PALACES[0], Material.MURO_OCRE, 3).into(COLUMNS);
        palace(PriestellaBuild.PLAZA_PALACES[1], Material.MURO_AMARILLO, 3).into(COLUMNS);
        palace(PriestellaBuild.PLAZA_PALACES[2], Material.MURO_ROSA, 5).into(COLUMNS);
    }
}
