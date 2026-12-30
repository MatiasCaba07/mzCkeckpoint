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
        EntityModelLayerRegistry.registerModelLayer(LimbArmorModel.LAYER, LimbArmorModel::createLayer);
        EntityRendererRegistry.register(LimbEntities.LIMB, LimbRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(LimbLossPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            net.minecraft.client.Minecraft mc = ctx.client();
            LimbReactionClient.start(p.entityId(), p.part());                         // every viewer sees the reaction of the body
            sound(mc, p.x(), p.y(), p.z());
            if (mc.player != null && p.entityId() == mc.player.getId()) LimbLossScene.play(mc, p.part(), p.x(), p.y(), p.z());
        }));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { LimbReactionClient.clear(); LimbRenderer.clearCaches(); });
    }

    /** The mod's own sound of a limb coming off (tools/generar_sonidos_muerte.py), heard in the world at the place, same call shape as Cine#play but positional. */
    private static void sound(net.minecraft.client.Minecraft mc, double x, double y, double z) {
        try {
            mc.getSoundManager().play(new net.minecraft.client.resources.sounds.SimpleSoundInstance(net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", "cine.limb_loss"),
                net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1.0f, net.minecraft.util.RandomSource.create(), false, 0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR, x, y, z, false));
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] sonido limb_loss: " + t); }
    }
}
