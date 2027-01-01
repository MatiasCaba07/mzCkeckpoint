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

    static RpgStatePayload state;
    private static KeyMapping dodge, heavy, guard, character;

    @Override
    public void onInitializeClient() {
        dodge = key("dodge", GLFW.GLFW_KEY_R);
        heavy = key("heavy", GLFW.GLFW_KEY_Z);
        guard = key("guard", GLFW.GLFW_KEY_V);
        character = key("character", GLFW.GLFW_KEY_K);
        ZeroScreens.register();
        ZeroNotices.register();
        ZeroCamera.register();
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

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return state != null && state.enabled() && mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator();
    }

    static void send(int action, int index, float forward, float side) {
        if (ClientPlayNetworking.canSend(RpgActionPayload.TYPE))
            ClientPlayNetworking.send(new RpgActionPayload(action, index, forward, side));
    }

    private static void tick(Minecraft mc) {
        ZeroTitleScreen.replaceVanilla(mc);
        ZeroScreens.tick(mc);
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
        // arriba a la izquierda: rango, vida, resistencia y combo
        ZeroUi.panel(g, 4, 4, 150, 40);
        float health = mc.player.getHealth(), max = Math.max(1.0F, mc.player.getMaxHealth());
        g.drawString(mc.font, Component.translatable("rpg.mzcheckpoint.rank", RpgProfile.rankOf(state.xp())), 10, 9, ZeroUi.TITLE, true);
        String hp = (int) Math.ceil(health) + " / " + (int) Math.ceil(max);
        g.drawString(mc.font, hp, 148 - mc.font.width(hp), 9, ZeroUi.TEXT, true);
        ZeroUi.bar(g, 10, 21, 138, 7, health / max, 0xFFB0305C);
        ZeroUi.bar(g, 10, 32, 138, 4, state.stamina() / (float) Math.max(1, state.maxStamina()), ZeroUi.VIOLET);
        for (int i = 0; i < state.combo(); i++) g.fill(158 + i * 7, 8, 158 + i * 7 + 4, 14, ZeroUi.SILVER);
    }
}
