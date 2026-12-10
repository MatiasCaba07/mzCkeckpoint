package com.mzcheckpoint.map;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry of the pendant chamber inside the real Sanctuary of the Re:Zero map (no Minecraft imports; tested by MapSim).
 * Verified on the map blocks (see MUNDO_BASE.md): a 16x16 room, interior X -492..-477, Z -1154..-1139, floor Y80, two real doorways of 2x3 at Z -1147/-1146:
 * EAST (X -476) = sanctuary entrance and exit, always open; WEST (X -493) = tomb door, closed for each player until they come back from the Garden.
 * The pad copies the old chamber (SanctuaryPlan: ring + spine + specks of lit floor, four pillars with a rune band) on the room floor.
 */
public final class MapSanctuary {
    private MapSanctuary() {}

    public enum Kind { AIR, DARK_TILE, GLOWFLOOR, PILLAR, RUNE }
    public record Cell(int x, int y, int z, Kind kind) {}

    private static final int B_FLOOR_Y = 80, B_ROOM_X0 = -492, B_ROOM_X1 = -477, B_ROOM_Z0 = -1154, B_ROOM_Z1 = -1139, B_GATE_X = -485, B_GATE_Z = -1151;
    private static final int B_TOMB_X = -493, B_TOMB_Z0 = -1147, B_TOMB_Z1 = -1146, B_TOMB_Y0 = 81, B_TOMB_Y1 = 83;
    /** WORLD coordinates. In a template world they are the map's own; in a RezeroMap (regions) world {@link #shift} moves them rigidly, once, at server start (see MapFrame). */
    public static volatile int FLOOR_Y = B_FLOOR_Y, ROOM_X0 = B_ROOM_X0, ROOM_X1 = B_ROOM_X1, ROOM_Z0 = B_ROOM_Z0, ROOM_Z1 = B_ROOM_Z1;
    /** Back-wall anchor expected by GardenGateService (same meaning as SanctuaryPlan.GARDEN_GATE): centre column, feet level, lz -18. */
    public static volatile int GATE_X = B_GATE_X, GATE_Y = B_FLOOR_Y + 1, GATE_Z = B_GATE_Z;
    /** Tomb door cells (west doorway): one layer at X -493, Z -1147..-1146, Y 81..83. */
    public static volatile int TOMB_X = B_TOMB_X, TOMB_Z0 = B_TOMB_Z0, TOMB_Z1 = B_TOMB_Z1, TOMB_Y0 = B_TOMB_Y0, TOMB_Y1 = B_TOMB_Y1;

    /** Places the room at (original + d). (0,0,0) restores the map's own position. */
    public static synchronized void shift(int dx, int dy, int dz) {
        FLOOR_Y = B_FLOOR_Y + dy; ROOM_X0 = B_ROOM_X0 + dx; ROOM_X1 = B_ROOM_X1 + dx; ROOM_Z0 = B_ROOM_Z0 + dz; ROOM_Z1 = B_ROOM_Z1 + dz;
        GATE_X = B_GATE_X + dx; GATE_Y = B_FLOOR_Y + 1 + dy; GATE_Z = B_GATE_Z + dz;
        TOMB_X = B_TOMB_X + dx; TOMB_Z0 = B_TOMB_Z0 + dz; TOMB_Z1 = B_TOMB_Z1 + dz; TOMB_Y0 = B_TOMB_Y0 + dy; TOMB_Y1 = B_TOMB_Y1 + dy;
    }

    /** lz as in the old plan: z -1151 is lz -18, so z -1143 is lz -10. */
    static int lzOf(int z) { return z - GATE_Z - 18; }

    private static boolean speck(int x, int z) {
        long h = x * 73856093L ^ z * 19349663L ^ 41L * 83492791L;
        h ^= h >>> 13; h *= 0x5bd1e995L; h ^= h >>> 15;
        return Math.floorMod(h, 100L) < 9;
    }

    /** What belongs at this block, or null if outside the pad (footprint X -490..-480, Z -1150..-1143, floor Y80 and Y81..85). */
    public static Kind kindAt(int x, int y, int z) {
        int ax = Math.abs(x - GATE_X), lz = lzOf(z);
        if (ax > 5 || lz < -17 || lz > -10 || y < FLOOR_Y || y > FLOOR_Y + 5) return null;
        if (y == FLOOR_Y) {
            boolean ring = ax <= 2 && lz >= -15 && lz <= -12 && (ax == 2 || lz == -15 || lz == -12);
            boolean spine = ax == 0 && lz >= -16 && lz <= -11;
            // specks are hashed in the map's own frame: the same pattern wherever the room is
            return ring || spine || (ax <= 4 && speck(x - (GATE_X - B_GATE_X), z - (GATE_Z - B_GATE_Z))) ? Kind.GLOWFLOOR : Kind.DARK_TILE;
        }
        if (ax == 4 && (lz == -15 || lz == -12)) return y == FLOOR_Y + 1 || y == FLOOR_Y + 5 ? Kind.PILLAR : Kind.RUNE;
        return Kind.AIR;
    }

    public static List<Cell> cells() {
        List<Cell> out = new ArrayList<>();
        for (int x = GATE_X - 5; x <= GATE_X + 5; x++)
            for (int z = GATE_Z + 1; z <= GATE_Z + 8; z++)
                for (int y = FLOOR_Y; y <= FLOOR_Y + 5; y++) out.add(new Cell(x, y, z, kindAt(x, y, z)));
        return out;
    }

    public static List<int[]> tombDoorCells() {
        List<int[]> out = new ArrayList<>();
        for (int z = TOMB_Z0; z <= TOMB_Z1; z++) for (int y = TOMB_Y0; y <= TOMB_Y1; y++) out.add(new int[] {TOMB_X, y, z});
        return out;
    }
}
