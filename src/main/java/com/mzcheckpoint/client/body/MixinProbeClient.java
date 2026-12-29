package com.mzcheckpoint.client.body;

import com.mzcheckpoint.diag.MixinProbe;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.Component;

/**
 * Makes the silent failures of the {@code require = 0} mixins visible: after 20 s in a world a mixin that must run constantly but never did is written once to the log, and
 * {@code /cuerpodiag} prints every counter. It only reads counters: it changes nothing in the game.
 */
public final class MixinProbeClient implements ClientModInitializer {
    private static int ticksInWorld;
    private static boolean warned;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null) { ticksInWorld = 0; return; }
            if (warned || ++ticksInWorld < 400) return;
            warned = true;
            for (MixinProbe.Id id : MixinProbe.Id.values())
                if (id.expectedAlways && MixinProbe.hits(id) == 0)
                    System.err.println("[ZeroCheckpoint] AVISO: el mixin " + id.what + " no se ejecutó nunca tras 20 s en un mundo: probablemente su descriptor no coincide con esta versión de Minecraft y está desactivado (require = 0). Ver DANO_LOCALIZADO_REVISION_2.md.");
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("cuerpodiag").executes(ctx -> {
                for (MixinProbe.Id id : MixinProbe.Id.values()) {
                    int n = MixinProbe.hits(id);
                    String note = n > 0 ? "aplicado" : id.expectedAlways ? "NO SE EJECUTÓ (probable descriptor incorrecto)" : "sin datos todavía (solo corre en su situación: miembros perdidos, jugador visible, muerte...)";
                    ctx.getSource().sendFeedback(Component.literal(id.what + ": " + n + " — " + note));
                }
                return 1;
            })));
    }
}
