package com.mzcheckpoint.client.body;

import com.mzcheckpoint.body.mc.LimbEntities;
import com.mzcheckpoint.body.mc.LimbLossPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client side of the detached limbs: model layer, renderer and the loss scene of the owner. Same registration calls as EchidnaClient. */
public final class LimbClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(LimbModel.LAYER, LimbModel::createLayer);
        EntityRendererRegistry.register(LimbEntities.LIMB, LimbRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(LimbLossPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            if (ctx.client().player != null && p.entityId() == ctx.client().player.getId()) LimbLossScene.play(ctx.client(), p.part(), p.x(), p.y(), p.z());
        }));
    }
}
