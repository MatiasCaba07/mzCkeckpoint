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
                         NpcScript script, float size, Visit visit) {
    /** Un adulto del pueblo: tamaño normal y vive aquí. */
    public NpcProfile(String id, String name, String role, List<Stop> routine, Spot refuge, int vigilance, double pace,
                      NpcScript script) {
        this(id, name, role, routine, refuge, vigilance, pace, script, 1.0F, null);
    }

    /** Un viajero: viene cada "period" días, desde "arrive" hasta "leave" (ticks del día), y entra y sale por "road". */
    public record Visit(int period, int offset, int arrive, int leave, Spot road) {
        public boolean present(long dayTime) {
            long day = Math.floorDiv(dayTime, 24000L), t = Math.floorMod(dayTime, 24000L);
            return Math.floorMod(day + offset, (long) period) == 0 && t >= arrive && t < leave;
        }
    }

    public boolean child() { return size < 1.0F; }

    /** Lo que se ve de él antes de que se presente. */
    public String title() { return child() ? id.equals("ada") ? "Niña" : "Niño" : role; }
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
