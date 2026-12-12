package com.mzcheckpoint.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Natural worldgen only: skips every block of the template that lies outside the construction's own columns (RegionTerrain.core).
 * The rest of the exported rectangle is the original map's flat terrain, trees and ponds; placing it would paste a hard rectangle into the new world.
 * Never registered or serialised: it only exists while a template is being placed.
 */
final class RegionFilter extends StructureProcessor {
    static final int BAND = 8;
    static final int TREES = 8;
    private static final long SEED = 0x5EED_ED6EL;
    private static final java.util.Set<Block> PATHS = java.util.Set.of(Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT);
    private final String id;
    private final int ox, oz;

    RegionFilter(String id, int ox, int oz) { this.id = id; this.ox = ox; this.oz = oz; }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        BlockPos p = current.pos();
        int rx = p.getX() - ox, rz = p.getZ() - oz, d = RegionTerrain.depth(id, rx, rz);
        if (d == 0) return null;
        // the edge of the footprint: bare path/dirt of the exported ground gives way to grass, more the closer to the edge (noise, no straight line)
        if (d <= BAND && PATHS.contains(current.state().getBlock())
                && BlendMath.hash01(SEED, p.getX() >> 1, p.getZ() >> 1, 31) * 0.6 + BlendMath.fbm(SEED, p.getX(), p.getZ(), 32) * 0.4 > (d - 1.0) / BAND)
            return new StructureTemplate.StructureBlockInfo(p, Blocks.GRASS_BLOCK.defaultBlockState(), current.nbt());
        // trees at the edge of the footprint are thinned (whole 7x7 cells, more the closer to the edge): the forest of the template fades out instead of ending in a line
        if (d <= TREES && RegionTerrain.treesFree(id, rx, rz) && (current.state().is(BlockTags.LEAVES) || current.state().is(BlockTags.LOGS))
                && BlendMath.hash01(SEED, Math.floorDiv(p.getX(), 7), Math.floorDiv(p.getZ(), 7), 33) < 0.95 * (TREES + 1 - d) / (double) TREES)
            return null;
        return current;
    }

    @Override
    protected StructureProcessorType<?> getType() { return StructureProcessorType.NOP; }
}
