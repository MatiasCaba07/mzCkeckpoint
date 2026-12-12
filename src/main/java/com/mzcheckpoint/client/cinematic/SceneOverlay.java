package com.mzcheckpoint.client.cinematic;

import net.minecraft.client.gui.GuiGraphics;

/** 2D layers drawn over the real world by the cinematics. */
final class SceneOverlay {
    private SceneOverlay() {}

    /** Soft vignette: gradients from the top/bottom and stacked strips from the sides. */
    static void vignette(GuiGraphics g, int w, int h, float strength) {
        int a = (int) (Math.min(1f, strength) * 255f) << 24;
        int edgeH = (int) (h * 0.30f);
        g.fillGradient(0, 0, w, edgeH, a, 0x00000000);
        g.fillGradient(0, h - edgeH, w, h, 0x00000000, a);
        int edgeW = (int) (w * 0.18f);
        final int strips = 18;
        for (int i = 0; i < strips; i++) {
            float k = 1f - (i + 0.5f) / strips;
            int al = (int) (Math.min(1f, strength) * 0.8f * k * k * 255f) << 24;
            int x0 = edgeW * i / strips, x1 = edgeW * (i + 1) / strips;
            g.fill(x0, 0, x1, h, al);
            g.fill(w - x1, 0, w - x0, h, al);
        }
    }

    /** Eye-shaped eyelids. {@code aperture}: 0 = closed, 1 = fully open (nothing drawn). */
    static void eyelids(GuiGraphics g, int w, int h, float aperture) {
        if (aperture >= 0.999f) return;
        if (aperture <= 0.002f) { g.fill(0, 0, w, h, 0xFF000000); return; }
        final int strips = 48;
        int cy = h / 2;
        int soft = Math.max(2, (int) (h * 0.04f));
        float roundness = 1f - com.mzcheckpoint.cinematic.RbdTimeline.smooth((aperture - 0.7f) / 0.3f); // 0 once wide open: flat lids
        for (int s = 0; s < strips; s++) {
            int x0 = w * s / strips, x1 = w * (s + 1) / strips;
            float xm = ((x0 + x1) * 0.5f / w) * 2f - 1f;
            float shape = (float) Math.pow(Math.max(0f, 1f - xm * xm), 0.65);
            shape = shape * roundness + (1f - roundness);
            int half = (int) (aperture * h * 0.75f * shape);
            int top = cy - half, bottom = cy + half;
            if (top > 0) {
                g.fill(x0, 0, x1, top, 0xFF000000);
                g.fillGradient(x0, top, x1, Math.min(h, top + soft), 0xFF000000, 0x00000000);
            }
            if (bottom < h) {
                g.fill(x0, bottom, x1, h, 0xFF000000);
                g.fillGradient(x0, Math.max(0, bottom - soft), x1, bottom, 0x00000000, 0xFF000000);
            }
        }
    }

    // ------------------------------------------------------------------ discs of light (plain fills, one strip per few pixels)

    /** Solid disc. */
    static void disc(GuiGraphics g, int w, int h, float cx, float cy, float r, int rgb, float alpha) {
        if (r <= 1f || alpha <= 0.002f) return;
        int step = Math.max(2, h / 120), col = Cine.argb(alpha, rgb);
        int y0 = Math.max(0, (int) (cy - r)), y1 = Math.min(h, (int) (cy + r));
        for (int y = y0; y < y1; y += step) {
            float dy = y + step / 2f - cy, half2 = r * r - dy * dy;
            if (half2 <= 0f) continue;
            int half = (int) Math.sqrt(half2), x0 = Math.max(0, (int) (cx - half)), x1 = Math.min(w, (int) (cx + half));
            if (x1 > x0) g.fill(x0, y, x1, Math.min(h, y + step), col);
        }
    }

    /** Soft glow: stacked discs, brighter at the centre. */
    static void glow(GuiGraphics g, int w, int h, float cx, float cy, float r, int rgb, float alpha) {
        final int layers = 7;
        for (int i = 0; i < layers; i++) disc(g, w, h, cx, cy, r * (1f - 0.13f * i), rgb, alpha / layers * 1.6f);
    }

    /** Everything OUTSIDE the disc (the iris: a clear hole in a veil). The edge is feathered inwards; the veil totals exactly {@code alpha}. */
    static void outsideDisc(GuiGraphics g, int w, int h, float cx, float cy, float r, int rgb, float alpha) {
        if (alpha <= 0.002f) return;
        final int passes = 5;
        int step = Math.max(2, h / 120);
        for (int p = 0; p < passes; p++) {                      // p = 0 has the biggest hole; the ring between hole p and p-1 gets passes p..4
            int k = passes - p;
            float cK = alpha * k / passes, cPrev = alpha * (k - 1) / passes;
            float a = 1f - (1f - cK) / Math.max(1e-4f, 1f - cPrev);
            int col = Cine.argb(Math.max(0f, a), rgb);
            float rr = Math.max(0f, r * (1f - 0.07f * p));
            for (int y = 0; y < h; y += step) {
                float dy = y + step / 2f - cy, half2 = rr * rr - dy * dy;
                int y1 = Math.min(h, y + step);
                if (half2 <= 0f) { g.fill(0, y, w, y1, col); continue; }
                int half = (int) Math.sqrt(half2), x0 = (int) (cx - half), x1 = (int) (cx + half);
                if (x0 > 0) g.fill(0, y, Math.min(w, x0), y1, col);
                if (x1 < w) g.fill(Math.max(0, x1), y, w, y1, col);
            }
        }
    }
}
