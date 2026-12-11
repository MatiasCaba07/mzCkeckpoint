package com.mzcheckpoint.client.witch;

import com.mzcheckpoint.witch.ScentPayload;
import com.mzcheckpoint.witch.WitchModel;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * M1, client side: the Witch's shadow at the edges of the view, driven only by the player's own scent sent by the
 * server ({@link ScentPayload}).
 *
 * What it represents: NOT the smell (in the canon the one who carries it cannot smell it) but the presence of the Witch
 * of Envy's shadow, which becomes more visible as returns accumulate (canon) and is strongest right after a return
 * (the fresh layer, an adaptation: see OLOR_DE_LA_BRUJA.md). Original texture (tools/generar_sombra_olor.py).
 *
 * Rules: nothing at level 0; much stronger in the dark than in daylight; a slow, irregular "breath", never a
 * constant pulse; hidden in Echidna's Garden (shielded from the Witch), with the HUD hidden, in spectator and while any
 * cinematic of the mod is playing (those own the screen). Smoothly fades in and out: no sudden jumps.
 *
 * UNVERIFIED API (Fabric API 0.141.1+1.21.11): HudElementRegistry.attachElementAfter, HudElement(GuiGraphics,
 * DeltaTracker); GuiGraphics#blit 13-argument variant with color (the same one ReviveCinematic uses).
 */
public final class WitchClient implements ClientModInitializer {
    private static final Identifier SHADOW = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/witch_shadow.png");
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "witch_shadow");
    private static final int TEX_W = 512, TEX_H = 288;
    /** Base opacity of the shadow by level (0..4). Small on purpose: a presence, not a filter. */
    private static final float[] BASE = {0F, 0.07F, 0.15F, 0.25F, 0.34F};

    private static int total, fresh;
    private static boolean shielded, known;
    private static int sinceUpdate;
    private static float shown;       // smoothed opacity actually drawn
    private static float darkness;    // 0 = full light, 1 = darkness (smoothed)
    private static int age;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ScentPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            total = p.total(); fresh = p.fresh(); shielded = p.shielded(); known = true; sinceUpdate = 0;
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(WitchClient::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, WitchClient::render);
    }

    private static void reset() { known = false; total = fresh = 0; shown = 0F; darkness = 0F; }

    /** Opacity the shadow tends to (pure, see ScentSim). */
    public static float targetOpacity(int total, int fresh, float darkness) {
        int level = WitchModel.levelOf(total);
        if (level == 0) return 0F;
        float freshBoost = Math.min(0.16F, fresh / 1000F * 0.45F);
        float light = 0.45F + 0.55F * Math.max(0F, Math.min(1F, darkness));
        return Math.min(0.55F, (BASE[level] + freshBoost) * light);
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { if (known) reset(); return; }
        age++;
        if (++sinceUpdate > 1200) known = false;              // the server sends at least every 30 s
        BlockPos eye = BlockPos.containing(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ());
        float dark = 1F - mc.level.getMaxLocalRawBrightness(eye) / 15F;
        darkness += (dark - darkness) * 0.03F;                // eyes adjust slowly
        float target = !known || hidden(mc) ? 0F : targetOpacity(total, fresh, darkness);
        target *= breath(age);
        shown += (target - shown) * (target > shown ? 0.02F : 0.05F);  // creeps in, withdraws a bit faster
        if (shown < 0.002F) shown = 0F;
    }

    /** A slow, irregular breath (two incommensurable periods), 0.75..1.0. */
    static float breath(int age) {
        double a = Math.sin(age * 0.021) * 0.6 + Math.sin(age * 0.0077 + 1.3) * 0.4;
        return (float) (0.875 + 0.125 * a);
    }

    private static boolean hidden(Minecraft mc) {
        if (shielded || mc.options.hideGui || mc.player.isSpectator()) return true;
        try {
            return com.mzcheckpoint.client.cinematic.ReviveCinematic.isActive()
                || com.mzcheckpoint.client.cinematic.GardenIntroClient.isActive()
                || com.mzcheckpoint.client.cinematic.GardenExitClient.isActive();
        } catch (Throwable t) {
            return false;
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (shown <= 0F) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            // two passes of the same texture, one slightly drifting, so the edges seem to move by themselves
            int a1 = Math.round(255F * shown);
            int a2 = Math.round(255F * shown * 0.55F);
            g.blit(RenderPipelines.GUI_TEXTURED, SHADOW, 0, 0, 0F, 0F, w, h, TEX_W, TEX_H, TEX_W, TEX_H, (a1 << 24) | 0xFFFFFF);
            float drift = (float) Math.sin(age * 0.011) * 6F;
            int u = Math.round(drift + 6F), v = Math.round((float) Math.cos(age * 0.009) * 4F + 4F);
            g.blit(RenderPipelines.GUI_TEXTURED, SHADOW, -6, -4, (float) u, (float) v, w + 12, h + 8, TEX_W - 12, TEX_H - 8,
                TEX_W, TEX_H, (a2 << 24) | 0xFFFFFF);
        } catch (Throwable ignored) { }
    }
}
