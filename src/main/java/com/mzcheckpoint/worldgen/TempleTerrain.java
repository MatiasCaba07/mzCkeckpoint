package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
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
    private static final int[][] EDGE = load();

    private static int[][] load() {
        try (var in = TempleTerrain.class.getResourceAsStream("/data/mzcheckpoint/proto/petelgeuse_edge.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines()
                .map(l -> Arrays.stream(l.split(" ")).mapToInt(Integer::parseInt).toArray()).toArray(int[][]::new);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    static void shape(WorldGenLevel level, ChunkPos chunk, int[] origin) {
        var generator = level.getLevel().getChunkSource().getGenerator();
        var random = level.getLevel().getChunkSource().randomState();
        int base = origin[1] + ProtoPlan.GROUND_IN_TEMPLATE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                int rx = x - origin[0], rz = z - origin[2];
                int nx = Math.max(0, Math.min(ProtoPlan.WIDTH - 1, rx)), nz = Math.max(0, Math.min(ProtoPlan.DEPTH - 1, rz));
                double d = Math.hypot(rx - nx, rz - nz);
                if (d >= ProtoPlan.SKIRT) continue;
                int natural = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
                int target = base;
                if (d > 0) {
                    int edge = rz < 0 ? EDGE[0][nx] : rz >= ProtoPlan.DEPTH ? EDGE[1][nx] : rx < 0 ? EDGE[2][nz] : EDGE[3][nz];
                    // irregular ramp, so that it does not look ruled
                    double wobble = (Math.sin(x * 0.23) + Math.sin(z * 0.19) + Math.sin((x + z) * 0.11)) * 2.0;
                    target = ProtoPlan.slope(origin[1] + edge, natural, d + wobble * Math.min(1.0, d / 8));
                }
                int highest = Math.max(natural, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
                for (int y = highest + 1; y > target; y--)
                    set(level, pos.set(x, y, z), y < ProtoPlan.SEA_LEVEL && natural < ProtoPlan.SEA_LEVEL - 1 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
                for (int y = Math.min(natural, target - 4) + 1; y <= target; y++) {
                    Block block = y == target && target >= ProtoPlan.SEA_LEVEL - 1 ? Blocks.GRASS_BLOCK : y > target - 4 ? Blocks.DIRT : Blocks.STONE;
                    set(level, pos.set(x, y, z), block.defaultBlockState());
                }
            }
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
