package com.mzcheckpoint.client.petelgeuse;

import com.mzcheckpoint.petelgeuse.PetelBarPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Barra de jefe de Petelgeuse, con la misma tecnica que la de la Ballena Blanca (texturas 4x, rastro de dano, destello) e identidad
 * propia (tools/art/gen_petel_bar.py): dos Manos Invisibles sostienen el carril. Se despliega al empezar, cambia con cada fase,
 * tiembla en la ultima y se parte en la derrota. Es un elemento de HUD: con F1 no se dibuja. Las barras vanilla bajan mientras esta.
 */
final class PetelBarClient {
    private static final int FW = 320, FH = 44, W = 240, H = 10, TX = 40, TY = 24, T = 4;
    private static final int APPEAR = 30, TRANSITION = 60, DEFEAT = 90, LEAVE = 16;
    private static final float[] MARKS = {0.60f, 0.25f};
    private static final String NAME = "PETELGEUSE ROMANÉE-CONTI";
    private static final String[] PHASES = {"I · El Arzobispo de la Pereza", "II · La Posesión", "III · La Araña de la Locura"};
    private static final Identifier FRAME = tex("frame"), FILL = tex("fill"), FILL_MAD = tex("fill_mad");
    private static final Identifier[] ICONS = {tex("icon_1"), tex("icon_2"), tex("icon_3")};

    private static boolean shown, exposed, defeated;
    private static float target = 1f, life = 1f, ghost = 1f;
    private static int phase = 1, age, flash, transition, defeat, leaving, silence, ghostWait;

    private static Identifier tex(String n) { return Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/petel_bar_" + n + ".png"); }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(PetelBarPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> receive(p)));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> shown = false);
        ClientTickEvents.END_CLIENT_TICK.register(PetelBarClient::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Identifier.fromNamespaceAndPath("mzcheckpoint", "petel_bar"), PetelBarClient::render);
        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, original -> (HudElement) (g, delta) -> {
            if (!shown) { original.render(g, delta); return; }
            g.pose().pushMatrix();
            g.pose().translate(0f, FH + 10f);                            // otras barras de jefe quedan debajo, sin taparse
            original.render(g, delta);
            g.pose().popMatrix();
        });
    }

    private static void receive(PetelBarPayload p) {
        if (!p.show()) {
            if (shown && leaving == 0 && defeat == 0) leaving = 1;
            return;
        }
        boolean gone = (p.flags() & PetelBarPayload.DEFEATED) != 0;
        if (!shown || defeated && !gone) {                                    // combate nuevo sobre la animacion de derrota
            if (gone) return;                                            // ya terminada: no reaparece
            shown = true;
            life = ghost = target = p.progress();
            phase = p.phase();
            age = flash = transition = defeat = 0;
            defeated = false;
        }
        if (p.progress() < target - 0.0005f) { flash = 9; ghostWait = 14; }
        if (p.phase() != phase) { transition = p.phase() > phase ? TRANSITION : 0; phase = p.phase(); }
        target = p.progress();
        exposed = (p.flags() & PetelBarPayload.EXPOSED) != 0;
        if (gone && !defeated) { defeated = true; defeat = 1; target = 0f; flash = 12; }
        leaving = 0;
        silence = 0;
    }

    private static void tick(Minecraft mc) {
        if (!shown || mc.isPaused()) return;
        if (mc.level == null || ++silence > 100 && defeat == 0) { shown = false; return; }
        age++;
        if (flash > 0) flash--;
        if (transition > 0) transition--;
        if (ghostWait > 0) ghostWait--;
        life += (target - life) * 0.22f;
        if (Math.abs(target - life) < 0.0005f) life = target;
        if (ghost < life) ghost = life;
        else if (ghostWait == 0) ghost = Math.max(life, ghost - 0.006f);
        if (defeat > 0 && ++defeat > DEFEAT) shown = false;
        if (leaving > 0 && ++leaving > LEAVE) shown = false;
    }

    private static int argb(float a, int rgb) { return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | rgb; }

    private static void part(GuiGraphics g, Identifier tex, int x, int y, int u, int w, int h, int texW, float alpha) {
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u * T, 0f, w, h, w * T, h * T, texW * T, h * T, argb(alpha, 0xFFFFFF));
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!shown || mc.options.hideGui) return;
        try {
            int sw = mc.getWindow().getGuiScaledWidth();
            boolean mad = phase == 3;
            float open = Math.min(1f, age / (float) APPEAR);
            open = 1f - (1f - open) * (1f - open);
            float alpha = leaving > 0 ? 1f - leaving / (float) LEAVE : 1f;
            int shake = flash > 0 ? (flash % 2 == 0 ? 2 : -2) : mad && age % 3 == 0 ? (age % 6 == 0 ? 1 : -1) : 0;
            int fx = (sw - FW) / 2 + shake, fy = 2, x = fx + TX, y = fy + TY;

            if (defeat > 0) { renderDefeat(g, mc, fx, fy); return; }

            int half = Math.max(1, Math.round(FW / 2f * open));              // se abre desde el centro
            g.enableScissor(fx + FW / 2 - half, 0, fx + FW / 2 + half, fy + FH + 30);
            g.fill(x - 1, y - 1, x + W + 1, y + H + 1, argb(0.92f * alpha, mad ? 0x23040F : 0x0C0414));
            int lw = Math.round(W * life), gw = Math.round(W * ghost);
            if (gw > lw) g.fill(x + lw, y, x + gw, y + H, argb(alpha, 0xD9C7FF));               // rastro de lo que acaba de perder
            if (lw > 0) {
                part(g, mad ? FILL_MAD : FILL, x, y, 0, lw, H, W, alpha);
                int sweep = (age * 3) % (W + 40) - 20;                                              // reflejo que recorre la vida
                int s0 = Math.max(0, sweep), s1 = Math.min(lw, sweep + 8);
                if (s1 > s0) g.fill(x + s0, y + 1, x + s1, y + H - 1, argb(0.16f * alpha, 0xFFFFFF));
                if (exposed) g.fill(x, y, x + lw, y + H, argb((0.22f + 0.18f * (float) Math.sin(age * 0.5)) * alpha, 0xFFE9A8));
                if (flash > 0) g.fill(x, y, x + lw, y + H, argb(0.6f * flash / 9f * alpha, 0xFFFFFF));
                if (mad) g.fill(x, y, x + lw, y + H, argb((0.14f + 0.12f * (float) Math.sin(age * 0.3)) * alpha, 0xFF2060));
            }
            for (float m : MARKS) {                                                                 // limites de fase
                int mx = x + Math.round(W * m);
                boolean passed = life <= m + 0.001f;
                g.fill(mx - 1, y - 3, mx + 1, y + H + 3, argb(alpha, passed ? 0x4A2A66 : 0xEBDDFF));
            }
            part(g, FRAME, fx, fy, 0, FW, FH, FW, alpha);

            String name = NAME;
            int nx = fx + (FW - mc.font.width(name)) / 2;
            if (mad) {                                                                              // el nombre se desarma
                for (int i = 0; i < name.length(); i++) {
                    String c = String.valueOf(name.charAt(i));
                    int jitter = ((age / 2 + i * 7) % 11 == 0) ? 1 : ((age / 2 + i * 5) % 13 == 0) ? -1 : 0;
                    g.drawString(mc.font, c, nx, fy + 10 + jitter, argb(alpha, 0xFF8FB0), true);
                    nx += mc.font.width(c);
                }
            } else g.drawString(mc.font, name, nx, fy + 10, argb(alpha, 0xEDE2FF), true);

            String sub = PHASES[phase - 1];
            int sx = fx + (FW - mc.font.width(sub)) / 2, sy = fy + 40;
            g.fill(sx - 6, sy - 2, sx + mc.font.width(sub) + 6, sy + 10, argb(0.7f * alpha, 0x0C0414));
            g.drawString(mc.font, sub, sx, sy, argb(alpha, mad ? 0xFF8FB0 : 0xC9B2F5), true);
            g.blit(RenderPipelines.GUI_TEXTURED, ICONS[phase - 1], sx - 29, fy + 35, 0f, 0f, 20, 16, 40 * T, 32 * T, 40 * T, 32 * T, argb(alpha, 0xFFFFFF));   // ojo, mano, arana
            for (int i = 0; i < 3; i++) {                                                           // tres fases: hechas, actual, pendientes
                int px = sx + mc.font.width(sub) + 11 + i * 9;
                int color = i + 1 == phase ? (age % 20 < 10 ? 0xF4E8FF : 0xB36BFF) : i + 1 < phase ? 0x4A2A66 : 0x8A6AAE;
                g.fill(px + 1, sy, px + 5, sy + 8, argb(alpha, color));
                g.fill(px, sy + 2, px + 6, sy + 6, argb(alpha, color));
            }
            g.disableScissor();

            if (transition > 0) renderTransition(g, mc, fx, fy);
        } catch (Throwable t) {
            shown = false;
            System.err.println("[ZeroCheckpoint] barra de Petelgeuse: " + t);
        }
    }

    /** Dedos que se cierran sobre la barra y, al abrirse, dejan ver la fase nueva. */
    private static void renderTransition(GuiGraphics g, Minecraft mc, int fx, int fy) {
        float u = 1f - transition / (float) TRANSITION;                     // 0 -> 1
        float close = u < 0.35f ? u / 0.35f : u < 0.65f ? 1f : 1f - (u - 0.65f) / 0.35f;
        int reach = Math.round((FW / 2f) * close);
        for (int i = 0; i < 6; i++) {
            int top = fy + 8 + i * 5, len = Math.max(0, reach - (i % 3) * 9);
            g.fill(fx, top, fx + len, top + 5, 0xF2100418);
            g.fill(fx + FW - len, top, fx + FW, top + 5, 0xF2100418);
            if (len > 4) {
                g.fill(fx + len - 2, top + 1, fx + len, top + 4, 0xFF9A48DC);
                g.fill(fx + FW - len, top + 1, fx + FW - len + 2, top + 4, 0xFF9A48DC);
            }
        }
        if (close > 0.9f) {
            String s = "FASE " + PHASES[phase - 1].toUpperCase(java.util.Locale.ROOT);
            g.drawString(mc.font, s, fx + (FW - mc.font.width(s)) / 2, fy + 19, 0xFFF4E8FF, true);
        }
    }

    /** La barra se parte en dos y las mitades caen. */
    private static void renderDefeat(GuiGraphics g, Minecraft mc, int fx, int fy) {
        float u = Math.min(1f, Math.max(0, defeat - 25) / (float) (DEFEAT - 25));
        float alpha = 1f - u * u;
        int drop = Math.round(u * u * 46), gap = Math.round(u * 26), tremble = defeat < 25 ? (defeat % 2 == 0 ? 2 : -2) : 0;
        part(g, FRAME, fx - gap + tremble, fy + drop, 0, FW / 2, FH, FW, alpha);
        part(g, FRAME, fx + FW / 2 + gap + tremble, fy + drop + drop / 3, FW / 2, FW / 2, FH, FW, alpha);
        if (defeat < 25) {
            int lw = Math.round(W * life);
            if (lw > 0) part(g, FILL_MAD, fx + TX + tremble, fy + TY, 0, lw, H, W, 1f);
            g.fill(fx + FW / 2 - 1 + tremble, fy + 18, fx + FW / 2 + 1 + tremble, fy + 18 + defeat, 0xFFF4E8FF);   // grieta
        }
        String s = defeat < 25 ? NAME : "LA PEREZA CEDE";
        if (alpha > 0.05f) g.drawString(mc.font, s, fx + (FW - mc.font.width(s)) / 2, fy + 10, argb(alpha, 0xEDE2FF), true);
    }
}
