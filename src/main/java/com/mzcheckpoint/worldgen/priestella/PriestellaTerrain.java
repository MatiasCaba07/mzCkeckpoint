package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Surface;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan.Zone;

/**
 * Terreno analitico del prototipo (sin clases de Minecraft): cuenca, terrazas, cauces y lago, columna por columna.
 * Cada columna depende solo de sus coordenadas y de la altura natural de esa misma columna, asi que no hay costuras entre chunks.
 * Fuera de la franja: un dique de DIKE columnas que contiene el agua y una rampa hasta el terreno natural.
 */
public final class PriestellaTerrain {
    private PriestellaTerrain() {}

    public static final int NONE = PriestellaPlan.NONE;
    /** Profundidad de canales y cauces, y fondo del lago (el diseno no los fija). */
    public static final int CANAL_DEPTH = 3, LAKE_BED = 52;
    /** Por encima de esta cota toda columna de la franja y del dique queda maciza. */
    public static final int BASE = 40;
    public static final int DIKE = 4, REACH = 48;
    /** Primer bloque de aire sobre el mar vainilla (nivel del mar 63). */
    public static final int DIKE_TOP = 63;

    public enum Kind { CIUDAD, DIQUE, RAMPA, NATURAL }
    public enum Cover { TERRAZA, PASEO, FONDO, MURALLA, LECHO, DIQUE, PASTO, NINGUNA }

    /** Niveles del bloque de agua vainilla: 0 fuente, 1-7 corriente, 8 cayendo. DRY: sin agua. */
    public static final int SOURCE = 0, LIP = 1, EDGE = 2, FALLING = 8, DRY = -1;

    /**
     * top: ultimo bloque solido. water: bloque de agua fuente mas alto, o NONE.
     * spill: cota de la lamina de una cascada, o NONE; spillLevel es su nivel. Si ademas hay agua abajo, entre ambas cae agua.
     */
    public record Column(Kind kind, int top, int water, Cover cover, int spill, int spillLevel) {
        Column(Kind kind, int top, int water, Cover cover) { this(kind, top, water, cover, NONE, DRY); }

        /** Agua que va en la cota y. */
        public int fluid(int y) {
            if (y <= top) return DRY;
            if (water != NONE && y <= water) return SOURCE;
            if (spill == NONE || y > spill) return DRY;
            return y == spill ? spillLevel : water != NONE ? FALLING : DRY;
        }

        /** Cota mas alta con agua, o NONE. */
        public int highest() { return Math.max(water, spill); }
    }

    private static final int MIN_X = -64, MAX_X = 63, MIN_Z = 0, MAX_Z = PriestellaPlan.BRIDGE_END - 1;
    private static final Column UNTOUCHED = new Column(Kind.NATURAL, NONE, NONE, Cover.NINGUNA);

    /** Distancia a la franja (0 dentro). */
    public static double distance(int x, int z) {
        return Math.hypot(Math.max(0, Math.max(MIN_X - x, x - MAX_X)), Math.max(0, Math.max(MIN_Z - z, z - MAX_Z)));
    }

    /** natural: altura del suelo natural de la columna; solo cuenta fuera de la franja. */
    public static Column column(int x, int z, int natural) {
        double d = distance(x, z);
        if (d == 0) return city(x, z);
        if (d > REACH) return UNTOUCHED;
        Column edge = city(Math.max(MIN_X, Math.min(MAX_X, x)), Math.max(MIN_Z, Math.min(MAX_Z, z)));
        int dike = Math.max(DIKE_TOP, edge.top());
        if (d <= DIKE) return new Column(Kind.DIQUE, dike, NONE, Cover.DIQUE);
        double t = (d - DIKE) / (REACH - DIKE);
        t = t * t * (3 - 2 * t);
        return new Column(Kind.RAMPA, (int) Math.round(dike + (natural - dike) * t), NONE, Cover.PASTO);
    }

    private static Column city(int x, int z) {
        Zone zone = PriestellaPlan.zoneAt(x, z);
        double axis = PriestellaPlan.axisDistance(x, z);
        Surface surface = PriestellaPlan.surfaceAt(x, z);
        // centro: isla jardin maciza rodeada por un foso al nivel de las vias
        if (zone == Zone.CENTRO) {
            double r = PriestellaPlan.radius(x, z);
            if (r < PriestellaPlan.GARDEN) return solid(zone.floor, Cover.TERRAZA);
            if (r < PriestellaPlan.MOAT) return water(zone.water);
        }
        return switch (surface) {
            case SUELO -> solid(zone.floor, Cover.TERRAZA);
            case CANAL_ANULAR -> water(zone.water);
            case CAUCE_RADIAL -> radial(zone, x, z);
            // en el cruce con un canal anular el paseo se corta para que la barca pueda seguir el canal
            case PASEO_CENTRAL -> zone.canal() ? water(zone.water) : solid(zone.water + 1, Cover.PASEO);
            case MURALLA -> {
                int level = Zone.ANILLO_4.water;   // la puerta: la via radial atraviesa la muralla
                yield axis < PriestellaPlan.WALK_HALF ? solid(level + 1, Cover.PASEO) : axis < PriestellaPlan.RADIAL_HALF ? water(level) : solid(Zone.ANILLO_4.floor, Cover.MURALLA);
            }
            // el puente es una construccion de una etapa posterior: debajo solo hay lago
            case PUENTE, LAGO -> new Column(Kind.CIUDAD, LAKE_BED, PriestellaPlan.LAKE_Y, Cover.LECHO);
            case EXTERIOR -> UNTOUCHED;
        };
    }

    /**
     * Cascada en cada escalon de una via radial: el primer bloque del anillo es el labio (corriente de nivel 1 sobre piedra) y el ultimo del canal
     * recibe la caida. Es el estado en que el agua vainilla se queda quieta: el labio toca una sola fuente, asi que no se vuelve fuente.
     */
    private static Column radial(Zone zone, int x, int z) {
        double r = PriestellaPlan.radius(x, z);
        // cauce este de la via sur: ahi hay esclusa (PriestellaLocks); la compuerta la pone PriestellaBuild
        if (z >= 0 && x >= PriestellaLocks.X0 && x <= PriestellaLocks.X1) {
            for (PriestellaLocks.Lock l : PriestellaLocks.LOCKS) {
                if (z == l.r0()) return solid(l.bed(), Cover.FONDO);
                if (z > l.r0() && z < l.upperGate()) return new Column(Kind.CIUDAD, l.bed(), l.high(), Cover.FONDO);
                if (z == l.r0() - 1) return water(zone.water);
            }
        }
        if (zone.ring() && r < zone.r0 + 1) return new Column(Kind.CIUDAD, zone.water - 1, NONE, Cover.FONDO, zone.water, LIP);
        if (zone.canal() && r >= zone.r1 - 1) {
            int upper = Zone.values()[zone.ordinal() + 1].water;
            return new Column(Kind.CIUDAD, zone.water - CANAL_DEPTH, zone.water, Cover.FONDO, upper, EDGE);
        }
        return water(zone.water);
    }

    private static Column solid(int top, Cover cover) { return new Column(Kind.CIUDAD, top, NONE, cover); }

    private static Column water(int level) { return new Column(Kind.CIUDAD, level - CANAL_DEPTH, level, Cover.FONDO); }
}
