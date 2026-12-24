package com.mzcheckpoint.client.video;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mzcheckpoint.cinematic.VideoShot;
import com.mzcheckpoint.cinematic.ViewMath;
import com.mzcheckpoint.client.MemoryFrameRecorder;
import com.mzcheckpoint.client.cinematic.GardenExitClient;
import com.mzcheckpoint.client.cinematic.GardenIntroClient;
import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import com.mzcheckpoint.client.cinematic.SceneClient;
import com.mzcheckpoint.echidna.EchidnaEntity;
import com.mzcheckpoint.garden.GardenService;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * PROTOTIPO (no reemplaza la entrada al Jardin). Comando del cliente, solo dentro del Jardin:
 *   /zerovideo          filma 48 fotogramas al ritmo de 24 FPS (el mundo se mueve a velocidad real) y los reproduce
 *   /zerovideo rapido   filma un fotograma por cada imagen que dibuja el juego (mide el costo de generacion)
 *   /zerovideo repetir  vuelve a reproducir el ultimo
 *   /zerovideo borrar   libera la memoria
 * Filmacion: el mundo se dibuja normal, con la camara de {@link VideoShot}; la imagen se copia ANTES de dibujar la interfaz
 * (GardenVideoCaptureMixin), asi que el telon negro, el HUD y la pantalla F3 no pueden salir en los fotogramas.
 * El actor es el jugador real dibujado por el juego. No envia nada al servidor salvo el giro normal de su cabeza.
 */
public final class GardenVideoClient implements ClientModInitializer {
    private enum Phase { IDLE, WARMUP, RECORDING, PLAYING }

    private static final int MAX_W = 960, MAX_H = 540, WARMUP_RENDERS = 20;
    private static final long TIMEOUT_NS = 30_000_000_000L;
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "video_frame");

    private static Phase phase = Phase.IDLE;
    private static boolean requested, fast, wasFrozen, savedHide, cameraTaken;
    private static CameraType savedCamera;
    private static float savedYaw, savedPitch, savedHeadYaw, savedBodyYaw;
    private static Vec3 eye = Vec3.ZERO, echEye = Vec3.ZERO;

    private static final NativeImage[] frames = new NativeImage[VideoShot.FRAMES];
    private static DynamicTexture texture;
    private static int generation, warmup, nextFrame, armed = -1, received, targetW, targetH, frameW, frameH, shown = -1;

    // ------------------------------------------------------------------ medidas
    private static long requestNs, firstCaptureNs, lastCaptureNs, readyNs, playNs, maxGapNs, latencyNs, mainThreadNs, heapBefore, heapPeak;
    private static final long[] askedNs = new long[VideoShot.FRAMES];
    private static int renders, playRenders, playShown;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(ClientCommandManager.literal("zerovideo")
            .executes(c -> request(false))
            .then(ClientCommandManager.literal("rapido").executes(c -> request(true)))
            .then(ClientCommandManager.literal("repetir").executes(c -> replay()))
            .then(ClientCommandManager.literal("borrar").executes(c -> { stop(Minecraft.getInstance()); free(); return 1; }))));
        ClientTickEvents.START_CLIENT_TICK.register(mc -> { if (phase != Phase.IDLE) KeyMapping.releaseAll(); });
        ClientTickEvents.END_CLIENT_TICK.register(GardenVideoClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> { requested = false; stop(client); free(); }));
    }

    private static int request(boolean rapid) {
        if (phase == Phase.IDLE) { requested = true; fast = rapid; replayOnly = false; }   // empieza cuando se cierre el chat
        return 1;
    }

    private static int replay() {
        if (phase != Phase.IDLE || received < VideoShot.FRAMES) { say(Minecraft.getInstance(), "No hay un video listo."); return 0; }
        requested = true; fast = false; replayOnly = true;
        return 1;
    }

    private static boolean replayOnly;

    private static void say(Minecraft mc, String text) {
        System.out.println("[zerovideo] " + text);
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[zerovideo] " + text), false);
    }

    private static boolean otherCinematic() {
        return ReviveCinematic.isActive() || GardenIntroClient.isActive() || GardenExitClient.isActive() || SceneClient.active();
    }

    // ------------------------------------------------------------------ inicio y fin
    private static void start(Minecraft mc) {
        if (otherCinematic()) { say(mc, "Hay otra cinematica en curso."); return; }
        boolean replayNow = replayOnly; replayOnly = false;
        if (!replayNow) {
            if (!mc.level.dimension().equals(GardenService.DIM)) { say(mc, "Solo funciona dentro del Jardin de Echidna."); return; }
            if (mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES) || mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_BORDERS)) {
                say(mc, "Desactiva las cajas de colision (F3+B) y los bordes de chunk (F3+G) antes de filmar."); return;
            }
            List<EchidnaEntity> found = mc.level.getEntitiesOfClass(EchidnaEntity.class, mc.player.getBoundingBox().inflate(14));
            if (found.isEmpty()) { say(mc, "Acercate a Echidna."); return; }
            eye = mc.player.getEyePosition(1f);
            echEye = found.get(0).getEyePosition(1f);
            free();
            requestNs = System.nanoTime();
            firstCaptureNs = lastCaptureNs = readyNs = maxGapNs = latencyNs = mainThreadNs = 0;
            heapBefore = heapPeak = heap();
            warmup = nextFrame = received = renders = 0;
            armed = -1;
            targetW = mc.getMainRenderTarget().width; targetH = mc.getMainRenderTarget().height;
        }
        savedCamera = mc.options.getCameraType(); savedHide = mc.options.hideGui;
        savedYaw = mc.player.getYRot(); savedPitch = mc.player.getXRot(); savedHeadYaw = mc.player.yHeadRot; savedBodyYaw = mc.player.yBodyRot;
        cameraTaken = true;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.hideGui = true;
        wasFrozen = MemoryFrameRecorder.isFrozen();
        generation++;
        if (replayNow) beginPlayback(mc); else phase = Phase.WARMUP;
    }

    /** Unica salida: devuelve camara, HUD, rotacion y la grabadora de recuerdos. */
    private static void stop(Minecraft mc) {
        if (!cameraTaken) return;
        cameraTaken = false;
        phase = Phase.IDLE;
        generation++;                     // las capturas en vuelo se descartan
        armed = -1;
        mc.options.setCameraType(savedCamera);
        mc.options.hideGui = savedHide;
        restoreRotation(mc);
        if (!wasFrozen) MemoryFrameRecorder.resume();
    }

    private static void restoreRotation(Minecraft mc) {
        if (mc.player == null) return;
        mc.player.setYRot(savedYaw); mc.player.setXRot(savedPitch);
        mc.player.yRotO = savedYaw; mc.player.xRotO = savedPitch;
        mc.player.yHeadRot = mc.player.yHeadRotO = savedHeadYaw;
        mc.player.yBodyRot = mc.player.yBodyRotO = savedBodyYaw;
    }

    private static void cancel(Minecraft mc, String why) {
        boolean recording = phase != Phase.PLAYING;
        stop(mc);
        if (recording) free();
        say(mc, "Cancelado: " + why);
    }

    private static void free() {
        for (int i = 0; i < frames.length; i++) if (frames[i] != null) { frames[i].close(); frames[i] = null; }
        received = 0;
        if (texture != null) { Minecraft.getInstance().getTextureManager().release(TEXTURE); texture = null; }
    }

    private static void tick(Minecraft mc) {
        if (requested && mc.screen == null && mc.player != null && mc.level != null) {
            requested = false;
            try { start(mc); } catch (Throwable t) { t.printStackTrace(); cancel(mc, t.toString()); }
        }
        if (phase == Phase.IDLE) return;
        // Que el recuerdo de Return by Death no grabe el telon (la grabadora se reanuda sola a los 2 s: se vuelve a congelar).
        if (!MemoryFrameRecorder.isFrozen()) MemoryFrameRecorder.freeze();
        if (mc.player == null || mc.level == null || mc.player.isDeadOrDying()) { cancel(mc, "el jugador no esta disponible"); return; }
        if (otherCinematic()) { cancel(mc, "empezo otra cinematica"); return; }
        if (mc.screen != null) { cancel(mc, "se abrio un menu"); return; }
        if (phase != Phase.PLAYING) {
            if (!mc.level.dimension().equals(GardenService.DIM)) { cancel(mc, "saliste del Jardin"); return; }
            if (System.nanoTime() - requestNs > TIMEOUT_NS) { cancel(mc, "la filmacion tardo mas de 30 s"); return; }
        }
    }

    // ------------------------------------------------------------------ camara (GardenVideoCameraMixin)
    public static boolean filming() { return phase == Phase.WARMUP || phase == Phase.RECORDING; }

    /** Se llama una vez por imagen dibujada. Decide que fotograma es y posa al jugador; pos = x,y,z; rot = yaw,pitch. */
    public static boolean cameraPose(double[] pos, float[] rot) {
        Minecraft mc = Minecraft.getInstance();
        if (!filming() || mc.player == null || mc.level == null) return false;
        int n = Math.min(nextFrame, VideoShot.FRAMES - 1);
        armed = -1;
        renders++;
        if (phase == Phase.WARMUP) {
            if (++warmup > WARMUP_RENDERS) phase = Phase.RECORDING;          // chunks y particulas listos en la primera pose
        } else if (nextFrame < VideoShot.FRAMES) {
            long now = System.nanoTime();
            if (fast || firstCaptureNs == 0 || now - firstCaptureNs >= nextFrame * 1_000_000_000L / VideoShot.FPS) armed = nextFrame;
        }
        VideoShot.Frame f = new VideoShot.Frame();
        VideoShot.frame(n, eye.x, eye.y, eye.z, echEye.x, echEye.y, echEye.z, f);

        mc.player.setYRot(f.headYaw); mc.player.setXRot(f.headPitch);
        mc.player.yRotO = f.headYaw; mc.player.xRotO = f.headPitch;
        mc.player.yHeadRot = mc.player.yHeadRotO = f.headYaw;
        mc.player.yBodyRot = mc.player.yBodyRotO = ViewMath.yawTo(eye.x, eye.z, echEye.x, echEye.z);

        Vec3 want = new Vec3(f.camX, f.camY, f.camZ);
        var hit = mc.level.clip(new ClipContext(eye, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.MISS) want = eye.add(hit.getLocation().subtract(eye).scale(0.85));
        pos[0] = want.x; pos[1] = want.y; pos[2] = want.z;
        rot[0] = ViewMath.yawTo(want.x, want.z, f.lookX, f.lookZ);
        rot[1] = ViewMath.pitchTo(want.x, want.y, want.z, f.lookX, f.lookY, f.lookZ);
        return true;
    }

    // ------------------------------------------------------------------ captura y telon (GardenVideoCaptureMixin)
    /** El mundo ya esta dibujado y la interfaz todavia no. */
    public static void beforeGui(Minecraft mc, GuiRenderState state) {
        if (phase == Phase.IDLE) return;
        try {
            if (filming()) {
                if (armed >= 0) capture(mc, armed);
                armed = -1;
                if (phase != Phase.IDLE) curtain(mc, state);
            } else {
                play(mc, state);
            }
        } catch (Throwable t) {
            t.printStackTrace();
            cancel(mc, t.toString());
        }
    }

    private static void capture(Minecraft mc, int n) {
        RenderTarget target = mc.getMainRenderTarget();
        if (target.width != targetW || target.height != targetH) { cancel(mc, "cambio el tamano de la ventana"); return; }
        int factor = 1;
        for (int c = 2; c <= 8; c++) if (targetW % c == 0 && targetH % c == 0 && targetW / c >= MAX_W && targetH / c >= MAX_H) factor = c;
        long now = System.nanoTime();
        if (firstCaptureNs == 0) firstCaptureNs = now; else maxGapNs = Math.max(maxGapNs, now - lastCaptureNs);
        lastCaptureNs = askedNs[n] = now;
        nextFrame = n + 1;
        int token = generation;
        Screenshot.takeScreenshot(target, factor, image -> mc.execute(() -> receive(mc, token, n, image)));
        mainThreadNs += System.nanoTime() - now;
    }

    private static void receive(Minecraft mc, int token, int n, NativeImage image) {
        if (token != generation || !filming() || frames[n] != null) { image.close(); return; }
        long t0 = System.nanoTime();
        latencyNs += t0 - askedNs[n];
        double scale = Math.min(1.0, Math.min((double) MAX_W / image.getWidth(), (double) MAX_H / image.getHeight()));
        if (scale < 1.0) {
            int w = (int) (image.getWidth() * scale), h = (int) (image.getHeight() * scale);
            NativeImage small = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) small.setPixel(x, y, image.getPixel(x * image.getWidth() / w, y * image.getHeight() / h));
            image.close();
            image = small;
        }
        frames[n] = image;
        frameW = image.getWidth(); frameH = image.getHeight();
        heapPeak = Math.max(heapPeak, heap());
        mainThreadNs += System.nanoTime() - t0;
        if (++received == VideoShot.FRAMES) {
            readyNs = System.nanoTime();
            restoreRotation(mc);
            report(mc);
            beginPlayback(mc);
        }
    }

    private static void curtain(Minecraft mc, GuiRenderState state) {
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
        g.fill(0, 0, w, h, 0xFF000000);
        g.drawCenteredString(mc.font, "Filmando " + received + "/" + VideoShot.FRAMES, w / 2, h / 2 - 4, 0xFF9FC4FF);
    }

    // ------------------------------------------------------------------ reproduccion
    private static void beginPlayback(Minecraft mc) {
        if (texture == null) {
            texture = new DynamicTexture(() -> "zerovideo", new NativeImage(frameW, frameH, false));
            mc.getTextureManager().register(TEXTURE, texture);
        }
        phase = Phase.PLAYING;
        playNs = 0; shown = -1; playRenders = playShown = 0;
    }

    private static void play(Minecraft mc, GuiRenderState state) {
        long now = System.nanoTime();
        if (playNs == 0) playNs = now;
        int n = (int) ((now - playNs) * VideoShot.FPS / 1_000_000_000L);
        if (n >= VideoShot.FRAMES) {
            double secs = (now - playNs) / 1e9;
            int renderCount = playRenders, distinct = playShown;
            stop(mc);
            say(mc, String.format(Locale.ROOT, "Reproduccion: %.2f s, %d/%d fotogramas mostrados, juego a %.0f FPS.", secs, distinct, VideoShot.FRAMES, renderCount / secs));
            return;
        }
        playRenders++;
        if (n != shown) {
            texture.getPixels().copyFrom(frames[n]);
            texture.upload();
            shown = n;
            playShown++;
        }
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        double s = Math.min((double) w / frameW, (double) h / frameH);
        int dw = (int) Math.ceil(frameW * s), dh = (int) Math.ceil(frameH * s);
        GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
        g.fill(0, 0, w, h, 0xFF000000);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, (w - dw) / 2, (h - dh) / 2, 0f, 0f, dw, dh, frameW, frameH, frameW, frameH, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------------ informe y exportacion
    private static long heap() { Runtime r = Runtime.getRuntime(); return r.totalMemory() - r.freeMemory(); }

    private static void report(Minecraft mc) {
        double total = (readyNs - requestNs) / 1e9, capture = (readyNs - firstCaptureNs) / 1e9, mb = 1024.0 * 1024.0;
        String head = String.format(Locale.ROOT,
            "Prototipo de video (%s)%nVentana %dx%d, fotogramas %dx%d%nGeneracion total: %.2f s (preparacion %.2f s + filmacion %.2f s)%n"
            + "Juego durante la filmacion: %.0f FPS. Mayor hueco entre capturas: %.0f ms%nRetraso medio de lectura de la GPU: %.0f ms. Hilo principal en captura: %.0f ms%n"
            + "Memoria de fotogramas (fuera del heap): %.1f MB%nHeap de Java: %.0f MB antes, pico %.0f MB%n",
            fast ? "rapido" : "a 24 FPS", targetW, targetH, frameW, frameH, total, (firstCaptureNs - requestNs) / 1e9, capture,
            renders / total, maxGapNs / 1e6, latencyNs / 1e6 / VideoShot.FRAMES, mainThreadNs / 1e6,
            frameW * (double) frameH * 4 * VideoShot.FRAMES / mb, heapBefore / mb, heapPeak / mb);
        say(mc, String.format(Locale.ROOT, "Listo en %.2f s. Memoria de fotogramas: %.1f MB.", total, frameW * (double) frameH * 4 * VideoShot.FRAMES / mb));

        // copia de los pixeles en el hilo del juego; comprimir y escribir va en un hilo aparte
        final int w = frameW, h = frameH;
        final int[][] copy = new int[VideoShot.FRAMES][w * h];
        for (int i = 0; i < VideoShot.FRAMES; i++) for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) copy[i][y * w + x] = frames[i].getPixel(x, y);
        Path dir = mc.gameDirectory.toPath().resolve("zerovideo").resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")));
        Thread worker = new Thread(() -> export(mc, dir, head, copy, w, h), "zerovideo-export");
        worker.setDaemon(true);
        worker.start();
    }

    private static void export(Minecraft mc, Path dir, String head, int[][] copy, int w, int h) {
        try {
            Files.createDirectories(dir);
            long jpegBytes = 0, encodeNs = 0, decodeNs = 0;
            for (int i = 0; i < copy.length; i++) {
                BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                img.setRGB(0, 0, w, h, copy[i], 0, w);
                File png = dir.resolve(String.format(Locale.ROOT, "f%03d.png", i)).toFile();
                ImageIO.write(img, "png", png);
                long t0 = System.nanoTime();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(img, "jpg", out);
                long t1 = System.nanoTime();
                ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
                decodeNs += System.nanoTime() - t1;
                encodeNs += t1 - t0;
                jpegBytes += out.size();
            }
            String jpeg = String.format(Locale.ROOT, "Prueba de compresion JPEG: %.1f MB en total, %.1f ms por fotograma al comprimir, %.1f ms al descomprimir%n",
                jpegBytes / 1048576.0, encodeNs / 1e6 / copy.length, decodeNs / 1e6 / copy.length);
            Files.writeString(dir.resolve("informe.txt"), head + jpeg);
            mc.execute(() -> say(mc, "Informe y fotogramas guardados en zerovideo/" + dir.getFileName()));
        } catch (Throwable t) {
            t.printStackTrace();
            mc.execute(() -> say(mc, "No se pudo exportar: " + t));
        }
    }
}
