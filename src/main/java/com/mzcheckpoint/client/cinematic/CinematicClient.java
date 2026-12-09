package com.mzcheckpoint.client.cinematic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/** Registers the cinematic on the client: input lock + controller tick + clean-up on disconnect. */
public final class CinematicClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(ReviveCinematic::lockInput);
        ClientTickEvents.END_CLIENT_TICK.register(ReviveCinematic::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
            client.execute(() -> ReviveCinematic.cancel(client)));
        System.out.println("[ZeroCheckpoint] Cinematica de reaparicion inicializada");
    }
}
