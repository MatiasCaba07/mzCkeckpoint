package com.mzcheckpoint.client.rpg;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Avisos: lo que Minecraft pondría sobre la barra rápida pasa a tarjetas a la derecha; las órdenes de combate (las que
 * empiezan con «¡») van al centro, abajo. El chat no se toca. SIN COMPILAR NI PROBAR.
 */
public final class ZeroNotices {
    private static final int LIFE = 80, MAX = 3, CARD = 168;

    private static final class Notice {
        Component text;
        String shape;
        int left = LIFE, age;
    }

    private static final List<Notice> cards = new ArrayList<>();
    private static Notice urgent;

    private ZeroNotices() {}

    static void register() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay || !enabled()) return true;
            push(message);
            return false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.isPaused()) return;
            cards.removeIf(n -> { n.age++; return --n.left <= 0; });
            if (urgent != null) { urgent.age++; if (--urgent.left <= 0) urgent = null; }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { cards.clear(); urgent = null; });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
            Identifier.fromNamespaceAndPath("mzcheckpoint", "notices"), ZeroNotices::render);
    }

    private static boolean enabled() { return RpgClient.state != null && RpgClient.state.enabled(); }

    /** Aviso generado en el cliente. Fuera del modo RPG usa el de Minecraft. */
    public static void show(Component message) {
        Minecraft mc = Minecraft.getInstance();
        if (enabled()) push(message);
        else if (mc.gui != null) mc.gui.setOverlayMessage(message, false);
    }

    private static void push(Component message) {
        String plain = message.getString().replaceAll("§.", "");
        if (plain.isBlank()) return;
        // los contadores («explosión en 9 s») cambian solo en los números: se actualiza la misma tarjeta
        String shape = plain.replaceAll("[0-9]+", "#");
        Notice n = null;
        if (plain.startsWith("¡")) {
            if (urgent != null && urgent.shape.equals(shape)) n = urgent;
            else urgent = n = new Notice();
        } else {
            for (Notice c : cards) if (c.shape.equals(shape)) n = c;
            if (n == null) {
                cards.add(n = new Notice());
                if (cards.size() > MAX) cards.remove(0);
            }
        }
        n.text = message;
        n.shape = shape;
        n.left = LIFE;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int y = h / 4;
        for (Notice n : cards) {
            var lines = mc.font.split(n.text, CARD - 26);
            int height = lines.size() * 10 + 12;
            // entra deslizándose desde el borde
            int x = w - CARD - 4 + Math.max(0, 6 - n.age) * 20;
            ZeroUi.panel(g, x, y, CARD, height);
            ZeroUi.icon(g, "star", x + 6, y + height / 2 - 3, ZeroUi.GOLD);
            g.fill(x + 6, y + height - 4, x + 6 + (CARD - 12) * Math.max(0, n.left) / LIFE, y + height - 3, 0xA0E8C97A);
            for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, lines.get(i), x + 18, y + 6 + i * 10, ZeroUi.TEXT, true);
            y += height + 3;
        }
        if (urgent != null) {
            int tw = Math.min(w - 20, mc.font.width(urgent.text) + 24), x = (w - tw) / 2;
            ZeroUi.panel(g, x, h - 70, tw, 20);
            ZeroUi.icon(g, "flame", x + 6, h - 64, ZeroUi.RED);
            g.drawCenteredString(mc.font, urgent.text, w / 2, h - 64, ZeroUi.GOLD);
        }
    }
}
