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
 * Redesign (layers of depth, slow organic motion): three layers drawn under the HUD, all pure black, all with the
 * central 60% x 60% fully transparent ({@code tools/generar_sombra_olor.py}):
 *  - rim: dense band against the edge, 17 seamless frames crossfaded (1.9 s each);
 *  - front: irregular ink-like front, 23 seamless frames crossfaded (2.7 s each), slow sub-pixel drift;
 *  - haze: very faint wide gradient, still.
 * Each layer is scaled around the centre (always >= 1, never inwards): the shadow advances as the presence grows,
 * withdraws as it fades or in combat, and wanders very slowly with non-periodic noise. Layer weights add up to 1, so
 * the composite never passes the opacity decided by {@link ShadowVeil} (max 16%). No flashes, no flicker, no
 * distortion; cost: 5 textured quads per frame, no shaders, no screen reads (compatible with Sodium/Iris).
 *
 * Comfort: clear centre, drawn under the HUD, very low maximum opacity; withdraws in about 1 s during combat (hurt or attacking in the last 10 s, or a hostile creature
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
    private static final Identifier RIM = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/witch_shadow_rim.png");
    private static final Identifier FRONT = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/witch_shadow_front.png");
    private static final Identifier HAZE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/witch_shadow_haze.png");
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "witch_shadow");
    private static final int TEX_W = 256, TEX_H = 144;   // one frame
    private static final long START = System.nanoTime();
    private static final String CONFIG = "mzcheckpoint-client.properties";
    private static final int COMBAT_TICKS = 200;
    private static final double ENEMY_RADIUS = 16.0;

    private static int total, fresh;
    private static boolean shielded, known;
    private static int sinceUpdate;
    private static float proxTarget;
    private static float proxSmooth;    // smoothed proximity of an apparition (0..1)
    private static float shown;       // opacity actually drawn
    private static float darkness;    // 0 = full light, 1 = darkness (smoothed)
    private static int combat;        // ticks left of "in combat"
    private static int age;
    private static int handDur, handAge;   // M2: the Witch's hand (ticks)
    private static final Identifier HAND = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/witch_hand.png");
    private static int intensity = 100;
    private static int audio = 100;          // M6: volume of the Witch's presence sound, 0-100 (0 = off)

    @Override
    public void onInitializeClient() {
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(SatellaModel.LAYER, SatellaModel::createLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.mzcheckpoint.witch.WitchEntities.SHADOW_FIGURE, ShadowFigureRenderer::new);
        loadConfig();
        ClientPlayNetworking.registerGlobalReceiver(ScentPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            total = p.total(); fresh = p.fresh(); shielded = p.shielded(); known = true; sinceUpdate = 0;
        }));
        ClientPlayNetworking.registerGlobalReceiver(com.mzcheckpoint.witch.PresencePayload.TYPE, (p, ctx) -> ctx.client().execute(() -> { handDur = p.ticks(); handAge = 0; hintIfOff(ctx.client()); }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reset());
        com.mzcheckpoint.witch.ShadowFigure.clientTick = ShadowFx::tick;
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
                .then(ClientCommandManager.literal("debug").executes(ctx -> { ctx.getSource().sendFeedback(Component.literal(debugState())); return 1; }))
                .then(ClientCommandManager.literal("off").executes(ctx -> { setIntensity(0); ctx.getSource().sendFeedback(Component.literal("Sombra de la Bruja desactivada (solo visual).")); return 1; }))
                .then(ClientCommandManager.argument("porcentaje", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                    setIntensity(IntegerArgumentType.getInteger(ctx, "porcentaje"));
                    ctx.getSource().sendFeedback(Component.literal("Sombra de la Bruja: " + intensity + "% (solo visual)."));
                    return 1;
                }))));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("zerosonido")
                .executes(ctx -> {
                    ctx.getSource().sendFeedback(Component.literal("Sonido de la presencia de la Bruja: " + (audio == 0 ? "desactivado" : audio + "%") + " (solo audio; el olor no cambia)"));
                    return 1;
                })
                .then(ClientCommandManager.literal("off").executes(ctx -> { setAudio(0); ctx.getSource().sendFeedback(Component.literal("Sonido de la presencia desactivado.")); return 1; }))
                .then(ClientCommandManager.argument("porcentaje", IntegerArgumentType.integer(0, 100)).executes(ctx -> {
                    setAudio(IntegerArgumentType.getInteger(ctx, "porcentaje"));
                    ctx.getSource().sendFeedback(Component.literal("Sonido de la presencia: " + audio + "%."));
                    return 1;
                }))));
    }

    private static boolean hinted;
    /** One reminder per session when the visual shadow is off (intensity 0), because then neither the veil nor the hand are drawn. */
    private static void hintIfOff(Minecraft mc) {
        if (intensity > 0 || hinted || mc.player == null) return;
        hinted = true;
        mc.player.displayClientMessage(Component.literal("La sombra visual de la Bruja esta desactivada (0%). Usa /zerosombra 100 para verla."), true);
    }

    private static void reset() { try { WitchAudio.reset(Minecraft.getInstance()); } catch (Throwable ignored) { } handDur = 0; handAge = 0; known = false; total = fresh = 0; shown = 0F; darkness = 0F; combat = 0; proxSmooth = 0F; proxTarget = 0F; }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { if (known) reset(); return; }
        age++;
        if (handDur > 0 && ++handAge >= handDur) handDur = 0;
        if (++sinceUpdate > 1200) known = false;              // the server sends at least every 30 s
        if (mc.player.hurtTime > 0) combat = COMBAT_TICKS;
        else if (combat > 0) combat--;
        if (age % 10 == 0 && enemyNear(mc)) combat = Math.max(combat, 40);
        BlockPos eye = BlockPos.containing(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ());
        float dark = 1F - mc.level.getMaxLocalRawBrightness(eye) / 15F;
        darkness += (dark - darkness) * 0.01F;                 // eyes adjust slowly
        boolean hid = hidden(mc);
        boolean suppressed = !known || hid;
        if (age % 5 == 0) { proxTarget = ShadowFx.proximity(mc); if (proxTarget > 0.3F) hintIfOff(mc); }          // an apparition of Satella nearby darkens the screen edges, even with no scent
        proxSmooth += (proxTarget - proxSmooth) * 0.04F;
        float want = Math.max(ShadowVeil.target(total, fresh, darkness, intensity, suppressed), ShadowVeil.presence(proxSmooth, intensity, hid));
        shown = ShadowVeil.step(shown, Math.min(ShadowVeil.MAX_OPACITY, want));
        try {
            WitchAudio.tick(mc, mc.level.getGameTime(), known ? total : 0, audioMuted(mc), audio, mc.player.getUUID().hashCode());
        } catch (Throwable t) { WitchAudio.reset(mc); }
    }

    private static boolean enemyNear(Minecraft mc) {
        try {
            return !mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(ENEMY_RADIUS),
                e -> e.isAlive() && (e instanceof Enemy || (e instanceof Mob m && m.isAggressive()))).isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Audio goes quiet (fades) in combat, cinematics, Echidna's Garden, while the hand rises (intentional silence) and when dead/spectating. Hiding the HUD does not mute it. */
    private static boolean audioMuted(Minecraft mc) {
        var p = mc.player;
        if (shielded || combat > 0 || handDur > 0 || p.isSpectator() || p.isDeadOrDying()) return true;
        try {
            return com.mzcheckpoint.client.cinematic.ReviveCinematic.isActive()
                || com.mzcheckpoint.client.cinematic.GardenIntroClient.isActive()
                || com.mzcheckpoint.client.cinematic.GardenExitClient.isActive();
        } catch (Throwable t) {
            return false;
        }
    }

    /** The hand is a rare, deliberate event: only cinematics, hidden HUD, shield, spectator and death suppress it (combat or low health do not). */
    private static boolean handHidden(Minecraft mc) {
        var p = mc.player;
        if (shielded || mc.options.hideGui || p.isSpectator() || p.isDeadOrDying()) return true;
        try {
            return com.mzcheckpoint.client.cinematic.ReviveCinematic.isActive()
                || com.mzcheckpoint.client.cinematic.GardenIntroClient.isActive()
                || com.mzcheckpoint.client.cinematic.GardenExitClient.isActive();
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

    /** Three layers under the HUD; only opacity, scale and a tiny drift change, all slowly. */
    private static void render(GuiGraphics g, DeltaTracker delta) {
        renderHand(g);
        if (shown <= 0F) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            double t = (System.nanoTime() - START) / 1e9;
            // haze: still, widest, faintest
            layer(g, HAZE, 0, 1, w, h, ShadowVeil.layerScale(shown, t, 11L, 29.0), 0F, 0F, shown * ShadowVeil.W_HAZE);
            // rim: dense band, slowly morphing
            double[] rf = ShadowVeil.frame(t, ShadowVeil.RIM_FRAMES, ShadowVeil.RIM_SEC_PER_FRAME);
            float rs = ShadowVeil.layerScale(shown, t, 21L, 23.0);
            layer(g, RIM, (int) rf[0], ShadowVeil.RIM_FRAMES, w, h, rs, 0F, 0F, shown * ShadowVeil.W_RIM * (float) (1 - rf[2]));
            layer(g, RIM, (int) rf[1], ShadowVeil.RIM_FRAMES, w, h, rs, 0F, 0F, shown * ShadowVeil.W_RIM * (float) rf[2]);
            // front: irregular ink-like front, morphing, drifting a couple of pixels
            double[] ff = ShadowVeil.frame(t, ShadowVeil.FRONT_FRAMES, ShadowVeil.FRONT_SEC_PER_FRAME);
            float fs = ShadowVeil.layerScale(shown, t, 31L, 31.0);
            float ox = (float) (ShadowVeil.wander(41L, t, 19.0) * ShadowVeil.MAX_DRIFT_X);
            float oy = (float) (ShadowVeil.wander(43L, t, 27.0) * ShadowVeil.MAX_DRIFT_Y);
            layer(g, FRONT, (int) ff[0], ShadowVeil.FRONT_FRAMES, w, h, fs, ox, oy, shown * ShadowVeil.W_FRONT * (float) (1 - ff[2]));
            layer(g, FRONT, (int) ff[1], ShadowVeil.FRONT_FRAMES, w, h, fs, ox, oy, shown * ShadowVeil.W_FRONT * (float) ff[2]);
        } catch (Throwable t) { logOnce("veil", t); }
    }

    private static final java.util.Set<String> LOGGED = new java.util.HashSet<>();
    private static void logOnce(String what, Throwable t) {
        if (LOGGED.add(what)) org.slf4j.LoggerFactory.getLogger("mzcheckpoint").error("Witch HUD render failed (" + what + ")", t);
    }

    /** Text with the client state that decides whether the veil/hand are drawn (for /zerosombra debug). */
    private static String debugState() {
        Minecraft mc = Minecraft.getInstance();
        boolean h = mc.player != null && hidden(mc);
        return "known=" + known + " total=" + total + " fresh=" + fresh + " nivel=" + com.mzcheckpoint.witch.WitchModel.levelOf(total) + " shielded=" + shielded
            + " cercaniaAparicion=" + String.format("%.2f", proxSmooth) + " intensidad=" + intensity + " shown=" + String.format("%.3f", shown) + " oscuridad=" + String.format("%.2f", darkness)
            + " combate=" + combat + " oculto=" + h + " manoOculta=" + (mc.player != null && handHidden(mc)) + " mano=" + handAge + "/" + handDur
            + " hideGui=" + mc.options.hideGui + " tick=" + age;
    }

    /** M2: shadow arms rising from the lower edge toward the chest, slowly in and out; follows /zerosombra and the same suppression rules (no combat, cinematics, low health). */
    private static void renderHand(GuiGraphics g) {
        if (handDur <= 0 || intensity <= 0) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (handHidden(mc)) return;
            float env = com.mzcheckpoint.witch.PresenceModel.envelope(handAge, handDur);
            int a = Math.round(255F * 0.6F * env * intensity / 100F);
            if (a <= 0) return;
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            int size = Math.round(h * 0.9F);
            int x = (w - size) / 2, y = h - size + Math.round((1F - env) * h * 0.30F);   // rises as it strengthens
            g.blit(RenderPipelines.GUI_TEXTURED, HAND, x, y, 0F, 0F, size, size, 256, 256, 256, 256, (Math.min(255, a) << 24) | 0xFFFFFF);
        } catch (Throwable t) { logOnce("hand", t); }
    }

    /** One frame of a vertical strip, stretched to the screen, scaled around the centre (scale >= 1) and offset. */
    private static void layer(GuiGraphics g, Identifier tex, int frame, int frames, int w, int h,
                              float scale, float ox, float oy, float opacity) {
        int a = Math.round(255F * opacity);
        if (a <= 0) return;
        g.pose().pushMatrix();
        g.pose().translate(w / 2F + ox, h / 2F + oy);
        g.pose().scale(scale * w / TEX_W, scale * h / TEX_H);
        g.pose().translate(-TEX_W / 2F, -TEX_H / 2F);
        g.blit(RenderPipelines.GUI_TEXTURED, tex, 0, 0, 0F, (float) (frame * TEX_H), TEX_W, TEX_H, TEX_W, TEX_H,
            TEX_W, TEX_H * frames, (Math.min(255, a) << 24) | 0xFFFFFF);
        g.pose().popMatrix();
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
            audio = parseIntensity(p.getProperty("witchAudio"));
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

    private static void setAudio(int v) {
        audio = Math.max(0, Math.min(100, v));
        saveConfig();
    }

    private static void saveConfig() {
        try {
            Path f = configFile();
            Files.createDirectories(f.getParent());
            Files.writeString(f, "# ZeroCheckpoint (cliente). Solo afecta a lo que se ve; el Olor de la Bruja y sus efectos no cambian.\n"
                + "# witchShadow: intensidad de la sombra en los bordes de la vista, 0-100 (0 = desactivada)\n"
                + "witchShadow=" + intensity + "\n"
                + "# witchAudio: volumen del sonido de la presencia de la Bruja (zumbido y coro), 0-100 (0 = desactivado)\n"
                + "witchAudio=" + audio + "\n", StandardCharsets.UTF_8);
        } catch (Throwable ignored) { }
    }
}
