package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Fits a construction to the natural terrain without levelling it: under the exported shell the gap is filled (only when it is small), and
 * around it a smooth skirt of at most SKIRT blocks joins the structure's ground to the natural ground. Everything inside the template box is
 * replaced by the template itself afterwards. Columns without any exported block are not touched. Data: regions/terrain/ID.bin (4x4 cells).
 */
final class RegionTerrain {
    private RegionTerrain() {}
    static final int SKIRT = 32, CELL = 4, MAX_FILL = 14;
    private record Grid(int nx, int nz, short[] top, short[] bottom) {}
    private static final ConcurrentHashMap<String, Grid> CACHE = new ConcurrentHashMap<>();

    private static Grid grid(String id) {
        return CACHE.computeIfAbsent(id, k -> {
            try (var in = RegionTerrain.class.getResourceAsStream("/data/mzcheckpoint/regions/terrain/" + k + ".bin")) {
                ByteBuffer b = ByteBuffer.wrap(in.readAllBytes());
                int nx = b.getInt(), nz = b.getInt();
                short[] top = new short[nx * nz], bottom = new short[nx * nz];
                for (int i = 0; i < nx * nz; i++) { top[i] = b.getShort(); bottom[i] = b.getShort(); }
                return new Grid(nx, nz, top, bottom);
            } catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    static void shape(WorldGenLevel level, ChunkPos chunk, RegionData.Structure s, int ox, int oz, int y0) {
        Grid g = grid(s.id());
        int sx0 = ox + s.rx(), sz0 = oz + s.rz(), base = y0 + s.ground();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int cx = Math.floorDiv(x - sx0, CELL), cz = Math.floorDiv(z - sz0, CELL);
                boolean inside = cx >= 0 && cz >= 0 && cx < g.nx && cz < g.nz && g.top[cz * g.nx + cx] >= 0;
                int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), natural = highest;
                if (inside) {
                    int bottomY = y0 + g.bottom[cz * g.nx + cx];
                    while (natural > level.getMinY() && !ground(level.getBlockState(pos.set(x, natural, z)))) natural--;
                    if (bottomY - natural >= 1 && bottomY - natural <= MAX_FILL) fill(level, pos, x, z, natural + 1, bottomY - 1, bottomY - 1);
                    continue;
                }
                // nearest exported cell within the skirt
                double best = SKIRT; int bc = -1;
                int r = SKIRT / CELL + 1;
                for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
                    int qx = cx + dx, qz = cz + dz;
                    if (qx < 0 || qz < 0 || qx >= g.nx || qz >= g.nz || g.top[qz * g.nx + qx] < 0) continue;
                    double d = Math.hypot(sx0 + qx * CELL + CELL / 2.0 - x, sz0 + qz * CELL + CELL / 2.0 - z) - CELL;
                    if (d < best) { best = d; bc = qz * g.nx + qx; }
                }
                if (bc < 0) continue;
                int cellBottom = y0 + g.bottom[bc];
                if (Math.abs(cellBottom + 3 - base) > 8) continue;   // a raised platform or a pit: no skirt, the template meets the terrain as exported
                while (natural > level.getMinY() && !ground(level.getBlockState(pos.set(x, natural, z)))) natural--;
                double wobble = (Math.sin(x * 0.23) + Math.sin(z * 0.19) + Math.sin((x + z) * 0.11)) * 2.0;
                int target = slope(base, natural, Math.max(0, best + wobble * Math.min(1.0, best / 8)));
                int sea = RegionPlanner.SEA;
                for (int y = highest + 1; y > target; y--)
                    set(level, pos.set(x, y, z), y < sea && natural < sea - 1 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
                for (int y = Math.min(natural, target - 4) + 1; y <= target; y++) {
                    Block block = y == target && target >= sea - 1 ? Blocks.GRASS_BLOCK : y > target - 4 ? Blocks.DIRT : Blocks.STONE;
                    set(level, pos.set(x, y, z), block.defaultBlockState());
                }
            }
    }

    private static void fill(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int from, int to, int top) {
        for (int y = from; y <= to; y++) set(level, pos.set(x, y, z), (y > top - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
    }

    static int slope(int edge, int natural, double d) {
        double t = Math.max(0, Math.min(1, d / SKIRT));
        t = t * t * (3 - 2 * t);
        return (int) Math.round(edge + (natural - edge) * t);
    }

    @SuppressWarnings("deprecation")
    private static boolean ground(BlockState s) { return s.blocksMotion() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS); }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
