package com.mzcheckpoint.client.npc;

import com.mzcheckpoint.npc.NpcService;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Lado cliente de los vecinos: un renderizador por cada personaje registrado. */
public final class VillagerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(com.mzcheckpoint.mabeast.MabeastEntities.BARK_BEAST, BeastRenderer::new);
        NpcService.TYPES.forEach((id, type) -> EntityRendererRegistry.register(type, context -> new VillagerRenderer(context, id)));
    }
}
