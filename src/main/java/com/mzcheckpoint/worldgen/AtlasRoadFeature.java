package com.mzcheckpoint.worldgen;

import com.mzcheckpoint.worldgen.atlas.Atlas;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Quita arboles y plantas de encima de los caminos y puentes del atlas: en este chunk y en los vecinos, adonde llegan las copas. */
public final class AtlasRoadFeature extends Feature<NoneFeatureConfiguration> {
    public AtlasRoadFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var server = level.getLevel().getServer();
        if (level.getLevel().dimension() != Level.OVERWORLD) return false;
        Atlas atlas = NaturalWorldgen.atlas(server);
        if (atlas == null) return false;
        ChunkPos chunk = new ChunkPos(context.origin());
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) clear(level, atlas, new ChunkPos(chunk.x + dx, chunk.z + dz));
        return true;
    }

    private static void clear(WorldGenLevel level, Atlas atlas, ChunkPos chunk) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                Atlas.Column c = atlas.column(x, z);
                if (c.road()) RegionTerrain.clearVegetation(level, pos, x, z, c.deck() != Atlas.NONE ? c.deck() : c.top(), level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
            }
    }
}
