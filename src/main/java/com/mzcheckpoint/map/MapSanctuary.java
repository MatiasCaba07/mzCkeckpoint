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

    public static final int FLOOR_Y = 80, ROOM_X0 = -492, ROOM_X1 = -477, ROOM_Z0 = -1154, ROOM_Z1 = -1139;
    /** Back-wall anchor expected by GardenGateService (same meaning as SanctuaryPlan.GARDEN_GATE): centre column, feet level, lz -18. */
    public static final int GATE_X = -485, GATE_Y = FLOOR_Y + 1, GATE_Z = -1151;
    /** Tomb door cells (west doorway): one layer at X -493, Z -1147..-1146, Y 81..83. */
    public static final int TOMB_X = -493, TOMB_Z0 = -1147, TOMB_Z1 = -1146, TOMB_Y0 = 81, TOMB_Y1 = 83;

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
            return ring || spine || (ax <= 4 && speck(x, z)) ? Kind.GLOWFLOOR : Kind.DARK_TILE;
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
