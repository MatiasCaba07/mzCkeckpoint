package com.mzcheckpoint.client.encyclopedia;

import java.util.LinkedHashSet;
import java.util.Set;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import com.mzcheckpoint.encyclopedia.EncyclopediaCatalog;
import com.mzcheckpoint.encyclopedia.EncyclopediaPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client side of the Encyclopedia: keeps THIS player's discovered ids (sent by the server) and opens the screen. Never opens during the revive cinematic. */
public final class EncyclopediaClient implements ClientModInitializer {
    static final Set<String> FOUND = new LinkedHashSet<>();
    static String lastUnlocked = ""; static long lastUnlockedAt = 0;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(EncyclopediaPayload.TYPE, (payload, context) -> context.client().execute(() -> {
            try {
                Minecraft mc = context.client();
                FOUND.clear(); FOUND.addAll(payload.found());
                if (!payload.unlocked().isEmpty()) {
                    lastUnlocked = payload.unlocked(); lastUnlockedAt = System.currentTimeMillis();
                    var e = EncyclopediaCatalog.find(payload.unlocked());
                    if (payload.unlocked().startsWith("know/")) {
                        String[] k = payload.unlocked().split("/");
                        var sp = k.length == 3 ? EncyclopediaCatalog.find("bestiary/" + k[1]) : null;
                        int ti = java.util.Arrays.asList(com.mzcheckpoint.encyclopedia.FaunaLore.ASPECTS).indexOf(k.length == 3 ? k[2] : "");
                        if (sp != null && ti > 0 && !(mc.screen instanceof EncyclopediaScreen) && mc.gui != null) com.mzcheckpoint.client.rpg.ZeroNotices.show(Component.literal("§6Enciclopedia: §fnueva información · " + sp.name() + " (" + com.mzcheckpoint.encyclopedia.FaunaLore.TABS.get(ti) + ")"));
                    } else if (e != null && !(mc.screen instanceof EncyclopediaScreen) && mc.gui != null) com.mzcheckpoint.client.rpg.ZeroNotices.show(Component.literal("§6Enciclopedia: §fnueva entrada · " + e.name()));
                }
                if (payload.open() && mc.level != null && !ReviveCinematic.isActive()) mc.setScreen(new EncyclopediaScreen());
            } catch (Throwable t) { System.out.println("[ZeroCheckpoint] Enciclopedia (cliente): " + t); }
        }));
    }
}
