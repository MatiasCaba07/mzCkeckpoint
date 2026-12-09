package com.mzcheckpoint.client.cinematic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.mojang.blaze3d.platform.NativeImage;
import com.mzcheckpoint.client.MemoryFrameRecorder;
import com.mzcheckpoint.client.ReviveFilter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Phase 1: the memories. Owns the frozen snapshot of real captures, the two textures the shots are
 * dissolved between, and the worker thread that applies the look. Everything it allocates is released
 * by {@link #close(Minecraft)}, which is idempotent.
 *
 * The selection (which captures, in which order) is made once in {@link MemorySelector#plan}.
 */
final class MemoryReel {
    private static final Identifier[] IDS = {
        Identifier.fromNamespaceAndPath("mzcheckpoint", "memory_reel_a"),
        Identifier.fromNamespaceAndPath("mzcheckpoint", "memory_reel_b")
    };
    private static final int WORK_W = 480;

    private final DynamicTexture[] tex = new DynamicTexture[2];
    private final int[] slotShot = {-1, -1};
    private final int workW, workH;
    private final List<MemorySelector.Shot> shots;
    private final List<Future<int[]>> results = new ArrayList<>();
    private List<NativeImage> snapshot;
    private ExecutorService pool;
    private int cursor;
    private boolean closed;

    private MemoryReel(List<NativeImage> snapshot, int workW, int workH, List<MemorySelector.Shot> shots) {
        this.snapshot = snapshot;
        this.workW = workW;
        this.workH = workH;
        this.shots = shots;
        for (int i = 0; i < shots.size(); i++) results.add(null);
    }

    /** Takes ownership of {@code frames}. Returns null (after releasing everything) when it cannot start. */
    static MemoryReel open(Minecraft mc, List<NativeImage> frames, Random rng) {
        MemoryReel reel = null;
        try {
            int ww = Math.max(1, mc.getWindow().getWidth());
            int wh = Math.max(1, mc.getWindow().getHeight());
            // the work texture has the aspect of the window, so the picture is never stretched
            int workH = Math.max(135, Math.min(640, Math.round(WORK_W * (float) wh / ww)));
            reel = new MemoryReel(frames, WORK_W, workH, MemorySelector.plan(frames.size(), CinematicTiming.MEMORY_NS, rng));
            if (reel.shots.isEmpty()) throw new IllegalStateException("plan vacio");
            reel.createTextures(mc);
            return reel;
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] No se pudo iniciar la memoria: " + t);
            if (reel != null) reel.close(mc); else MemoryFrameRecorder.closeSnapshot(frames);
            return null;
        }
    }

    int shotCount() { return shots.size(); }

    private void createTextures(Minecraft mc) {
        for (int k = 0; k < 2; k++) {
            final int slot = k;
            NativeImage img = new NativeImage(workW, workH, true);
            DynamicTexture t = new DynamicTexture(() -> "ZeroCheckpoint memory reel " + slot, img);
            try {
                mc.getTextureManager().register(IDS[k], t);
            } catch (Throwable e) {
                t.close();
                throw e;
            }
            tex[k] = t;
        }
    }

    // ------------------------------------------------------------------ frame preparation

    /** Downscales one capture to the work size with a centred "cover" crop (no stretching). Main thread only. */
    private int[] workOf(int index) {
        int[] w = new int[workW * workH];
        NativeImage img = (snapshot != null && index >= 0 && index < snapshot.size()) ? snapshot.get(index) : null;
        if (img == null) return w;
        int sw = img.getWidth(), sh = img.getHeight();
        float target = (float) workW / workH, src = (float) sw / sh;
        float cw = sw, ch = sh;
        if (src > target) cw = sh * target; else ch = sw / target;
        float ox = (sw - cw) / 2f, oy = (sh - ch) / 2f;
        for (int y = 0; y < workH; y++) {
            int sy = Math.max(0, Math.min(sh - 1, (int) (oy + (y + 0.5f) * ch / workH)));
            for (int x = 0; x < workW; x++) {
                int sx = Math.max(0, Math.min(sw - 1, (int) (ox + (x + 0.5f) * cw / workW)));
                w[y * workW + x] = img.getPixel(sx, sy);
            }
        }
        return w;
    }

    private void prefetch(int i) {
        if (closed || i < 0 || i >= shots.size() || results.get(i) != null) return;
        MemorySelector.Shot s = shots.get(i);
        final int[] a = workOf(s.frame);
        final int[] b = (s.look.second > 0f) ? workOf(s.ghost) : null;
        final ReviveFilter.Look look = s.look;
        final int w = workW, h = workH;
        if (pool == null) {
            pool = Executors.newSingleThreadExecutor(run -> {
                Thread th = new Thread(run, "mzcheckpoint-memory-filter");
                th.setDaemon(true);
                return th;
            });
        }
        results.set(i, pool.submit(() -> {
            int[] out = new int[w * h];
            ReviveFilter.apply(a, b, w, h, look, out);
            return out;
        }));
    }

    private void uploadIfReady(int i) {
        if (i < 0 || i >= shots.size()) return;
        int slot = i & 1;
        if (slotShot[slot] == i || tex[slot] == null) return;
        Future<int[]> f = results.get(i);
        if (f == null || !f.isDone()) return;
        try {
            int[] px = f.get();
            NativeImage img = tex[slot].getPixels();
            for (int y = 0; y < workH; y++) for (int x = 0; x < workW; x++) img.setPixel(x, y, px[y * workW + x]);
            tex[slot].upload();
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] filtro: " + t);
        }
        slotShot[slot] = i; // even on failure: never retry every frame
    }

    private boolean ready(int i) {
        return i >= 0 && i < shots.size() && slotShot[i & 1] == i;
    }

    // ------------------------------------------------------------------ drawing

    /** Draws the whole memory frame (images + exposure) for {@code elNs} nanoseconds into the sequence. */
    void render(GuiGraphics g, int w, int h, long elNs) {
        g.fill(0, 0, w, h, 0xFF000000);
        if (closed || shots.isEmpty()) return;

        while (cursor + 1 < shots.size() && elNs >= shots.get(cursor + 1).startNs) cursor++;
        for (int k = 0; k < 4; k++) prefetch(cursor + k);
        uploadIfReady(cursor);
        uploadIfReady(cursor + 1);

        MemorySelector.Shot cur = shots.get(cursor);
        int base = ready(cursor) ? cursor : (ready(cursor - 1) ? cursor - 1 : -1);
        if (base >= 0) drawShot(g, w, h, base, elNs, 255);

        // dissolve into the next shot: it ends exactly when the next shot starts
        if (cursor + 1 < shots.size()) {
            MemorySelector.Shot nx = shots.get(cursor + 1);
            long winStart = nx.startNs - nx.fadeInNs;
            if (nx.fadeInNs > 0 && elNs >= winStart && ready(cursor + 1)) {
                float a = CinematicTiming.smooth((float) (elNs - winStart) / (float) nx.fadeInNs);
                drawShot(g, w, h, cursor + 1, elNs, (int) (a * 255f));
            }
        }

        // exposure: global envelope of the reference, sinking a little at the end of each shot
        float u = CinematicTiming.clamp01((float) (elNs - cur.startNs) / (float) cur.durNs);
        float env = CinematicTiming.envelope(elNs / 1e9f);
        float exposure = env * (1f - cur.flicker * CinematicTiming.smooth((u - 0.5f) / 0.5f));
        float dark = 1f - Math.min(1f, exposure);
        if (dark > 0.003f) g.fill(0, 0, w, h, ((int) (dark * 255f) << 24));

        // pale flash on some cuts (the reference spikes in brightness on a few cuts)
        float kick = cur.kick * 0.20f * (float) Math.pow(Math.max(0f, 1f - u / 0.14f), 2) * Math.min(1f, env * 2f);
        if (kick > 0.01f) g.fill(0, 0, w, h, ((int) (kick * 255f) << 24) | 0x00DDE8FF);
    }

    private void drawShot(GuiGraphics g, int w, int h, int idx, long elNs, int alpha) {
        if (alpha <= 0) return;
        MemorySelector.Shot s = shots.get(idx);
        float u = CinematicTiming.clamp01((float) (elNs - s.startNs) / (float) s.durNs);
        float punch = (1f - u) * (1f - u) * (1f - u) * s.punch;
        float zoom = 1f + (s.pushIn ? s.zoomAmt * u : s.zoomAmt * (1f - u)) + punch;

        // cover-fit the work texture into the window (crop, never stretch), then zoom around the blur centre
        float ta = (float) workW / workH, wa = (float) w / h;
        float rw, rh;
        if (wa > ta) { rw = workW; rh = workW / wa; } else { rh = workH; rw = workH * wa; }
        int irw = Math.max(8, Math.min(workW, (int) (rw / zoom)));
        int irh = Math.max(8, Math.min(workH, (int) (rh / zoom)));
        float u0 = Math.max(0f, Math.min(workW - irw, s.look.cx * workW - irw / 2f));
        float v0 = Math.max(0f, Math.min(workH - irh, s.look.cy * workH - irh / 2f));
        int color = (Math.min(255, alpha) << 24) | 0x00FFFFFF;
        g.blit(RenderPipelines.GUI_TEXTURED, IDS[idx & 1], 0, 0, u0, v0, w, h, irw, irh, workW, workH, color);
    }

    // ------------------------------------------------------------------ release

    void close(Minecraft mc) {
        if (closed) return;
        closed = true;
        if (pool != null) { pool.shutdownNow(); pool = null; }
        for (int k = 0; k < 2; k++) {
            if (tex[k] != null) {
                try { mc.getTextureManager().release(IDS[k]); } catch (Throwable ignored) { }
                tex[k] = null;
            }
        }
        results.clear();
        MemoryFrameRecorder.closeSnapshot(snapshot);
        snapshot = null;
    }
}
