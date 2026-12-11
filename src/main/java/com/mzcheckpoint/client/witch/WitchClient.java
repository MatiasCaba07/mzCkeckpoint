package com.mzcheckpoint.client.witch;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mzcheckpoint.witch.ScentPayload;
import com.mzcheckpoint.witch.ShadowVeil;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/**
 * M1, client side: the Witch's shadow at the edges of the view, a very subtle background presence driven only by the
 * player's own scent sent by the server ({@link ScentPayload}). Rules and numbers in {@link ShadowVeil}.
 *
 * What it represents (ADAPTATION, see OLOR_DE_LA_BRUJA.md section 4): not the smell (the one who carries it cannot
 * smell it) but the Witch of Envy's black shadow, more present as returns accumulate.
 *
 * Comfort: a single still image (no motion, no pulse, no flicker), clear centre, drawn under the HUD, very low
 * maximum opacity; withdraws in about 1 s during combat (hurt or attacking in the last 10 s, or a hostile creature
 * within 16 blocks), cinematics, impaired vision (blindness, darkness effect, underwater, lava, low health), with
 * the HUD hidden, in spectator and in Echidna's Garden.
 *
 * Player setting (client only, never touches the scent or its consequences on the server):
 * {@code config/mzcheckpoint-client.properties}: {@code witchShadow=0..100} (percent, 0 = off, default 100);
 * also {@code /zerosombra <0-100>} and {@code /zerosombra off}.
 *
 * UNVERIFIED APIs (Fabric API 0.141.1+1.21.11, checked against its sources, not compiled here):
 * HudElementRegistry.attachElementAfter, ClientCommandRegistrationCallback, AttackEntityCallback,
 * GuiGraphics#blit 13-argument variant with color (the same one ReviveCinematic uses).
 */
public final class WitchClient implements ClientModInitializer {
    private static final Identifier SHADOW = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/witch_shadow.png");
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "witch_shadow");
    private static final int TEX_W = 512, TEX_H = 288;
    private static final String CONFIG = "mzcheckpoint-client.properties";
    private static final int COMBAT_TICKS = 200;
    private static final double ENEMY_RADIUS = 16.0;

    private static int total, fresh;
    private static boolean shielded, known;
    private static int sinceUpdate;
    private static float shown;       // opacity actually drawn
    private static float darkness;    // 0 = full light, 1 = darkness (smoothed)
    private static int combat;        // ticks left of "in combat"
    private static int age;
    private static int intensity = 100;

    @Override
    public void onInitializeClient() {
        loadConfig();
        ClientPlayNetworking.registerGlobalReceiver(ScentPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            total = p.total(); fresh = p.fresh(); shielded = p.shielded(); known = true; sinceUpdate = 0;
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(WitchClient::tick);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide()) combat = COMBAT_TICKS;
            return InteractionResult.PASS;
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, WitchClient::render);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("zerosombra")
                .executes(ctx -> {
                    ctx.getSource().sendFeedback(Component.literal("Sombra de la Bruja: " + (intensity == 0 ? "desactivada" : intensity + "%")
                        + " (solo visual; el olor y sus efectos no cambian)"));
                    return 1;
                })
                .then(ClientCommandManager.literal("off").executes(ctx -> { setIntensity(0); ctx.getSource().sendFeedback(Component.literal("Sombra de la Bruja desactivada (solo visual).")); return 1; }))
                .then(ClientCommandManager.argument("porcentaje", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                    setIntensity(IntegerArgumentType.getInteger(ctx, "porcentaje"));
                    ctx.getSource().sendFeedback(Component.literal("Sombra de la Bruja: " + intensity + "% (solo visual)."));
                    return 1;
                }))));
    }

    private static void reset() { known = false; total = fresh = 0; shown = 0F; darkness = 0F; combat = 0; }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { if (known) reset(); return; }
        age++;
        if (++sinceUpdate > 1200) known = false;              // the server sends at least every 30 s
        if (mc.player.hurtTime > 0) combat = COMBAT_TICKS;
        else if (combat > 0) combat--;
        if (age % 10 == 0 && enemyNear(mc)) combat = Math.max(combat, 40);
        BlockPos eye = BlockPos.containing(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ());
        float dark = 1F - mc.level.getMaxLocalRawBrightness(eye) / 15F;
        darkness += (dark - darkness) * 0.01F;                 // eyes adjust slowly
        boolean suppressed = !known || hidden(mc);
        shown = ShadowVeil.step(shown, ShadowVeil.target(total, fresh, darkness, intensity, suppressed));
    }

    private static boolean enemyNear(Minecraft mc) {
        try {
            return !mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(ENEMY_RADIUS),
                e -> e.isAlive() && (e instanceof Enemy || (e instanceof Mob m && m.isAggressive()))).isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean hidden(Minecraft mc) {
        var p = mc.player;
        if (shielded || combat > 0 || mc.options.hideGui || p.isSpectator() || p.isDeadOrDying()) return true;
        if (p.getHealth() <= 6.0F || p.isUnderWater() || p.isInLava()
            || p.hasEffect(MobEffects.BLINDNESS) || p.hasEffect(MobEffects.DARKNESS)) return true;
        try {
            return com.mzcheckpoint.client.cinematic.ReviveCinematic.isActive()
                || com.mzcheckpoint.client.cinematic.GardenIntroClient.isActive()
                || com.mzcheckpoint.client.cinematic.GardenExitClient.isActive();
        } catch (Throwable t) {
            return false;
        }
    }

    /** A single still image under the HUD; only its opacity changes, and slowly. */
    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (shown <= 0F) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            int a = Math.max(1, Math.round(255F * shown));
            g.blit(RenderPipelines.GUI_TEXTURED, SHADOW, 0, 0, 0F, 0F, w, h, TEX_W, TEX_H, TEX_W, TEX_H, (a << 24) | 0xFFFFFF);
        } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ client configuration

    private static Path configFile() { return FabricLoader.getInstance().getConfigDir().resolve(CONFIG); }

    private static void loadConfig() {
        try {
            Path f = configFile();
            Properties p = new Properties();
            if (Files.isRegularFile(f)) {
                try (var r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) { p.load(r); }
            }
            intensity = parseIntensity(p.getProperty("witchShadow"));
            if (!Files.isRegularFile(f)) saveConfig();
        } catch (Throwable t) {
            intensity = 100;
        }
    }

    static int parseIntensity(String v) {
        if (v == null) return 100;
        String s = v.trim().toLowerCase();
        if (s.equals("off") || s.equals("false")) return 0;
        try { return Math.max(0, Math.min(100, Integer.parseInt(s))); } catch (NumberFormatException e) { return 100; }
    }

    private static void setIntensity(int v) {
        intensity = Math.max(0, Math.min(100, v));
        saveConfig();
    }

    private static void saveConfig() {
        try {
            Path f = configFile();
            Files.createDirectories(f.getParent());
            Files.writeString(f, "# ZeroCheckpoint (cliente). Solo afecta a lo que se ve; el Olor de la Bruja y sus efectos no cambian.\n"
                + "# witchShadow: intensidad de la sombra en los bordes de la vista, 0-100 (0 = desactivada)\n"
                + "witchShadow=" + intensity + "\n", StandardCharsets.UTF_8);
        } catch (Throwable ignored) { }
    }
}
