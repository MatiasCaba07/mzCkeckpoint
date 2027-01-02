package com.mzcheckpoint.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Places only the part of the temple that falls inside the chunk being decorated, so no neighbour chunk is ever written. */
public final class PetelgeuseSliceFeature extends Feature<NoneFeatureConfiguration> {
    public PetelgeuseSliceFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var server = level.getLevel().getServer();
        if (level.getLevel().dimension() != Level.OVERWORLD || !NaturalWorldgen.active(server)
            || NaturalWorldgen.atlas(server) != null) return false;   // the atlas already has the temple in its Mathers group   // the feature is in the biomes of every world
        int[] origin = ProtoLayout.get(level.getLevel());
        ChunkPos chunk = new ChunkPos(context.origin());
        BoundingBox box = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ());
        boolean near = chunk.getMaxBlockX() >= origin[0] - ProtoPlan.SKIRT && chunk.getMinBlockX() < origin[0] + ProtoPlan.WIDTH + ProtoPlan.SKIRT
            && chunk.getMaxBlockZ() >= origin[2] - ProtoPlan.SKIRT && chunk.getMinBlockZ() < origin[2] + ProtoPlan.DEPTH + ProtoPlan.SKIRT;
        if (near) TempleTerrain.shape(level, chunk, origin);
        boolean placed = near;
        for (ProtoPlan.Piece piece : ProtoPlan.PIECES) {
            if (!piece.touches(origin[0], origin[2], chunk.x, chunk.z)) continue;
            Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "petelgeuse_temple/petelgeuse_temple/" + piece.name());
            StructureTemplate template = server.getStructureManager().get(id)
                .orElseThrow(() -> new IllegalStateException("[mzcheckpoint] falta la plantilla " + id));
            BlockPos at = new BlockPos(origin[0] + piece.x(), origin[1] + piece.y(), origin[2] + piece.z());
            StructurePlaceSettings settings = new StructurePlaceSettings().setBoundingBox(box).setKnownShape(true);
            template.placeInWorld(level, at, at, settings, context.random(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            placed = true;
        }
        return placed;
    }
}
