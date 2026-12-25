package com.mzcheckpoint.worldgen.priestella;

import com.mzcheckpoint.worldgen.priestella.PriestellaLocks.Cell;
import com.mzcheckpoint.worldgen.priestella.PriestellaLocks.Lock;
import com.mzcheckpoint.worldgen.priestella.PriestellaLocks.Zone;

/** Pruebas puras de las esclusas: el agua queda quieta en cada estado del ciclo, y el estado generado es el de partida. */
public final class PriestellaLocksSim {
    public static void main(String[] args) {
        int states = 0;
        for (int i = 0; i < PriestellaLocks.LOCKS.size(); i++) {
            Lock l = PriestellaLocks.LOCKS.get(i);
            // lo generado es: camara llena, compuerta baja cerrada, alta abierta
            for (var c : PriestellaLocks.state(l, l.high(), false, true)) {
                int real = PriestellaTerrainSim.at(c.x(), c.y(), c.z(), 70);
                check(real == (c.cell() == Cell.GATE ? PriestellaTerrainSim.SOLID : c.cell() == Cell.WATER ? 0 : -1), "generado " + c + " = " + real);
            }
            for (int level = l.low(); level <= l.high(); level++)
                for (int open = 0; open < 3; open++) {   // ninguna, la baja, la alta
                    if (open == 1 && level != l.low() || open == 2 && level != l.high()) continue;
                    PriestellaTerrainSim.override.clear();
                    for (var c : PriestellaLocks.state(l, level, open == 1, open == 2))
                        PriestellaTerrainSim.override.put(c.x() + "," + c.y() + "," + c.z(), c.cell() == Cell.GATE ? PriestellaTerrainSim.SOLID : c.cell() == Cell.WATER ? 0 : -1);
                    for (int x = 0; x <= 13; x++) for (int z = l.r0() - 3; z <= l.upperGate() + 3; z++) for (int y = l.bed() - 1; y <= l.high() + 2; y++)
                        if (PriestellaTerrainSim.at(x, y, z, 70) >= 0) PriestellaTerrainSim.still(x, y, z, 70);
                    states++;
                }
            PriestellaTerrainSim.override.clear();
            // zonas de activacion, y el ascensor no rebota
            check(PriestellaLocks.spot(6, l.low() + 0.5, l.r0() - 2).zone() == Zone.BAJA, "baja este");
            check(PriestellaLocks.spot(6, l.high() + 0.5, l.upperGate() + 2).zone() == Zone.ARRIBA, "arriba este");
            check(PriestellaLocks.spot(6, l.high() + 0.5, l.r0() + 5).zone() == Zone.CAMARA, "camara");
            for (Zone from : new Zone[] {Zone.BAJA, Zone.ARRIBA}) {
                double[] to = PriestellaLocks.elevatorTarget(l, from);
                check(PriestellaLocks.spot(-6, to[0], to[1]) == null, "destino del ascensor dentro de una zona " + from);
                check(PriestellaTerrain.column(-6, (int) Math.floor(to[1]), 70).water() == (int) to[0] - 1, "destino sin agua " + from);
            }
        }
        System.out.println("PriestellaLocksSim: " + PriestellaTerrainSim.ok + " ok, " + PriestellaTerrainSim.fail + " fallos (" + states + " estados)");
        if (PriestellaTerrainSim.fail > 0) System.exit(1);
    }

    private static void check(boolean condition, String what) {
        if (condition) PriestellaTerrainSim.ok++; else if (PriestellaTerrainSim.fail++ < 20) System.err.println("FALLA: " + what);
    }
}
