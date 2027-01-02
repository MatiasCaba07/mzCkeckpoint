package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Joins a group of constructions to the vanilla terrain while a chunk is generated, before its templates are written.
 * Only natural blocks are ever removed or replaced. Above every exported column: nothing natural stays. Under it: the gap is filled.
 * Around it: a smooth ramp of REACH blocks from the construction's edge to the natural ground, cutting hills and filling hollows.
 * Data: regions/terrain/ID.col.gz (per column: highest, lowest, ground and water-surface block, relative to the template origin; -1 = empty).
 */
final class RegionTerrain {
    private RegionTerrain() {}
    static final int REACH = 48, CELL = 4, MAX_FILL = 32, SEA_TOP = RegionPlanner.SEA - 1;
    private record Columns(int sx, int sz, ShortBuffer top, ShortBuffer bottom, ShortBuffer ground, ShortBuffer water, ShortBuffer core, ShortBuffer depth, boolean[] cells, int cx, int cz) {}
    private static final ConcurrentHashMap<String, Columns> CACHE = new ConcurrentHashMap<>();

    private static Columns columns(String id) {
        return CACHE.computeIfAbsent(id, k -> {
            try (var in = new GZIPInputStream(RegionTerrain.class.getResourceAsStream("/data/mzcheckpoint/regions/terrain/" + k + ".col.gz"))) {
                ByteBuffer b = ByteBuffer.wrap(in.readAllBytes());
                int sx = b.getInt(), sz = b.getInt(), n = sx * sz;
                ShortBuffer all = b.asShortBuffer();
                ShortBuffer top = all.slice(0, n), bottom = all.slice(n, n), ground = all.slice(2 * n, n), water = all.slice(3 * n, n), core = all.slice(4 * n, n), depth = all.slice(5 * n, n);
                int cx = (sx + CELL - 1) / CELL, cz = (sz + CELL - 1) / CELL;
                boolean[] cells = new boolean[cx * cz];
                for (int z = 0; z < sz; z++) for (int x = 0; x < sx; x++) if (ground.get(z * sx + x) >= 0 && core.get(z * sx + x) != 0) cells[z / CELL * cx + x / CELL] = true;
                return new Columns(sx, sz, top, bottom, ground, water, core, depth, cells, cx, cz);
            } catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    /** True when the column of the template (relative to the structure's origin) is placed. The rest of the exported rectangle is the original map's own terrain: it is not placed, the natural one stays and is joined by the ramp. */
    static boolean core(String id, int rx, int rz) {
        Columns c = columns(id);
        return rx >= 0 && rz >= 0 && rx < c.sx && rz < c.sz && c.core.get(rz * c.sx + rx) != 0;
    }

    /** Columns from the edge of the footprint inwards (1 at the edge), 0 outside the footprint. */
    static int depth(String id, int rx, int rz) {
        Columns c = columns(id);
        return rx >= 0 && rz >= 0 && rx < c.sx && rz < c.sz ? c.depth.get(rz * c.sx + rx) & 0xFF : 0;
    }

    /** True when no construction is within 2 columns: trees on the edge of the footprint can be thinned there. */
    static boolean treesFree(String id, int rx, int rz) {
        Columns c = columns(id);
        return rx >= 0 && rz >= 0 && rx < c.sx && rz < c.sz && (c.depth.get(rz * c.sx + rx) & 256) != 0;
    }

    /** Constructions that are mountains: the whole gap under their shell is rock, and their ramps start at the mountain's own height. */
    private static boolean mountain(String id) { return id.equals("mathers") || id.equals("petelgeuse_temple"); }

    private static boolean skipped(RegionData.Structure s, RegionPlanner.Placement pl, int rx, int rz) {
        if (!s.id().equals("augria_roads")) return false;
        for (RegionData.Piece p : s.pieces())
            if (rx >= p.x() && rx < p.x() + p.sx() && rz >= p.z() && rz < p.z() + p.sz()) return pl.omitted().contains(p.segment());
        return false;
    }

    /** Highest world Y any construction of the group writes in this column, or MIN_VALUE. */
    static int topAt(RegionData.Group g, RegionPlanner.Placement pl, int x, int z) {
        int best = Integer.MIN_VALUE;
        for (RegionData.Structure s : g.structures()) {
            int rx = x - pl.x() - s.rx(), rz = z - pl.z() - s.rz();
            if (rx < 0 || rz < 0 || rx >= s.sx() || rz >= s.sz()) continue;
            Columns c = columns(s.id());
            int top = c.top.get(rz * c.sx + rx);
            if (top >= 0 && c.core.get(rz * c.sx + rx) != 0 && !skipped(s, pl, rx, rz)) best = Math.max(best, pl.y().get(s.id()) + top);
        }
        return best;
    }

    /** True when the column is within REACH of a construction's ground (the area the ramp can change). Same search as {@link #ramp}, without the heights. */
    static boolean reaches(int x, int z, RegionData.Group g, RegionPlanner.Placement pl) {
        for (RegionData.Structure s : g.structures()) {
            if (s.id().equals("augria_roads") || !s.touches(pl.x(), pl.z(), x >> 4, z >> 4, REACH)) continue;
            Columns c = columns(s.id());
            int px = x - pl.x() - s.rx(), pz = z - pl.z() - s.rz(), r = REACH / CELL + 1;
            int qx0 = Math.floorDiv(px, CELL), qz0 = Math.floorDiv(pz, CELL);
            for (int qz = Math.max(0, qz0 - r); qz <= Math.min(c.cz - 1, qz0 + r); qz++)
                for (int qx = Math.max(0, qx0 - r); qx <= Math.min(c.cx - 1, qx0 + r); qx++) {
                    if (!c.cells[qz * c.cx + qx]) continue;
                    int ex = Math.max(qx * CELL, Math.min(Math.min(c.sx, qx * CELL + CELL) - 1, px));
                    int ez = Math.max(qz * CELL, Math.min(Math.min(c.sz, qz * CELL + CELL) - 1, pz));
                    if (Math.hypot(ex - px, ez - pz) < REACH && c.ground.get(ez * c.sx + ex) >= 0 && c.core.get(ez * c.sx + ex) != 0) return true;
                }
        }
        return false;
    }

    /** Removes vegetation (never terrain, walls or lanterns) in one column, from {@code from} down to just above {@code floor}. */
    static void clearVegetation(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int floor, int from) {
        for (int y = from; y > floor; y--)
            if (vegetation(level.getBlockState(pos.set(x, y, z)))) set(level, pos, Blocks.AIR.defaultBlockState());
    }

    /** Removes vegetation (never terrain) above the constructions of the group. */
    static void trimVegetation(WorldGenLevel level, ChunkPos chunk, RegionData.Group g, RegionPlanner.Placement pl) {
        if (g.structures().stream().noneMatch(s -> s.touches(pl.x(), pl.z(), chunk.x, chunk.z, 0))) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int top = topAt(g, pl, x, z);
                if (top == Integer.MIN_VALUE) continue;
                for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > top; y--)
                    if (vegetation(level.getBlockState(pos.set(x, y, z)))) set(level, pos, Blocks.AIR.defaultBlockState());
            }
    }

    static void shape(WorldGenLevel level, ChunkPos chunk, RegionData.Group g, RegionPlanner.Placement pl) {
        boolean slopes = RegionLayout.slopeEnabled(g.name());
        int margin = slopes ? MountainSlope.REACH : REACH;
        if (g.structures().stream().noneMatch(s -> s.touches(pl.x(), pl.z(), chunk.x, chunk.z, margin))) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int top = topAt(g, pl, x, z);
                if (top != Integer.MIN_VALUE) {
                    clearAbove(level, pos, x, z, top);
                    fillUnder(level, pos, x, z, g, pl);
                } else {
                    ramp(level, pos, x, z, g, pl);
                    if (slopes) mountainSide(level, pos, x, z, g, pl);
                }
            }
    }

    private static final ConcurrentHashMap<String, List<MountainSlope.Point>> CUTS = new ConcurrentHashMap<>();

    private static List<MountainSlope.Point> cuts(RegionData.Structure s) {
        return CUTS.computeIfAbsent(s.id(), id -> {
            if (id.equals("augria_roads")) return List.of();
            Columns c = columns(id);
            return MountainSlope.cuts(c.sx, c.sz, s.ground(), (x, z) -> c.core.get(z * c.sx + x) != 0 ? c.ground.get(z * c.sx + x) : -1);
        });
    }

    /** Continues, outside the footprint, the hills that the export cut at the edge of its rectangle. Only raises the ground (see MountainSlope). */
    private static void mountainSide(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, RegionData.Group g, RegionPlanner.Placement pl) {
        int target = Integer.MIN_VALUE;
        boolean sandy = false;
        for (RegionData.Structure s : g.structures()) {
            if (!s.touches(pl.x(), pl.z(), x >> 4, z >> 4, MountainSlope.REACH) || cuts(s).isEmpty()) continue;
            int h = MountainSlope.height(cuts(s), pl.y().get(s.id()), x - pl.x() - s.rx(), z - pl.z() - s.rz(), x, z);
            if (h > target) {
                target = h;
                sandy = s.id().startsWith("augria");
            }
        }
        if (target == Integer.MIN_VALUE) return;
        int natural = groundBelow(level, pos, x, z, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
        target = Math.min(target, level.getMaxY() - 2);
        if (target <= natural) return;
        boolean rock = !sandy && MountainSlope.noise(x, z, 11) > 0.45;   // patches of bare rock, as on the exported hills
        for (int y = natural + 1; y <= target; y++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (!state.isAir() && !natural(state)) continue;
            Block block = sandy ? (y == target ? Blocks.SAND : Blocks.SANDSTONE)
                : rock || y <= target - 4 ? Blocks.STONE : y == target && target >= SEA_TOP ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            set(level, pos, block.defaultBlockState());
        }
    }

    private static void clearAbove(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int top) {
        for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > top; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            // sea water above a sunken part of a construction stays
            if (natural(state) && !(y <= SEA_TOP && state.is(Blocks.WATER))) set(level, pos, (y <= SEA_TOP && RegionCleanup.aquatic(state) ? Blocks.WATER : Blocks.AIR).defaultBlockState());
        }
    }

    private static void fillUnder(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, RegionData.Group g, RegionPlanner.Placement pl) {
        int bottom = Integer.MAX_VALUE;
        String id = null;
        for (RegionData.Structure s : g.structures()) {
            int rx = x - pl.x() - s.rx(), rz = z - pl.z() - s.rz();
            if (s.id().equals("augria_roads") || rx < 0 || rz < 0 || rx >= s.sx() || rz >= s.sz()) continue;   // no piers under roads
            Columns c = columns(s.id());
            int b = c.bottom.get(rz * c.sx + rx);
            if (b >= 0 && c.core.get(rz * c.sx + rx) != 0 && pl.y().get(s.id()) + b < bottom) { bottom = pl.y().get(s.id()) + b; id = s.id(); }
        }
        if (id == null) return;
        int ground = groundBelow(level, pos, x, z, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z));
        int gap = bottom - 1 - ground;
        // a high gap under a crown or a platform is open on purpose, except in mountains
        if (gap < 1 || (!mountain(id) && gap > (id.equals("great_tree") ? 14 : MAX_FILL))) return;
        for (int y = ground + 1; y < bottom; y++)
            set(level, pos.set(x, y, z), (y > bottom - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
    }

    private static void ramp(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, RegionData.Group g, RegionPlanner.Placement pl) {
        double best = REACH;
        int edge = Integer.MIN_VALUE, base = 0;
        boolean raised = false, waterEdge = false;
        for (RegionData.Structure s : g.structures()) {
            if (s.id().equals("augria_roads") || !s.touches(pl.x(), pl.z(), x >> 4, z >> 4, REACH)) continue;
            Columns c = columns(s.id());
            int px = x - pl.x() - s.rx(), pz = z - pl.z() - s.rz(), r = REACH / CELL + 1;
            int qx0 = Math.floorDiv(px, CELL), qz0 = Math.floorDiv(pz, CELL);
            for (int qz = Math.max(0, qz0 - r); qz <= Math.min(c.cz - 1, qz0 + r); qz++)
                for (int qx = Math.max(0, qx0 - r); qx <= Math.min(c.cx - 1, qx0 + r); qx++) {
                    if (!c.cells[qz * c.cx + qx]) continue;
                    // closest column of that cell
                    int ex = Math.max(qx * CELL, Math.min(Math.min(c.sx, qx * CELL + CELL) - 1, px));
                    int ez = Math.max(qz * CELL, Math.min(Math.min(c.sz, qz * CELL + CELL) - 1, pz));
                    double d = Math.hypot(ex - px, ez - pz);
                    if (d >= best || c.ground.get(ez * c.sx + ex) < 0 || c.core.get(ez * c.sx + ex) == 0) continue;
                    best = d;
                    int y0 = pl.y().get(s.id());
                    int i = ez * c.sx + ex, bottom = c.bottom.get(i), water = c.water.get(i);
                    // mountains start at their own height; elsewhere the walls do not count, only the shell under the surface
                    edge = y0 + (mountain(s.id()) || water >= 0 ? c.ground.get(i) : Math.min(c.ground.get(i), bottom + 3));
                    base = y0 + s.ground();
                    raised = !mountain(s.id()) && y0 + bottom > Math.max(base, SEA_TOP) + 8;
                    waterEdge = water >= 0 && y0 + water <= SEA_TOP + 1;
                }
        }
        if (edge == Integer.MIN_VALUE) return;

        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        boolean wet = level.getBlockState(pos.set(x, surface, z)).is(Blocks.WATER);
        int natural = groundBelow(level, pos, x, z, surface);
        BlockState cover = level.getBlockState(pos.set(x, natural, z));
        double wobble = (Math.sin(x * 0.23) + Math.sin(z * 0.19) + Math.sin((x + z) * 0.11)) * 2.0;
        double d = Math.max(0, best + wobble * Math.min(1.0, best / 8));
        int target;
        if (raised) target = Math.min(natural, ramp(Math.max(base, SEA_TOP), natural, d));   // open underneath: only cut
        else if (waterEdge && wet) return;                                                    // natural water meets the construction's water
        else if (waterEdge && natural < SEA_TOP) target = Math.max(natural, ramp(SEA_TOP + 1, natural, d));   // dry hollow: bank, do not flood
        else target = ramp(edge, natural, d);

        for (int y = surface; y > target; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (!natural(state)) continue;
            boolean water = y <= SEA_TOP && (wet || waterEdge);
            set(level, pos, water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        if (target == natural) return;
        if (target < natural) {   // a cut: the biome's own cover goes on the new surface, never bare dirt or stone
            BlockState top = level.getBlockState(pos.set(x, target, z));
            if (natural(top) && !top.is(Blocks.WATER) && !(target < SEA_TOP && wet)) {
                boolean sandy = cover.is(BlockTags.SAND) || cover.is(Blocks.SANDSTONE) || cover.is(Blocks.RED_SANDSTONE);
                BlockState c2 = cover.is(Blocks.STONE) || !natural(cover) || cover.is(Blocks.WATER) ? (target >= SEA_TOP ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState() : cover;
                set(level, pos.set(x, target, z), c2);
                for (int y = target - 1; y > target - 4 && y > level.getMinY(); y--) {
                    BlockState b = level.getBlockState(pos.set(x, y, z));
                    if (b.is(Blocks.STONE) || b.is(Blocks.DEEPSLATE) || b.is(Blocks.ANDESITE) || b.is(Blocks.GRANITE) || b.is(Blocks.DIORITE)) set(level, pos, (sandy ? Blocks.SANDSTONE : Blocks.DIRT).defaultBlockState());
                }
            }
            return;
        }
        // keep the biome's own surface block on top of the new slope
        if (cover.is(Blocks.STONE) || !natural(cover)) cover = (target >= SEA_TOP ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
        for (int y = Math.min(natural, target - 4) + 1; y <= target; y++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (state.isAir() || natural(state)) set(level, pos, y == target ? cover : (y > target - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
        }
    }

    static int ramp(int edge, int natural, double d) {
        double t = Math.max(0, Math.min(1, d / REACH));
        t = t * t * (3 - 2 * t);
        return (int) Math.round(edge + (natural - edge) * t);
    }

    @SuppressWarnings("deprecation")
    private static int groundBelow(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int from) {
        int y = from;
        while (y > level.getMinY()) {
            BlockState s = level.getBlockState(pos.set(x, y, z));
            if (s.blocksMotion() && !vegetation(s)) break;
            y--;
        }
        return y;
    }

    private static boolean vegetation(BlockState s) {
        return s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS)
            || s.is(Blocks.VINE) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.BAMBOO) || s.is(Blocks.BEE_NEST)
            || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM)
            || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(Blocks.MOSS_CARPET)
            || (!s.isAir() && s.getFluidState().isEmpty() && s.canBeReplaced()) || RegionCleanup.dependent(s);
    }

    /** Blocks that vanilla terrain generation produces. Anything else (buildings, vanilla structures, players) is left alone. */
    private static boolean natural(BlockState s) {
        return vegetation(s) || RegionCleanup.aquatic(s) || s.is(Blocks.WATER) || s.is(Blocks.LAVA)
            || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.TERRACOTTA)
            || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.COPPER_ORES)
            || s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.REDSTONE_ORES) || s.is(BlockTags.LAPIS_ORES) || s.is(BlockTags.DIAMOND_ORES)
            || s.is(BlockTags.EMERALD_ORES) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE)
            || s.is(Blocks.CALCITE) || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.MOSS_BLOCK)
            || s.is(Blocks.RAW_IRON_BLOCK) || s.is(Blocks.RAW_COPPER_BLOCK);
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
