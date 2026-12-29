package com.mzcheckpoint.client.body;

import com.mzcheckpoint.body.BodyMask;
import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.body.mc.BodySyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client side of the body visuals: remembers which parts of which players are lost (sent by the server) so the model mixins can hide them.
 * A player not in the map is healthy: nothing about healthy players is ever changed.
 */
public final class BodyVisualClient implements ClientModInitializer {
    private static final Map<Integer, Integer> MASKS = new ConcurrentHashMap<>();
    private static int purgeTick;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BodySyncPayload.TYPE, (payload, context) -> context.client().execute(() -> {
            if (payload.lostMask() == 0) MASKS.remove(payload.entityId()); else MASKS.put(payload.entityId(), payload.lostMask());
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MASKS.clear());
        // a respawned player is a new entity with a new id: drop the masks of entities that no longer exist (the server re-sends them on tracking)
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (MASKS.isEmpty() || mc.level == null || ++purgeTick < 200) return;
            purgeTick = 0;
            MASKS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        });
    }

    public static int mask(int entityId) {
        if (MASKS.isEmpty()) return 0;
        Integer m = MASKS.get(entityId);
        return m == null ? 0 : m;
    }

    /**
     * First person: with the main arm lost and nothing in the off hand there is no arm left to draw (the off hand arm is never drawn empty,
     * and an item in the off hand keeps the hand view so it is not hidden with it).
     */
    public static boolean hideFirstPersonHand() {
        if (MASKS.isEmpty()) return false;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        int m = mask(p.getId());
        if (m == 0) return false;
        BodyPart main = p.getMainArm() == HumanoidArm.LEFT ? BodyPart.ARM_L : BodyPart.ARM_R;
        return BodyMask.has(m, main) && p.getOffhandItem().isEmpty();
    }
}
