package com.mzcheckpoint.worldgen.priestella;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometria y estados de los dos mecanismos a prueba en los cuatro escalones de la via sur (sin clases de Minecraft).
 * Cauce este (x 2..10): esclusa con camara de 9 de largo y dos compuertas. Cauce oeste (x -11..-3): la cascada queda y la barca salta con un ascensor.
 */
public final class PriestellaLocks {
    private PriestellaLocks() {}

    /** r0: escalon (z de la compuerta baja); low y high: bloque de agua mas alto a cada lado. */
    public record Lock(int r0, int low, int high) {
        public int upperGate() { return r0 + CHAMBER + 1; }
        /** Fondo solido de la camara y de la compuerta baja. */
        public int bed() { return low - PriestellaTerrain.CANAL_DEPTH; }
    }

    public static final List<Lock> LOCKS = List.of(new Lock(174, 46, 50), new Lock(334, 50, 54), new Lock(502, 54, 58), new Lock(662, 58, 62));
    public static final int CHAMBER = 9, X0 = 2, X1 = 10;

    public enum Cell { GATE, WATER, AIR }

    public record Change(int x, int y, int z, Cell cell) {}

    /** Todos los bloques que maneja la esclusa en un estado. Una compuerta abierta exige que la camara este al nivel de ese lado. */
    public static List<Change> state(Lock l, int level, boolean lowerOpen, boolean upperOpen) {
        if (lowerOpen && level != l.low() || upperOpen && level != l.high()) throw new IllegalStateException("compuerta abierta con desnivel");
        List<Change> out = new ArrayList<>();
        for (int x = X0; x <= X1; x++) {
            for (int y = l.bed() + 1; y <= l.high() + 1; y++) {
                out.add(new Change(x, y, l.r0(), !lowerOpen ? Cell.GATE : y <= l.low() ? Cell.WATER : Cell.AIR));
                for (int z = l.r0() + 1; z < l.upperGate(); z++) out.add(new Change(x, y, z, y <= level ? Cell.WATER : Cell.AIR));
            }
            for (int y = l.high() - PriestellaTerrain.CANAL_DEPTH + 1; y <= l.high() + 1; y++)
                out.add(new Change(x, y, l.upperGate(), !upperOpen ? Cell.GATE : y <= l.high() ? Cell.WATER : Cell.AIR));
        }
        return out;
    }

    /** Donde esta una barca respecto a un escalon. */
    public enum Zone { BAJA, ARRIBA, CAMARA }

    public record Spot(int lock, Zone zone, boolean elevator) {}

    /** null si la posicion no activa nada. */
    public static Spot spot(double x, double y, double z) {
        boolean east = x >= X0 && x < X1 + 1, west = x >= -PriestellaPlan.RADIAL_HALF && x < -PriestellaPlan.WALK_HALF;
        if (!east && !west) return null;
        for (int i = 0; i < LOCKS.size(); i++) {
            Lock l = LOCKS.get(i);
            boolean lowWater = y > l.low() - 1.5 && y < l.low() + 2.5, highWater = y > l.high() - 1.5 && y < l.high() + 2.5;
            if (lowWater && z >= l.r0() - 4 && z < l.r0()) return new Spot(i, Zone.BAJA, west);
            if (west) {
                if (highWater && z >= l.r0() && z < l.r0() + 5) return new Spot(i, Zone.ARRIBA, true);
            } else {
                if (z >= l.r0() + 1.8 && z <= l.upperGate() - 0.8 && y > l.low() - 1.5 && y < l.high() + 2.5) return new Spot(i, Zone.CAMARA, false);
                if (highWater && z >= l.upperGate() + 1 && z < l.upperGate() + 5) return new Spot(i, Zone.ARRIBA, false);
            }
        }
        return null;
    }

    /** Destino del ascensor: {y, z}. Queda fuera de las zonas de activacion para no rebotar. */
    public static double[] elevatorTarget(Lock l, Zone from) {
        return from == Zone.BAJA ? new double[] {l.high() + 1, l.r0() + 8.5} : new double[] {l.low() + 1, l.r0() - 7.5};
    }
}
