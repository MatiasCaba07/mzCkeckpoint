package com.mzcheckpoint.map;

import java.util.List;

/**
 * Places of the Re:Zero map where the ecosystem (Mabeast dens, nests, events) and the Witch Cult must never build or act (pure).
 * Sanctuary + village (X -275..-107 village, ruin X -504..-398) and the Great Tree are MEASURED; the other radii are generous estimates around the
 * known places (MapPlaces) and are backed by the "human-made blocks" check ({@link MapGuard}) at the moment of building.
 */
public final class MapZones {
    private MapZones() {}

    /** Barrier of the map: circle around the tomb ruin (X -504..-398, Z -1178..-1115) and the village (X -275..-107, Z -1242..-1075), measured: farthest corner is 216 from the centre. */
    private static final int B_BARRIER_X = -306, B_BARRIER_Z = -1159;
    public static volatile int BARRIER_X = B_BARRIER_X, BARRIER_Z = B_BARRIER_Z;
    public static final int BARRIER_RADIUS = 224, BARRIER_SLOTS = 64;

    public record Zone(String id, int x, int z, int radius, boolean measured) {}

    private static List<Zone> templateZones() {
        return List.of(
            new Zone("santuario", BARRIER_X, BARRIER_Z, BARRIER_RADIUS + 8, true),
            new Zone("arbol", 152, -1288, 140, true),
            new Zone("mansion", -206, -816, 110, false),
            new Zone("capital", -9, -176, 260, false),
            new Zone("castillo", 500, -736, 120, false),
            new Zone("coliseo", 704, -431, 100, false),
            new Zone("pleyades", 171, 739, 80, false));
    }

    public static volatile List<Zone> ALL = templateZones();

    /** RezeroMap (regions) world: only the two measured zones exist, moved with their regions; the estimated places of the original map do not. Pass dx/dz = null when a region is not placed. */
    public static synchronized void configureRegions(int[] sanctuaryShiftXZ, int[] treeAxisXZ) {
        BARRIER_X = B_BARRIER_X + (sanctuaryShiftXZ == null ? 0 : sanctuaryShiftXZ[0]);
        BARRIER_Z = B_BARRIER_Z + (sanctuaryShiftXZ == null ? 0 : sanctuaryShiftXZ[1]);
        var z = new java.util.ArrayList<Zone>();
        if (sanctuaryShiftXZ != null) z.add(new Zone("santuario", BARRIER_X, BARRIER_Z, BARRIER_RADIUS + 8, true));
        if (treeAxisXZ != null) z.add(new Zone("arbol", treeAxisXZ[0], treeAxisXZ[1], 140, true));
        ALL = List.copyOf(z);
    }

    /** Back to the map's own zones (new server, template world). */
    public static synchronized void reset() { BARRIER_X = B_BARRIER_X; BARRIER_Z = B_BARRIER_Z; ALL = templateZones(); }

    /** @param margin the footprint of what is about to be built, which must also be clear of the zone. */
    public static boolean contains(int x, int z, int margin) {
        for (Zone q : ALL) if (Math.hypot(x - q.x(), z - q.z()) <= q.radius() + Math.max(0, margin)) return true;
        return false;
    }
}
