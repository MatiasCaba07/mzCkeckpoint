package com.mzcheckpoint.client.rpg;

import com.mojang.blaze3d.platform.InputConstants;
import com.mzcheckpoint.client.direct.DirectorClient;
import com.mzcheckpoint.rpg.RpgActionPayload;
import com.mzcheckpoint.rpg.RpgProfile;
import com.mzcheckpoint.rpg.RpgStatePayload;
import com.mzcheckpoint.rpg.RpgSurvival;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Teclas de combate y HUD propio del modo RPG. Solo envía intenciones: decide el servidor. */
public final class RpgClient implements ClientModInitializer {
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "rpg_hud");
    private static final int BAR_W = 182;

    static RpgStatePayload state;
    private static KeyMapping dodge, heavy, guard, character;

    @Override
    public void onInitializeClient() {
        dodge = key("dodge", GLFW.GLFW_KEY_R);
        heavy = key("heavy", GLFW.GLFW_KEY_Z);
        guard = key("guard", GLFW.GLFW_KEY_V);
        character = key("character", GLFW.GLFW_KEY_K);
        ClientPlayNetworking.registerGlobalReceiver(RpgStatePayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            state = p;
            RpgSurvival.clientEnabled = p.enabled();
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            state = null;
            RpgSurvival.clientEnabled = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(RpgClient::tick);
        // La vida, el hambre, la armadura y la experiencia vanilla desaparecen; las reemplaza este HUD.
        for (Identifier id : new Identifier[] {VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR,
                VanillaHudElements.ARMOR_BAR, VanillaHudElements.EXPERIENCE_LEVEL})
            HudElementRegistry.replaceElement(id, original -> (HudElement) (g, d) -> { if (!active()) original.render(g, d); });
        // la barra de salto de las monturas comparte capa con la de experiencia
        HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, original -> (HudElement) (g, d) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!active() || (mc.player != null && mc.player.isPassenger())) original.render(g, d);
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, RpgClient::render);
    }

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.mzcheckpoint." + name, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC));
    }

    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return state != null && state.enabled() && mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator();
    }

    static void send(int action, int index, float forward, float side) {
        if (ClientPlayNetworking.canSend(RpgActionPayload.TYPE))
            ClientPlayNetworking.send(new RpgActionPayload(action, index, forward, side));
    }

    private static void tick(Minecraft mc) {
        ZeroTitleScreen.replaceVanilla(mc);
        if (mc.screen != null && mc.screen.getClass() == InventoryScreen.class && active()) mc.setScreen(new InventoryRpgScreen());
        boolean can = mc.player != null && mc.screen == null && state != null && state.enabled() && !DirectorClient.hudHidden();
        while (character.consumeClick()) if (can) mc.setScreen(new RpgScreen());
        while (dodge.consumeClick()) if (can) {
            float forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            float side = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            send(RpgActionPayload.DODGE, 0, forward, side);
        }
        while (heavy.consumeClick()) if (can) send(RpgActionPayload.HEAVY, 0, 0, 0);
        while (guard.consumeClick()) if (can) send(RpgActionPayload.GUARD, 0, 0, 0);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.options.hideGui || DirectorClient.hudHidden()) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int x = (w - BAR_W) / 2, y = h - 42;
        float health = mc.player.getHealth(), max = Math.max(1.0F, mc.player.getMaxHealth());
        bar(g, x, y, 8, health / max, 0xFF8A4FD0);
        String hp = (int) Math.ceil(health) + " / " + (int) Math.ceil(max);
        g.drawCenteredString(mc.font, hp, w / 2, y, 0xFFFFFFFF);
        bar(g, x, y + 11, 4, state.stamina() / (float) Math.max(1, state.maxStamina()), 0xFFB9C6E0);
        for (int i = 0; i < state.combo(); i++) g.fill(x + i * 8, y - 7, x + i * 8 + 5, y - 2, 0xFFE8E4FF);
        g.drawString(mc.font, Component.translatable("rpg.mzcheckpoint.rank", RpgProfile.rankOf(state.xp())), x + BAR_W - 40, y - 10,
            0xFFC9B6F2, true);
    }

    private static void bar(GuiGraphics g, int x, int y, int height, float fraction, int color) {
        g.fill(x - 1, y - 1, x + BAR_W + 1, y + height + 1, 0xE0101030);
        g.fill(x, y, x + Math.round(BAR_W * Math.max(0.0F, Math.min(1.0F, fraction))), y + height, color);
    }
}
