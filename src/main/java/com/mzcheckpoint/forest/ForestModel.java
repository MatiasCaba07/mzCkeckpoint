package com.mzcheckpoint.forest;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the dark forest around the Sanctuary has trees and what they look like (pure, deterministic from the seed).
 * One jittered candidate per 6x6 cell: spacing is guaranteed across chunk borders and every tree belongs to exactly one
 * chunk, so generating chunks in any order, or twice, never duplicates anything.
 *
 * Rings (distance from the Sanctuary centre): clearing (no trees) up to {@link #CLEAR}; sparse grove to the barrier;
 * dense forest to {@link #DENSE_END}; thinning out to {@link #RADIUS}.
 */
public final class ForestModel {
    private ForestModel() {}

    public static final int CELL = 6, CLEAR = 30, DENSE_END = 110, RADIUS = 150, PILLAR_KEEP_OUT = 4;

    public record Tree(int x, int z, int height, int leanX, int leanZ, int leanEvery, int canopy, int roots, long variant, boolean dead) {}

    /** Probability of a tree in a cell at distance {@code d} from the centre; {@code barrier} = barrier radius. */
    public static double density(double d, int barrier) {
        if (d < CLEAR || d > RADIUS) return 0.0;
        if (d < barrier) return 0.18;
        if (d <= DENSE_END) return 0.85;
        return 0.85 - (d - DENSE_END) / (double) (RADIUS - DENSE_END) * 0.70;   // 0.85 -> 0.15
    }

    /** True if the chunk may hold forest at all (cheap test before anything is loaded). */
    public static boolean chunkInRange(int chunkX, int chunkZ, int cx, int cz) {
        double mx = chunkX * 16 + 8, mz = chunkZ * 16 + 8;
        return Math.hypot(mx - cx, mz - cz) <= RADIUS + 16 * 1.5;
    }

    /** Trees whose trunk stands in this chunk. {@code slotX/slotZ} = barrier pillar positions to keep clear (may be empty). */
    public static List<Tree> treesIn(long seed, int chunkX, int chunkZ, int cx, int cz, int barrier, double[] slotX, double[] slotZ) {
        List<Tree> out = new ArrayList<>();
        int minX = chunkX * 16, minZ = chunkZ * 16;
        for (int ci = Math.floorDiv(minX - 1, CELL); ci <= Math.floorDiv(minX + 16, CELL); ci++)
            for (int cj = Math.floorDiv(minZ - 1, CELL); cj <= Math.floorDiv(minZ + 16, CELL); cj++) {
                long h = mix(seed ^ 0x464F52455354L ^ (ci * 0x9E3779B97F4A7C15L) ^ (cj * 0xC2B2AE3D27D4EB4FL));
                int x = ci * CELL + 1 + (int) Math.floorMod(h, 4L), z = cj * CELL + 1 + (int) Math.floorMod(h >>> 8, 4L);
                if (x < minX || x >= minX + 16 || z < minZ || z >= minZ + 16) continue;
                double d = Math.hypot(x - cx, z - cz);
                double chance = (Math.floorMod(h >>> 20, 1000L)) / 1000.0;
                if (chance >= density(d, barrier)) continue;
                if (nearPillar(x, z, slotX, slotZ)) continue;
                long v = mix(h + 0x51ED27L);
                boolean dead = Math.floorMod(v, 100L) < 12;
                int height = 9 + (int) Math.floorMod(v >>> 8, 9L);                  // 9..17
                int lx = (int) Math.floorMod(v >>> 16, 3L) - 1, lz = (int) Math.floorMod(v >>> 18, 3L) - 1;
                if (lx == 0 && lz == 0) lx = 1;
                out.add(new Tree(x, z, height, lx, lz, 3 + (int) Math.floorMod(v >>> 20, 3L), 3 + (int) Math.floorMod(v >>> 24, 2L),
                    3 + (int) Math.floorMod(v >>> 28, 3L), v, dead));
            }
        return out;
    }

    private static boolean nearPillar(int x, int z, double[] sx, double[] sz) {
        if (sx == null || sz == null) return false;
        for (int i = 0; i < Math.min(sx.length, sz.length); i++) if (Math.hypot(x - sx[i], z - sz[i]) < PILLAR_KEEP_OUT) return true;
        return false;
    }

    /** What to do with the ground of column (x,z): 0 nothing, 1 podzol, 2 coarse dirt, 3 moss. */
    public static int groundKind(long seed, int x, int z, int cx, int cz) {
        double d = Math.hypot(x - cx, z - cz);
        if (d > RADIUS) return 0;
        long h = mix(seed ^ 0x47524F554E44L ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL));
        long patch = mix(seed ^ (Math.floorDiv(x, 5) * 0x632BE59BD9B4E019L) ^ (Math.floorDiv(z, 5) * 0x8CB92BA72F3D8DD7L));   // 5x5 patches: clumps, not noise
        int p = (int) Math.floorMod(patch, 100L), c = (int) Math.floorMod(h, 100L);
        if (p < 35) return 1;
        if (p < 50) return c < 70 ? 2 : 1;
        if (p < 62) return 3;
        return c < 15 ? 1 : 0;
    }

    /** Small plant on top of the ground: 0 none, 1 fern, 2 dead bush, 3 moss carpet. */
    public static int plantKind(long seed, int x, int z) {
        long h = mix(seed ^ 0x504C414E54L ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL));
        int c = (int) Math.floorMod(h, 100L);
        if (c < 8) return 1;
        if (c < 12) return 2;
        if (c < 20) return 3;
        return 0;
    }

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
