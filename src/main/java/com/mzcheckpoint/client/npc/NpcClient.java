package com.mzcheckpoint.client.npc;

import com.mzcheckpoint.npc.CharacterNpc;
import com.mzcheckpoint.npc.NpcEntities;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.world.entity.EntityType;

/** Client side of the character NPCs: one model layer and one renderer per character. UNVERIFIED APIs: EntityModelLayerRegistry.registerModelLayer, EntityRendererRegistry.register. */
public final class NpcClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (var e : NpcEntities.TYPES.entrySet()) {
            String k = e.getKey();
            EntityType<CharacterNpc> type = e.getValue();
            EntityModelLayerRegistry.registerModelLayer(NpcModel.layer(k), () -> NpcModel.createLayer(k));
            EntityRendererRegistry.register(type, ctx -> new NpcRenderer(ctx, k));
        }
    }
}
