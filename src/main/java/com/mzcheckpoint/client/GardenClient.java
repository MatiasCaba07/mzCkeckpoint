package com.mzcheckpoint.client;

import com.mzcheckpoint.garden.GardenBlocks;
import com.mzcheckpoint.structure.SanctuaryBlocks;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

/**
 * Client-only: the lace of the parasol (and the Sanctuary window grille) have transparent pixels, so they need the cutout layer.
 * UNVERIFIED API (1.21.11 / Fabric 0.141, package fabric.api.client.rendering.v1): {@code BlockRenderLayerMap.putBlock(Block, ChunkSectionLayer)} and {@code ChunkSectionLayer.CUTOUT}.
 * If the compiler rejects it, this one class is the only place to adjust.
 */
public final class GardenClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.putBlock(GardenBlocks.LACE, ChunkSectionLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(GardenBlocks.CHAIR, ChunkSectionLayer.CUTOUT);   // respaldo de filigrana calado
        BlockRenderLayerMap.putBlock(com.mzcheckpoint.leviathan.WhaleBlocks.ACID, ChunkSectionLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(SanctuaryBlocks.WINDOW_GRILLE, ChunkSectionLayer.CUTOUT);
    }
}
