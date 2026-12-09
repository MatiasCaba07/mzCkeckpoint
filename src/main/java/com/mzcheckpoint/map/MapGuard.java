package com.mzcheckpoint.map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Map worlds are full of builds: samples the ground around a point and says whether it looks built (ruins, houses, roads, farms). The chunk must be loaded. */
public final class MapGuard {
    private MapGuard() {}

    public static boolean humanMade(ServerLevel lv, int cx, int cz, int radius) {
        for (int dx = -radius; dx <= radius; dx += 8) for (int dz = -radius; dz <= radius; dz += 8) {
            int y = lv.getHeight(Heightmap.Types.WORLD_SURFACE, cx + dx, cz + dz);
            for (int h = 0; h <= 3; h++) {
                BlockState b = lv.getBlockState(new BlockPos(cx + dx, y - h, cz + dz));
                if (b.is(BlockTags.PLANKS) || b.is(BlockTags.DOORS) || b.is(BlockTags.FENCES) || b.is(BlockTags.STAIRS) || b.is(BlockTags.SLABS) || b.is(BlockTags.WALLS)
                    || b.is(BlockTags.BEDS) || b.is(BlockTags.CROPS) || b.is(BlockTags.WOOL) || b.is(BlockTags.TERRACOTTA) || b.is(BlockTags.STONE_BRICKS) || b.is(BlockTags.CANDLES)
                    || b.is(Blocks.DIRT_PATH) || b.is(Blocks.FARMLAND) || b.is(Blocks.TORCH) || b.is(Blocks.LANTERN) || b.is(Blocks.COBBLESTONE) || b.is(Blocks.MOSSY_COBBLESTONE)
                    || b.is(Blocks.CRAFTING_TABLE) || b.is(Blocks.CHEST) || b.is(Blocks.HAY_BLOCK) || b.is(Blocks.GLASS) || b.is(Blocks.GLASS_PANE)) return true;
            }
        }
        return false;
    }
}
