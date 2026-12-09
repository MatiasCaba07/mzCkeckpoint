package com.mzcheckpoint.ecosystem;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Pure model of the Mabeast ecosystem (no Minecraft imports; tested by EcoSim).
 *
 * The world is cut into regions of {@link #REGION} x {@link #REGION} blocks. Each region has AT MOST ONE site, decided only by the world seed and the region
 * coordinates ({@link #candidate}), so the result never depends on who explores first, nor on how many times a region is looked at.
 * What a site looks like is a list of {@link Mark}s relative to its centre ({@link #shape}); the service translates each {@link Mat} into a block.
 * Every mark lies within {@link #MAX_EXTENT} blocks of the centre, and a site's centre is 32..95 blocks inside its region, so two sites are always
 * at least 65 blocks apart and their footprints (32 + 32 = 64) never overlap, nor leave their own region.
 */
public final class EcoModel {
    private EcoModel() {}

    public static final int REGION = 128, MAX_EXTENT = 32;
    /** Percentage of regions that get a candidate before the biome filter (kept low on purpose: signs must stay subtle). */
    public static final int DENSITY_PERCENT = 24;

    public enum Kind {
        WOLGARM_DEN('w'), RAT_NEST('r'), WAGPIG_GROUND('p');
        public final char code;
        Kind(char c) { code = c; }
        public static Kind of(char c) { for (Kind k : values()) if (k.code == c) return k; return null; }
    }

    /** What a mark becomes. Ground-level ones act on the terrain surface at that column; NEST_* follow the highest block (canopy, ledge). */
    public enum Mat { PODZOL, COARSE, ROOTED, MUD, CLEAR_PLANT, FALLEN_LOG, DEAD_BUSH, MOSS_CARPET, SCRATCH, PAW, FEATHER, BOULDER, CRATER, FURROW, NEST_LEAF, NEST_MOSS }

    /** {@code arg}: PAW = trail number (0/1); FALLEN_LOG 0 = X axis (no longer produced by dens), 1 = Z axis; BOULDER size (1|2) + 10 * stone type (0..2); FURROW 0 = coarse dirt, 1 = rooted dirt. */
    public record Mark(int dx, int dz, Mat mat, int arg) {}
    /** A region's site before the biome is known: centre, a 0..99 roll (picks the species) and a seed for the shape. */
    public record Candidate(int rx, int rz, int x, int z, int roll, long variant) {}

    // biome classes handed in by the service
    public static final int OTHER = 0, FOREST = 1, DARK_FOREST = 2, TAIGA = 3, MOUNTAIN = 4;
    //                                        wolgarm den, rat nest, wagpig ground
    private static final int[][] WEIGHTS = {{0, 0, 0}, {4, 3, 2}, {6, 3, 1}, {3, 2, 3}, {0, 4, 3}};

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static int regionOf(int blockCoord) { return Math.floorDiv(blockCoord, REGION); }

    /** The region's candidate, or null when it has none (most regions). Deterministic from (seed, rx, rz). */
    public static Candidate candidate(long seed, int rx, int rz) {
        long h = mix(seed ^ 0x4D41424541535453L ^ (rx * 0x9E3779B97F4A7C15L) ^ (rz * 0xC2B2AE3D27D4EB4FL));
        if (Math.floorMod(mix(h + 1), 100L) >= DENSITY_PERCENT) return null;
        int x = rx * REGION + 32 + (int) Math.floorMod(mix(h + 2), 64L);
        int z = rz * REGION + 32 + (int) Math.floorMod(mix(h + 3), 64L);
        return new Candidate(rx, rz, x, z, (int) Math.floorMod(mix(h + 4), 100L), mix(h + 5));
    }

    /** Species for this biome class and roll (0..99); null when the biome has no habitat (class 0). */
    public static Kind pickKind(int roll, int biomeClass) {
        int[] w = WEIGHTS[Math.max(0, Math.min(WEIGHTS.length - 1, biomeClass))];
        int total = w[0] + w[1] + w[2];
        if (total <= 0) return null;
        int r = Math.max(0, Math.min(99, roll)) * total / 100;
        for (int i = 0; i < 3; i++) { r -= w[i]; if (r < 0) return Kind.values()[i]; }
        return null;
    }

    private static void add(List<Mark> l, int dx, int dz, Mat m, int arg) {
        if (Math.hypot(dx, dz) <= MAX_EXTENT) l.add(new Mark(dx, dz, m, arg));
    }

    public static List<Mark> shape(Kind kind, long variant) { return shape(kind, variant, DenCave.defaultDir(variant)); }

    /** {@code dir} (0..7, 45 degree steps) is the heading of the den's cave entrance; ignored by the other kinds. */
    public static List<Mark> shape(Kind kind, long variant, int dir) {
        SplittableRandom r = new SplittableRandom(variant);
        List<Mark> l = new ArrayList<>(96);
        switch (kind) {
            case WOLGARM_DEN -> den(l, r, dir);
            case RAT_NEST -> nest(l, r);
            case WAGPIG_GROUND -> ground(l, r);
        }
        return l;
    }

    /** Where the den's trails begin (the cave mouth), relative to the centre. */
    public static final int TRAIL_START = 13;

    /**
     * Pack den, outside part. The cave itself (mound, chambers, tunnel) is {@link DenCave}, built in 3D by the service. These marks are the surface traces around it:
     * flattened plants and dead bushes around the mouth, two paw trails that start at the mouth and end at scratched trunks (mud at their foot), one more scratched tree.
     * Marks that fall inside the mound are simply overwritten by the cave.
     */
    private static void den(List<Mark> l, SplittableRandom r, int dir) {
        double a0 = Math.floorMod(dir, 8) * Math.PI / 4;
        int mx = (int) Math.round(Math.cos(a0) * TRAIL_START), mz = (int) Math.round(Math.sin(a0) * TRAIL_START);
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {            // trampled ground in front of the mouth
            double d = Math.hypot(dx, dz);
            if (d <= 2.2) { add(l, mx + dx, mz + dz, Mat.CLEAR_PLANT, 0); add(l, mx + dx, mz + dz, r.nextBoolean() ? Mat.PODZOL : Mat.COARSE, 0); }
            else if (d <= 4.3 && r.nextInt(100) < 70) { add(l, mx + dx, mz + dz, Mat.CLEAR_PLANT, 0); add(l, mx + dx, mz + dz, r.nextBoolean() ? Mat.PODZOL : Mat.COARSE, 0); }
            else if (d <= 5.2 && r.nextInt(100) < 40) add(l, mx + dx, mz + dz, Mat.CLEAR_PLANT, 0);
        }
        for (int i = 0, n = 5 + r.nextInt(3); i < n; i++) { double ang = r.nextDouble() * 6.283, d = 12 + r.nextDouble() * 10; add(l, (int) Math.round(Math.cos(ang) * d), (int) Math.round(Math.sin(ang) * d), Mat.DEAD_BUSH, 0); }
        for (int i = 0; i < 24; i++) { double ang = r.nextDouble() * 6.283, d = 12 + r.nextDouble() * 12; add(l, (int) Math.round(Math.cos(ang) * d), (int) Math.round(Math.sin(ang) * d), Mat.CLEAR_PLANT, 0); }
        // Two paw trails start at the mouth (so they are visibly connected to the den), alternate left/right every 2 blocks like a gait, meander slightly
        // and end at a scratched trunk (the territorial mark; the mud at its foot is added by the service only if a trunk is really there).
        for (int t = 0; t < 2; t++) {
            double ang = a0 + (t == 0 ? -1 : 1) * (0.25 + r.nextDouble() * 0.45);
            int steps = 6 + r.nextInt(2), side = 1;
            double cx = mx, cz = mz;                                    // centre line, advanced step by step (no jumps when the heading drifts)
            for (int s = 0; s < steps; s++) {
                ang += (r.nextDouble() - 0.5) * 0.30;
                cx += Math.cos(ang) * 2.0; cz += Math.sin(ang) * 2.0;
                add(l, (int) Math.round(cx - Math.sin(ang) * side), (int) Math.round(cz + Math.cos(ang) * side), Mat.PAW, t);
                side = -side;
            }
            add(l, (int) Math.round(cx + Math.cos(ang) * 2), (int) Math.round(cz + Math.sin(ang) * 2), Mat.SCRATCH, 0);
        }
        double ang3 = r.nextDouble() * 6.283, d3 = 16 + r.nextDouble() * 12;                  // one more scratched tree somewhere in the territory
        add(l, (int) Math.round(Math.cos(ang3) * d3), (int) Math.round(Math.sin(ang3) * d3), Mat.SCRATCH, 0);
    }

    /** Nest: a ragged bowl of persistent leaves with a moss lining on the highest spot, scratched bark and black feathers scattered below. */
    private static void nest(List<Mark> l, SplittableRandom r) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= 0.9) add(l, dx, dz, Mat.NEST_MOSS, 0);
            else if (d >= 1.3 && d <= 2.4 && r.nextInt(100) < 85) add(l, dx, dz, Mat.NEST_LEAF, 0);
        }
        for (int i = 0, n = 6 + r.nextInt(4); i < n; i++) { double ang = r.nextDouble() * 6.283, d = 1 + r.nextDouble() * 6; add(l, (int) Math.round(Math.cos(ang) * d), (int) Math.round(Math.sin(ang) * d), Mat.FEATHER, 0); }
        for (int i = 0, n = 5 + r.nextInt(4); i < n; i++) { double ang = r.nextDouble() * 6.283, d = 8 + r.nextDouble() * 20; add(l, (int) Math.round(Math.cos(ang) * d), (int) Math.round(Math.sin(ang) * d), Mat.FEATHER, 0); }
        for (int i = 0; i < 3; i++) { double ang = r.nextDouble() * 6.283, d = 1 + r.nextDouble() * 6; add(l, (int) Math.round(Math.cos(ang) * d), (int) Math.round(Math.sin(ang) * d), Mat.SCRATCH, 0); }
    }

    /** Wagpig ground: a few displaced boulders each with a scar of rooted earth beside it, rooting furrows, flattened plants and small mud wallows. Radius up to ~20 (sparse), no dungeon. */
    private static void ground(List<Mark> l, SplittableRandom r) {
        for (int i = 0, n = 6 + r.nextInt(4); i < n; i++) {
            double ang = r.nextDouble() * 6.283, d = 2 + r.nextDouble() * 16;
            int bx = (int) Math.round(Math.cos(ang) * d), bz = (int) Math.round(Math.sin(ang) * d);
            add(l, bx, bz, Mat.BOULDER, (r.nextInt(100) < 35 ? 2 : 1) + 10 * r.nextInt(3));
            add(l, bx + (r.nextBoolean() ? 1 : -1), bz, Mat.CRATER, 0);
        }
        for (int i = 0, n = 4 + r.nextInt(3); i < n; i++) {
            double ang = r.nextDouble() * 6.283, d = 1 + r.nextDouble() * 12;
            int sx = (int) Math.round(Math.cos(ang) * d), sz = (int) Math.round(Math.sin(ang) * d);
            double dir = r.nextDouble() * 6.283;
            int len = 3 + r.nextInt(4), arg = r.nextInt(2);
            for (int s = 0; s < len; s++) add(l, sx + (int) Math.round(Math.cos(dir) * s), sz + (int) Math.round(Math.sin(dir) * s), Mat.FURROW, arg);
        }
        for (int i = 0; i < 24; i++) { double ang = r.nextDouble() * 6.283, d = r.nextDouble() * 20; add(l, (int) Math.round(Math.cos(ang) * d), (int) Math.round(Math.sin(ang) * d), Mat.CLEAR_PLANT, 0); }
        for (int i = 0, n = 3; i < n; i++) {   // three small wallows of 2 blocks each (never a lone block)
            double ang = r.nextDouble() * 6.283, d = r.nextDouble() * 14;
            int wx = (int) Math.round(Math.cos(ang) * d), wz = (int) Math.round(Math.sin(ang) * d);
            add(l, wx, wz, Mat.MUD, 0); add(l, wx + 1, wz, Mat.MUD, 0);
        }
    }
}
