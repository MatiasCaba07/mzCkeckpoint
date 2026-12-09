package com.mzcheckpoint.client.cinematic;

import java.util.List;
import java.util.Random;

import com.mojang.blaze3d.platform.NativeImage;
import com.mzcheckpoint.client.MemoryFrameRecorder;
import com.mzcheckpoint.client.RestoreDoneClient;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;

/**
 * Controller of the death / revive cinematic. It replaces the previous presentation completely.
 *
 *   MEMORIES (13.351 s)  random real captures of the match with the "return by death" look (MemoryReel)
 *   AWAIT                black until the server reports the restore and the player is back in the world
 *   SCENE    (6.4 s)     the REAL player model in third person: wide shot -> push-in -> face (CameraRig)
 *   BLINK    (1.8 s)     eyelids close, back to first person, eyelids open, control returned
 *
 * Every way out of the cinematic ends in {@link #release}, which gives the game back: camera, HUD, input,
 * recorder, textures, worker thread, Recap state. Cancelling never plays the third-person scene.
 *
 * Threading: everything here runs on the client thread (tick, render, mixins). The only other thread is the
 * image filter inside MemoryReel, which touches plain int arrays only.
 */
public final class ReviveCinematic {
    private ReviveCinematic() {}

    private enum Phase { INACTIVE, MEMORIES, AWAIT, SCENE, BLINK }

    private static Phase phase = Phase.INACTIVE;
    private static long startedAt, awaitStartedAt, sceneStartedAt, blinkStartedAt, completedAt;
    private static Boolean restoreResult;
    private static int settleTicks;

    private static MemoryReel reel;

    // scene state
    private static boolean faceFired, chimeStarted, recapTicking, swapDone, hudDone;
    private static long chimeAt;
    private static float frozenYaw, frozenPitch;
    private static boolean yawFrozen;

    // camera / HUD of the player, restored on every way out
    private static CameraType savedCamera;
    private static boolean savedHideGui;
    private static boolean cameraTaken;

    // Recap calls the mixins swallowed while the cinematic was running; they are replayed on the way out
    private static boolean deferredStopPlayback, deferredSoundStop;
    private static int audioTail;

    // ------------------------------------------------------------------ public state

    public static boolean isActive() { return phase != Phase.INACTIVE; }

    /** Recap's own renderer stays muted while we run, and for a short recovery window after a completed run. */
    public static boolean shouldHideRecapRenderer() {
        if (phase != Phase.INACTIVE) return true;
        return completedAt != 0L && System.nanoTime() - completedAt < CinematicTiming.RECAP_RENDER_MUTE_NS;
    }

    /** Camera: true while the camera must be detached so the real player model is drawn. */
    public static boolean wantsDetachedCamera() {
        return phase == Phase.SCENE || (phase == Phase.BLINK && !swapDone);
    }

    /** Camera: progress 0..1 of the third-person path, or -1 when the camera is not ours. */
    public static float sceneProgress() {
        if (phase == Phase.SCENE) {
            return CinematicTiming.clamp01((float) (System.nanoTime() - sceneStartedAt) / (float) CinematicTiming.SCENE_NS);
        }
        if (phase == Phase.BLINK && !swapDone) return 1f;
        return -1f;
    }

    public static float sceneYaw() { return frozenYaw; }

    // ------------------------------------------------------------------ Recap hooks (mixins)

    public static void noteDeferredStopPlayback() { deferredStopPlayback = true; }

    public static void noteDeferredSoundStop() { deferredSoundStop = true; }

    /** Called when Recap starts its death replay. Same legacy rule as before decides if the animation plays. */
    public static void onRecapDeathReplay(Minecraft mc) {
        // Repeated calls (Recap can start its replay more than once) must not restart a running cinematic
        // nor take a second, empty snapshot.
        if (phase != Phase.INACTIVE) {
            System.out.println("[ZeroCheckpoint] startDeathReplay repetido ignorado (cinematica en curso)");
            return;
        }
        if (MemoryFrameRecorder.isFrozen()) {
            // nothing owns the freeze while we are INACTIVE: it is stale (e.g. left by a previous world)
            MemoryFrameRecorder.resume();
        }
        if (MemoryFrameRecorder.frameCount() == 0) {
            System.out.println("[ZeroCheckpoint] Sin capturas disponibles: no se inicia la cinematica");
            return;
        }
        if (!RecapBridge.allowReplay()) {
            System.out.println("[ZeroCheckpoint] Cinematica omitida por la politica de muertes");
            return;
        }
        start(mc);
    }

    // ------------------------------------------------------------------ start / stop

    private static void start(Minecraft mc) {
        flushAudioTail(mc);
        RestoreDoneClient.clear();
        deferredStopPlayback = false;
        deferredSoundStop = false;
        completedAt = 0L;
        ReviveAudio.reset();

        List<NativeImage> frames = MemoryFrameRecorder.createFrozenSnapshot();
        if (frames == null || frames.isEmpty()) {
            MemoryFrameRecorder.closeSnapshot(frames);
            MemoryFrameRecorder.resume();
            System.out.println("[ZeroCheckpoint] No hay capturas para reproducir");
            return;
        }
        // the one and only random selection of the whole sequence
        reel = MemoryReel.open(mc, frames, new Random(System.nanoTime()));
        if (reel == null) {
            MemoryFrameRecorder.resume();
            return;
        }
        restoreResult = null;
        settleTicks = 0;
        faceFired = chimeStarted = recapTicking = swapDone = hudDone = false;
        yawFrozen = false;
        startedAt = System.nanoTime();
        phase = Phase.MEMORIES;
        System.out.println("[ZeroCheckpoint] Memoria: " + frames.size() + " capturas, " + reel.shotCount() + " planos");
    }

    /** The player cancelled (ESC / confirmed skip). No third-person scene. */
    public static void cancel(Minecraft mc) {
        if (phase == Phase.INACTIVE) return;
        System.out.println("[ZeroCheckpoint] Cinematica cancelada");
        release(mc, false, false);
    }

    /** Something went wrong: hand the whole game back, including Recap. */
    public static void abort(Minecraft mc, String reason) {
        if (phase == Phase.INACTIVE) return;
        System.err.println("[ZeroCheckpoint] Cinematica abortada: " + reason);
        release(mc, true, false);
    }

    private static void finish(Minecraft mc) {
        System.out.println("[ZeroCheckpoint] Escena final completada (restauracion=" + restoreResult + ")");
        release(mc, true, true);
    }

    /**
     * The single way out. Order matters: the phase goes to INACTIVE first so nothing of the cinematic can draw
     * or lock input afterwards, then every resource is returned.
     */
    private static void release(Minecraft mc, boolean forceRecap, boolean completed) {
        phase = Phase.INACTIVE;
        yawFrozen = false;
        closeReel(mc);
        restoreCamera(mc);
        restoreResult = null;
        RestoreDoneClient.clear();
        MemoryFrameRecorder.resume();

        if (completed) {
            completedAt = System.nanoTime();
            RecapBridge.markChimeHandled();
        } else {
            ReviveAudio.stopOwned(mc);
            if (ReviveAudio.chimePlayed()) RecapBridge.markChimeHandled();
        }

        boolean stopPlayback = forceRecap || deferredStopPlayback;
        boolean stopSounds = forceRecap || deferredSoundStop;
        deferredStopPlayback = false;
        deferredSoundStop = false;
        if (stopPlayback) {
            RecapBridge.stopTimeline();
            RecapBridge.stopPlayback(mc);
        }
        if (stopSounds) {
            if (completed) audioTail = CinematicTiming.AUDIO_TAIL_TICKS; // let the sigh / chime ring out
            else RecapBridge.stopSounds(mc);
        }
        if (!completed) flushAudioTail(mc);
    }

    private static void closeReel(Minecraft mc) {
        if (reel != null) {
            reel.close(mc);
            reel = null;
        }
    }

    private static void flushAudioTail(Minecraft mc) {
        if (audioTail > 0) {
            audioTail = 0;
            RecapBridge.stopSounds(mc);
        }
    }

    // ------------------------------------------------------------------ input lock (start of every tick)

    public static void lockInput(Minecraft mc) {
        if (phase == Phase.INACTIVE) return;
        try {
            KeyMapping.releaseAll();
            if (yawFrozen && mc.player != null) {
                mc.player.setYRot(frozenYaw);
                mc.player.setXRot(frozenPitch);
            }
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] bloqueo de controles: " + t);
        }
    }

    // ------------------------------------------------------------------ tick (end of every tick)

    public static void tick(Minecraft mc) {
        if (phase == Phase.INACTIVE) {
            if (audioTail > 0 && --audioTail == 0) RecapBridge.stopSounds(mc);
            return;
        }
        try {
            long now = System.nanoTime();
            if (mc.level == null || mc.player == null) { cancel(mc); return; }
            if (now - startedAt > CinematicTiming.HARD_TIMEOUT_NS) { abort(mc, "tiempo maximo"); return; }

            Boolean r = RestoreDoneClient.consumeRestoreResult();
            if (r != null) restoreResult = r;

            switch (phase) {
                case MEMORIES -> {
                    if (now - startedAt >= CinematicTiming.MEMORY_NS) {
                        closeReel(mc); // frees the textures and the captures as soon as they are not needed
                        awaitStartedAt = now;
                        settleTicks = 0;
                        phase = Phase.AWAIT;
                        System.out.println("[ZeroCheckpoint] Memoria reproducida; esperando restauracion");
                    }
                }
                case AWAIT -> tickAwait(mc, now);
                case SCENE -> tickScene(mc, now);
                case BLINK -> tickBlink(mc, now);
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            abort(mc, "error en tick: " + t);
        }
    }

    private static void tickAwait(Minecraft mc, long now) {
        if (now - awaitStartedAt > CinematicTiming.AWAIT_MAX_NS) { abort(mc, "sin respuesta de la restauracion"); return; }
        if (restoreResult == null || mc.player.isDeadOrDying()) return;
        settleTicks++;
        boolean chunkReady = mc.level.hasChunkAt(mc.player.blockPosition());
        if (settleTicks >= CinematicTiming.SETTLE_TICKS && (chunkReady || settleTicks > 60)) beginScene(mc, now);
    }

    private static void beginScene(Minecraft mc, long now) {
        takeCamera(mc);
        frozenYaw = mc.player.getYRot();
        frozenPitch = mc.player.getXRot();
        yawFrozen = true;
        sceneStartedAt = now;
        phase = Phase.SCENE;
        System.out.println("[ZeroCheckpoint] Restauracion lista (" + restoreResult + "); escena final en tercera persona");
    }

    private static void tickScene(Minecraft mc, long now) {
        if (mc.player.isDeadOrDying()) { cancel(mc); return; }
        float p = CinematicTiming.clamp01((float) (now - sceneStartedAt) / (float) CinematicTiming.SCENE_NS);
        audioStep(mc, now, p);
        if (p >= 1f) {
            blinkStartedAt = now;
            swapDone = false;
            hudDone = false;
            phase = Phase.BLINK;
        }
    }

    private static void tickBlink(Minecraft mc, long now) {
        if (mc.player.isDeadOrDying()) { cancel(mc); return; }
        audioStep(mc, now, 1f);
        float b = (now - blinkStartedAt) / 1e9f;
        if (!swapDone && b >= CinematicTiming.BLINK_SWAP_S) {
            // eyelids are closed: third person -> first person
            try { mc.options.setCameraType(savedCamera != null ? savedCamera : CameraType.FIRST_PERSON); }
            catch (Throwable t) { System.err.println("[ZeroCheckpoint] camara: " + t); }
            swapDone = true;
        }
        if (!hudDone && b >= CinematicTiming.BLINK_HUD_S) {
            try { mc.options.hideGui = savedHideGui; }
            catch (Throwable t) { System.err.println("[ZeroCheckpoint] hud: " + t); }
            hudDone = true;
        }
        if (now - blinkStartedAt >= CinematicTiming.BLINK_NS) finish(mc);
    }

    /** The audio of the final moment, driven by the face close-up (see ReviveAudio). */
    private static void audioStep(Minecraft mc, long now, float p) {
        if (!faceFired && p >= CameraRig.FACE_AT) {
            faceFired = true;
            recapTicking = true;
            chimeAt = now + (long) (CinematicTiming.CHIME_DELAY_S * 1e9f);
            System.out.println("[ZeroCheckpoint] Plano del rostro: suspiro / revivir");
        }
        if (recapTicking) RecapBridge.tickSounds(mc);
        if (faceFired && !chimeStarted && now >= chimeAt) {
            chimeStarted = true;
            ReviveAudio.playChime(mc);
        }
    }

    // ------------------------------------------------------------------ camera / HUD of the player

    private static void takeCamera(Minecraft mc) {
        try {
            if (!cameraTaken) {
                savedCamera = mc.options.getCameraType();
                savedHideGui = mc.options.hideGui;
                cameraTaken = true;
            }
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = true;
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] camara: " + t);
        }
    }

    private static void restoreCamera(Minecraft mc) {
        if (!cameraTaken || mc == null) return;
        try {
            if (!swapDone) mc.options.setCameraType(savedCamera != null ? savedCamera : CameraType.FIRST_PERSON);
            if (!hudDone) mc.options.hideGui = savedHideGui;
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] camara: " + t);
        }
        cameraTaken = false;
        swapDone = false;
        hudDone = false;
    }

    // ------------------------------------------------------------------ render

    /** Called right before the GUI is rendered, on top of the world and of every screen. */
    public static void render(Minecraft mc, GuiRenderState state) {
        if (phase == Phase.INACTIVE) return;
        try {
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();
            GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
            long now = System.nanoTime();
            switch (phase) {
                case MEMORIES -> {
                    if (reel != null) reel.render(g, w, h, now - startedAt);
                    else g.fill(0, 0, w, h, 0xFF000000);
                }
                case AWAIT -> g.fill(0, 0, w, h, 0xFF000000);
                case SCENE -> {
                    long el = now - sceneStartedAt;
                    SceneOverlay.renderScene(g, w, h, CinematicTiming.clamp01((float) el / (float) CinematicTiming.SCENE_NS), el);
                }
                case BLINK -> {
                    long bl = now - blinkStartedAt;
                    float b = bl / 1e9f;
                    if (!swapDone) SceneOverlay.renderScene(g, w, h, 1f, CinematicTiming.SCENE_NS + bl);
                    else SceneOverlay.vignette(g, w, h, 0.45f * (1f - CinematicTiming.smooth((b - 0.9f) / 0.9f)));
                    SceneOverlay.eyelids(g, w, h, CinematicTiming.aperture(b));
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            abort(mc, "error de renderizado: " + t);
        }
    }
}
