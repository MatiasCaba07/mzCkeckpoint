package com.mzcheckpoint.npc;

import java.util.List;

/**
 * Un personaje (sin clases de Minecraft): identidad, rutina y guion. Modelo, texturas y animaciones se buscan por el id en
 * assets/mzcheckpoint/npc, así que se cambian sin tocar la lógica.
 *
 * @param refuge    a dónde va cuando hay alarma (null: no se refugia)
 * @param vigilance radio en el que detecta criaturas hostiles (0: no vigila)
 * @param pace      velocidad de paso
 */
public record NpcProfile(String id, String name, String role, List<Stop> routine, Spot refuge, int vigilance, double pace,
                         NpcScript script) {
    /** Una actividad: animación y cuánto dura, en ticks. */
    public record Act(String animation, int ticks) {}

    /** Un puesto relativo a la plaza, con su orientación y lo que se hace allí. */
    public record Spot(int x, int y, int z, float yaw, List<Act> acts) {}

    /** Tramo de la rutina desde "from" (tick del día). Con varios puestos, los recorre en orden. */
    public record Stop(int from, List<Spot> spots) {}

    public Stop stopAt(long dayTime) {
        int t = (int) Math.floorMod(dayTime, 24000L);
        Stop current = routine.get(routine.size() - 1);
        for (Stop s : routine) if (s.from() <= t) current = s;
        return current;
    }
}
