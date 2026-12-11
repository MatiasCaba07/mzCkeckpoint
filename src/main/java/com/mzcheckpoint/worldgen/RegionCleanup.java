package com.mzcheckpoint.worldgen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Support-aware cleanup after the terrain of a group was cut or filled (RegionTerrain). It runs in the 3x3 chunks around the chunk being generated, only on columns that lie
 * in the footprint of a construction (its columns plus the REACH ramp) dilated by one block, and never on chunks already complete. It removes natural blocks that lost what held them:
 *  - plants and dependent blocks whose own survival rule fails (BlockState.canSurvive): grass, ferns, flowers, saplings, vines, cave/weeping/twisting vines, glow lichen,
 *    hanging roots, moss carpets, snow layers, lily pads, berry bushes, dripleaf, pointed dripstone, cactus, sugar cane, bamboo, mushrooms, azaleas...; stacked plants fall in the same pass
 *    (bottom-up, then top-down for hanging chains);
 *  - aquatic plants and corals left in the air (above sea level or unsupported);
 *  - trees whose trunk was cut: a log group that no longer touches the ground (26-neighbourhood, at most 500 logs; anything bigger or reaching the edge of the region is kept);
 *  - leaves that vanilla would decay: no log (or leaf that cannot decay) within 6 steps.
 * Never touched: any block at or below the highest block a construction writes in its column (templates, written before or after), blocks that are not in those classes (chests,
 * mechanisms, crystals, player builds), persistent leaves, and anything outside the footprint.
 */
final class RegionCleanup {
    private RegionCleanup() {}
    private static final int N = 48, SEA_TOP = RegionTerrain.SEA_TOP, MAX_LOGS = 500, MIN = Integer.MIN_VALUE;
    private static final boolean[] EMPTY = new boolean[256];
    private record Key(String group, int x, int z, int cx, int cz) {}
    private static final ConcurrentHashMap<Key, boolean[]> MASKS = new ConcurrentHashMap<>();

    static void forget() { MASKS.clear(); }

    /** Water plants: they carry their own water, so they are removed (or turned into plain water) when the water around them is gone. */
    static boolean aquatic(BlockState s) {
        return s.is(Blocks.SEAGRASS) || s.is(Blocks.TALL_SEAGRASS) || s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT) || s.is(Blocks.SEA_PICKLE)
            || s.is(BlockTags.CORALS) || s.is(BlockTags.WALL_CORALS) || s.is(BlockTags.CORAL_PLANTS);
    }

    /** Non-solid or support-dependent natural blocks (never decided by isAir / isSolid alone). */
    @SuppressWarnings("deprecation")
    static boolean dependent(BlockState s) {
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        return s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.VINE) || s.is(Blocks.CAVE_VINES) || s.is(Blocks.CAVE_VINES_PLANT)
            || s.is(Blocks.WEEPING_VINES) || s.is(Blocks.WEEPING_VINES_PLANT) || s.is(Blocks.TWISTING_VINES) || s.is(Blocks.TWISTING_VINES_PLANT)
            || s.is(Blocks.GLOW_LICHEN) || s.is(Blocks.HANGING_ROOTS) || s.is(Blocks.SPORE_BLOSSOM) || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.PALE_MOSS_CARPET)
            || s.is(Blocks.PALE_HANGING_MOSS) || s.is(Blocks.SNOW) || s.is(Blocks.LILY_PAD) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.BIG_DRIPLEAF)
            || s.is(Blocks.BIG_DRIPLEAF_STEM) || s.is(Blocks.SMALL_DRIPLEAF) || s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE)
            || s.is(Blocks.BAMBOO) || s.is(Blocks.BAMBOO_SAPLING) || s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.RED_MUSHROOM) || s.is(Blocks.DEAD_BUSH)
            || s.is(Blocks.AZALEA) || s.is(Blocks.FLOWERING_AZALEA) || s.canBeReplaced();
    }

    private static boolean full(WorldGenLevel lv, int cx, int cz) { return lv.getChunk(cx, cz).getPersistedStatus() == ChunkStatus.FULL; }

    /** Footprint of the group in one chunk: columns under a construction or within its ramp. Cached; computed once per chunk. */
    private static boolean[] mask(RegionData.Group g, RegionPlanner.Placement pl, int cx, int cz) {
        if (g.structures().stream().noneMatch(s -> s.touches(pl.x(), pl.z(), cx, cz, RegionTerrain.REACH))) return EMPTY;
        return MASKS.computeIfAbsent(new Key(g.name(), pl.x(), pl.z(), cx, cz), k -> {
            boolean[] m = new boolean[256];
            for (int lz = 0; lz < 16; lz++) for (int lx = 0; lx < 16; lx++) {
                int x = cx * 16 + lx, z = cz * 16 + lz;
                m[lz * 16 + lx] = RegionTerrain.topAt(g, pl, x, z) != MIN || RegionTerrain.reaches(x, z, g, pl);
            }
            return m;
        });
    }

    private static boolean[][] dilate(boolean[][] a, int r) {
        boolean[][] h = new boolean[N][N], out = new boolean[N][N];
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) if (a[i][j]) for (int d = -r; d <= r; d++) if (i + d >= 0 && i + d < N) h[i + d][j] = true;
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) if (h[i][j]) for (int d = -r; d <= r; d++) if (j + d >= 0 && j + d < N) out[i][j + d] = true;
        return out;
    }

    private static final class Ctx {
        WorldGenLevel lv; int ox, oz; boolean[][] d1, d8, ok; int[][] top = new int[N][N];
        int lo(int i, int j, boolean belowTemplate) {
            int x = ox + i, z = oz + j;
            int lo = Math.max(lv.getMinY(), lv.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 3);
            return top[i][j] != MIN && !belowTemplate ? Math.max(lo, top[i][j] + 1) : lo;
        }
        int hi(int i, int j) { return lv.getHeight(Heightmap.Types.WORLD_SURFACE, ox + i, oz + j) + 1; }
        /** Inside a construction's column and not above its highest block: never touched. */
        boolean template(int x, int y, int z) {
            int i = x - ox, j = z - oz;
            return i >= 0 && j >= 0 && i < N && j < N && top[i][j] != MIN && y <= top[i][j];
        }
    }

    static void run(WorldGenLevel lv, ChunkPos chunk, RegionData.Group g, RegionPlanner.Placement pl) {
        Ctx c = new Ctx();
        c.lv = lv; c.ox = chunk.getMinBlockX() - 16; c.oz = chunk.getMinBlockZ() - 16;
        boolean[][] fp = new boolean[N][N];
        c.ok = new boolean[N][N];
        boolean any = false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            boolean[] m = mask(g, pl, chunk.x + dx, chunk.z + dz);
            boolean usable = dx == 0 && dz == 0 || !full(lv, chunk.x + dx, chunk.z + dz);   // a finished neighbour may hold player builds
            for (int lz = 0; lz < 16; lz++) for (int lx = 0; lx < 16; lx++) {
                int i = (dx + 1) * 16 + lx, j = (dz + 1) * 16 + lz;
                if (m[lz * 16 + lx]) { fp[i][j] = true; any = true; }
                c.ok[i][j] = usable;
            }
        }
        if (!any) return;
        c.d1 = dilate(fp, 1); c.d8 = dilate(fp, 8);
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) c.top[i][j] = RegionTerrain.topAt(g, pl, c.ox + i, c.oz + j);
        dependentsRounds(c);
        orphanLogs(c);
        orphanLeaves(c);
        dependentsRounds(c);   // vines and plants that hung from what was just removed
    }

    private static void dependentsRounds(Ctx c) {
        for (int round = 0; round < 3; round++) {
            boolean ch = dependents(c, true);
            ch |= dependents(c, false);
            if (!ch) break;
        }
    }

    /** Bottom-up (stacked plants) or top-down (hanging chains) over the footprint columns. */
    private static boolean dependents(Ctx c, boolean up) {
        boolean changed = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 1; i < N - 1; i++) for (int j = 1; j < N - 1; j++) {
            if (!c.d1[i][j] || !c.ok[i][j]) continue;
            int x = c.ox + i, z = c.oz + j, lo = c.lo(i, j, false), hi = c.hi(i, j);
            for (int k = 0; k <= hi - lo; k++) {
                int y = up ? lo + k : hi - k;
                BlockState st = c.lv.getBlockState(p.set(x, y, z));
                boolean aq = aquatic(st);
                if (!aq && !dependent(st)) continue;
                if (!unsupported(c.lv, p, st, y, aq)) continue;
                remove(c.lv, p, st, y);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean unsupported(WorldGenLevel lv, BlockPos.MutableBlockPos p, BlockState st, int y, boolean aq) {
        if (aq) return y > SEA_TOP || !st.canSurvive(lv, p);
        if (st.is(Blocks.BROWN_MUSHROOM) || st.is(Blocks.RED_MUSHROOM)) {   // their rule depends on light, which does not exist yet while generating
            BlockPos b = p.below();
            return !lv.getBlockState(b).isFaceSturdy(lv, b, Direction.UP);
        }
        return !st.canSurvive(lv, p);
    }

    /** Air, or plain water when the block sat in the sea and still has water next to it (never a lone water block in the air). */
    private static void remove(WorldGenLevel lv, BlockPos pos, BlockState st, int y) {
        boolean wet = false;
        if (y <= SEA_TOP && st.getFluidState().is(FluidTags.WATER))
            for (Direction d : Direction.values()) if (d != Direction.DOWN && lv.getFluidState(pos.relative(d)).is(FluidTags.WATER)) { wet = true; break; }
        lv.setBlock(pos, (wet ? Blocks.WATER : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Log groups (26-neighbourhood) that no longer touch the ground. A group that touches a construction, is bigger than MAX_LOGS or reaches the region edge is kept. */
    private static boolean orphanLogs(Ctx c) {
        boolean changed = false;
        Set<Long> seen = new HashSet<>();
        for (int i = 6; i < N - 6; i++) for (int j = 6; j < N - 6; j++) {
            if (!c.d8[i][j] || !c.ok[i][j]) continue;
            int x = c.ox + i, z = c.oz + j, lo = c.lo(i, j, false), hi = c.hi(i, j);
            for (int y = lo; y <= hi; y++) {
                if (!c.lv.getBlockState(new BlockPos(x, y, z)).is(BlockTags.LOGS) || seen.contains(BlockPos.asLong(x, y, z))) continue;
                List<BlockPos> group = new ArrayList<>();
                ArrayDeque<BlockPos> queue = new ArrayDeque<>();
                BlockPos start = new BlockPos(x, y, z);
                seen.add(start.asLong()); queue.add(start);
                boolean supported = false;
                while (!queue.isEmpty()) {
                    BlockPos q = queue.poll();
                    group.add(q);
                    int qi = q.getX() - c.ox, qj = q.getZ() - c.oz;
                    if (group.size() > MAX_LOGS || qi <= 1 || qj <= 1 || qi >= N - 2 || qj >= N - 2) supported = true;
                    BlockPos below = q.below();
                    BlockState bs = c.lv.getBlockState(below);
                    if (c.template(below.getX(), below.getY(), below.getZ()) || (!bs.is(BlockTags.LOGS) && !bs.is(BlockTags.LEAVES) && bs.blocksMotion())) supported = true;
                    if (supported && group.size() > MAX_LOGS) { queue.clear(); break; }
                    for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = q.offset(dx, dy, dz);
                        int ni = n.getX() - c.ox, nj = n.getZ() - c.oz;
                        if (ni < 0 || nj < 0 || ni >= N || nj >= N) { supported = true; continue; }
                        if (seen.contains(n.asLong()) || !c.lv.getBlockState(n).is(BlockTags.LOGS)) continue;
                        if (c.template(n.getX(), n.getY(), n.getZ())) { supported = true; continue; }   // joined to a construction's own log
                        seen.add(n.asLong()); queue.add(n);
                    }
                }
                if (supported || group.size() > MAX_LOGS) continue;
                for (BlockPos q : group) remove(c.lv, q, c.lv.getBlockState(q), q.getY());
                changed = true;
            }
        }
        return changed;
    }

    /** Vanilla leaf decay, applied once: a leaf with no log (or leaf that cannot decay) within 6 steps goes. Only in columns near the footprint. */
    private static boolean orphanLeaves(Ctx c) {
        Set<Long> reached = new HashSet<>();
        List<BlockPos> cur = new ArrayList<>(), next = new ArrayList<>();
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            if (!c.ok[i][j] && !(i >= 16 && i < 32 && j >= 16 && j < 32)) { /* finished neighbours still count as sources */ }
            int x = c.ox + i, z = c.oz + j, lo = c.lo(i, j, true), hi = c.hi(i, j);
            for (int y = lo; y <= hi; y++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState st = c.lv.getBlockState(p);
                boolean source = st.is(BlockTags.LOGS) || (st.is(BlockTags.LEAVES) && (c.template(x, y, z) || persistent(st)));
                if (source) { reached.add(p.asLong()); cur.add(p); }
            }
        }
        for (int depth = 1; depth <= 6 && !cur.isEmpty(); depth++) {
            for (BlockPos p : cur) for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                int ni = n.getX() - c.ox, nj = n.getZ() - c.oz;
                if (ni < 0 || nj < 0 || ni >= N || nj >= N || reached.contains(n.asLong())) continue;
                if (!c.lv.getBlockState(n).is(BlockTags.LEAVES)) continue;
                reached.add(n.asLong()); next.add(n);
            }
            List<BlockPos> t = cur; cur = next; next = t; next.clear();
        }
        boolean changed = false;
        for (int i = 6; i < N - 6; i++) for (int j = 6; j < N - 6; j++) {
            if (!c.d8[i][j] || !c.ok[i][j]) continue;
            int x = c.ox + i, z = c.oz + j, lo = c.lo(i, j, false), hi = c.hi(i, j);
            for (int y = lo; y <= hi; y++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState st = c.lv.getBlockState(p);
                if (!st.is(BlockTags.LEAVES) || persistent(st) || reached.contains(p.asLong())) continue;
                remove(c.lv, p, st, y);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean persistent(BlockState st) { return st.hasProperty(LeavesBlock.PERSISTENT) && st.getValue(LeavesBlock.PERSISTENT); }
}
