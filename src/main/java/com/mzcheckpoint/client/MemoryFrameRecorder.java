package com.mzcheckpoint.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public final class MemoryFrameRecorder implements ClientModInitializer {

    private static final int MAX_FRAMES = 134;
    private static final int INTERVAL_TICKS = 2;
    private static final int MAX_WIDTH = 1280;
    private static final int MAX_HEIGHT = 720;

    private static final ArrayDeque<NativeImage> FRAMES = new ArrayDeque<>();

    private static int tickCounter;
    private static int diagnosticTickCounter;

    private static boolean captureInFlight;
    private static boolean frozen;
    private static int frozenIdleTicks;

    @Override
    public void onInitializeClient() {
        System.out.println("[ZeroCheckpoint] MemoryFrameRecorder inicializado");

        ClientTickEvents.END_CLIENT_TICK.register(
            MemoryFrameRecorder::tick
        );

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(MemoryFrameRecorder::resume));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            client.execute(MemoryFrameRecorder::clear);
        });
    }

    private static void tick(Minecraft client) {
        diagnosticTickCounter++;

        if (diagnosticTickCounter >= 100) {
            diagnosticTickCounter = 0;

            System.out.println(
                "[ZeroCheckpoint] Diagnóstico tick: frozen=" + frozen
                + ", level=" + (client.level != null)
                + ", player=" + (client.player != null)
                + ", muerto=" + (client.player != null && client.player.isDeadOrDying())
                + ", capturas=" + FRAMES.size()
            );
        }

        if (frozen && client.level != null && client.player != null && !client.player.isDeadOrDying()
            && !com.mzcheckpoint.client.cinematic.ReviveCinematic.isActive()) {
            if (++frozenIdleTicks >= 40) {
                System.out.println("[ZeroCheckpoint] Grabacion congelada sin cinematica activa: reanudando");
                resume();
            }
        } else {
            frozenIdleTicks = 0;
        }

        if (frozen || client.level == null || client.player == null) {
            return;
        }

        if (client.player.isDeadOrDying()) {
            return;
        }

        if (captureInFlight) {
            return;
        }

        tickCounter++;

        if (tickCounter < INTERVAL_TICKS) {
            return;
        }

        tickCounter = 0;
        capture(client);
    }

    private static void capture(Minecraft client) {
        RenderTarget target = client.getMainRenderTarget();

        if (target == null || target.width <= 0 || target.height <= 0) {
            return;
        }

        int factor = 1;

        for (int candidate = 2;
             candidate <= Math.min(target.width, target.height);
             candidate++) {

            if (target.width % candidate == 0
                && target.height % candidate == 0
                && target.width / candidate <= MAX_WIDTH
                && target.height / candidate <= MAX_HEIGHT) {

                factor = candidate;
                break;
            }
        }

        captureInFlight = true;

        try {
            Screenshot.takeScreenshot(target, factor, image -> {
                client.execute(() -> {
                    try {
                        if (frozen || client.level == null || client.player == null) {
                            image.close();
                            return;
                        }

                        NativeImage scaled = resize(image);

                        if (scaled != image) {
                            image.close();
                        }

                        FRAMES.addLast(scaled);

                        while (FRAMES.size() > MAX_FRAMES) {
                            FRAMES.removeFirst().close();
                        }

                    } catch (Throwable error) {
                        System.err.println(
                            "[ZeroCheckpoint] Error procesando captura: " + error
                        );

                        image.close();

                    } finally {
                        captureInFlight = false;
                    }
                });
            });

        } catch (Throwable error) {
            captureInFlight = false;

            System.err.println(
                "[ZeroCheckpoint] Error solicitando captura: " + error
            );
        }
    }

    private static NativeImage resize(NativeImage source) {
        int originalWidth = source.getWidth();
        int originalHeight = source.getHeight();

        double scale = Math.min(
            (double) MAX_WIDTH / originalWidth,
            (double) MAX_HEIGHT / originalHeight
        );

        int width = Math.max(1, (int) (originalWidth * scale));
        int height = Math.max(1, (int) (originalHeight * scale));

        if (width == originalWidth && height == originalHeight) {
            return source;
        }

        NativeImage result = new NativeImage(width, height, false);

        for (int y = 0; y < height; y++) {
            int sourceY = Math.min(
                originalHeight - 1,
                y * originalHeight / height
            );

            for (int x = 0; x < width; x++) {
                int sourceX = Math.min(
                    originalWidth - 1,
                    x * originalWidth / width
                );

                result.setPixel(
                    x,
                    y,
                    source.getPixel(sourceX, sourceY)
                );
            }
        }

        return result;
    }

    public static void freeze() {
        frozen = true;
        tickCounter = 0;

        System.out.println(
            "[ZeroCheckpoint] Capturas congeladas: " + FRAMES.size()
        );
    }

    public static void resume() {
        frozen = false;
        tickCounter = 0;

        System.out.println("[ZeroCheckpoint] Capturas reanudadas");
    }

    public static boolean isFrozen() {
        return frozen;
    }

    public static int frameCount() {
        return FRAMES.size();
    }

    public static NativeImage copyNewestFirst(int index) {
        if (index < 0 || index >= FRAMES.size()) {
            return null;
        }

        int current = 0;

        for (var iterator = FRAMES.descendingIterator();
             iterator.hasNext();) {

            NativeImage image = iterator.next();

            if (current == index) {
                NativeImage copy = new NativeImage(
                    image.format(),
                    image.getWidth(),
                    image.getHeight(),
                    false
                );

                copy.copyFrom(image);

                return copy;
            }

            current++;
        }

        return null;
    }

    public static List<NativeImage> createFrozenSnapshot() {
        frozen = true;
        tickCounter = 0;

        List<NativeImage> snapshot = new ArrayList<>(FRAMES.size());

        while (!FRAMES.isEmpty()) {
            snapshot.add(FRAMES.removeLast());
        }

        System.out.println(
            "[ZeroCheckpoint] Snapshot cinematografico: "
                + snapshot.size() + " imagenes"
        );

        return snapshot;
    }

    public static void closeSnapshot(List<NativeImage> snapshot) {
        if (snapshot == null) {
            return;
        }

        for (NativeImage image : snapshot) {
            if (image != null) {
                image.close();
            }
        }

        snapshot.clear();
    }

    public static void clear() {
        frozen = true;

        while (!FRAMES.isEmpty()) {
            FRAMES.removeFirst().close();
        }

        tickCounter = 0;
        diagnosticTickCounter = 0;
        captureInFlight = false;

        System.out.println("[ZeroCheckpoint] Buffer de capturas liberado");
    }
}
