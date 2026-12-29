package com.mzcheckpoint.npc;

import com.mzcheckpoint.npc.NpcProfile.Act;
import com.mzcheckpoint.npc.NpcProfile.Spot;
import com.mzcheckpoint.npc.NpcProfile.Stop;
import java.util.List;
import java.util.stream.Stream;

/**
 * Los vecinos de Valdoria. Los puestos salen de las construcciones de valdoria/Village (Y 1 = sobre el piso). Cada uno
 * cambia de tramo a una hora distinta, para que el pueblo no se mueva de golpe. Yaw: 0 sur, 90 oeste, 180 norte, -90 este.
 */
public final class NpcProfiles {
    private NpcProfiles() {}

    private static Act act(String animation, int ticks) { return new Act(animation, ticks); }

    private static Spot at(int x, int z, float yaw, Act... acts) { return new Spot(x, 1, z, yaw, List.of(acts)); }

    private static Stop from(int time, Spot... spots) { return new Stop(time, List.of(spots)); }

    // posada: mesas en x 21/26/31, mostrador en z -19, cocina al noreste
    private static final Act WIPE = act("wipe", 96), SERVE = act("serve", 60), COOK = act("cook", 120);
    private static final Spot INN_HALL = at(23, -14, -90.0F, act("gesture", 44));

    public static final NpcProfile ALDEN = new NpcProfile("alden", "Alden", "Posadero", List.of(
        from(100, at(21, -16, 180.0F, WIPE), at(26, -12, 0.0F, WIPE), at(31, -16, 180.0F, WIPE)),
        from(6100, at(26, -20, 0.0F, SERVE, act("gesture", 44)), at(29, -14, 0.0F, SERVE)),
        from(9200, at(32, -18, 180.0F, COOK), at(22, -14, -90.0F, SERVE), at(26, -16, 180.0F, WIPE)),
        from(13200, INN_HALL, at(29, -14, 90.0F, SERVE), at(26, -20, 0.0F))),
        INN_HALL, 0, 0.55, new AldenScript());

    // herboristería: alambique al oeste, mesa al centro, macetas al sur y el jardín visto desde fuera de la cerca
    private static final Act GRIND = act("grind", 120), INSPECT = act("inspect", 80), BREW = act("brew", 72), SNIFF = act("sniff", 56);
    private static final Spot HERB_HOME = at(-28, -44, 0.0F, SNIFF);

    public static final NpcProfile LIRIA = new NpcProfile("liria", "Liria", "Herbolaria", List.of(
        from(600, at(-39, -47, 90.0F, INSPECT, SNIFF), at(-39, -42, 90.0F, INSPECT)),
        from(5400, at(-30, -44, 180.0F, GRIND), at(-34, -47, 90.0F, BREW), at(-32, -43, 0.0F, INSPECT, SNIFF)),
        from(10300, at(-39, -52, 90.0F, INSPECT), at(-31, -48, 180.0F, SNIFF, GRIND)),
        from(12700, HERB_HOME, at(-30, -44, 180.0F, GRIND))),
        HERB_HOME, 0, 0.5, new LiriaScript());

    // herrería: yunque, hornos, piedra de afilar y la casa al fondo
    private static final Act HAMMER = act("hammer", 132), TONGS = act("tongs", 64), EXAMINE = act("examine", 80), BELLOWS = act("bellows", 120);
    private static final Spot FORGE_HOME = at(43, 13, 90.0F, EXAMINE);

    public static final NpcProfile DAREN = new NpcProfile("daren", "Daren", "Herrero", List.of(
        from(1100, at(33, 11, 180.0F, BELLOWS, TONGS), at(34, 14, 180.0F, HAMMER), at(36, 15, 0.0F, TONGS)),
        from(6500, at(33, 14, 0.0F, EXAMINE), at(32, 15, 0.0F, EXAMINE, act("gesture", 40))),
        from(7900, at(34, 14, 180.0F, HAMMER), at(33, 11, 180.0F, BELLOWS), at(36, 15, 0.0F, TONGS)),
        from(12300, FORGE_HOME)),
        FORGE_HOME, 0, 0.45, new DarenScript());

    // guardia: ronda entre la torre, la plaza y la casa de guardia; no se refugia
    private static final Act GUARD = act("guard", 160), LOOK = act("look", 100), SHIFT = act("shift", 60);

    public static final NpcProfile SERAH = new NpcProfile("serah", "Serah", "Guardia", List.of(
        from(0, at(-45, 0, -90.0F, LOOK), at(-20, 0, -90.0F, SHIFT), at(-4, -11, 0.0F, LOOK), at(14, 4, -90.0F, LOOK), at(-20, 1, 90.0F, SHIFT)),
        from(4200, at(-52, 5, 180.0F, GUARD, LOOK, SHIFT)),
        from(7600, at(-45, 0, -90.0F, LOOK), at(-4, -11, 180.0F, GUARD), at(0, 12, 0.0F, LOOK), at(-20, 1, 90.0F, SHIFT)),
        from(11500, at(-52, -7, 0.0F, SHIFT, GUARD)),
        from(12800, at(-52, 5, 180.0F, LOOK, GUARD), at(-20, 0, -90.0F, LOOK), at(-4, -11, 180.0F, LOOK))),
        null, 16, 0.55, new SerahScript());

    // biblioteca: atril al centro, estanterías en los muros
    private static final Act READ = act("read", 200), WRITE = act("write", 130), SHELVE = act("shelve", 72), SORT = act("sort", 80);
    private static final Spot LIBRARY_HOME = at(31, -37, 180.0F, READ);

    public static final NpcProfile MAELIS = new NpcProfile("maelis", "Maelis", "Bibliotecaria", List.of(
        from(1600, at(31, -44, 180.0F, SHELVE), at(26, -40, 90.0F, SORT, SHELVE), at(36, -40, -90.0F, SHELVE)),
        from(6900, at(31, -39, 180.0F, READ), at(31, -41, 0.0F, WRITE)),
        from(11200, at(26, -40, 90.0F, SORT), at(31, -44, 180.0F, SHELVE)),
        from(14600, LIBRARY_HOME, at(31, -41, 0.0F, WRITE))),
        LIBRARY_HOME, 0, 0.45, new MaelisScript());

    /** Los cinco de la historia: tienen encargos y voz propia. */
    public static final List<NpcProfile> MAIN = List.of(ALDEN, LIRIA, DAREN, SERAH, MAELIS);

    /** Todo el que vive o pasa por Valdoria. Los ids son estables: el Arco 3 podrá decidir qué pasa con cada uno. */
    public static final List<NpcProfile> ALL = Stream.of(MAIN, Residents.ALL, MathersVillage.ALL).flatMap(List::stream).toList();

    public static NpcProfile byId(String id) {
        for (NpcProfile p : ALL) if (p.id().equals(id)) return p;
        return null;
    }
}
