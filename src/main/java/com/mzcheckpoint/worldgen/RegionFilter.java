package com.mzcheckpoint.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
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
    private final String id;
    private final int ox, oz;

    RegionFilter(String id, int ox, int oz) { this.id = id; this.ox = ox; this.oz = oz; }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        BlockPos p = current.pos();
        return RegionTerrain.core(id, p.getX() - ox, p.getZ() - oz) ? current : null;
    }

    @Override
    protected StructureProcessorType<?> getType() { return StructureProcessorType.NOP; }
}
