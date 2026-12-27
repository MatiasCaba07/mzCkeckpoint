package com.mzcheckpoint.client.power;

import com.mojang.blaze3d.platform.InputConstants;
import com.mzcheckpoint.power.PowerPackets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Power keys (rebindable in Controls) and a small HUD that only appears when there is something to show. */
public final class PowerClient implements ClientModInitializer {
    private static final int[] DEFAULT_KEYS = {GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_V};

    private static final List<PowerPackets.Slot> slots = new ArrayList<>();
    private static final List<PowerPackets.Resource> resources = new ArrayList<>();
    private static int ticksSinceSync;
    public static boolean hidden;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mzcheckpoint", "powers"));
        KeyMapping[] keys = new KeyMapping[DEFAULT_KEYS.length];
        for (int i = 0; i < keys.length; i++)
            keys[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mzcheckpoint.power_" + (i + 1),
                    InputConstants.Type.KEYSYM, DEFAULT_KEYS[i], category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ticksSinceSync++;
            for (int i = 0; i < keys.length; i++)
                while (keys[i].consumeClick())
                    if (mc.player != null && ClientPlayNetworking.canSend(PowerPackets.UseSlot.TYPE))
                        ClientPlayNetworking.send(new PowerPackets.UseSlot(i));
        });
        ClientPlayNetworking.registerGlobalReceiver(PowerPackets.Sync.TYPE, (payload, context) -> {
            slots.clear();
            slots.addAll(payload.slots());
            resources.clear();
            resources.addAll(payload.resources());
            ticksSinceSync = 0;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            slots.clear();
            resources.clear();
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath("mzcheckpoint", "powers"), PowerClient::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || hidden) return;
        int x = 6;
        int y = g.guiHeight() - 16;
        for (PowerPackets.Resource r : resources) {
            int w = 90;
            int filled = (int) ((long) w * r.current() / Math.max(1, r.max()));
            g.fill(x - 1, y - 1, x + w + 1, y + 9, 0x90000000);
            g.fill(x, y, x + filled, y + 8, r.name().equals("od") ? 0xFFB04050 : 0xFF3A78D0);
            g.drawString(mc.font, Component.translatable("power.mzcheckpoint.resource." + r.name())
                    .append(" " + r.current() + "/" + r.max()), x + 2, y, 0xFFFFFFFF, true);
            y -= 12;
        }
        for (int i = slots.size() - 1; i >= 0; i--) {
            PowerPackets.Slot s = slots.get(i);
            if (s.ability().isEmpty()) continue;
            int left = Math.max(0, s.cooldown() - ticksSinceSync);
            Component text = Component.literal((i + 1) + " ")
                    .append(Component.translatable("power.mzcheckpoint.ability." + s.ability()))
                    .append(left > 0 ? " (" + ((left + 19) / 20) + " s)" : "");
            g.drawString(mc.font, text, x, y, left > 0 ? 0xFF909090 : 0xFFFFFFFF, true);
            y -= 11;
        }
    }
}
