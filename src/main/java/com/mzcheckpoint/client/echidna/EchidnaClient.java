package com.mzcheckpoint.client.echidna;

import com.mzcheckpoint.echidna.EchidnaEntities;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client side of Echidna: model layer + renderer. UNVERIFIED APIs: EntityModelLayerRegistry.registerModelLayer, EntityRendererRegistry.register. */
public final class EchidnaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(EchidnaModel.LAYER, EchidnaModel::createLayer);
        EntityRendererRegistry.register(EchidnaEntities.ECHIDNA, EchidnaRenderer::new);
    }
}
