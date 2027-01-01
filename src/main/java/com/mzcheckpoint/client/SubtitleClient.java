package com.mzcheckpoint.client;

import java.util.List;

import com.mzcheckpoint.echidna.SubtitlePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Caja de diálogo de ZeroCheckpoint (conversaciones y escenas): abajo al centro, con la placa de quien habla
 * (Echidna en violeta claro, el jugador en aguamarina). The server sends one line at a time ({@link SubtitlePayload});
 * a new line replaces the old one. Hidden with {@code hideGui}. SIN COMPILAR NI PROBAR.
 */
public final class SubtitleClient implements ClientModInitializer {
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "subtitles");
    private static final int FADE = 8, MAX_W = 340, PAD = 8, LINE_H = 10, BOTTOM = 70;
    /** Text scale: the plain font is small. Lines wrap at MAX_W / SUB_S so the block keeps its width on screen. */
    private static final float SUB_S = 1.2f;

    private static Component line, speaker;
    private static int left, total;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SubtitlePayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            speaker = Component.literal(p.speaker()).withStyle(p.who() == 0 ? ChatFormatting.LIGHT_PURPLE : p.who() == 1 ? ChatFormatting.AQUA : ChatFormatting.GOLD);
            line = Component.literal(p.text()).withStyle(ChatFormatting.WHITE);
            total = left = Math.max(20, Math.min(400, p.ticks()));
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (left > 0 && !mc.isPaused()) left--; });
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { line = null; left = 0; });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, SubtitleClient::render);
    }

    private static void text(GuiGraphics g, Font font, FormattedCharSequence row, int x, int y, int alpha) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(SUB_S, SUB_S);
        g.drawString(font, row, 0, 0, (alpha << 24) | 0xFFFFFF, true);
        g.pose().popMatrix();
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (line == null || left <= 0) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui) return;
            Font font = mc.font;
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            float a = Math.min(1f, Math.min(left, total - left + 4) / (float) FADE);          // quick fade in, fade out over the last 8 ticks
            int alpha = Math.max(4, Math.round(255 * a));
            // caja de diálogo: nombre en una placa y el texto dentro del panel
            int boxW = Math.min(MAX_W, w - 40), x = (w - boxW) / 2;
            List<FormattedCharSequence> rows = font.split(line, Math.round((boxW - 2 * PAD) / SUB_S));
            int lh = Math.round(LINE_H * SUB_S), boxH = rows.size() * lh + 2 * PAD;
            int y = h - BOTTOM - boxH;
            g.fillGradient(x, y, x + boxW, y + boxH, (Math.round(alpha * 0.86F) << 24) | 0x211742, (Math.round(alpha * 0.9F) << 24) | 0x0D0B22);
            int silver = (alpha << 24) | 0xB9C6E0;
            g.fill(x, y, x + boxW, y + 1, silver);
            g.fill(x, y + boxH - 1, x + boxW, y + boxH, (alpha << 24) | 0x4B3A7A);
            g.fill(x, y, x + 1, y + boxH, (alpha << 24) | 0x4B3A7A);
            g.fill(x + boxW - 1, y, x + boxW, y + boxH, (alpha << 24) | 0x4B3A7A);
            int nameW = Math.round(font.width(speaker) * SUB_S) + 16;
            g.fill(x + 8, y - 12, x + 8 + nameW, y + 1, (Math.round(alpha * 0.92F) << 24) | 0x2E2156);
            g.fill(x + 8, y - 12, x + 8 + nameW, y - 11, silver);
            text(g, font, speaker.getVisualOrderText(), x + 16, y - 10, alpha);
            int ty = y + PAD;
            for (FormattedCharSequence r : rows) {
                text(g, font, r, x + PAD, ty, alpha);
                ty += lh;
            }
        } catch (Throwable t) { line = null; System.err.println("[ZeroCheckpoint] subtitulos: " + t); }
    }
}
