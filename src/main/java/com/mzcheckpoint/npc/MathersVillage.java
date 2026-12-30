package com.mzcheckpoint.npc;

import com.mzcheckpoint.npc.NpcProfile.Act;
import com.mzcheckpoint.npc.NpcProfile.Spot;
import com.mzcheckpoint.npc.NpcProfile.Stop;
import java.util.List;

/**
 * Los habitantes del pueblo del territorio Mathers. No tienen nombre propio en el guion, así que se los conoce por su oficio
 * o su lugar. Puestos relativos a la plaza (Y 1 = al nivel de la plaza; la zona de la pastora está 8 bloques más arriba).
 */
final class MathersVillage {
    private MathersVillage() {}

    private static Act act(String animation, int ticks) { return new Act(animation, ticks); }
    private static Spot at(int x, int y, int z, float yaw, Act... acts) { return new Spot(x, y, z, yaw, List.of(acts)); }
    private static Stop from(int time, Spot... spots) { return new Stop(time, List.of(spots)); }

    private static final Act TALK = act("gesture", 44), NOD = act("nod", 18), SERVE = act("serve", 60), WIPE = act("wipe", 96),
        EXAMINE = act("examine", 80), INSPECT = act("inspect", 80);

    private static NpcProfile person(String id, String name, String role, Spot home, List<Stop> routine) {
        return new NpcProfile(id, name, role, routine, home, 0, 0.45, new MathersScript(id, name));
    }

    private static NpcProfile fixed(String id, String name, String role, Spot post) {
        return person(id, name, role, post, List.of(from(0, post)));
    }

    static final List<NpcProfile> ALL = List.of(
        fixed("mathers_posadero", "Posadero", "Posadero", at(11, 1, 51, 90.0F, WIPE, TALK)),
        fixed("mathers_comerciante", "Comerciante", "Comerciante", at(13, 1, 21, 90.0F, SERVE, EXAMINE)),
        fixed("mathers_vecino", "Vecino", "Vecino", at(7, 1, 42, 90.0F, EXAMINE, NOD)),
        fixed("mathers_vecina", "Vecina", "Vecina", at(-1, 1, 90, 180.0F, SERVE, NOD)),
        fixed("mathers_pastora", "Pastora", "Pastora", at(-39, 9, 68, 0.0F, INSPECT, EXAMINE)),
        fixed("mathers_aldeano", "Aldeano", "Aldeano", at(-8, 1, 16, -90.0F, TALK, NOD)),
        fixed("mathers_aldeana", "Aldeana", "Aldeana", at(-5, 1, 16, 90.0F, TALK, NOD)));
}
