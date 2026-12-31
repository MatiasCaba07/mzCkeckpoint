package com.mzcheckpoint.client.leviathan;

import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.leviathan.LeviathanPlatform;
import com.mzcheckpoint.leviathan.RidePackets;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Stage 6 (CLIENT): (1) carries the local player with the whale's back (platform in the whale frame, see LeviathanPlatform): every tick, after all entities moved,
 * the player's coordinates relative to the whale's PREVIOUS pose are re-applied to its CURRENT pose and the player is held on the surface plane inside the footprint
 * (so he can walk, run and jump; outside the footprint there is no floor, he falls). (2) QTE prompt and key polling with the ordinary Minecraft keys
 * (jump / left / right / sneak / sprint), no new key binding: the server only counts presses with the id of this player's own QTE. Visual shake is moderate and only
 * the HUD prompt is drawn. Reset on disconnect, death or whale loss. UNVERIFIED APIs: Entity#setOnGround, Entity#fallDistance, Options#keyShift/keySprint.
 */
public final class LeviathanRideClient implements ClientModInitializer {
    private static boolean on, havePrev;
    private static int whaleId, climbT;
    private static double[] prev = new double[6], climbFrom;
    private static int qteId = -1, qteKind, qteNeed, qteWindow, qteAge, qteGot;
    private static final boolean[] was = new boolean[5];
    private static final String[] TXT = {"¡AGÁRRATE!", "¡INCLÍNATE A LA IZQUIERDA!", "¡INCLÍNATE A LA DERECHA!", "¡AGÁCHATE!", "¡SUJÉTATE!", "¡SALTA LA RAMA!", "¡ESQUIVA A LA IZQUIERDA!", "¡ESQUIVA A LA DERECHA!", "¡AGÁCHATE, CAE UNA RAMA!"};
    /** Los avisos 5 a 8 (ramas del arbol) usan las teclas 0 a 3. */
    private static int keyOf(int kind) { return kind >= 5 ? kind - 5 : kind; }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(RidePackets.State.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            on = p.on(); whaleId = p.whaleId(); havePrev = false; climbFrom = null; climbT = on && p.climb() ? 14 : 0;
            if (!on) qteId = -1;
        }));
        ClientPlayNetworking.registerGlobalReceiver(RidePackets.Qte.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            if (p.kind() < 0) { qteId = -1; return; }
            qteId = p.id(); qteKind = Math.min(TXT.length - 1, p.kind()); qteNeed = Math.max(1, p.need()); qteWindow = Math.max(1, p.window()); qteAge = 0; qteGot = 0;
            for (int i = 0; i < was.length; i++) was[i] = isDown(Minecraft.getInstance(), i);       // a key already held does not count
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(LeviathanRideClient::tick);
    }

    private static void reset() { on = false; havePrev = false; climbT = 0; qteId = -1; }

    private static boolean isDown(Minecraft mc, int kind) {
        KeyMapping k = switch (kind) { case 0 -> mc.options.keyJump; case 1 -> mc.options.keyLeft; case 2 -> mc.options.keyRight; case 3 -> mc.options.keyShift; default -> mc.options.keySprint; };
        return k.isDown();
    }
    private static KeyMapping key(Minecraft mc, int kind) {
        return switch (kind) { case 0 -> mc.options.keyJump; case 1 -> mc.options.keyLeft; case 2 -> mc.options.keyRight; case 3 -> mc.options.keyShift; default -> mc.options.keySprint; };
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) { reset(); return; }
        if (qteId >= 0) {                                                      // QTE: edge-detected press of the requested key
            if (++qteAge > qteWindow + 10) qteId = -1;
            else {
                boolean down = isDown(mc, keyOf(qteKind));
                if (down && !was[keyOf(qteKind)] && qteGot < qteNeed) { qteGot++; ClientPlayNetworking.send(new RidePackets.Press(qteId)); }
                was[keyOf(qteKind)] = down;
            }
        }
        if (!on) return;
        var pl = mc.player;
        if (pl.isDeadOrDying() || !(mc.level.getEntity(whaleId) instanceof LeviathanEntity w) || w.isRemoved()) { reset(); return; }
        double[] cur = {w.getX(), w.getY(), w.getZ(), w.getYRot(), w.getXRot(), w.bank};
        if (!havePrev) { prev = cur; havePrev = true; return; }
        double[] l = LeviathanPlatform.toLocal(pl.getX() - prev[0], pl.getY() - prev[1], pl.getZ() - prev[2], (float) prev[3], (float) prev[4], (float) prev[5]);
        if (climbT > 0) {                                                      // climb: eased glide from where the player was to the middle of the back
            if (climbFrom == null) climbFrom = l.clone();
            double k = 1.0 - (climbT - 1) / 14.0; k = k * k * (3 - 2 * k);
            l = new double[] {climbFrom[0] * (1 - k), climbFrom[1] + (LeviathanPlatform.TOP - climbFrom[1]) * k + Math.sin(Math.PI * k) * 1.5, climbFrom[2] + (LeviathanPlatform.ZMID - climbFrom[2]) * k};
            pl.setDeltaMovement(0, 0, 0);
            climbT--;
        } else if (LeviathanPlatform.onSurface(l[0], l[2], 0.0) && l[1] <= LeviathanPlatform.TOP + 0.05) {   // standing: hold the player on the plane
            l[1] = LeviathanPlatform.TOP;
            var dm = pl.getDeltaMovement(); if (dm.y < 0) pl.setDeltaMovement(dm.x, 0, dm.z);
            pl.setOnGround(true); pl.fallDistance = 0;
        }
        double[] o = LeviathanPlatform.fromLocal(l[0], l[1], l[2], (float) cur[3], (float) cur[4], (float) cur[5]);
        pl.setPos(cur[0] + o[0], cur[1] + o[1], cur[2] + o[2]);
        prev = cur;
    }

    /** QTE prompt: key name, action, remaining-time bar and counter. */
    public static void render(Minecraft mc, net.minecraft.client.gui.render.state.GuiRenderState state) {
        if (qteId < 0 || mc.options.hideGui || mc.player == null) return;
        try {
            GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            int pw = 200, ph = 38, x = (w - pw) / 2, y = (int) (h * 0.62);
            float left = Math.max(0F, 1F - qteAge / (float) qteWindow);
            g.fill(x - 1, y - 1, x + pw + 1, y + ph + 1, 0xFF0A0A0F);
            g.fill(x, y, x + pw, y + ph, 0xC0141418);
            String keyName = key(mc, keyOf(qteKind)).getTranslatedKeyMessage().getString();
            String head = "[" + keyName + "]" + (qteNeed > 1 ? "  " + qteGot + "/" + qteNeed : "");
            g.drawString(mc.font, TXT[qteKind], x + (pw - mc.font.width(TXT[qteKind])) / 2, y + 5, 0xFFFFFFFF, true);
            g.drawString(mc.font, head, x + (pw - mc.font.width(head)) / 2, y + 16, 0xFFE8E8F4, true);
            g.fill(x + 6, y + ph - 8, x + pw - 6, y + ph - 4, 0xFF2A2A32);
            g.fill(x + 6, y + ph - 8, x + 6 + Math.round((pw - 12) * left), y + ph - 4, left > 0.3F ? 0xFFF2F2F8 : 0xFFD03040);
        } catch (Throwable ignored) { }
    }
}
