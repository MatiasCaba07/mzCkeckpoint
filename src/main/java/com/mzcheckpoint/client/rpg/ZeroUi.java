package com.mzcheckpoint.client.rpg;

import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

/**
 * Lenguaje visual de ZeroCheckpoint: violeta noche con paneles tipo vidrio, remates dorados, esquinas de plata,
 * barras con brillo y marcas, e iconos de pixeles. Propuesta aprobada por el dueño (maqueta de HUD e interfaces).
 * Los botones siguen siendo los del juego (clic, foco, narrador y ayudas) y se pintan encima con {@link #skin}.
 * Solo usa fill, fillGradient y drawString (el desenfoque real del vidrio no existe en GuiGraphics: se imita con
 * degradados translucidos). SIN COMPILAR NI PROBAR.
 */
public final class ZeroUi {
    public static final int TITLE = 0xFFEFE6FF, TEXT = 0xFFF2F0FA, MUTED = 0xFFB6ACDC, SILVER = 0xFFCDBCF5,
        VIOLET = 0xFF8A4FD0, GOLD = 0xFFE8C97A, GREEN = 0xFF7BE0B0, RED = 0xFFFF8AA6, BLUE = 0xFF8FB0FF;
    private static final int BORDER = 0xFF5B49A0;
    private static final long FADE_MS = 180L;

    /** Iconos de 7 pixeles de alto. '#' pinta. */
    private static final Map<String, String[]> ICONS = Map.ofEntries(
        Map.entry("heart", new String[] {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."}),
        Map.entry("bolt", new String[] {"..###", ".###.", "#####", "..##.", ".##..", "##..."}),
        Map.entry("star", new String[] {"...#...", "..###..", "#######", ".#####.", "..###..", ".##.##.", "##...##"}),
        Map.entry("shield", new String[] {"#######", "#######", "#######", ".#####.", "..###..", "...#..."}),
        Map.entry("flag", new String[] {"#####..", "######.", "#####..", "#......", "#......", "#......", "#......"}),
        Map.entry("skull", new String[] {".#####.", "#######", "##.#.##", "#######", ".#####.", ".#.#.#."}),
        Map.entry("coin", new String[] {".#####.", "#######", "###.###", "#######", ".#####."}),
        Map.entry("scroll", new String[] {".######", ".#....#", ".#.##.#", ".#....#", ".#.##.#", ".######"}),
        Map.entry("check", new String[] {"......#", ".....##", "#...##.", "##.##..", ".###...", "..#...."}),
        Map.entry("play", new String[] {"#....", "##...", "###..", "####.", "###..", "##...", "#...."}),
        Map.entry("drop", new String[] {"...#...", "..###..", ".#####.", "#######", "#######", ".#####."}),
        Map.entry("flame", new String[] {"...#...", "..##.#.", ".#####.", "#######", "#######", ".#####."}),
        Map.entry("gear", new String[] {"..#.#..", ".#####.", "###.###", ".#####.", "..#.#.."}),
        Map.entry("diamond", new String[] {"..#..", ".###.", "#####", ".###.", "..#.."}));

    private ZeroUi() {}

    // ---------------------------------------------------------------- colores

    public static int lighten(int argb, float amount) {
        int a = argb >>> 24, r = (argb >> 16) & 255, gg = (argb >> 8) & 255, b = argb & 255;
        r += (int) ((255 - r) * amount); gg += (int) ((255 - gg) * amount); b += (int) ((255 - b) * amount);
        return (a << 24) | (r << 16) | (gg << 8) | b;
    }

    public static int darken(int argb, float amount) {
        int a = argb >>> 24, r = (argb >> 16) & 255, gg = (argb >> 8) & 255, b = argb & 255;
        r = (int) (r * (1 - amount)); gg = (int) (gg * (1 - amount)); b = (int) (b * (1 - amount));
        return (a << 24) | (r << 16) | (gg << 8) | b;
    }

    public static int alpha(int argb, int alpha) { return (alpha << 24) | (argb & 0xFFFFFF); }

    // ---------------------------------------------------------------- fondo y paneles

    /** Fondo de pantalla completa: noche violeta con estrellas y un resplandor bajo el horizonte. */
    public static void backdrop(GuiGraphics g, int width, int height) {
        g.fillGradient(0, 0, width, height, 0xF0120A36, 0xF2060419);
        g.fillGradient(0, height * 2 / 3, width, height, 0x00C77FB4, 0x40C77FB4);
        int stars = Math.max(20, Math.min(90, width * height / 9000));
        for (int i = 0; i < stars; i++) {
            int x = (int) ((i * 7919L) % Math.max(1, width)), y = (int) ((i * 104729L) % Math.max(1, height * 3 / 5));
            int a = 70 + (i * 37) % 150;
            g.fill(x, y, x + 1 + (i % 9 == 0 ? 1 : 0), y + 1 + (i % 9 == 0 ? 1 : 0), (a << 24) | 0xFFFFFF);
        }
    }

    /** Panel tipo vidrio: degradado translucido, borde con esquinas cortadas, brillo dorado arriba y rombo central. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xEC2A1C5C, 0xF20C0924);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + 1 + Math.min(h / 3, 18), 0x30FFFFFF, 0x00FFFFFF);
        // borde con las cuatro esquinas cortadas
        g.fill(x + 2, y, x + w - 2, y + 1, BORDER);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, BORDER);
        g.fill(x, y + 2, x + 1, y + h - 2, BORDER);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, BORDER);
        g.fill(x + 1, y + 1, x + 2, y + 2, BORDER);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, BORDER);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, BORDER);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, BORDER);
        // brillo dorado, mas fuerte al centro
        int c = x + w / 2, half = Math.max(6, w / 3);
        g.fill(c - half, y, c + half, y + 1, 0x70E8C97A);
        g.fill(c - half / 2, y, c + half / 2, y + 1, 0xC0E8C97A);
        g.fill(c - 2, y, c + 2, y + 1, GOLD);
        // rombo
        g.fill(c, y + 1, c + 1, y + 2, GOLD);
        g.fill(c - 1, y + 2, c + 2, y + 3, GOLD);
        g.fill(c, y + 3, c + 1, y + 4, GOLD);
        // remates plateados en las esquinas
        int k = 5;
        for (int dx : new int[] {0, w - k})
            for (int dy : new int[] {0, h - 1}) g.fill(x + dx, y + dy, x + dx + k, y + dy + 1, SILVER);
        for (int dx : new int[] {0, w - 1})
            for (int dy : new int[] {0, h - k}) g.fill(x + dx, y + dy, x + dx + 1, y + dy + k, SILVER);
    }

    /** Cabecera de sección: rombo dorado, titulo y una linea que se desvanece. Devuelve la y siguiente. */
    public static int heading(GuiGraphics g, Font font, String text, int x, int y, int w) {
        icon(g, "diamond", x, y + 1, GOLD);
        g.drawString(font, text, x + 9, y, GOLD, true);
        int lineX = x + 9 + font.width(text) + 6;
        g.fillGradient(lineX, y + 4, Math.max(lineX, x + w), y + 5, 0xA0E8C97A, 0x00E8C97A);
        return y + 14;
    }

    /** Chip redondeado con texto (rango, nivel). Devuelve el ancho. */
    public static int chip(GuiGraphics g, Font font, String text, int x, int y, int bg, int fg) {
        int w = font.width(text) + 10;
        g.fill(x + 1, y, x + w - 1, y + 11, bg);
        g.fill(x, y + 1, x + w, y + 10, bg);
        g.drawString(font, text, x + 5, y + 2, fg, false);
        return w;
    }

    /** Icono de pixeles; devuelve el ancho pintado. */
    public static int icon(GuiGraphics g, String name, int x, int y, int color) {
        String[] rows = ICONS.get(name);
        if (rows == null) return 0;
        int w = 0;
        for (int r = 0; r < rows.length; r++) {
            w = Math.max(w, rows[r].length());
            for (int c = 0; c < rows[r].length(); c++)
                if (rows[r].charAt(c) == '#') g.fill(x + c, y + r, x + c + 1, y + r + 1, color);
        }
        return w;
    }

    /** Barra con extremos redondeados, degradado, brillo arriba y marcas cada 12 pixeles. */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int color) {
        g.fill(x - 1, y, x + w + 1, y + h, 0xF00A0620);
        g.fill(x, y - 1, x + w, y + h + 1, 0xF00A0620);
        g.fill(x, y, x + w, y + h, 0xFF120C30);
        int fw = Math.round(w * Math.max(0.0F, Math.min(1.0F, fraction)));
        if (fw > 0) {
            g.fillGradient(x, y, x + fw, y + h, lighten(color, 0.35F), darken(color, 0.15F));
            if (h >= 5) g.fill(x, y, x + fw, y + 1, 0x50FFFFFF);
            for (int t = 12; t < fw; t += 12) g.fill(x + t, y, x + t + 1, y + h, 0x55000000);
        }
    }

    // ---------------------------------------------------------------- botones

    /** Pinta todos los botones de la pantalla. Llamar después de {@code super.render} y antes de dibujar iconos. */
    public static void skin(GuiGraphics g, Font font, Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof Button b) || !b.visible) continue;
            int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
            boolean hot = b.active && b.isHoveredOrFocused();
            int border = hot ? SILVER : b.active ? 0xFF5B49A0 : 0xFF2E2656;
            g.fill(x + 1, y, x + w - 1, y + h, border);
            g.fill(x, y + 1, x + w, y + h - 1, border);
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1,
                hot ? 0xFF9A6CFF : b.active ? 0xFF3A2A78 : 0xFF1B1734,
                hot ? 0xFF5A32C8 : b.active ? 0xFF1E1542 : 0xFF141126);
            if (b.active) g.fill(x + 2, y + 1, x + w - 2, y + 2, hot ? 0x60FFFFFF : 0x30FFFFFF);
            if (hot) g.fill(x + 6, y + h - 2, x + w - 6, y + h - 1, GOLD);
            String text = b.getMessage().getString();
            if (!text.isEmpty())
                g.drawCenteredString(font, font.plainSubstrByWidth(text, w - 8), x + w / 2, y + (h - 8) / 2,
                    b.active ? (hot ? 0xFFFFFFFF : TEXT) : MUTED);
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
