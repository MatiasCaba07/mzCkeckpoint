package com.mzcheckpoint.client.direct;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mzcheckpoint.direct.CameraGuard;
import com.mzcheckpoint.direct.Ease;
import com.mzcheckpoint.direct.Pose;
import com.mzcheckpoint.direct.Sequence;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Client of the cinematic engine ({@code com.mzcheckpoint.direct}): plays a {@link Sequence} over the camera, keeps it out of walls / unloaded chunks, draws bars and
 * the transition overlay, and hands the camera back to the player with a smooth morph (never a pop). While a scene plays, movement / look / click input is released every tick
 * (same pattern as GardenIntroClient) and the vanilla HUD elements + first-person hand are hidden (never hideGui; chat and Screens are untouched). The player is never
 * trapped: pressing jump or sneak 3 times in 1.5 s (or holding it), Esc, taking damage, dying, leaving the level, disconnecting or /zerocine stop end it. The camera hooks are {@code DirectorCameraMixin} / {@code DirectorFovMixin}.
 * This phase only ships the TEST demo ({@code /zerocine demo}); no existing cinematic uses it yet.
 * UNVERIFIED (1.21.11, only CI can tell): Level#hasChunk, BlockState#getCollisionShape, Minecraft#isPaused, Player#getViewYRot/getViewXRot/getEyePosition,
 * LocalPlayer#hurtTime, ClientCommandManager, HudElementRegistry.attachElementAfter. Not tested in game.
 */
public final class DirectorClient implements ClientModInitializer {
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "director_overlay");
    private static final float HANDBACK_S = 0.9f, MARGIN = 0.3f;
    private static final int SKIP_PRESSES = 3, SKIP_WINDOW_TICKS = 30;
    /** Vanilla HUD pieces hidden during a scene (explicit list; chat, subtitles, titles and our own layers stay). */
    private static final Identifier[] HIDDEN_HUD = {
        VanillaHudElements.CROSSHAIR, VanillaHudElements.HOTBAR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR,
        VanillaHudElements.AIR_BAR, VanillaHudElements.MOUNT_HEALTH, VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL,
        VanillaHudElements.HELD_ITEM_TOOLTIP, VanillaHudElements.STATUS_EFFECTS, VanillaHudElements.BOSS_BAR, VanillaHudElements.SCOREBOARD };

    private static Sequence seq;
    private static final Sequence.Frame frame = new Sequence.Frame();
    private static final Pose cur = new Pose(), from = new Pose(), mine = new Pose();
    private static float t, handT, frozenYaw, frozenPitch;
    private static int presses, sincePress;
    private static long lastNanos;
    private static boolean handing, playing;
    private static Object startLevel;
    private static float roll, fov = Float.NaN, bars, overlayA;
    private static int overlayRgb;
    /** Partial tick of the frame being sampled (read by live targets). */
    public static float partial;

    public static boolean active() { return playing || handing; }

    // ---- services for the OTHER cinematic clients (Garden, whale scenes): the same HUD / hand hiding and the same skip gesture as the engine's own scenes
    private static final java.util.Set<String> hudOwners = new java.util.HashSet<>(), handOwners = new java.util.HashSet<>();
    private static int xPresses, xSince = SKIP_WINDOW_TICKS;

    /** Hides the vanilla HUD (and chat messages) and, if {@code hand}, the first-person hand while {@code owner} holds. Never touches {@code hideGui}. Idempotent per owner. */
    public static void hold(String owner, boolean hud, boolean hand) { if (hud) hudOwners.add(owner); if (hand) handOwners.add(owner); resetSkip(); }
    /** Gives back everything {@code owner} was holding. Safe to call when it holds nothing. */
    public static void release(String owner) { hudOwners.remove(owner); handOwners.remove(owner); }
    public static boolean hudHidden() { return active() || !hudOwners.isEmpty(); }
    public static boolean handHidden() { return active() || !handOwners.isEmpty(); }
    public static void resetSkip() { xPresses = 0; xSince = SKIP_WINDOW_TICKS; }
    /** Call once per tick BEFORE KeyMapping.releaseAll(): true when jump / sneak was pressed 3 times within 1.5 s (or held), i.e. the player asks to skip. */
    public static boolean pollSkip(Minecraft mc) {
        boolean wants = mc.options.keyJump.isDown() || mc.options.keyShift.isDown();
        if (++xSince > SKIP_WINDOW_TICKS) xPresses = 0;
        if (wants) { xPresses++; xSince = 0; }
        return xPresses >= SKIP_PRESSES;
    }
    /** True while the real player model must be drawn (the camera is not at his eyes). */
    public static boolean wantsDetached() { return active(); }
    /** Vertical FOV in degrees, or NaN when the engine does not control it. */
    public static float fovOverride() { return active() ? fov : Float.NaN; }

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(DirectorClient::lockInput);
        ClientTickEvents.END_CLIENT_TICK.register(DirectorClient::tick);
        for (Identifier id : HIDDEN_HUD) HudElementRegistry.replaceElement(id, orig -> (HudElement) (g, d) -> { if (!hudHidden()) orig.render(g, d); });
        HudElementRegistry.replaceElement(VanillaHudElements.CHAT, orig -> (HudElement) (g, d) -> { if (hudOwners.isEmpty()) orig.render(g, d); });   // chat messages hidden only for the other cinematics' holds
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { clear(); hudOwners.clear(); handOwners.clear(); });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, DirectorClient::renderOverlay);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("zerocine")
                .then(ClientCommandManager.literal("demo").executes(ctx -> {
                    Minecraft mc = Minecraft.getInstance();
                    Sequence s = DirectorDemo.build(mc);
                    if (s == null) { ctx.getSource().sendFeedback(Component.literal("Demo de cámara: hace falta estar en un mundo.")); return 0; }
                    play(mc, s);
                    ctx.getSource().sendFeedback(Component.literal("Demo de cámara (" + Math.round(s.total()) + " s). Controles bloqueados; salta o agáchate 3 veces seguidas (o mantén) para cortarla."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("jardin")
                    .then(ClientCommandManager.literal("motor").executes(ctx -> { GardenEntryEngine.setEnabled(true); GardenExitEngine.setEnabled(true); ctx.getSource().sendFeedback(Component.literal("Jardín (entrada y salida): cámara del motor (prueba). Se usa la próxima vez que entres o salgas.")); return 1; }))
                    .then(ClientCommandManager.literal("clasico").executes(ctx -> { GardenEntryEngine.setEnabled(false); GardenExitEngine.setEnabled(false); ctx.getSource().sendFeedback(Component.literal("Jardín (entrada y salida): cámara clásica.")); return 1; })))
                .then(ClientCommandManager.literal("ballena")
                    .then(ClientCommandManager.literal("motor").executes(ctx -> { WhaleSceneEngine.setEnabled(true); ctx.getSource().sendFeedback(Component.literal("Escenas de la Ballena: cámara del motor (prueba). Se usa en la próxima escena.")); return 1; }))
                    .then(ClientCommandManager.literal("clasico").executes(ctx -> { WhaleSceneEngine.setEnabled(false); ctx.getSource().sendFeedback(Component.literal("Escenas de la Ballena: cámara clásica.")); return 1; })))
                .then(ClientCommandManager.literal("stop").executes(ctx -> {
                    stop();
                    ctx.getSource().sendFeedback(Component.literal(active() ? "Devolviendo la cámara..." : "No hay ninguna escena en curso."));
                    return 1;
                }))));
    }

    // Per-scene options (reset by every play): scenes that must go on while the player is dying (death scenes) or was just hurt (limb loss).
    private static boolean surviveDeath;
    private static float hurtGraceS;
    private static Runnable input;

    /** Escena con QTE: {@code poll} lee las teclas antes de soltarlas; no se corta saltando ni por dano, y el jugador puede girar. */
    public static void playInteractive(Minecraft mc, Sequence s, Runnable poll) {
        play(mc, s, false, Float.MAX_VALUE);
        input = poll;
    }

    /** Plays a scene with options. {@code surviveDeath}: do not end it because the player is dead or dying. {@code hurtGraceS}: seconds from the start during which being hurt does not end it (Float.MAX_VALUE = never ends by damage). */
    public static void play(Minecraft mc, Sequence s, boolean surviveDeath, float hurtGraceS) {
        play(mc, s);
        DirectorClient.surviveDeath = surviveDeath; DirectorClient.hurtGraceS = hurtGraceS;
    }

    /** True while a scene is playing (not while the camera is being handed back). */
    public static boolean playing() { return playing; }

    public static void play(Minecraft mc, Sequence s) {
        if (mc.level == null || mc.player == null) return;
        surviveDeath = false; hurtGraceS = 0f; input = null;
        seq = s; seq.reset(); t = 0; handT = 0; presses = 0; sincePress = SKIP_WINDOW_TICKS;
        frozenYaw = mc.player.getYRot(); frozenPitch = mc.player.getXRot(); handing = false; playing = true; startLevel = mc.level; lastNanos = System.nanoTime();
        cur.set(new Pose()); fov = Float.NaN;
    }

    /** Ends the scene by handing the camera back with a morph. */
    public static void stop() { if (playing) { from.set(cur); handing = true; handT = 0; playing = false; } }

    private static void clear() { surviveDeath = false; hurtGraceS = 0f; input = null; seq = null; playing = false; handing = false; startLevel = null; fov = Float.NaN; roll = 0; bars = 0; overlayA = 0; }

    private static void tick(Minecraft mc) {
        if (!active()) return;
        if (mc.level == null || mc.player == null || mc.level != startLevel) { clear(); return; }
        if (mc.player.isDeadOrDying() && !surviveDeath) { clear(); return; }
        if (playing) {
            if (mc.player.hurtTime > 0 && t > hurtGraceS) { stop(); return; }
        }
    }

    /** Start of every tick while the scene plays: counts jump / sneak presses (3 in 1.5 s, or holding, skips), then releases all keys and freezes the view. */
    private static void lockInput(Minecraft mc) {
        if (!playing || mc.player == null) return;
        try {
            if (input != null) { input.run(); KeyMapping.releaseAll(); return; }
            boolean wants = mc.options.keyJump.isDown() || mc.options.keyShift.isDown();
            if (++sincePress > SKIP_WINDOW_TICKS) presses = 0;
            if (wants) { presses++; sincePress = 0; }
            KeyMapping.releaseAll();
            mc.player.setYRot(frozenYaw);
            mc.player.setXRot(frozenPitch);
            if (t > 0.4f && presses >= SKIP_PRESSES) stop();
        } catch (Throwable e) { System.err.println("[ZeroCheckpoint] motor cinematico, bloqueo de controles: " + e); }
    }

    /** Called every frame from Camera#setup. out: x, y, z. rot: yaw, pitch. Returns false when the camera is not ours. */
    public static boolean pose(Minecraft mc, float partialTick, double[] out, float[] rot) {
        if (!active() || mc.player == null || mc.level == null) return false;
        try {
            partial = partialTick;
            long now = System.nanoTime();
            float dt = mc.isPaused() ? 0f : Math.min(0.1f, Math.max(0f, (now - lastNanos) / 1e9f));
            lastNanos = now;
            Vec3 eye = mc.player.getEyePosition(partialTick);
            mine.x = eye.x; mine.y = eye.y; mine.z = eye.z; mine.yaw = mc.player.getViewYRot(partialTick); mine.pitch = mc.player.getViewXRot(partialTick); mine.roll = 0; mine.fov = mc.options.fov().get();
            if (playing) {
                t += dt;
                seq.sample(t, frame);
                cur.set(frame.pose);
                guard(mc, eye);
                bars = frame.bars; overlayA = frame.overlayAlpha; overlayRgb = frame.overlayRgb;
                if (frame.done) stop();
                set(cur, out, rot);
            } else {
                handT += dt;
                float w = Ease.SMOOTHER.at(handT / HANDBACK_S);
                Pose.blend(from, mine, w, cur);
                bars = bars * (1f - w); overlayA = 0f;
                set(cur, out, rot);
                if (handT >= HANDBACK_S) { clear(); }
            }
            return true;
        } catch (Throwable e) {
            System.err.println("[ZeroCheckpoint] motor cinematico: " + e);
            clear();
            return false;
        }
    }

    private static void set(Pose p, double[] out, float[] rot) {
        out[0] = p.x; out[1] = p.y; out[2] = p.z; rot[0] = p.yaw; rot[1] = p.pitch; roll = p.roll; fov = Math.max(5f, Math.min(150f, p.fov));
    }

    /** Camera out of walls and out of chunks that are not loaded: pulled back along the line to the player's eye. */
    private static void guard(Minecraft mc, Vec3 eye) {
        double[] anchor = {eye.x, eye.y, eye.z}, cam = {cur.x, cur.y, cur.z};
        var level = mc.level;
        CameraGuard.Solid solid = (x, y, z) -> {
            if (!level.hasChunk(x >> 4, z >> 4)) return true;
            BlockPos bp = new BlockPos(x, y, z);
            return !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty();
        };
        if (CameraGuard.pullBack(anchor, cam, solid, MARGIN)) { cur.x = cam[0]; cur.y = cam[1]; cur.z = cam[2]; }
    }

    /** Roll in degrees to apply to the camera rotation. */
    public static float roll() { return active() ? roll : 0f; }

    private static void renderOverlay(GuiGraphics g, DeltaTracker delta) {
        if (!active()) return;
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        if (overlayA > 0.004f) g.fill(0, 0, w, h, (Math.min(255, Math.round(overlayA * 255)) << 24) | (overlayRgb & 0xFFFFFF));
        int bar = Math.round(h * Math.max(0f, Math.min(0.3f, bars)));
        if (bar > 0) { g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000); }
    }
}
