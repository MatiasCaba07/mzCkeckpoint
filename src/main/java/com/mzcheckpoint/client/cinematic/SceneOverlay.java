package com.mzcheckpoint.client.cinematic;

import net.minecraft.client.gui.GuiGraphics;

/** 2D layers drawn over the real world during the third-person scene and the final blink. */
final class SceneOverlay {
    private SceneOverlay() {}

    /** Third-person scene: fade in from black with an impact flash, cinematic bars, vignette. */
    static void renderScene(GuiGraphics g, int w, int h, float p, long elNs) {
        float t = elNs / 1e9f;

        // restrained grade, strongest in the wide shot
        float grade = 0.10f * (1f - CinematicTiming.smooth((p - 0.3f) / 0.5f));
        if (grade > 0.005f) g.fill(0, 0, w, h, ((int) (grade * 255f) << 24) | 0x00103040);

        // cinematic bars
        int bar = (int) (h * 0.085f * CinematicTiming.smooth(p / 0.10f));
        if (bar > 0) {
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
        }

        vignette(g, w, h, 0.35f + 0.35f * CinematicTiming.smooth((p - 0.46f) / 0.40f));

        // impact flash right after the fade starts
        float flash = Math.max(0f, 1f - t / 0.70f);
        flash = flash * flash * 0.35f * CinematicTiming.smooth(t / 0.12f);
        if (flash > 0.01f) g.fill(0, 0, w, h, ((int) (flash * 255f) << 24) | 0x00FFFFFF);

        // fade in from the black of the restore
        float black = 1f - CinematicTiming.smooth(t / CinematicTiming.SCENE_FADE_IN_S);
        if (black > 0.003f) g.fill(0, 0, w, h, ((int) (black * 255f) << 24));
    }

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
        float roundness = 1f - CinematicTiming.smooth((aperture - 0.7f) / 0.3f); // 0 once wide open: flat lids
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
}
