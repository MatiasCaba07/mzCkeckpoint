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
 * Boss bar of the White Whale (top centre): sword-shaped dark-steel frame (tools/art/gen_whale_bar.py), phase icon on the left, white life (red from phase 3), a slow red "ghost" trail that shows the damage just taken,
 * a short white flash + tremble on each hit, name (split around the emblem, like the Ender Dragon pack) and percentage. Frame/fill textures (textures/gui/leviathan_bar_*.png) + GUI fills for trail and flash. Shows what the server sends ({@link LeviathanBarPayload});
 * one bar for the whole fight, never per clone or part. Hidden on disconnect, on a hide packet, or when nothing arrives for 5 s.
 * UNVERIFIED APIs: GuiGraphics#blit(RenderPipeline,Identifier,x,y,u,v,w,h,texW,texH), GuiGraphics#fill(x1,y1,x2,y2,argb), drawString(Font,String,x,y,color,boolean).
 */
public final class LeviathanBarClient implements ClientModInitializer {
    private static final int FW = 320, FH = 44, W = 240, H = 10, TX = 40, TY = 24;     // frame texture size; fill area 240x10 at (40,24)
    private static final Identifier FRAME = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/leviathan_bar_frame.png");
    private static final Identifier FILL = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/leviathan_bar_fill.png");
    private static final Identifier FILL_RED = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/leviathan_bar_fill_red.png");
    private static final Identifier[] ICONS = new Identifier[5];
    static { for (int i = 0; i < 5; i++) ICONS[i] = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/leviathan_bar_icon_" + (i + 1) + ".png"); }
    private static final int T = 4;                                                        // texture resolution factor
    private static final float[] MARKS = {0.70F, 0.40F, 0.20F, 0.10F};
    private static final String[] PHASE_TXT = {"Fase 1 · 100-70%", "Fase 2 · 70-40% | Clones", "Fase 3 · 40-20% | Ojo perdido", "Fase 4 · 20-10% | Interior", "Fase 5 · 10-0% | El Árbol"};
    /** 1..5 from the real health fraction (same thresholds as the server: EncounterDirector.PHASE_*_FLOOR, FinaleState.HP_FINAL). */
    static int phaseOf(float f) { return f > 0.70F + 1.0E-4F ? 1 : f > 0.40F + 1.0E-4F ? 2 : f > 0.20F + 1.0E-4F ? 3 : f > 0.10F + 1.0E-4F ? 4 : 5; }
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
            g.blit(RenderPipelines.GUI_TEXTURED, FRAME, fx, fy, 0F, 0F, FW, FH, FW * T, FH * T, FW * T, FH * T, 0xFFFFFFFF);       // textures are 4x: drawn reduced = sharp edges
            int phase = phaseOf(target);
            if (phase >= 3) g.fill(x, y, x + W, y + H, 0xFF2A0A10);                                        // from phase 3 the empty part is dark red
            int lw = Math.round(W * life), gw = Math.round(W * ghost);
            if (gw > lw) g.fill(x + lw, y, x + gw, y + H, 0xFFB0303C);       // damage trail
            if (lw > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, phase >= 3 ? FILL_RED : FILL, x, y, 0F, 0F, lw, H, lw * T, H * T, W * T, H * T, 0xFFFFFFFF);
                if (flash > 0) g.fill(x, y, x + lw, y + H, ((int) (140 * flash / 8F) << 24) | 0xFFFFFF);          // impact flash
            }
            if (target <= 0.20F && lw > 0) g.fill(x, y, x + lw, y + H, ((int) (70 + 60 * Math.sin(age * 0.35)) << 24) | 0xFF1010);   // low health: pulse
            for (float mk : MARKS) { int mx = x + Math.round(W * mk); g.fill(mx, y - 2, mx + 1, y + H + 2, 0xCCB9A7FF); }               // phase marks 70/40/20/10 %
            if (fade < 1F) g.fill(fx, fy, fx + FW, fy + FH, ((int) (255 * (1F - fade)) << 24));                  // fade-in veil (hides the bar until it is ready)
            g.blit(RenderPipelines.GUI_TEXTURED, ICONS[phase - 1], fx, fy + 6, 0F, 0F, 40, 32, 40 * T, 32 * T, 40 * T, 32 * T, 0xFFFFFFFF);                    // phase icon: white / wounded / dark interior / tree
            String title = "BALLENA BLANCA";
            g.drawString(mc.font, title, fx + (FW - mc.font.width(title)) / 2, fy + 8, 0xFFEDE6FF, true);
            String sub = PHASE_TXT[phase - 1]; int sx = fx + (FW - mc.font.width(sub)) / 2;
            g.fill(sx - 8, fy + 37, sx + mc.font.width(sub) + 8, fy + 49, 0xAA100C1C); g.fill(sx - 8, fy + 49, sx + mc.font.width(sub) + 8, fy + 50, 0x88B9A7FF);
            g.drawString(mc.font, sub, sx, fy + 39, phase >= 3 ? 0xFFFF8E9A : 0xFFD8CCFF, true);
        } catch (Throwable ignored) { }
    }
}
