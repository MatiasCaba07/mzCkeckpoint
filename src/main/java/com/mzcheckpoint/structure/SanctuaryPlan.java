package com.mzcheckpoint.structure;

/**
 * Blueprint of the physical Sanctuary: a stepped, moss-covered stone temple (pure, deterministic from the seed).
 * Local coordinates: (lx, lz) from the centre (-18..18, +x east, +z south), ly = 0 is the first AIR layer above the ground,
 * ly = -1 the ground floor, below it the foundation. The footprint stays 37x37 (centre, size and the three anchors are
 * the ones the rest of the mod relies on).
 *
 * <pre>
 *   south (front)                                   reference: the overgrown temple of the series
 *   plaza ........ lz 11..18   flagstones, moss, ferns
 *   stairs ....... lz 10..16   ax <= 7, four rises (stair / landing / stair / landing ...), ruined cheeks at ax 8..9
 *   platform ..... lz  7..9    ly 4 (walk level); two slim columns (ax 3) in front of the facade
 *   facade ....... lz  6       door (ax <= 1, pointed top), carved vine panels (ax 4..6), cornice at ly 9
 *   towers ....... ax 7..9     lz 4..8, up to ly 10, stepped caps (ly 11, 12)
 *   body ......... ax <= 9     lz -18..6, solid to ly 10, stepped crown (ly 11..13)
 *   hall ......... ax <= 5     lz -9..3, ly 4..8: lectern (0,-5); the Pendant Chamber (lz -17..-10, dark deepslate, 4 pillars, rune inlays that light up) behind a runed doorway in the wall at lz -9;
 *                              its back wall (lz -18) has a dark recessed doorway framed in runes. Replaces the old Garden Gate niche.
 *   wings ........ ax 10..18   three descending terraces (top ly 8 / 6 / 4); a library room (west, open)
 *                              and the tea room (east, sealed behind bars) inside the first terrace
 * </pre>
 * A death never rewinds it (the placer uses BlockJournal.unrecorded). Everything above ly 13 is air.
 */
public final class SanctuaryPlan {
    private SanctuaryPlan() {}

    public static final int HALF = 18, LY_MIN = -14, LY_MAX = 15, LEVELS = LY_MAX - LY_MIN + 1;
    /** Walk level of the platform, the hall and the rooms (the first air layer above their floor). */
    public static final int FLOOR = 4;
    /** Version of this blueprint; the saved structure state is rebuilt when it is older. */
    public static final int VERSION = 3;

    public enum Mat {
        KEEP, AIR, FOUND, BRICK, MOSSY, CRACKED, CHISELED, OVERGROWN, RELIEF, PILLAR, TILE, STAIR_N, ROOTS, MOSS, PODZOL,
        BARS, LANTERN_HANG, LANTERN_STAND, FERN, DEAD_BUSH, AZALEA, GRAY_CARPET, MOSS_CARPET, COBWEB, LECTERN, GATE_FILL, SHELF,
        /** Pendant chamber: dark stone (walls / floor / pillars) and the blocks that light up (carved runes, floor inlays). */
        DARK, DARK_TILE, DARK_PILLAR, RUNE, GLOWFLOOR;

        /** Something a player can walk through (no collision). */
        public boolean passable() {
            return this == AIR || this == KEEP || this == FERN || this == DEAD_BUSH || this == GRAY_CARPET || this == MOSS_CARPET || this == COBWEB;
        }
        /** Full-ish solid masonry a plant/carpet may rest on. */
        public boolean masonry() {
            return this == BRICK || this == MOSSY || this == CRACKED || this == CHISELED || this == OVERGROWN || this == RELIEF || this == TILE || this == FOUND;
        }
        /** Iron bars connect to these. */
        public boolean barsConnect() { return masonry() || this == PILLAR || this == BARS || this == GATE_FILL || this == SHELF; }
    }

    // Anchors (local; [1] is the y offset above the ground floor), for the lectern GUI, the garden portal and Echidna.
    public static final int[] LECTERN = {0, FLOOR, -5}, GARDEN_GATE = {0, FLOOR, -18}, TEA_ROOM = {12, FLOOR, 0}, ENTRANCE = {0, 0, 18};

    // ------------------------------------------------------------------ public API

    /** The {@link Mat} of every layer ly = LY_MIN..LY_MAX at (lx, lz); index = ly - LY_MIN. All KEEP outside the footprint. */
    public static Mat[] column(long seed, int lx, int lz) {
        Mat[] out = new Mat[LEVELS];
        for (int ly = LY_MIN; ly <= LY_MAX; ly++) out[ly - LY_MIN] = at(seed, lx, ly, lz);
        return out;
    }

    public static Mat at(long seed, int lx, int ly, int lz) {
        if (ly < LY_MIN || ly > LY_MAX || Math.abs(lx) > HALF || Math.abs(lz) > HALF) return Mat.KEEP;
        Mat m = shape(seed, lx, ly, lz);
        if (rooted(seed, lx, ly, lz, m)) return Mat.ROOTS;
        if (m == Mat.AIR && ly >= 0) return decor(seed, lx, ly, lz);
        return m;
    }

    // ------------------------------------------------------------------ shape (no roots, no decoration)

    /** Number of solid layers above the ground (ly < result is solid) of the massive parts, before carving. */
    private static int mass(int ax, int lx, int lz) {
        if (lz >= -18 && lz <= 6 && ax <= 9) return 11;                              // body
        if (lz >= 7 && lz <= 8 && ax >= 7 && ax <= 9) return 11;                       // towers (front part)
        if (ax >= 10 && ax <= 14) {                                                    // first terrace + its apron
            if (lz >= -14 && lz <= 5) return 9;
            if (lz >= 6 && lz <= 9) return 5;
            return 0;
        }
        if (ax >= 15 && ax <= 17) return (lz >= -12 && lz <= 7) ? 7 : 0;              // second terrace
        if (ax == 18) return (lz >= -10 && lz <= 6) ? 5 : 0;                           // third terrace
        // front: platform, stairs, ruined cheeks
        if (lz >= 7 && lz <= 9 && ax <= 9) return FLOOR;
        if (lz >= 10 && lz <= 16 && ax <= 9) {
            if (ax <= 7) return switch (lz) { case 16 -> 1; case 15 -> 1; case 14 -> 2; case 13 -> 2; case 12 -> 3; case 11 -> 3; default -> 4; };
            return switch (lz) { case 10 -> 4; case 11, 12 -> 3; case 13, 14 -> 2; default -> 1; };   // cheeks
        }
        return 0;
    }

    /** Is (lx, lz) one of the stair rows (a stair block sits on top of the solid column)? Returns the rise k (1..4) or 0. */
    private static int stairRise(int ax, int lz) {
        if (ax > 7) return 0;
        return switch (lz) { case 16 -> 1; case 14 -> 2; case 12 -> 3; case 10 -> 4; default -> 0; };
    }

    private static Mat shape(long seed, int lx, int ly, int lz) {
        int ax = Math.abs(lx), az = Math.abs(lz);
        if (ly < -1) return Mat.FOUND;
        int top = mass(ax, lx, lz);
        if (ly == -1) return groundFloor(seed, ax, lx, lz, top);

        // ---- ruined cheeks beside the stairs: erosion lowers some of them
        if (lz >= 10 && lz <= 16 && ax >= 8 && ax <= 9) {
            int t = top - (Math.floorMod(hash(seed, lx, lz, 21), 100L) < 35 ? 1 : 0) - (ax == 9 && Math.floorMod(hash(seed, lx, lz, 22), 100L) < 40 ? 1 : 0);
            return ly < t ? wall(seed, lx, ly, lz) : Mat.AIR;
        }
        // ---- stairs
        int k = stairRise(ax, lz);
        if (k > 0) return ly < k - 1 ? Mat.OVERGROWN : ly == k - 1 ? Mat.STAIR_N : Mat.AIR;
        if (lz >= 10 && lz <= 16 && ax <= 7) return ly < top ? Mat.OVERGROWN : Mat.AIR;   // landings

        // ---- extras that rise above or stand in front of the mass
        if (ly >= 11) return crown(seed, ax, lx, ly, lz);
        if (lz == 7 && ax == 3 && ly >= FLOOR && ly <= 8) return Mat.PILLAR;               // the two slim columns of the facade
        if (lz == 7 && ax <= 6 && ly == 9) return ax % 2 == 0 ? Mat.CHISELED : Mat.BRICK;  // cornice that overhangs the columns
        if (lz == 9 && ax == 8 && ly == FLOOR) return Mat.LANTERN_STAND;                    // lamps on the platform corners

        if (ly >= top) return outsideRuin(seed, ax, lx, ly, lz, top);

        // ---- carved-out spaces inside the mass (everything below is solid by default)
        Mat inner = hollow(seed, ax, lx, ly, lz);
        if (inner != null) return inner;
        return wallOrFeature(seed, ax, lx, ly, lz);
    }

    /** Stepped crown above the body and the tower caps (ly 11..13). */
    private static Mat crown(long seed, int ax, int lx, int ly, int lz) {
        boolean solid = switch (ly) {
            case 11 -> (ax <= 6 && lz >= -14 && lz <= 4) || (ax >= 7 && ax <= 9 && lz >= 4 && lz <= 8);
            case 12 -> (ax <= 4 && lz >= -12 && lz <= 2) || (ax == 8 && lz >= 5 && lz <= 7);
            case 13 -> ax <= 2 && lz >= -10 && lz <= 0;
            default -> false;
        };
        return solid ? wall(seed, lx, ly, lz) : Mat.AIR;
    }

    /** Spaces carved into the solid mass; null = not hollow. */
    private static Mat hollow(long seed, int ax, int lx, int ly, int lz) {
        int az = Math.abs(lz);
        // hall: ax <= 5, lz -17..3, air ly 4..8, tile floor at ly 3
        if (ax <= 5 && lz >= -17 && lz <= 3) {
            if (ly == FLOOR - 1) return chamber(lz) ? chamberFloor(seed, lx, ax, lz) : Mat.TILE;
            if (ly >= FLOOR && ly <= 8) return chamber(lz) ? chamberContent(ax, ly, lz) : lz == -9 ? partition(ax, ly) : hallContent(seed, ax, lx, ly, lz);
        }
        // door channel through the facade wall
        if (ax <= 1 && lz >= 4 && lz <= 6) {
            if (ly == FLOOR - 1) return Mat.TILE;
            if (ly >= FLOOR && ly <= 7) return Mat.AIR;
            if (ly == 8 && ax == 0) return Mat.AIR;                                       // pointed top
        }
        // Pendant Chamber: dark recessed doorway in the back wall, framed by runes (they light up with the chamber)
        if (lz == -18) {
            if (ax <= 1 && ly >= FLOOR && ly <= 7) return Mat.DARK;
            if (ax == 2 && ly >= FLOOR && ly <= 8) return Mat.RUNE;
            if (ax <= 2 && ly == 8) return Mat.RUNE;
            if (ax <= 5 && ly >= FLOOR && ly <= 8) return Mat.DARK;
        }
        // corridors to the wing rooms (ax 6..10, lz -1..1), east one barred at ax = 7
        if (az <= 1 && ax >= 6 && ax <= 10) {
            if (ly == FLOOR - 1) return Mat.TILE;
            if (ly >= FLOOR && ly <= 6) return (lx > 0 && ax == 7) ? Mat.BARS : Mat.AIR;
        }
        // wing rooms: ax 11..13, lz -4..4
        if (ax >= 11 && ax <= 13 && az <= 4) {
            if (ly == FLOOR - 1) return Mat.TILE;
            if (ly >= FLOOR && ly <= 7) return roomContent(seed, ax, lx, ly, lz);
        }
        return null;
    }

    /** The Pendant Chamber: lz -17..-10 inside the hall's north end (ax <= 5). */
    private static boolean chamber(int lz) { return lz >= -17 && lz <= -10; }

    private static Mat chamberFloor(long seed, int lx, int ax, int lz) {
        boolean ring = ax <= 2 && lz >= -15 && lz <= -12 && (ax == 2 || lz == -15 || lz == -12);
        boolean spine = ax == 0 && lz >= -16 && lz <= -11;
        boolean speck = ax <= 4 && Math.floorMod(hash(seed, lx, lz, 41), 100L) < 9;
        return ring || spine || speck ? Mat.GLOWFLOOR : Mat.DARK_TILE;
    }

    /** Four pillars (ax 4) with a lit rune band, nothing else: the room is empty and dark. */
    private static Mat chamberContent(int ax, int ly, int lz) {
        if (ax == 4 && (lz == -15 || lz == -12)) return ly == FLOOR || ly == 8 ? Mat.DARK_PILLAR : Mat.RUNE;
        return Mat.AIR;
    }

    /** The wall between the hall and the chamber (lz -9): a runed doorway 3 wide, 3 high. */
    private static Mat partition(int ax, int ly) {
        if (ax <= 1 && ly <= FLOOR + 2) return Mat.AIR;
        if ((ax == 2 && ly <= FLOOR + 3) || (ax <= 2 && ly == FLOOR + 3)) return Mat.RUNE;
        return Mat.DARK;
    }

    private static Mat hallContent(long seed, int ax, int lx, int ly, int lz) {
        if (ly == FLOOR && lx == LECTERN[0] && lz == LECTERN[2]) return Mat.LECTERN;
        if (ax == 3 && (lz == -12 || lz == -8 || lz == -4 || lz == 0)) return Mat.PILLAR;             // interior colonnade
        if (ly == 8 && ax == 4 && Math.floorMod(lz, 4) == 2 && lz < 2) return Mat.LANTERN_HANG;
        if (ly == 8 && lx == 0 && (lz == -14 || lz == -6)) return Mat.LANTERN_HANG;
        return Mat.AIR;
    }

    private static Mat roomContent(long seed, int ax, int lx, int ly, int lz) {
        if (ly == 7 && ax == 12 && Math.abs(lz) % 4 == 0 && Math.abs(lz) <= 4) return Mat.LANTERN_HANG;
        if (lx < 0 && ax == 13 && ly <= FLOOR + 1 && Math.abs(lz) <= 3) return Mat.SHELF;               // library shelves (west only)
        if (ly == 5 && Math.floorMod(hash(seed, lx, lz, 17), 100L) < 4) return Mat.COBWEB;
        return Mat.AIR;
    }

    private static Mat wallOrFeature(long seed, int ax, int lx, int ly, int lz) {
        // side walls of the Pendant Chamber: dark stone with three vertical rune chains
        if (ax == 6 && lz >= -17 && lz <= -10 && ly >= FLOOR && ly <= 8)
            return (lz == -16 || lz == -13 || lz == -11) && ly >= FLOOR + 1 && ly <= FLOOR + 3 ? Mat.RUNE : Mat.DARK;
        // carved vine panels on both sides of the door, on the front face of the facade
        if (lz == 6 && ax >= 4 && ax <= 6 && ly >= FLOOR && ly <= 8) return Mat.RELIEF;
        // door jambs and lintel
        if (lz == 6 && ax == 2 && ly >= FLOOR && ly <= 8) return Mat.CHISELED;
        if (lz == 6 && ax == 1 && ly == 8) return Mat.CHISELED;
        // the cornice course along the top of the facade
        if (ly == 9 && lz >= 4 && lz <= 6 && ax <= 6) return ax % 2 == 0 ? Mat.CHISELED : Mat.BRICK;
        // the carved ring on the front of the wing aprons
        if (lz == 9 && ly == 2 && ax == 12) return Mat.CHISELED;
        // interior floors under rooms are tiles; everything else is masonry
        return wall(seed, lx, ly, lz);
    }

    /** Terrace tops, rubble on the ground and the few ruined stubs near the edge of the footprint (ly >= mass). */
    private static Mat outsideRuin(long seed, int ax, int lx, int ly, int lz, int top) {
        if (top == 0 && ly <= 2 && (ax >= 15 || Math.abs(lz) >= 15) && lz < 11) {
            long h = Math.floorMod(hash(seed, lx, lz, 31), 100L);
            if (h < 6 && ly < 1 + Math.floorMod(hash(seed, lx, lz, 32), 3L)) return h < 3 ? Mat.OVERGROWN : Mat.MOSSY;
        }
        return Mat.AIR;
    }

    private static Mat wall(long seed, int lx, int ly, int lz) {
        long h = Math.floorMod(hash(seed, lx, ly, lz), 100L);
        if (ly <= 5) return h < 45 ? Mat.OVERGROWN : h < 60 ? Mat.MOSSY : h < 85 ? Mat.BRICK : Mat.CRACKED;
        return h < 30 ? Mat.OVERGROWN : h < 45 ? Mat.MOSSY : h < 78 ? Mat.BRICK : Mat.CRACKED;
    }

    private static Mat groundFloor(long seed, int ax, int lx, int lz, int top) {
        if (top > 0) return Mat.BRICK;
        long h = Math.floorMod(hash(seed, lx, lz, 5), 100L);
        if (lz >= 11 && ax <= 3) return Mat.TILE;                                          // the worn path to the stairs
        if (lz >= 11 && lz <= 18 && ax <= 12) return h < 30 ? Mat.TILE : h < 75 ? Mat.MOSS : Mat.PODZOL;
        return h < 55 ? Mat.MOSS : h < 85 ? Mat.PODZOL : Mat.OVERGROWN;
    }

    // ------------------------------------------------------------------ roots and decoration

    private static boolean rooted(long seed, int lx, int ly, int lz, Mat m) {
        return (m == Mat.OVERGROWN || m == Mat.MOSSY || m == Mat.BRICK || m == Mat.CRACKED) && ly >= 5 && ly != 9 && roots(seed, lx, ly, lz);
    }

    /** Twisting roots over the exposed faces (diagonal streaks); only where the cell touches open air. */
    private static boolean roots(long seed, int lx, int ly, int lz) {
        int ax = Math.abs(lx);
        if (ax <= 5 && lz >= -18 && lz <= 4) return false;                              // never inside the hall walls
        boolean zone = (lz >= 3 && lz <= 8 && ax <= 9) || (Math.abs(lx) >= 9 && ax <= 14) || ly >= 10;
        if (!zone) return false;
        if (Math.floorMod(lx * 2 + ly * 3 + lz, 7) != 0 || Math.floorMod(hash(seed, lx, ly, lz) >>> 7, 100L) >= 55) return false;
        return exposed(seed, lx, ly, lz);
    }

    private static boolean exposed(long seed, int lx, int ly, int lz) {
        return shape(seed, lx + 1, ly, lz).passable() || shape(seed, lx - 1, ly, lz).passable()
            || shape(seed, lx, ly, lz + 1).passable() || shape(seed, lx, ly, lz - 1).passable() || shape(seed, lx, ly + 1, lz).passable();
    }

    private static boolean skyOpen(long seed, int lx, int ly, int lz) {
        for (int y = ly + 1; y <= ly + 8 && y <= LY_MAX; y++) if (!shape(seed, lx, y, lz).passable()) return false;
        return true;
    }

    /** Plants on moss/podzol, ash on tiles, moss carpet on open masonry tops. Only on AIR cells. */
    private static Mat decor(long seed, int lx, int ly, int lz) {
        Mat below = ly == 0 ? shape(seed, lx, -1, lz) : shape(seed, lx, ly - 1, lz);
        long h = Math.floorMod(hash(seed, lx, lz, 13 + ly), 100L);
        if (below == Mat.MOSS || below == Mat.PODZOL) return h < 7 ? Mat.FERN : h < 9 ? Mat.DEAD_BUSH : h < 13 ? Mat.AZALEA : Mat.AIR;
        if (below == Mat.TILE) return h < 4 ? Mat.GRAY_CARPET : Mat.AIR;
        if (below.masonry() && h < 14 && !rooted(seed, lx, ly - 1, lz, below) && skyOpen(seed, lx, ly, lz)) return Mat.MOSS_CARPET;
        return Mat.AIR;
    }

    static long hash(long seed, int a, int b, int c) {
        long z = seed ^ 0x53414E43L ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (c * 0x165667B19E3779F9L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
