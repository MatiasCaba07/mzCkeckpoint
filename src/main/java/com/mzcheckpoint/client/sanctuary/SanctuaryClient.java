package com.mzcheckpoint.client.sanctuary;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import com.mzcheckpoint.sanctuary.SanctuaryPayload;
import com.mzcheckpoint.sanctuary.SanctuarySnapshot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/** Opens the Sanctuary screen when the server sends a snapshot. Never opens during the revive cinematic. */
public final class SanctuaryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SanctuaryPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                try {
                    Minecraft mc = context.client();
                    if (mc.level == null || ReviveCinematic.isActive()) return;
                    mc.setScreen(new SanctuaryScreen(SanctuarySnapshot.decode(payload.text())));
                } catch (Throwable t) {
                    System.out.println("[ZeroCheckpoint] Santuario (cliente): " + t);
                }
            }));
    }
}
