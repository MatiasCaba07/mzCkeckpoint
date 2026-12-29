package com.mzcheckpoint.client.outfit;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.HumanoidModel;

/** Client side of the outfits: one model layer per set and the draw layer on every humanoid renderer. UNVERIFIED APIs: LivingEntityFeatureRendererRegistrationCallback, EntityRenderer#getModel. */
public final class OutfitClient implements ClientModInitializer {
    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void onInitializeClient() {
        for (int i = 0; i < 3; i++) {
            final int set = i;
            EntityModelLayerRegistry.registerModelLayer(OutfitModel.layer(set), () -> OutfitModel.createLayer(set));
        }
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer.getModel() instanceof HumanoidModel) helper.register(new OutfitLayer(renderer, ctx.getModelSet()));
        });
    }
}
