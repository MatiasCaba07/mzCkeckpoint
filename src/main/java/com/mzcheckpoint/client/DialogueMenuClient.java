package com.mzcheckpoint.client;

import java.util.List;

import com.mzcheckpoint.dialogue.TalkPayload;
import com.mzcheckpoint.echidna.DialogueMenuPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Dialogue menu of the Garden: the options hang in the world beside Echidna (fixed when the menu opens, on the side that faces the player).
 * The player looks at one (the crosshair highlights it) and confirms with right click; that sends {@code /zerotea pick <id>}. While the menu is
 * open the right click is consumed here, so it cannot sit/stand or interact with anything else. Topics already talked about are dimmed.
 * The projection is computed by hand from the player's view (eye position, yaw, pitch, FOV option), from the eyes or from the over-the-shoulder camera (ZeroCamera).
 * UNVERIFIED (1.21.11): HudElementRegistry.attachElementAfter, Player#getViewYRot/getViewXRot/getEyePosition, KeyMapping#consumeClick,
 * ClientPacketListener#sendCommand, SimpleSoundInstance constructor, options.fov(). Not tested in game.
 */
public final class DialogueMenuClient implements ClientModInitializer {
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "dialogue_menu");
    private static final double ROW = 0.44, SIDE = 1.0, FRONT = 0.25;      // blocks: row spacing, offset to the side of her head, towards the viewer
    private static final int PAD_X = 5, PAD_Y = 3, SAFE = 8;
    /** Text scale of the labels (the font is small at the default GUI scale). */
    private static final float S = 1.45f;
    private static final float VOL_PICK = 0.3f, VOL_MOVE = 0.18f;

    private static DialogueMenuPayload menu;
    private static Vec3[] pos;                 // world position of every label (row i), then the prompt at the end
    private static int sel = -1;
    private static int openTicks;
    /** Ticks que le quedan a la charla en curso; mientras tanto el jugador no se mueve. */
    private static int talking, talkedFor;
    private static boolean canLeave;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DialogueMenuPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> open(ctx.client(), p)));
        ClientPlayNetworking.registerGlobalReceiver(TalkPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> talk(p)));
        ClientTickEvents.START_CLIENT_TICK.register(DialogueMenuClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { clear(); talking = 0; });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, DialogueMenuClient::render);
    }

    private static void clear() { menu = null; pos = null; sel = -1; }

    private static void talk(TalkPayload p) {
        boolean was = talking > 0;
        talking = p.ticks();
        canLeave = p.leave();
        if (talking > 0 && !was) talkedFor = 0;
        if (talking <= 0 && was) restoreKeys();
    }

    /** Las teclas que sigan apretadas vuelven a contar. */
    private static void restoreKeys() { KeyMapping.setAll(); }

    /** Sin moverse, saltar, agacharse ni golpear; la cámara, el chat y los menús siguen libres. */
    private static void hold(Minecraft mc) {
        KeyMapping[] keys = {mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump,
            mc.options.keySprint, mc.options.keyShift, mc.options.keyAttack, mc.options.keyUse};
        talkedFor++;
        boolean next = false, leave = false;
        while (mc.options.keyUse.consumeClick()) next = true;
        while (mc.options.keyShift.consumeClick()) leave = true;
        while (mc.options.keyAttack.consumeClick()) { }
        for (KeyMapping k : keys) k.setDown(false);
        if (mc.screen != null || talkedFor < 6) return;
        if (leave && canLeave) send(mc, "zeronpc salir");
        else if (next && menu == null) send(mc, "zeronpc next");
        else if (next && sel >= 0 && openTicks > 6) pick(mc);
    }

    private static void send(Minecraft mc, String command) {
        try { mc.player.connection.sendCommand(command); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] menu de dialogo: " + t); }
    }

    private static void pick(Minecraft mc) {
        String id = menu.options().get(sel).id(), command = menu.command();
        sound(mc, "ui.dialogue_pick", VOL_PICK);
        clear();
        send(mc, command + " " + id);
    }

    private static void open(Minecraft mc, DialogueMenuPayload p) {
        if (p.options().isEmpty() || mc.player == null) { clear(); return; }
        Vec3 a = new Vec3(p.ax(), p.ay(), p.az()), eye = mc.player.getEyePosition(1f);
        Vec3 f = a.subtract(eye); f = new Vec3(f.x, 0, f.z);
        double len = Math.max(1e-4, f.length()); f = f.scale(1 / len);
        Vec3 right = new Vec3(-f.z, 0, f.x);            // to the viewer's right when looking at her
        int n = p.options().size();
        pos = new Vec3[n + 1];
        double top = a.y - 0.1 + (n - 1) * ROW / 2.0;
        Vec3 base = a.add(right.scale(SIDE)).subtract(f.scale(FRONT));
        for (int i = 0; i < n; i++) pos[i] = new Vec3(base.x, top - i * ROW, base.z);
        pos[n] = new Vec3(base.x, top + ROW * 1.2, base.z);
        menu = p; sel = -1; openTicks = 0;
    }

    /** Screen position of a world point (gui-scaled pixels), or null when it is behind the camera. */
    private static double[] project(Minecraft mc, Vec3 pt, Vec3 eye, double yaw, double pitch, int w, int h) {
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        Vec3 f = new Vec3(-Math.sin(ry) * Math.cos(rp), -Math.sin(rp), Math.cos(ry) * Math.cos(rp));
        Vec3 r = new Vec3(-Math.cos(ry), 0, -Math.sin(ry));
        Vec3 u = r.cross(f);
        Vec3 d = pt.subtract(eye);
        double z = d.dot(f);
        if (z < 0.2) return null;
        double fov = Math.toRadians(mc.options.fov().get());
        double scale = (h / 2.0) / Math.tan(fov / 2.0);
        return new double[] {w / 2.0 + d.dot(r) / z * scale, h / 2.0 - d.dot(u) / z * scale, scale / z};
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) { clear(); talking = 0; return; }
        if (menu != null && ++openTicks > 20 * 60 * 10) clear();         // safety net: the server normally closes it
        if (talking > 0) {
            // el servidor renueva la charla; si deja de hacerlo, el control vuelve solo
            if (--talking == 0) restoreKeys();
            else { hold(mc); return; }
        }
        if (menu == null || mc.screen != null) return;
        boolean clicked = false;
        while (mc.options.keyUse.consumeClick()) clicked = true;      // eaten while the menu is open
        if (clicked && sel >= 0 && openTicks > 6) pick(mc);
    }

    private static void sound(Minecraft mc, String name, float vol) {
        try {
            mc.getSoundManager().play(new SimpleSoundInstance(Identifier.fromNamespaceAndPath("mzcheckpoint", name), SoundSource.MASTER, vol, 1.0f,
                RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] sonido " + name + ": " + t); }
    }

    /** Draws text scaled by {@link #S} with its top-left corner at (x, y). */
    private static void text(GuiGraphics g, Font font, String str, int x, int y, int argb) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(S, S);
        g.drawString(font, str, 0, 0, argb, true);
        g.pose().popMatrix();
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (menu == null || pos == null) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.player == null) return;
            Font font = mc.font;
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            float pt = delta.getGameTimeDeltaPartialTick(true);
            Vec3 eye = com.mzcheckpoint.client.rpg.ZeroCamera.viewPos(mc.player.getEyePosition(pt));
            double yaw = mc.player.getViewYRot(pt), pitch = mc.player.getViewXRot(pt);
            List<DialogueMenuPayload.Entry> opts = menu.options();
            int n = opts.size();
            double[][] sp = new double[n + 1][];
            for (int i = 0; i <= n; i++) sp[i] = project(mc, pos[i], eye, yaw, pitch, w, h);
            // the column keeps inside the screen: shift all rows by the same amount so the widest one still fits
            int maxW = 0; boolean any = false;
            for (int i = 0; i < n; i++) { if (sp[i] == null) continue; any = true; maxW = Math.max(maxW, Math.round(font.width("> " + opts.get(i).label()) * S)); }
            if (!any) { sel = -1; return; }
            double cx = w / 2.0, cy = h / 2.0, bestD = 1e9; int best = -1;
            double rowPx = n > 1 && sp[0] != null && sp[1] != null ? Math.abs(sp[1][1] - sp[0][1]) : 14;
            double halfH = Math.max(7, Math.min(11, rowPx * 0.5));
            int[] xs = new int[n];
            for (int i = 0; i < n; i++) {
                if (sp[i] == null) continue;
                int x = (int) Math.round(sp[i][0]);
                if (x + maxW + PAD_X > w - SAFE) x = w - SAFE - PAD_X - maxW;
                if (x - PAD_X < SAFE) x = SAFE + PAD_X;
                xs[i] = x;
                int tw = Math.round(font.width("> " + opts.get(i).label()) * S);
                double dy = Math.abs(cy - sp[i][1]);
                if (cx >= x - 10 && cx <= x + tw + 10 && dy <= halfH && dy < bestD) { bestD = dy; best = i; }
            }
            if (best != sel) { sel = best; if (best >= 0) sound(mc, "ui.dialogue_move", VOL_MOVE); }
            float a = Math.min(1f, openTicks / 8f);
            int al = Math.max(4, Math.round(255 * a));
            if (sp[n] != null && !menu.prompt().isEmpty()) {
                int tw = Math.round(font.width(menu.prompt()) * S), x = Math.max(SAFE, Math.min(w - SAFE - tw, xs[0]));
                int y = (int) Math.round(sp[n][1]) - Math.round(5 * S);
                g.fill(x - PAD_X, y - PAD_Y, x + tw + PAD_X, y + Math.round(10 * S) + PAD_Y, (Math.round(al * 0.8f) << 24) | 0x211742);
                g.fill(x - PAD_X, y - PAD_Y, x + tw + PAD_X, y - PAD_Y + 1, (al << 24) | 0xB9C6E0);
                text(g, font, menu.prompt(), x, y, (al << 24) | 0xC9A7FF);
            }
            for (int i = 0; i < n; i++) {
                if (sp[i] == null) continue;
                DialogueMenuPayload.Entry e = opts.get(i);
                boolean on = i == sel;
                String text = (on ? "> " : "  ") + e.label();
                int tw = Math.round(font.width("> " + e.label()) * S), x = xs[i], y = (int) Math.round(sp[i][1]) - Math.round(5 * S);
                int boxA = Math.round(al * (on ? 0.85f : 0.55f));
                g.fill(x - PAD_X, y - PAD_Y, x + tw + PAD_X, y + Math.round(10 * S) + PAD_Y, (boxA << 24) | (on ? 0x4A2E80 : 0x120E2A));
                // filo plateado en la opción mirada
                g.fill(x - PAD_X, y - PAD_Y, x - PAD_X + 2, y + Math.round(10 * S) + PAD_Y, (al << 24) | (on ? 0xB9C6E0 : 0x4B3A7A));
                // amarillo: misión principal; celeste: secundaria; blanco: charla. Lo ya hablado se apaga sin perder el color
                int rgb = e.kind() == 1 ? 0xFFD866 : e.kind() == 2 ? 0x7FD4FF : 0xFFFFFF;
                if (e.kind() == 0 && on && !menu.command().equals("zeronpc pick")) rgb = 0xFFE9A8;
                else if (e.seen() && !on) rgb = (rgb >> 1 & 0x7F7F7F) + (e.kind() == 0 ? 0x0D0D0D : 0x202020);
                text(g, font, text, x, y, (al << 24) | rgb);
            }
            if (sel >= 0) {
                String hint = canLeave && talking > 0 ? "Clic derecho para decirlo · Agacharse para irte" : "Clic derecho para decirlo";
                text(g, font, hint, Math.round((w - font.width(hint) * S) / 2), h / 2 + 22, (Math.round(al * 0.8f) << 24) | 0xE0E0E0);
            }
        } catch (Throwable t) { clear(); System.err.println("[ZeroCheckpoint] menu de dialogo: " + t); }
    }
}
