package com.mzcheckpoint.worldgen;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.LongPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Organic transitions between constructions and the natural world (see PROPUESTA_REGIONBLENDING.md). Runs inside RegionFeature after RegionTerrain and RegionCleanup, before the templates:
 *  1. snapshot (before the terrain work): natural leaves around the footprint = the identity of every tree (species, shape);
 *  2. apply: leaves the terrain work cut away come back when a surviving log is within 6 steps (vanilla decay rule, the same one RegionCleanup uses), outside construction columns
 *     or at least CLEARANCE blocks above their highest block; then ground blending (sand / red sand / grass / gravel mix with noise) and edge details (boulders, dirt around trunks, one-block mounds).
 * Never writes: construction columns (except those overhanging leaves), blocks outside the known surface classes, chunks already complete, anything beyond the zone. No clock is used:
 * every decision is a function of (seed, x, z) and the blocks already there, with fixed caps per chunk.
 */
final class RegionBlending {
    private RegionBlending() {}
    static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("mzcheckpoint.blend", "true"));
    /** Width of the transition band outside the footprint (blocks), 16..32. */
    static final int ZONE = Math.max(16, Math.min(32, Integer.getInteger("mzcheckpoint.blendZone", 24)));
    static final int CLEARANCE = 4, N = 48, M = 80, MAX_LEAVES = 30000, MAX_BOULDERS = 6, MAX_MOUNDS = 20, MIN = Integer.MIN_VALUE, SEA_TOP = RegionTerrain.SEA_TOP;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    static final class Snapshot {
        final int ox, oz;                                   // origin of the 48x48 grid (chunk - 16)
        final boolean[][] fp48 = new boolean[N][N], fp80 = new boolean[M][M];
        final int[][] top = new int[N][N];
        boolean[][] band;                                   // footprint + 8
        final Map<Long, BlockState> leaves = new HashMap<>();
        Snapshot(ChunkPos c) { ox = c.getMinBlockX() - 16; oz = c.getMinBlockZ() - 16; }
    }

    private static boolean[][] dilate(boolean[][] a, int r) {
        int w = a.length, h = a[0].length;
        boolean[][] t = new boolean[w][h], out = new boolean[w][h];
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) if (a[i][j]) for (int d = -r; d <= r; d++) if (i + d >= 0 && i + d < w) t[i + d][j] = true;
        for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) if (t[i][j]) for (int d = -r; d <= r; d++) if (j + d >= 0 && j + d < h) out[i][j + d] = true;
        return out;
    }

    private static boolean persistent(BlockState st) { return st.hasProperty(LeavesBlock.PERSISTENT) && st.getValue(LeavesBlock.PERSISTENT); }
    private static boolean full(WorldGenLevel lv, int cx, int cz) { return lv.getChunk(cx, cz).getPersistedStatus() == ChunkStatus.FULL; }

    /** Call BEFORE RegionTerrain.shape. null = nothing of this group within reach of the chunk. */
    static Snapshot snapshot(WorldGenLevel lv, ChunkPos chunk, RegionData.Group g, RegionPlanner.Placement pl) {
        Snapshot s = new Snapshot(chunk);
        boolean any = false;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean[] m = RegionCleanup.mask(g, pl, chunk.x + dx, chunk.z + dz);
            if (m == RegionCleanup.EMPTY) continue;
            for (int lz = 0; lz < 16; lz++) for (int lx = 0; lx < 16; lx++) if (m[lz * 16 + lx]) {
                any = true;
                s.fp80[(dx + 2) * 16 + lx][(dz + 2) * 16 + lz] = true;
                if (dx >= -1 && dx <= 1 && dz >= -1 && dz <= 1) s.fp48[(dx + 1) * 16 + lx][(dz + 1) * 16 + lz] = true;
            }
        }
        if (!any) return null;
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) s.top[i][j] = RegionTerrain.topAt(g, pl, s.ox + i, s.oz + j);
        s.band = dilate(s.fp48, 8);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        outer:
        for (int i = 2; i < N - 2; i++) for (int j = 2; j < N - 2; j++) {
            if (!s.band[i][j]) continue;
            int x = s.ox + i, z = s.oz + j, lo = Math.max(lv.getMinY(), lv.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 3), hi = lv.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1;
            for (int y = lo; y <= hi; y++) {
                if (s.top[i][j] != MIN && y < s.top[i][j] + CLEARANCE) continue;
                BlockState st = lv.getBlockState(p.set(x, y, z));
                if (st.is(BlockTags.LEAVES) && !persistent(st)) {
                    s.leaves.put(BlendMath.pack(x, y, z), st);
                    if (s.leaves.size() >= MAX_LEAVES) break outer;
                }
            }
        }
        return s;
    }

    /** Call after RegionTerrain.shape / trimVegetation / RegionCleanup.run and before the templates. */
    static void apply(WorldGenLevel lv, ChunkPos chunk, RegionData.Group g, RegionPlanner.Placement pl, Snapshot s) {
        if (s == null) return;
        boolean[][] ok = new boolean[N][N];
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            boolean usable = dx == 0 && dz == 0 || !full(lv, chunk.x + dx, chunk.z + dz);   // a finished neighbour may hold player builds
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) ok[(dx + 1) * 16 + lx][(dz + 1) * 16 + lz] = usable;
        }
        Map<Long, Boolean> logCols = restoreLeaves(lv, s, ok);
        blendGround(lv, chunk, s, ok, logCols);
    }

    // ---------------------------------------------------------------- trees
    /** Returns the columns of the surviving natural logs (true = spruce) for the root patches. */
    private static Map<Long, Boolean> restoreLeaves(WorldGenLevel lv, Snapshot s, boolean[][] ok) {
        Map<Long, Boolean> cols = new HashMap<>();
        Set<Long> logs = new HashSet<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 2; i < N - 2; i++) for (int j = 2; j < N - 2; j++) {
            if (!s.band[i][j]) continue;
            int x = s.ox + i, z = s.oz + j, lo = Math.max(lv.getMinY(), lv.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 3), hi = lv.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1;
            for (int y = lo; y <= hi; y++) {
                if (s.top[i][j] != MIN && y <= s.top[i][j]) continue;            // a construction's own logs are not tree anchors
                BlockState st = lv.getBlockState(p.set(x, y, z));
                if (st.is(BlockTags.LOGS)) { logs.add(BlendMath.pack(x, y, z)); cols.put(BlendMath.pack(x, 0, z), st.is(BlockTags.SPRUCE_LOGS)); }
            }
        }
        if (logs.isEmpty() || s.leaves.isEmpty()) return cols;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        LongPredicate passable = k -> {
            int x = BlendMath.ux(k), y = BlendMath.uy(k), z = BlendMath.uz(k), i = x - s.ox, j = z - s.oz;
            if (i < 0 || j < 0 || i >= N || j >= N) return false;
            BlockState cur = lv.getBlockState(q.set(x, y, z));
            return cur.is(BlockTags.LEAVES) || (cur.isAir() && ok[i][j] && s.leaves.containsKey(k));
        };
        for (long k : BlendMath.reach(logs, passable, 6)) {
            BlockState orig = s.leaves.get(k);
            if (orig == null) continue;                                          // a leaf that is already there
            int x = BlendMath.ux(k), y = BlendMath.uy(k), z = BlendMath.uz(k);
            if (lv.getBlockState(q.set(x, y, z)).isAir()) lv.setBlock(q, orig, FLAGS);
        }
        return cols;
    }

    // ---------------------------------------------------------------- ground
    private static int classOf(BlockState st) {
        if (st.is(Blocks.SAND)) return BlendMath.SAND;
        if (st.is(Blocks.RED_SAND)) return BlendMath.RED_SAND;
        if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.PODZOL) || st.is(Blocks.ROOTED_DIRT)) return BlendMath.GRASS;
        if (st.is(Blocks.GRAVEL)) return BlendMath.GRAVEL;
        if (st.is(Blocks.STONE) || st.is(Blocks.ANDESITE) || st.is(Blocks.GRANITE) || st.is(Blocks.DIORITE)) return BlendMath.STONE;
        return BlendMath.OTHER;
    }

    private static int surfaceY(WorldGenLevel lv, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int y = lv.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, min = lv.getMinY();
        while (y > min) {
            BlockState st = lv.getBlockState(p.set(x, y, z));
            if (st.isAir() || st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS) || RegionCleanup.dependent(st) || RegionCleanup.aquatic(st)) y--; else break;
        }
        return y;
    }

    private static void blendGround(WorldGenLevel lv, ChunkPos chunk, Snapshot s, boolean[][] ok, Map<Long, Boolean> logCols) {
        long seed = lv.getSeed();
        float[][] dist = BlendMath.distance(s.fp80);                             // 80x80, origin chunk - 32
        boolean any = false;
        for (int i = 16; i < 32 && !any; i++) for (int j = 16; j < 32; j++) if (dist[i + 16][j + 16] <= ZONE) { any = true; break; }
        if (!any) return;
        boolean[][] sm = new boolean[N][N];
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) sm[i][j] = s.top[i][j] != MIN;
        float[][] ds = BlendMath.distance(sm);                                   // distance to construction columns
        int[][] cls = new int[N][N], sy = new int[N][N];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {                 // read everything first, then write
            cls[i][j] = -1;
            if (s.top[i][j] != MIN) continue;
            int x = s.ox + i, z = s.oz + j, y = surfaceY(lv, x, z);
            if (y <= lv.getMinY()) continue;
            int c = classOf(lv.getBlockState(p.set(x, y, z)));
            if (c == BlendMath.OTHER || lv.getBlockState(p.set(x, y + 1, z)).getFluidState().is(FluidTags.WATER)) continue;
            cls[i][j] = c; sy[i][j] = y;
        }
        int boulders = 0, mounds = 0;
        for (int i = 16; i < 32; i++) for (int j = 16; j < 32; j++) {
            if (cls[i][j] < 0 || !ok[i][j]) continue;
            int x = s.ox + i, z = s.oz + j, y = sy[i][j];
            double d = dist[i + 16][j + 16];
            if (d <= ZONE) {
                double strength = BlendMath.strength(d, ZONE);
                int[] counts = new int[BlendMath.CLASSES]; int total = 0;
                for (int dx = -6; dx <= 6; dx += 2) for (int dz = -6; dz <= 6; dz += 2) { int c = cls[i + dx][j + dz]; if (c >= 0) { counts[c]++; total++; } }
                var dec = BlendMath.decide(cls[i][j], counts, total, strength, BlendMath.hash01(seed, x, z, 1), BlendMath.fbm(seed, x, z, 2), BlendMath.hash01(seed, x, z, 3));
                if (dec.kind() != BlendMath.KEEP) { convert(lv, seed, x, y, z, dec.cls(), dec.kind() == BlendMath.INTERMEDIATE); continue; }
                // bare earth of the natural biome (podzol, coarse dirt, dirt) gives way to grass towards the construction: no straight line where the brown patches end
                BlockState cur = lv.getBlockState(p.set(x, y, z));
                if ((cur.is(Blocks.PODZOL) || cur.is(Blocks.COARSE_DIRT) || cur.is(Blocks.DIRT) || cur.is(Blocks.ROOTED_DIRT) || cur.is(Blocks.MYCELIUM))
                    && BlendMath.hash01(seed, x, z, 50) < 0.85 * strength * (0.5 + BlendMath.fbm(seed, x, z, 51))) {
                    set(lv, p, Blocks.GRASS_BLOCK.defaultBlockState());
                    continue;
                }
            }
            double dd = ds[i][j];
            if (dd < 2 || dd > 14 || cls[i][j] == BlendMath.STONE || i < 17 || i > 30 || j < 17 || j > 30) continue;
            // dirt around trunks (the visible part of the roots)
            Boolean spruce = null;
            for (int dx = -2; dx <= 2 && spruce == null; dx++) for (int dz = -2; dz <= 2; dz++) { Boolean b = logCols.get(BlendMath.pack(x + dx, 0, z + dz)); if (b != null) { spruce = b; break; } }
            if (spruce != null && cls[i][j] == BlendMath.GRASS && BlendMath.hash01(seed, x, z, 40) < 0.3) {
                set(lv, p.set(x, y, z), (spruce && BlendMath.hash01(seed, x, z, 41) < 0.6 ? Blocks.PODZOL : Blocks.COARSE_DIRT).defaultBlockState());
                fixAbove(lv, x, y, z);
                continue;
            }
            // boulders
            if (boulders < MAX_BOULDERS && BlendMath.hash01(seed, x, z, 10) < 0.006 * (1 - dd / 16)) {
                if (boulder(lv, seed, x, y, z, cls[i][j], cls, sy, i, j)) { boulders++; continue; }
            }
            // one-block mounds on a lip
            if (mounds < MAX_MOUNDS && BlendMath.hash01(seed, x, z, 20) < 0.05 && BlendMath.fbm(seed, x, z, 21) > 0.55 && cls[i][j] != BlendMath.OTHER
                && cls[i - 1][j] >= 0 && cls[i + 1][j] >= 0 && cls[i][j - 1] >= 0 && cls[i][j + 1] >= 0
                && BlendMath.moundOk(y, sy[i][j - 1], sy[i][j + 1], sy[i + 1][j], sy[i - 1][j])) {
                BlockState surf = lv.getBlockState(p.set(x, y, z));
                if (clear(lv, x, y + 1, z) && lv.getBlockState(p.set(x, y + 2, z)).isAir()) {
                    set(lv, p.set(x, y + 1, z), surf);
                    if (surf.is(Blocks.GRASS_BLOCK)) set(lv, p.set(x, y, z), Blocks.DIRT.defaultBlockState());
                    mounds++;
                }
            }
        }
    }

    /** Free (air) or a plant that the new block replaces. */
    private static boolean clear(WorldGenLevel lv, int x, int y, int z) {
        BlockState st = lv.getBlockState(new BlockPos(x, y, z));
        return st.isAir() || (RegionCleanup.dependent(st) && !RegionCleanup.aquatic(st));
    }

    private static void set(WorldGenLevel lv, BlockPos pos, BlockState st) { if (lv.getBlockState(pos) != st) lv.setBlock(pos, st, FLAGS); }

    /** Plants that no longer survive on the new surface go (two blocks: tall plants). */
    private static void fixAbove(WorldGenLevel lv, int x, int y, int z) {
        for (int k = 1; k <= 2; k++) {
            BlockPos ap = new BlockPos(x, y + k, z);
            BlockState a = lv.getBlockState(ap);
            if (!a.isAir() && RegionCleanup.dependent(a) && !a.canSurvive(lv, ap)) lv.setBlock(ap, Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    private static void convert(WorldGenLevel lv, long seed, int x, int y, int z, int target, boolean inter) {
        BlockState top, under;
        if (inter) { top = Blocks.COARSE_DIRT.defaultBlockState(); under = Blocks.DIRT.defaultBlockState(); }
        else switch (target) {
            case BlendMath.SAND -> { top = Blocks.SAND.defaultBlockState(); under = top; }
            case BlendMath.RED_SAND -> { top = Blocks.RED_SAND.defaultBlockState(); under = top; }
            case BlendMath.GRAVEL -> { top = Blocks.GRAVEL.defaultBlockState(); under = top; }
            default -> { top = Blocks.GRASS_BLOCK.defaultBlockState(); under = Blocks.DIRT.defaultBlockState(); }
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 0; k < 3; k++) {                                            // only the surface family, three deep
            int c = classOf(lv.getBlockState(p.set(x, y - k, z)));
            if (c == BlendMath.OTHER || c == BlendMath.STONE) break;
            set(lv, p, k == 0 ? top : under);
        }
        fixAbove(lv, x, y, z);
        BlockPos ap = new BlockPos(x, y + 1, z);
        if (!lv.getBlockState(ap).isAir()) return;
        double r = BlendMath.hash01(seed, x, z, 30);
        BlockState plant = null;
        if (inter) { if (r < 0.12) plant = Blocks.FERN.defaultBlockState(); }
        else if (target == BlendMath.GRASS) { if (r < 0.22) plant = Blocks.SHORT_GRASS.defaultBlockState(); else if (r < 0.235) plant = (BlendMath.hash01(seed, x, z, 31) < 0.5 ? Blocks.DANDELION : Blocks.POPPY).defaultBlockState(); }
        else if (target == BlendMath.SAND || target == BlendMath.RED_SAND) { if (r < 0.03) plant = Blocks.DEAD_BUSH.defaultBlockState(); }
        if (plant != null && plant.canSurvive(lv, ap)) lv.setBlock(ap, plant, FLAGS);
    }

    private static boolean boulder(WorldGenLevel lv, long seed, int x, int y, int z, int c, int[][] cls, int[][] sy, int i, int j) {
        double r = BlendMath.hash01(seed, x, z, 12), m = BlendMath.hash01(seed, x, z, 13);
        BlockState rock;
        if (c == BlendMath.SAND) rock = Blocks.SANDSTONE.defaultBlockState();
        else if (c == BlendMath.RED_SAND) rock = Blocks.RED_SANDSTONE.defaultBlockState();
        else if (c == BlendMath.GRAVEL) rock = (m < 0.5 ? Blocks.ANDESITE : Blocks.COBBLESTONE).defaultBlockState();
        else rock = (m < 0.4 ? Blocks.MOSSY_COBBLESTONE : m < 0.65 ? Blocks.COBBLESTONE : m < 0.85 ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState();
        if (!clear(lv, x, y + 1, z)) return false;
        set(lv, new BlockPos(x, y + 1, z), rock);
        if (r > 0.85 && clear(lv, x, y + 2, z)) set(lv, new BlockPos(x, y + 2, z), rock);            // a small stack
        else if (r > 0.5) for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})               // a plus on flat ground
            if (cls[i + d[0]][j + d[1]] >= 0 && sy[i + d[0]][j + d[1]] == y && clear(lv, x + d[0], y + 1, z + d[1])) set(lv, new BlockPos(x + d[0], y + 1, z + d[1]), rock);
        return true;
    }
}
