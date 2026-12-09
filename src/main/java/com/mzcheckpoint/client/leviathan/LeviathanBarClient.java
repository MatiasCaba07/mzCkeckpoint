package com.mzcheckpoint.client.leviathan;

import com.mzcheckpoint.leviathan.LeviathanBarPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Boss bar of the Giant Whale (top centre): winged dark-steel frame with a whale-head emblem and fangs, white life, a slow red "ghost" trail that shows the damage just taken,
 * a short white flash + tremble on each hit, name (split around the emblem, like the Ender Dragon pack) and percentage. Frame/fill textures (textures/gui/leviathan_bar_*.png) + GUI fills for trail and flash. Shows what the server sends ({@link LeviathanBarPayload});
 * one bar for the whole fight, never per clone or part. Hidden on disconnect, on a hide packet, or when nothing arrives for 5 s.
 * UNVERIFIED APIs: GuiGraphics#blit(RenderPipeline,Identifier,x,y,u,v,w,h,texW,texH), GuiGraphics#fill(x1,y1,x2,y2,argb), drawString(Font,String,x,y,color,boolean).
 */
public final class LeviathanBarClient implements ClientModInitializer {
    private static final int FW = 320, FH = 44, W = 240, H = 10, TX = 40, TY = 24;     // frame texture size; fill area 240x10 at (40,24)
    private static final Identifier FRAME = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/leviathan_bar_frame.png");
    private static final Identifier FILL = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/leviathan_bar_fill.png");
    private static boolean shown;
    private static float target = 1F, life = 1F, ghost = 1F;
    private static int sinceUpdate, flash, age;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(LeviathanBarPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            if (!p.show()) { shown = false; return; }
            if (!shown) { life = ghost = p.progress(); age = 0; }
            else if (p.progress() < target - 0.0005F) flash = 8;          // hit received
            shown = true; target = p.progress(); sinceUpdate = 0;
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> shown = false);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!shown) return;
            if (mc.level == null || ++sinceUpdate > 100) { shown = false; return; }
            age++; if (flash > 0) flash--;
            life += (target - life) * 0.20F;                              // fast, smooth
            if (Math.abs(target - life) < 0.0005F) life = target;
            ghost = ghost > life ? Math.max(life, ghost - 0.0035F) : life;   // trail drains slowly after a short delay
            if (flash > 4) ghost = Math.max(ghost, life);
        });
    }

    public static void render(Minecraft mc, net.minecraft.client.gui.render.state.GuiRenderState state) {
        if (!shown || mc.options.hideGui) return;
        try {
            GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
            int sw = mc.getWindow().getGuiScaledWidth();
            float fade = Math.min(1F, age / 15F);                          // fades in when the encounter starts
            int fx = (sw - FW) / 2 + (flash > 0 ? (flash % 2 == 0 ? 1 : -1) : 0), fy = 2;
            int x = fx + TX, y = fy + TY;
            g.blit(RenderPipelines.GUI_TEXTURED, FRAME, fx, fy, 0F, 0F, FW, FH, FW, FH);
            int lw = Math.round(W * life), gw = Math.round(W * ghost);
            if (gw > lw) g.fill(x + lw, y, x + gw, y + H, 0xFFB0303C);       // damage trail
            if (lw > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, FILL, x, y, 0F, 0F, lw, H, W, H);
                if (flash > 0) g.fill(x, y, x + lw, y + H, ((int) (140 * flash / 8F) << 24) | 0xFFFFFF);          // impact flash
            }
            if (fade < 1F) g.fill(fx, fy, fx + FW, fy + FH, ((int) (255 * (1F - fade)) << 24));                  // fade-in veil (hides the bar until it is ready)
            int col = 0xFFEDEDF5;
            String l = "BALLENA", r = "BLANCA", pct = Math.round(life * 100) + "%";
            g.drawString(mc.font, l, fx + 130 - mc.font.width(l), fy + 11, col, true);
            g.drawString(mc.font, r, fx + 190, fy + 11, col, true);
            g.drawString(mc.font, pct, fx + (FW - mc.font.width(pct)) / 2, y + 1, 0xFF1A1A22, false);
        } catch (Throwable ignored) { }
    }
}
