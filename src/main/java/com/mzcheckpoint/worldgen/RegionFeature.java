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

/** Writes, for the chunk being decorated, only its own slice of every construction that reaches it (overworld groups and the Nether roof). */
public final class RegionFeature extends Feature<NoneFeatureConfiguration> {
    public RegionFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var server = level.getLevel().getServer();
        var dim = level.getLevel().dimension();
        boolean overworld = dim == Level.OVERWORLD, nether = dim == Level.NETHER;
        if (!(overworld || nether) || !NaturalWorldgen.regionsActive(server)) return false;   // the feature is in the biomes of every world
        RegionLayout.ensure(server);
        com.mzcheckpoint.map.MapFrame.init(server);
        ChunkPos chunk = new ChunkPos(context.origin());
        BoundingBox box = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ());
        boolean placed = false;
        for (RegionData.Group g : RegionLayout.groups()) {
            if (g.nether() != nether) continue;
            RegionPlanner.Placement pl = RegionLayout.placement(g.name());
            if (pl == null) continue;
            boolean groupPlaced = false;
            // all terrain work first: it must never run over a template already written in this chunk
            if (!nether) {
                RegionBlending.Snapshot blend = RegionBlending.ENABLED && RegionLayout.blendEnabled(g.name()) ? RegionBlending.snapshot(level, chunk, g, pl) : null;   // before any terrain work
                RegionTerrain.shape(level, chunk, g, pl);
                // trees decorated here may reach the eight neighbour chunks, already finished: remove them from above the constructions
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                    if (dx != 0 || dz != 0) RegionTerrain.trimVegetation(level, new ChunkPos(chunk.x + dx, chunk.z + dz), g, pl);
                RegionCleanup.run(level, chunk, g, pl);   // plants, trees and leaves that lost their support (footprint only)
                RegionBlending.apply(level, chunk, g, pl, blend);   // cut canopies back, ground mixing, edge details
            }
            for (RegionData.Structure s : g.structures()) {
                if (!s.touches(pl.x(), pl.z(), chunk.x, chunk.z, 0)) continue;
                int y0 = pl.y().get(s.id());
                boolean roads = s.id().equals("augria_roads");
                for (RegionData.Piece piece : s.pieces()) {
                    if (!piece.touches(pl.x() + s.rx(), pl.z() + s.rz(), chunk.x, chunk.z) || roads && pl.omitted().contains(piece.segment())) continue;
                    Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", s.folder() + "/" + piece.name());
                    StructureTemplate template = server.getStructureManager().get(id)
                        .orElseThrow(() -> new IllegalStateException("[mzcheckpoint] falta la plantilla " + id));
                    BlockPos at = new BlockPos(pl.x() + s.rx() + piece.x(), y0 + piece.y(), pl.z() + s.rz() + piece.z());
                    StructurePlaceSettings settings = new StructurePlaceSettings().setBoundingBox(box).setKnownShape(true);
                    if (!roads) settings.addProcessor(new RegionFilter(s.id(), pl.x() + s.rx(), pl.z() + s.rz()));
                    template.placeInWorld(level, at, at, settings, context.random(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    placed = true; groupPlaced = true;
                }
            }
            if (g.name().equals("sanctuary") && com.mzcheckpoint.map.MapFrame.sanctuaryOn()) com.mzcheckpoint.map.SanctuaryGen.apply(level, box);   // dark restyle + pendant pad of the middle room
            if (groupPlaced) RegionLayout.markGenerated(g.name());
        }
        return placed;
    }
}
