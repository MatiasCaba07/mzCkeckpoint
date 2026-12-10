package com.mzcheckpoint.map;

import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionData;
import com.mzcheckpoint.worldgen.RegionLayout;
import com.mzcheckpoint.worldgen.RegionPlanner;

import net.minecraft.server.MinecraftServer;

/**
 * Where the map's own systems (pendant room, doors, barrier, Great Tree, whale finale) live in a RezeroMap (regions) world.
 * The generated regions keep the exact relative layout of the original structures, so each region is the original moved rigidly by one displacement:
 * (world origin of the structure) - (its origin in the map). That displacement is applied once to {@link MapSanctuary}, {@link SanctuaryRoom}, {@link MapTree}
 * and {@link MapZones}; every existing system then works on the generated structures without a second copy. Template worlds are never shifted.
 * The placements are persistent (rezero_regions.properties), so the displacement is the same after every restart.
 */
public final class MapFrame {
    private MapFrame() {}

    /** Origin of the structures in the map (ESTRUCTURAS_MANIFEST.json, punto_origen_en_mapa_original). */
    static final int[] SANCTUARY_ORIGIN = {-508, 57, -1246}, TREE_ORIGIN = {80, 66, -1388};

    private static volatile boolean regions, sanctuary, tree;
    private static MinecraftServer inited;

    /** A RezeroMap (regions) world (the map systems are on, shifted). */
    public static boolean regions() { return regions; }
    /** The Sanctuary exists where the map systems expect it: always in a template world; in a regions world only if the region found a valid site. */
    public static boolean sanctuaryOn() { return !regions || sanctuary; }
    public static boolean treeOn() { return !regions || tree; }

    /** Idempotent; safe from the server thread and from worldgen threads. A normal world is left untouched. */
    public static synchronized void init(MinecraftServer server) {
        if (inited == server) return;
        reset();
        inited = server;
        if (!NaturalWorldgen.regionsActive(server)) return;
        RegionLayout.ensure(server);
        int[] sh = displacement("sanctuary", "sanctuary_village_tomb", SANCTUARY_ORIGIN), th = displacement("great_tree", "great_tree", TREE_ORIGIN);
        if (sh != null) { MapSanctuary.shift(sh[0], sh[1], sh[2]); SanctuaryRoom.shift(sh[0], sh[1], sh[2]); sanctuary = true; }
        if (th != null) { MapTree.shift(th[0], th[1], th[2]); tree = true; }
        MapZones.configureRegions(sh == null ? null : new int[] {sh[0], sh[2]}, th == null ? null : new int[] {MapTree.AXIS_X, MapTree.AXIS_Z});
        regions = true;
        System.out.println("[mzcheckpoint] RezeroMap regiones: Santuario " + (sh == null ? "SIN SITIO" : "desplazado " + sh[0] + "," + sh[1] + "," + sh[2] + " (sala del portal en x=" + MapSanctuary.ROOM_X0 + " z=" + MapSanctuary.ROOM_Z0 + ")")
            + " | Gran Arbol " + (th == null ? "SIN SITIO" : "eje " + MapTree.AXIS_X + "," + MapTree.AXIS_Z + " base Y" + MapTree.BASE_Y));
    }

    public static synchronized void reset() {
        regions = false; sanctuary = false; tree = false; inited = null;
        MapSanctuary.shift(0, 0, 0); SanctuaryRoom.shift(0, 0, 0); MapTree.shift(0, 0, 0); MapZones.reset();
    }

    /** World origin of the structure minus its origin in the map, or null when the region is not placed. */
    static int[] displacement(String group, String structure, int[] mapOrigin) {
        RegionPlanner.Placement pl = RegionLayout.placement(group);
        if (pl == null) return null;
        for (RegionData.Group g : RegionLayout.groups()) {
            if (!g.name().equals(group)) continue;
            for (RegionData.Structure s : g.structures()) {
                if (!s.id().equals(structure)) continue;
                Integer y = pl.y().get(s.id());
                if (y == null) return null;
                return new int[] {pl.x() + s.rx() - mapOrigin[0], y - mapOrigin[1], pl.z() + s.rz() - mapOrigin[2]};
            }
        }
        return null;
    }
}
