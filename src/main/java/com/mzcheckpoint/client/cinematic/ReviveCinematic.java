package com.mzcheckpoint.client.cinematic;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mzcheckpoint.cinematic.DeathScene;
import com.mzcheckpoint.cinematic.RbdAckPayload;
import com.mzcheckpoint.cinematic.RbdPayload;
import com.mzcheckpoint.cinematic.RbdTimeline;
import com.mzcheckpoint.cinematic.RbdTimeline.Cause;
import com.mzcheckpoint.cinematic.RbdTimeline.Tier;
import com.mzcheckpoint.cinematic.ShadowFx;
import com.mzcheckpoint.client.MemoryFrameRecorder;
import com.mzcheckpoint.client.RestoreDoneClient;
import com.mzcheckpoint.client.direct.DirectorClient;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Return by Death (client). Started by the server's {@link RbdPayload}; presentation only, the restore is untouched.
 * Phases: DEATH -> MEMORIES -> VOID -> RETURN (numbers in {@link RbdTimeline}). It asks for the respawn itself.
 * ESC (pause screen) skips. Every way out goes through {@link #release}. Everything runs on the client thread.
 * If Respawn Recap is installed its death replay is ended at once, so there is a single presentation.
 */
public final class ReviveCinematic {
    private ReviveCinematic() {}

    private enum Phase { INACTIVE, SCENE, DEATH, MEMORIES, VOID, RETURN }

    /** By ShadowFx texture id. */
    private static final Identifier[] FX = {Cine.id("textures/cinematic/shadow_hand.png"), Cine.id("textures/cinematic/miasma.png")};
    private static final List<ShadowFx.Sprite> sprites = new ArrayList<>();

    private static Phase phase = Phase.INACTIVE;
    private static Tier tier = Tier.SHORT;
    private static Cause cause = Cause.OTHER;
    private static float fromYaw;
    private static double clock, phaseStart;
    private static long lastNs;
    private static int beatIdx, respawnWait, settle;
    private static boolean restored, savedHide, lastBeat;
    private static float frozenYaw, frozenPitch;
    private static boolean frozenView;
    /** World-space death scene (engine Sequence) played before the screen presentation; null when the tier has none. */
    private static DeathScene.Plan scenePlan;

    /** frames.get(0) = the instant of death in colour, get(1) = the same in grey; then the memories, oldest first. */
    private static final List<Identifier> frames = new ArrayList<>();
    private static int frameW = 480, frameH, memories;
    private static long fadeFromNs;
    private static SimpleSoundInstance loopSound;

    private static boolean deferredStopPlayback, deferredSoundStop;

    // ------------------------------------------------------------------ public state
    public static boolean isActive() { return phase != Phase.INACTIVE; }
    /** True while the world scene plays: the vanilla death screen must not be drawn over it. */
    public static boolean hidesDeathScreen() { return phase == Phase.SCENE; }
    public static boolean shouldHideRecapRenderer() { return phase != Phase.INACTIVE; }
    public static void noteDeferredStopPlayback() { deferredStopPlayback = true; }
    public static void noteDeferredSoundStop() { deferredSoundStop = true; }
    /** Recap started its replay: ours replaces it (see tick). */
    public static void onRecapDeathReplay(Minecraft mc) { }

    /** Extra rotation of the first-person camera: out = {yaw, pitch}. False = leave the camera alone. */
    public static boolean cameraOffset(float[] out) {
        if (phase != Phase.RETURN) return false;
        out[0] = 0f;
        out[1] = RbdTimeline.headPitch(tier, elapsed());
        return true;
    }

    // ------------------------------------------------------------------ start / stop
    static void onPayload(Minecraft mc, RbdPayload p) {
        if (mc.player == null || mc.level == null) return;
        // the same death can only be announced once: while the presentation of THIS death still runs (the player is dead) a second payload is ignored,
        // so the scene is never played twice. A new death needs a respawn first (alive again), and then restarting is the existing behaviour.
        if ((phase == Phase.SCENE || phase == Phase.DEATH) && mc.player.isDeadOrDying()) return;
        if (phase != Phase.INACTIVE) release(mc, false);
        try {
            tier = Tier.values()[Math.floorMod(p.tier(), Tier.values().length)];
            cause = Cause.values()[Math.floorMod(p.cause(), Cause.values().length)];
            fromYaw = p.fromYaw();
            // the category comes from the server; the client can only raise it (a story scene or cinematic it is playing right now)
            DeathScene.Category cat = DeathScene.max(DeathScene.fromOrdinal(p.category()), DeathSceneClient.categoryNow());
            tier = Tier.values()[Math.min(Tier.values().length - 1, DeathScene.tier(tier.ordinal(), cat))];
            scenePlan = DeathScene.hasScene(tier.ordinal()) ? DeathScene.plan(cat) : null;
            RestoreDoneClient.clear();
            restored = false;
            clock = 0; phaseStart = 0; lastNs = System.nanoTime();
            beatIdx = 0; respawnWait = 0; settle = 0; lastBeat = false;
            frozenView = false;
            savedHide = mc.options.hideGui;
            phase = Phase.DEATH;
            fadeFromNs = 0; loopSound = null;
            buildFrames(mc);
            mc.options.hideGui = true;
            if (tier != Tier.SHORT) mc.getSoundManager().stop();           // the world goes silent
            if (tier == Tier.LOOP) loopSound = Cine.own(mc, "loop_break");
            if (scenePlan != null) {                                        // the camera goes around the body first; the screen presentation follows
                if (DeathSceneClient.play(mc, scenePlan, mc.player.getYRot())) { next(Phase.SCENE); Cine.play(mc, scenePlan.sound(), 1.0f, 1.0f); }
                else scenePlan = null;
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, false);
        }
    }

    /** Player skipped (ESC) or Recap's own skip. */
    public static void cancel(Minecraft mc) { if (phase != Phase.INACTIVE) release(mc, false); }

    private static void release(Minecraft mc, boolean completed) {
        if (phase == Phase.INACTIVE) return;
        phase = Phase.INACTIVE;
        frozenView = false;
        scenePlan = null;
        if (DirectorClient.playing()) DirectorClient.stop();          // skipped or interrupted during the scene: the camera goes back to the player
        if (!completed && loopSound != null) mc.getSoundManager().stop(loopSound);     // skipped: cut the long sound
        loopSound = null;
        try {
            mc.options.hideGui = savedHide;
            freeFrames(mc);
            RestoreDoneClient.clear();
            MemoryFrameRecorder.resume();
            if (deferredStopPlayback) RecapBridge.stopPlayback(mc);
            if (deferredSoundStop) RecapBridge.stopSounds(mc);
            // skipped while still dead: respawn anyway, a death screen must never be left behind a skip
            if (!completed && mc.player != null && mc.player.isDeadOrDying()) mc.player.respawn();
            if (ClientPlayNetworking.canSend(RbdAckPayload.TYPE)) ClientPlayNetworking.send(new RbdAckPayload(completed));
        } catch (Throwable t) {
            t.printStackTrace();
        }
        deferredStopPlayback = deferredSoundStop = false;
    }

    // ------------------------------------------------------------------ frozen images
    private static void buildFrames(Minecraft mc) {
        MemoryFrameRecorder.freeze();
        int count = MemoryFrameRecorder.frameCount();
        if (count == 0) return;
        try {
            if (tier == Tier.SHORT) { addFrame(mc, 0, 0f, 1f, 1280); return; }
            addFrame(mc, 0, 0f, 1f, 480);
            addFrame(mc, 0, 1f, 0.8f, 480);
            int n = Math.min(RbdTimeline.memoryCount(tier), count);
            for (int i = n - 1; i >= 0; i--) addFrame(mc, (int) ((long) i * (count - 1) / Math.max(1, n - 1)), 0.15f, 1f, 480);
            memories = n;
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] imagenes de la muerte: " + t);
        }
    }

    /** One captured frame, desaturated and darkened once on the CPU, as a texture. */
    private static void addFrame(Minecraft mc, int newestIndex, float grey, float light, int maxW) {
        try (NativeImage src = MemoryFrameRecorder.copyNewestFirst(newestIndex)) {
            if (src == null) return;
            frameW = Math.min(maxW, src.getWidth());
            frameH = Math.max(2, frameW * src.getHeight() / src.getWidth());
            NativeImage img = new NativeImage(frameW, frameH, false);
            for (int y = 0; y < frameH; y++) for (int x = 0; x < frameW; x++) {
                int c = src.getPixel(x * src.getWidth() / frameW, y * src.getHeight() / frameH);
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                int l = (r * 77 + g * 150 + b * 29) >> 8;
                r = (int) ((r + (l - r) * grey) * light);
                g = (int) ((g + (l - g) * grey) * light);
                b = (int) ((b + (l - b) * grey) * Math.min(1f, light * (1f + 0.12f * grey)));
                img.setPixel(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
            Identifier id = Cine.id("rbd_frame_" + frames.size());
            DynamicTexture tex = new DynamicTexture(() -> "ZeroCheckpoint return by death", img);
            mc.getTextureManager().register(id, tex);
            tex.upload();
            frames.add(id);
        }
    }

    private static void freeFrames(Minecraft mc) {
        for (Identifier id : frames) mc.getTextureManager().release(id);
        frames.clear();
        memories = 0;
    }

    // ------------------------------------------------------------------ clock / ticks
    private static void advance(Minecraft mc) {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNs) / 1e9);
        lastNs = now;
        if (!mc.isPaused()) clock += dt;
    }

    private static float elapsed() { return (float) (clock - phaseStart); }

    private static void next(Phase p) { phase = p; phaseStart = clock; }

    public static void lockInput(Minecraft mc) {
        if (phase == Phase.INACTIVE) return;
        // jump / sneak 3 times skips only the world scene. It must be read BEFORE the keys are released below: this runs ahead of DirectorClient's own check
        if (phase == Phase.SCENE && DirectorClient.pollSkip(mc) && elapsed() > 0.4f) { DirectorClient.stop(); DirectorClient.resetSkip(); }
        KeyMapping.releaseAll();
        if (frozenView && mc.player != null) { mc.player.setYRot(frozenYaw); mc.player.setXRot(frozenPitch); }
    }

    public static void tick(Minecraft mc) {
        if (phase == Phase.INACTIVE) return;
        try {
            if (mc.level == null || mc.player == null) { release(mc, false); return; }
            if (mc.screen instanceof PauseScreen || (clock > 0.3 && InputConstants.isKeyDown(mc.getWindow(), 256))) { release(mc, false); return; }   // ESC skips
            advance(mc);
            if (clock > RbdTimeline.HARD_MAX_S) { release(mc, false); return; }
            RecapBridge.endReplay(mc);
            heartbeats(mc);
            Boolean r = RestoreDoneClient.consumeRestoreResult();
            if (r != null) restored = true;
            float t = elapsed();
            switch (phase) {
                case SCENE -> {
                    // the vanilla death screen is not drawn meanwhile (DeathScreenHideMixin); it is NOT closed: Minecraft#setScreen(null) while dead opens a new one
                    // ends by itself, when the player skips it (jump / sneak 3 times) or at the safety limit
                    if (!DirectorClient.playing() || t > DeathScene.maxSceneS(scenePlan)) { if (DirectorClient.playing()) DirectorClient.stop(); scenePlan = null; next(Phase.DEATH); }
                }
                case DEATH -> {
                    if (t >= RbdTimeline.respawnAtS(tier)) askRespawn(mc);
                    if (t >= RbdTimeline.deathS(tier)) {
                        next(RbdTimeline.memoriesS(tier) > 0 ? Phase.MEMORIES : Phase.VOID);
                    }
                }
                case MEMORIES -> {
                    askRespawn(mc);
                    if (t >= RbdTimeline.memoriesS(tier)) next(Phase.VOID);
                }
                case VOID -> {
                    askRespawn(mc);
                    if (t > RbdTimeline.VOID_MAX_S) { release(mc, false); return; }
                    // SHORT does not wait for the whole restore: control as soon as the player is alive again
                    boolean back = (restored || tier == Tier.SHORT) && !mc.player.isDeadOrDying() && mc.level.hasChunkAt(mc.player.blockPosition());
                    settle = back ? settle + 1 : 0;
                    if (tier == Tier.SHORT) {
                        if (settle >= 4) { release(mc, true); fadeFromNs = System.nanoTime(); Cine.own(mc, "death_sfx"); }
                        return;
                    }
                    if (t >= RbdTimeline.voidMinS(tier) && settle >= 10) {
                        frozenYaw = mc.player.getYRot(); frozenPitch = mc.player.getXRot(); frozenView = true;
                        freeFrames(mc);
                        next(Phase.RETURN);
                        Cine.own(mc, "death_chime");
                        Cine.play(mc, "gasp", 0.5f, 1.0f);
                    }
                }
                case RETURN -> { if (t >= RbdTimeline.returnS(tier)) release(mc, true); }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, false);
        }
    }

    /** FULL / LOOP: the heart is heard from the hands on, through the memories and the black, until the eyes open. */
    private static void heartbeats(Minecraft mc) {
        float[] beats = RbdTimeline.beats(tier);
        if (beats.length == 0 || phase == Phase.RETURN || phase == Phase.VOID) return;
        float at = beatIdx < beats.length ? beats[beatIdx] : beats[beats.length - 1] + 0.9f * (beatIdx - beats.length + 1);
        if (clock < at) return;
        Cine.play(mc, "heartbeat", 1.0f, Math.max(0.85f, 1.0f - 0.02f * beatIdx));
        beatIdx++;
    }

    private static void askRespawn(Minecraft mc) {
        if (mc.player.isDeadOrDying() && --respawnWait <= 0) { mc.player.respawn(); respawnWait = 40; }
    }

    // ------------------------------------------------------------------ drawing (over the world and every screen)
    public static void render(Minecraft mc, GuiRenderState state) {
        if (phase == Phase.INACTIVE) {                                   // SHORT: the eyes open, input already free
            float k = fadeFromNs == 0 ? 1f : (System.nanoTime() - fadeFromNs) / 1e9f / RbdTimeline.SHORT_WAKE_S;
            if (k >= 1f) { fadeFromNs = 0; return; }
            int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
            GuiGraphics wake = new GuiGraphics(mc, state, 0, 0);
            SceneOverlay.eyelids(wake, sw, sh, RbdTimeline.wakeAperture(k * RbdTimeline.SHORT_WAKE_S));
            return;
        }
        try {
            advance(mc);
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
            float t = elapsed();
            switch (phase) {
                case SCENE -> {
                    SceneOverlay.vignette(g, w, h, 0.35f);
                    float veil = scenePlan == null ? 0f : DeathScene.fadeOut(t, DeathScene.totalS(scenePlan));
                    if (veil > 0f) g.fill(0, 0, w, h, ((int) (veil * 255f) << 24));          // fade to the black of the presentation
                }
                case DEATH -> death(g, w, h, t);
                case MEMORIES -> {
                    memories(g, w, h, t);
                    // the hands and the miasma stay, drawn back enough to leave the memory in view
                    float gone = 1f - RbdTimeline.smooth((t - (RbdTimeline.memoriesS(tier) - 1.1f)) / 0.7f);   // gone before the black
                    if (gone > 0f) shadows(g, w, h, gone * (1f - 0.25f * RbdTimeline.smooth(t / 0.6f)), 0.8f * gone, 0f);
                    if (!lastBeat && t >= RbdTimeline.memoriesS(tier) - 0.4f) { lastBeat = true; Cine.play(mc, "heartbeat", 1.0f, 0.85f); }
                }
                case VOID -> g.fill(0, 0, w, h, 0xFF000000);
                case RETURN -> {
                    SceneOverlay.vignette(g, w, h, RbdTimeline.returnVignette(tier, t));
                    SceneOverlay.eyelids(g, w, h, RbdTimeline.aperture(tier, t));
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, false);
        }
    }

    /**
     * The run flashing past: dim fragments that melt into each other, pushing forward, smeared outwards from the centre,
     * tinted deep green at first and rose/violet towards the end, inside a heavy vignette.
     */
    private static void memories(GuiGraphics g, int w, int h, float t) {
        g.fill(0, 0, w, h, 0xFF000000);
        int i = RbdTimeline.memoryIndex(tier, t, memories);
        if (i < 0 || 2 + i >= frames.size()) return;
        float u = RbdTimeline.memoryProgress(tier, t, memories);
        float warm = RbdTimeline.smooth((t / RbdTimeline.memoriesS(tier) - 0.38f) / 0.25f);
        int tint = mix(0x86B594, 0xE3AEDC, warm);
        int before = RbdTimeline.memoryIndex(tier, Math.max(0f, t - RbdTimeline.memoriesS(tier) / memories), memories);
        float in = before == i ? 1f : RbdTimeline.smooth(u / 0.4f);
        if (in < 1f && 2 + before < frames.size()) smear(g, w, h, 2 + before, 1.14f + 0.08f * u, 1f, tint);
        smear(g, w, h, 2 + i, 1.02f + 0.12f * u, in, tint);
        // coloured light leaking over the picture
        g.fillGradient(0, 0, w, h * 2 / 3, Cine.argb(0.22f * warm, 0xC0508C), 0);
        g.fillGradient(0, h / 3, w, h, 0, Cine.argb(0.20f, warm > 0.5f ? 0x2A2A70 : 0x14462A));
        SceneOverlay.vignette(g, w, h, 1f);
        SceneOverlay.vignette(g, w, h, 0.55f);
        g.fill(0, 0, w, h, Cine.argb(1f - 0.88f * RbdTimeline.memoryLight(tier, t), 0));
    }

    /** A frame plus fainter, larger copies of itself: a zoom blur from the centre. */
    private static void smear(GuiGraphics g, int w, int h, int idx, float zoom, float alpha, int tint) {
        frame(g, w, h, idx, zoom, 0, 0, alpha, tint);
        for (int k = 1; k <= 6; k++) frame(g, w, h, idx, zoom * (1f + 0.022f * k), 0, 0, alpha * (0.30f - 0.035f * k), tint);
    }

    private static int mix(int a, int b, float k) {
        int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k);
        int g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * k);
        return r << 16 | g << 8 | bl;
    }

    private static void death(GuiGraphics g, int w, int h, float t) {
        if (tier == Tier.SHORT) {                                         // only a blink over the frozen instant
            if (!frames.isEmpty()) frame(g, w, h, 0, 1f, 0, 0, 1f);
            SceneOverlay.eyelids(g, w, h, RbdTimeline.blinkClose(t));
            return;
        }
        float pulse = RbdTimeline.pulse(tier, t);
        float grey = RbdTimeline.grey(tier, t);
        g.fill(0, 0, w, h, 0xFF000000);
        if (!frames.isEmpty()) {
            float zoom = 1.02f + 0.04f * pulse;
            int dy = cause == Cause.FALL ? (int) (-h * 0.10f * RbdTimeline.smooth(t / 0.5f)) : 0;   // the ground rushes up
            if (cause == Cause.FALL) zoom += 0.2f * RbdTimeline.smooth(t / 0.5f);
            frame(g, w, h, 0, zoom, 0, dy, 1f);
            if (frames.size() >= 2) frame(g, w, h, 1, zoom, 0, dy, grey);
        }
        if (cause == Cause.DROWN) g.fill(0, 0, w, h, Cine.argb(0.35f, 0x0A3A55));
        if (cause == Cause.FIRE) {
            g.fillGradient(0, h * 2 / 3, w, h, 0x00FF5A10, Cine.argb(0.55f * (1f - grey * 0.5f), 0xFF5A10));
            g.fillGradient(0, 0, w, h / 5, Cine.argb(0.25f, 0xC02800), 0x00C02800);
        }
        SceneOverlay.vignette(g, w, h, 0.3f + 0.4f * grey + 0.3f * pulse);
        float black = RbdTimeline.black(tier, t);
        if (black > 0f) g.fill(0, 0, w, h, Cine.argb(black, 0));
        // over the black: the hands and the miasma carry on into the memories
        float reach = RbdTimeline.reach(tier, t);
        shadows(g, w, h, reach, Math.max(grey * 0.35f, reach), pulse);
    }

    private static void shadows(GuiGraphics g, int w, int h, float reach, float mist, float pulse) {
        sprites.clear();
        ShadowFx.miasma(sprites, w, h, (float) clock, mist);
        ShadowFx.hands(sprites, tier, w, h, (float) clock, reach, pulse, side());
        draw(g);
    }

    /** Screen angle (degrees) the hands come from (0 = from below): the side of the attacker; otherwise from below. */
    private static float side() { return cause == Cause.MOB ? fromYaw : 0f; }

    private static void draw(GuiGraphics g) {
        for (ShadowFx.Sprite s : sprites) {
            int[] size = ShadowFx.SIZE[s.tex()];
            g.pose().pushMatrix();
            g.pose().translate(s.px(), s.py());
            g.pose().rotate(s.angle());
            g.pose().translate(s.x(), s.y());
            g.pose().scale(s.w() / s.uw(), s.h() / s.vh());
            g.blit(RenderPipelines.GUI_TEXTURED, FX[s.tex()], 0, 0, s.u(), s.v(), s.uw(), s.vh(), s.uw(), s.vh(), size[0], size[1],
                    Cine.argb(s.alpha(), 0xFFFFFF));
            g.pose().popMatrix();
        }
    }

    private static void frame(GuiGraphics g, int w, int h, int idx, float zoom, int dx, int dy, float alpha) {
        frame(g, w, h, idx, zoom, dx, dy, alpha, 0xFFFFFF);
    }

    private static void frame(GuiGraphics g, int w, int h, int idx, float zoom, int dx, int dy, float alpha, int tint) {
        if (alpha <= 0.003f) return;
        int dw = (int) (w * zoom), dh = (int) (h * zoom);
        g.blit(RenderPipelines.GUI_TEXTURED, frames.get(idx), (w - dw) / 2 + dx, (h - dh) / 2 + dy, 0f, 0f, dw, dh,
                frameW, frameH, frameW, frameH, Cine.argb(alpha, tint));
    }
}
