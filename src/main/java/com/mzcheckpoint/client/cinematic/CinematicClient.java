package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.cinematic.RbdPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Registers the Return by Death cinematic. */
public final class CinematicClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(RbdPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> ReviveCinematic.onPayload(ctx.client(), p)));
        ClientTickEvents.START_CLIENT_TICK.register(ReviveCinematic::lockInput);
        ClientTickEvents.END_CLIENT_TICK.register(ReviveCinematic::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
            client.execute(() -> ReviveCinematic.cancel(client)));
    }
}
