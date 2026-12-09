package com.mzcheckpoint.client.cult;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import com.mzcheckpoint.cult.CultEntities;
import com.mzcheckpoint.cult.GospelPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;

/** Client side of the Witch Cult: model layers, renderers and the reading screen (never opened during the revive cinematic). */
public final class CultClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (CultModel.Kind k : CultModel.Kind.values()) EntityModelLayerRegistry.registerModelLayer(k.layer, () -> CultModel.createLayer(k));
        EntityRendererRegistry.register(CultEntities.COMMON, c -> new CultRenderer(c, CultModel.Kind.COMMON, 0.45F));
        EntityRendererRegistry.register(CultEntities.ADEPT, c -> new CultRenderer(c, CultModel.Kind.ADEPT, 0.5F));
        EntityRendererRegistry.register(CultEntities.LEADER, c -> new CultRenderer(c, CultModel.Kind.LEADER, 0.55F));
        EntityRendererRegistry.register(CultEntities.COMMON_F, c -> new CultRenderer(c, CultModel.Kind.COMMON_F, 0.42F));
        EntityRendererRegistry.register(CultEntities.ADEPT_F, c -> new CultRenderer(c, CultModel.Kind.ADEPT_F, 0.45F));
        EntityRendererRegistry.register(CultEntities.LEADER_F, c -> new CultRenderer(c, CultModel.Kind.LEADER_F, 0.5F));
        EntityRendererRegistry.register(CultEntities.CHAMPION, c -> new CultRenderer(c, CultModel.Kind.CHAMPION, 0.9F));
        ClientPlayNetworking.registerGlobalReceiver(GospelPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                try {
                    Minecraft mc = context.client();
                    if (mc.level == null || ReviveCinematic.isActive()) return;
                    mc.setScreen(new GospelScreen(payload.kind(), payload.title(), payload.body()));
                } catch (Throwable t) { System.out.println("[ZeroCheckpoint] Evangelio (cliente): " + t); }
            }));
    }
}
