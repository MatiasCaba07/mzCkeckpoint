package com.mzcheckpoint.client.leviathan;

import com.mzcheckpoint.leviathan.LeviathanEntities;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client side of the Leviathan: model layer + renderer. UNVERIFIED APIs: EntityModelLayerRegistry.registerModelLayer, EntityRendererRegistry.register. */
public final class LeviathanClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(LeviathanModel.LAYER, LeviathanModel::createLayer);
        EntityRendererRegistry.register(LeviathanEntities.LEVIATHAN, LeviathanRenderer::new);
        EntityRendererRegistry.register(LeviathanEntities.PART, LeviathanPartRenderer::new);
        EntityRendererRegistry.register(LeviathanEntities.RAY, WhaleRayRenderer::new);
    }
}
