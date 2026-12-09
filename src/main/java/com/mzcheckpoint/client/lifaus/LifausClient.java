package com.mzcheckpoint.client.lifaus;

import com.mzcheckpoint.lifaus.LifausFog;
import com.mzcheckpoint.lifaus.LifausFogPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/**
 * Client side of the encounter mist: receives THIS player's density from the server and eases towards it (1% per tick, so it never pops).
 * The mist itself is REAL RENDER FOG: {@link LifausFogHook} (installed into the fog renderer by LifausFogPlugin) reads {@link LifausFogState#density}
 * and shortens the fog distances / tints the fog colour. No particles are used.
 *
 * Safety (the fog always comes back): density goes to 0 on disconnect, when there is no level/player, on any error here, and when the server stops
 * refreshing it for {@link #TIMEOUT_TICKS} ticks (the server re-sends every 100 ticks while the fog is on). If the player has fog but the renderer
 * hook never ran (incompatible renderer), one line is logged.
 * UNVERIFIED APIs: ClientTickEvents.END_CLIENT_TICK, Minecraft#isPaused() is not used.
 */
public final class LifausClient implements ClientModInitializer {
    public static final int TIMEOUT_TICKS = 20 * 20;
    private static double target, current;
    private static int sinceUpdate, waitingForHook;
    private static boolean warned;
    /** Eased density 0..1 for this client. */
    public static double density() { return current; }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(LifausFogPayload.TYPE, (payload, context) ->
            context.client().execute(() -> { target = LifausFog.fromPercent(payload.percent()); sinceUpdate = 0; }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(LifausClient::tick);
    }

    private static void reset() { target = 0; current = 0; sinceUpdate = 0; waitingForHook = 0; LifausFogState.density = 0; }

    private static void tick(Minecraft mc) {
        try {
            if (mc.level == null || mc.player == null) { reset(); return; }
            if (target > 0 && ++sinceUpdate > TIMEOUT_TICKS) target = 0;      // the server stopped refreshing: fade out
            current = LifausFog.approach(current, target, 0.01);
            LifausFogState.density = current;
            if (current > 0.05 && !LifausFogState.hookSeen) {
                if (++waitingForHook == 200 && !warned) {
                    warned = true;
                    System.out.println("[mzcheckpoint] lifaus: hay niebla pedida pero el renderizador nunca llamo al gancho: la niebla real NO esta activa en esta version del juego");
                }
            } else waitingForHook = 0;
        } catch (Throwable t) {
            reset();   // never break the client tick
        }
    }
}
