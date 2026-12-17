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
 * Subtitles of the Garden dialogues: bottom centre, Minecraft's own font, white text over a semi-transparent black box per line (like film
 * subtitles). The server sends one line at a time ({@link SubtitlePayload}); a new line replaces the old one. The speaker's name comes first
 * (Echidna in light purple, the player in aqua). Hidden while a cinematic hides the HUD.
 * UNVERIFIED APIs (1.21.11): HudElementRegistry.attachElementAfter, Font#split(FormattedText, int), GuiGraphics#drawString(Font, FormattedCharSequence, int, int, int, boolean).
 */
public final class SubtitleClient implements ClientModInitializer {
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "subtitles");
    private static final int FADE = 8, MAX_W = 340, PAD_X = 4, PAD_Y = 2, LINE_H = 12, BOTTOM = 84;

    private static Component line;
    private static int left, total;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SubtitlePayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            Component who = Component.literal(p.speaker() + ": ").withStyle(p.who() == 0 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA);
            line = who.copy().append(Component.literal(p.text()).withStyle(ChatFormatting.WHITE));
            total = left = Math.max(20, Math.min(400, p.ticks()));
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (left > 0 && !mc.isPaused()) left--; });
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { line = null; left = 0; });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, SubtitleClient::render);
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
            List<FormattedCharSequence> rows = font.split(line, Math.min(MAX_W, w - 40));
            int y = h - BOTTOM - rows.size() * LINE_H;
            for (FormattedCharSequence r : rows) {
                int tw = font.width(r), x = (w - tw) / 2;
                g.fill(x - PAD_X, y - PAD_Y, x + tw + PAD_X, y + LINE_H - PAD_Y, (Math.round(alpha * 0.62f) << 24));
                g.drawString(font, r, x, y, (alpha << 24) | 0xFFFFFF, true);
                y += LINE_H;
            }
        } catch (Throwable t) { line = null; System.err.println("[ZeroCheckpoint] subtitulos: " + t); }
    }
}
