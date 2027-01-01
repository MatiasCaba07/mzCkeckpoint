package com.mzcheckpoint.client.rpg;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

/**
 * Cambia las pantallas de Minecraft por las de ZeroCheckpoint: pausa y muerte se sustituyen; la carga se pinta encima,
 * para no tocar cuándo se cierra. SIN COMPILAR NI PROBAR.
 */
final class ZeroScreens {
    /** «Menú clásico» desde la pausa: deja la de Minecraft hasta salir del mundo. */
    static boolean classicPause;
    private static Boolean recap;

    private ZeroScreens() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof LevelLoadingScreen)
                ScreenEvents.afterRender(screen).register((s, g, mouseX, mouseY, delta) -> loading(g, client.font, s.width, s.height));
        });
    }

    static void tick(Minecraft mc) {
        if (mc.level == null) {
            classicPause = false;
            return;
        }
        // durante Return by Death manda la cinemática: ella lee la pausa para saltarse y reaparece sola
        if (mc.screen == null || RpgClient.state == null || !RpgClient.state.enabled() || ReviveCinematic.isActive()) return;
        if (mc.screen.getClass() == PauseScreen.class && !classicPause) mc.setScreen(new ZeroPauseScreen());
        else if (mc.screen.getClass() == DeathScreen.class && !mc.level.getLevelData().isHardcore() && !recapInstalled())
            mc.setScreen(new ZeroDeathScreen());
    }

    /** Respawn Recap engancha la pantalla de muerte de Minecraft: si está, no se cambia. */
    private static boolean recapInstalled() {
        if (recap == null) {
            try {
                Class.forName("net.dialingspoon.respawnrecap.client.RecapController", false, ZeroScreens.class.getClassLoader());
                recap = true;
            } catch (ClassNotFoundException e) {
                recap = false;
            }
        }
        return recap;
    }

    private static void loading(GuiGraphics g, Font font, int width, int height) {
        g.fillGradient(0, 0, width, height, 0xFF1A0F33, 0xFF05081A);
        int cx = width / 2, cy = height / 2 - 18;
        long now = System.currentTimeMillis();
        // anillo de runas que gira
        for (int i = 0; i < 12; i++) {
            double a = now / 900.0 + i * Math.PI / 6;
            int x = cx + (int) Math.round(Math.cos(a) * 18), y = cy + (int) Math.round(Math.sin(a) * 18);
            g.fill(x - 1, y - 1, x + 1, y + 1, i % 3 == 0 ? ZeroUi.SILVER : ZeroUi.VIOLET);
        }
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, ZeroUi.TITLE);
        g.drawCenteredString(font, Component.translatable("ui.mzcheckpoint.loading"), cx, cy + 30, ZeroUi.TEXT);
        // sin porcentaje: la barra solo indica que sigue trabajando
        int bw = Math.min(240, width - 60), bx = cx - bw / 2, by = height - 30, seg = bw / 4;
        int at = (int) (now % 1600L / 1600.0 * (bw + seg)) - seg;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 4, 0xE0101030);
        g.fill(bx + Math.max(0, at), by, bx + Math.min(bw, at + seg), by + 3, ZeroUi.VIOLET);
    }
}
