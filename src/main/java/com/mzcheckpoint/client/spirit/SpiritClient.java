package com.mzcheckpoint.client.spirit;

import com.mzcheckpoint.spirit.SpiritService;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** Lesser spirits are only their light (server particles); the two great ones have a body. */
public final class SpiritClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(PuckModel.LAYER, PuckModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(BeatriceModel.LAYER, BeatriceModel::createBodyLayer);
        EntityRendererRegistry.register(SpiritService.SPIRIT, NoopRenderer::new);
        EntityRendererRegistry.register(SpiritService.PUCK, ctx -> new SpiritRenderer(ctx, new PuckModel(ctx.bakeLayer(PuckModel.LAYER)), "puck"));
        EntityRendererRegistry.register(SpiritService.BEATRICE, ctx -> new SpiritRenderer(ctx, new BeatriceModel(ctx.bakeLayer(BeatriceModel.LAYER)), "beatrice"));
    }
}
