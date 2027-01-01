package com.mzcheckpoint.client.rpg;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

/**
 * Lenguaje visual de ZeroCheckpoint: violeta, azul oscuro y plata. Los botones siguen siendo los del juego (clic, foco,
 * narrador y ayudas) y se pintan encima con {@link #skin}. SIN COMPILAR NI PROBAR.
 */
public final class ZeroUi {
    public static final int TITLE = 0xFFE3D8FF, TEXT = 0xFFF2F0FA, MUTED = 0xFFA79FC4, SILVER = 0xFFB9C6E0,
        VIOLET = 0xFF8A4FD0, GOLD = 0xFFE8C97A;
    private static final long FADE_MS = 180L;

    private ZeroUi() {}

    public static void backdrop(GuiGraphics g, int width, int height) {
        g.fillGradient(0, 0, width, height, 0xE61A0F33, 0xF205081A);
    }

    /** Panel con marco plateado y remates en las esquinas. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x, y, x + w, y + h, 0xE6211742, 0xE60D0B22);
        frame(g, x, y, w, h, 0xFF4B3A7A);
        int c = 6;
        for (int dx : new int[] {0, w - c})
            for (int dy : new int[] {0, h - 1}) g.fill(x + dx, y + dy, x + dx + c, y + dy + 1, SILVER);
        for (int dx : new int[] {0, w - 1})
            for (int dy : new int[] {0, h - c}) g.fill(x + dx, y + dy, x + dx + 1, y + dy + c, SILVER);
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xE0101030);
        g.fill(x, y, x + Math.round(w * Math.max(0.0F, Math.min(1.0F, fraction))), y + h, color);
    }

    /** Pinta todos los botones de la pantalla. Llamar después de {@code super.render} y antes de dibujar iconos. */
    public static void skin(GuiGraphics g, Font font, Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof Button b) || !b.visible) continue;
            int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
            boolean hot = b.active && b.isHoveredOrFocused();
            g.fill(x, y, x + w, y + h, 0xFF120E2A);
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1,
                hot ? 0xFF6E3FB0 : b.active ? 0xFF2E2156 : 0xFF1B1734,
                hot ? 0xFF3D2270 : b.active ? 0xFF1C1438 : 0xFF141126);
            frame(g, x, y, w, h, hot ? SILVER : 0xFF4B3A7A);
            String text = b.getMessage().getString();
            if (!text.isEmpty())
                g.drawCenteredString(font, font.plainSubstrByWidth(text, w - 8), x + w / 2, y + (h - 8) / 2,
                    b.active ? TEXT : MUTED);
        }
    }

    /** Aparición breve desde el fondo. {@code openedAt}: {@link System#currentTimeMillis()} al abrir. */
    public static void fadeIn(GuiGraphics g, int width, int height, long openedAt) {
        long age = System.currentTimeMillis() - openedAt;
        if (age >= FADE_MS) return;
        int alpha = (int) (255 * (FADE_MS - Math.max(0L, age)) / FADE_MS);
        g.fill(0, 0, width, height, (alpha << 24) | 0x0A0718);
    }
}
