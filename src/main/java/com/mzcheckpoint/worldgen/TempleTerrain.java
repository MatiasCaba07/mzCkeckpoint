package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Fits the temple into the vanilla terrain while the chunk is generated: nothing natural stays above the temple ground,
 * gaps under it are filled, and slopes around it close the straight cuts of the exported box. Runs before the templates.
 */
final class TempleTerrain {
    private TempleTerrain() {}
    /** Edge ground heights, relative to the temple origin: north (z=0), south, west (x=0), east. */
    private static final int[][] EDGE = load("petelgeuse_edge");
    /** Lowest exported block of each column [z][x]: the export kept only a few blocks under the surface, the rest was lost. */
    private static final int[][] FLOOR = load("petelgeuse_floor");

    private static int[][] load(String name) {
        try (var in = TempleTerrain.class.getResourceAsStream("/data/mzcheckpoint/proto/" + name + ".txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines()
                .map(l -> Arrays.stream(l.split(" ")).mapToInt(Integer::parseInt).toArray()).toArray(int[][]::new);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    static void shape(WorldGenLevel level, ChunkPos chunk, int[] origin) {
        int base = origin[1] + ProtoPlan.GROUND_IN_TEMPLATE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int rx = x - origin[0], rz = z - origin[2];
                int nx = Math.max(0, Math.min(ProtoPlan.WIDTH - 1, rx)), nz = Math.max(0, Math.min(ProtoPlan.DEPTH - 1, rz));
                double d = Math.hypot(rx - nx, rz - nz);
                if (d >= ProtoPlan.SKIRT) continue;
                // natural ground read from this chunk itself (cheap): skip air, water, plants and trees
                int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), natural = highest;
                while (natural > level.getMinY() && !ground(level.getBlockState(pos.set(x, natural, z)))) natural--;
                int target = base;
                if (d > 0) {
                    int edge = rz < 0 ? EDGE[0][nx] : rz >= ProtoPlan.DEPTH ? EDGE[1][nx] : rx < 0 ? EDGE[2][nz] : EDGE[3][nz];
                    // irregular ramp, so that it does not look ruled
                    double wobble = (Math.sin(x * 0.23) + Math.sin(z * 0.19) + Math.sin((x + z) * 0.11)) * 2.0;
                    target = ProtoPlan.slope(origin[1] + edge, natural, d + wobble * Math.min(1.0, d / 8));
                }
                for (int y = highest + 1; y > target; y--)
                    set(level, pos.set(x, y, z), y < ProtoPlan.SEA_LEVEL && natural < ProtoPlan.SEA_LEVEL - 1 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
                for (int y = Math.min(natural, target - 4) + 1; y <= target; y++) {
                    Block block = y == target && target >= ProtoPlan.SEA_LEVEL - 1 ? Blocks.GRASS_BLOCK : y > target - 4 ? Blocks.DIRT : Blocks.STONE;
                    set(level, pos.set(x, y, z), block.defaultBlockState());
                }
                if (d == 0)   // solid mountain: everything between the ground and the exported shell
                    for (int y = base + 1; y < origin[1] + FLOOR[rz][rx]; y++) set(level, pos.set(x, y, z), Blocks.STONE.defaultBlockState());
            }
    }

    @SuppressWarnings("deprecation")
    private static boolean ground(BlockState s) { return s.blocksMotion() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS); }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
