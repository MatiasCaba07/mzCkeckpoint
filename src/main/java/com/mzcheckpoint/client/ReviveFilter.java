package com.mzcheckpoint.client;

import java.util.Random;

/**
 * "Return by death" look on plain ARGB int arrays (no Minecraft classes), tuned on the reference clip:
 * radial zoom blur, colour fringing, double exposure, teal / magenta / amber grades, light leaks and a heavy
 * vignette. Intensity grows with the progress of the sequence (the reference starts calm and ends violent).
 */
public final class ReviveFilter {
    private ReviveFilter() {}

    public static final class Look {
        public float zoom = 0.14f;        // radial blur length (fraction of the radius)
        public float chroma = 0.010f;     // red/blue split along the radius
        public float brightness = 0.80f;  // exposure of this shot
        public float vignette = 1.55f;    // 0 = none
        public float desat = 0.40f;       // 0 = full colour, 1 = grey
        public float glow = 0.9f;         // light leak strength
        public float shadowR, shadowG, shadowB; // tint in the darks
        public float lightR, lightG, lightB;    // tint in the lights
        public float second = 0.0f;       // weight of the second image (double exposure)
        public float secondZoom = 0.30f;
        public float cx = 0.5f, cy = 0.5f; // blur centre (0..1)

        /** A look for a shot at {@code progress} (0..1) of the sequence. */
        public static Look forShot(Random r, float progress) {
            float p = Math.max(0f, Math.min(1f, progress));
            Look l = new Look();
            l.zoom = 0.05f + 0.19f * p + r.nextFloat() * 0.05f;
            l.chroma = 0.004f + 0.008f * p + r.nextFloat() * 0.006f;
            // the warm plateau of the reference is clearly brighter overall (mean luminance ~0.24 vs ~0.12 in the green part)
            l.brightness = (0.55f + r.nextFloat() * 0.40f) * (1f + 0.20f * Math.max(0f, Math.min(1f, (p - 0.56f) / 0.12f)));
            l.vignette = 0.55f + r.nextFloat() * 0.45f;   // reference: centre only ~2-4x brighter than the edges
            l.desat = 0.15f + r.nextFloat() * 0.35f;
            l.glow = 0.6f + r.nextFloat() * 1.2f;
            l.cx = 0.5f + (r.nextFloat() - 0.5f) * 0.18f;
            l.cy = 0.5f + (r.nextFloat() - 0.5f) * 0.18f;
            l.second = (p > 0.2f && r.nextFloat() < 0.55f) ? 0.25f + r.nextFloat() * 0.30f : 0f;
            l.secondZoom = 0.18f + r.nextFloat() * 0.3f;
            // colour grade follows the reference: a green / teal cast until ~62 % of the clip, then a warm one
            // (violet -> amber, pink, magenta) that turns red while it sinks into black
            float warm = Math.max(0f, Math.min(1f, (p - 0.56f) / 0.12f));
            if (r.nextFloat() < warm) {
                if (p > 0.85f) {
                    tint(l, 0.90f, 0.60f, 0.60f, 1.20f, 0.85f, 0.70f);                   // red / orange
                } else {
                    switch (r.nextInt(3)) {
                        case 0: tint(l, 0.75f, 0.70f, 1.00f, 1.20f, 0.95f, 0.70f); break; // violet -> amber
                        case 1: tint(l, 0.75f, 0.62f, 0.90f, 1.18f, 0.90f, 0.88f); break; // purple -> pink
                        default: tint(l, 0.65f, 0.80f, 1.00f, 1.18f, 0.80f, 0.95f); break; // teal -> magenta
                    }
                }
            } else if (r.nextBoolean()) {
                tint(l, 0.72f, 1.00f, 0.82f, 0.95f, 1.05f, 0.90f);                       // green
            } else {
                tint(l, 0.70f, 0.95f, 0.92f, 0.92f, 1.08f, 0.98f);                       // teal
            }
            return l;
        }

        private static void tint(Look l, float sr, float sg, float sb, float lr, float lg, float lb) {
            l.shadowR = sr; l.shadowG = sg; l.shadowB = sb; l.lightR = lr; l.lightG = lg; l.lightB = lb;
        }
    }

    /**
     * @param a   main image, w x h (ARGB)
     * @param b   second image for the double exposure (same size) or null
     * @param out destination, w x h
     */
    public static void apply(int[] a, int[] b, int w, int h, Look k, int[] out) {
        final int n = 10;
        final float aspect = (float) w / h;
        for (int y = 0; y < h; y++) {
            float fy = y / (float) (h - 1);
            for (int x = 0; x < w; x++) {
                float fx = x / (float) (w - 1);
                float dx = fx - k.cx, dy = fy - k.cy;
                float r = (float) Math.sqrt(dx * dx * aspect * aspect + dy * dy) * 1.15f; // ~0 centre, ~1 corner
                float edge = Math.min(1f, 0.25f + r);                                     // blur stronger at the edges

                float sr = 0, sg = 0, sb = 0;
                for (int i = 0; i < n; i++) {
                    float t = i / (float) (n - 1);
                    float s = 1f - k.zoom * edge * t;
                    sr += chan(a, w, h, k.cx + dx * (s - k.chroma), k.cy + dy * (s - k.chroma), 0);
                    sg += chan(a, w, h, k.cx + dx * s, k.cy + dy * s, 1);
                    sb += chan(a, w, h, k.cx + dx * (s + k.chroma), k.cy + dy * (s + k.chroma), 2);
                }
                sr /= n; sg /= n; sb /= n;

                if (b != null && k.second > 0f) {
                    float br = 0, bg = 0, bb = 0;
                    final int m = 5;
                    for (int i = 0; i < m; i++) {
                        float t = i / (float) (m - 1);
                        float s = 1f + k.secondZoom * edge * t * 0.6f; // the ghost zooms the other way
                        float px = k.cx + dx * s, py = k.cy + dy * s;
                        br += chan(b, w, h, px, py, 0);
                        bg += chan(b, w, h, px, py, 1);
                        bb += chan(b, w, h, px, py, 2);
                    }
                    br /= m; bg /= m; bb /= m;
                    float mix = k.second;
                    sr = sr * (1 - mix * 0.5f) + br * mix;
                    sg = sg * (1 - mix * 0.5f) + bg * mix;
                    sb = sb * (1 - mix * 0.5f) + bb * mix;
                }

                // grade
                float lum = 0.299f * sr + 0.587f * sg + 0.114f * sb;
                sr = lum + (sr - lum) * (1 - k.desat);
                sg = lum + (sg - lum) * (1 - k.desat);
                sb = lum + (sb - lum) * (1 - k.desat);
                float l = clamp(lum * 1.15f);
                float inv = 1f - l;
                sr *= k.shadowR * inv + k.lightR * l;
                sg *= k.shadowG * inv + k.lightG * l;
                sb *= k.shadowB * inv + k.lightB * l;
                sr = contrast(sr); sg = contrast(sg); sb = contrast(sb);

                // light leak: the bright parts bleed outwards in the light tint
                float leak = Math.max(0f, lum - 0.30f) * k.glow * (0.35f + r) * 1.1f;
                sr += leak * (k.lightR * k.lightR); sg += leak * (k.lightG * k.lightG); sb += leak * (k.lightB * k.lightB);

                // vignette + exposure (tone-mapped so bright skies do not burn out)
                float v = (float) Math.exp(-k.vignette * r * r * 1.15f);
                sr = sr / (1f + 0.9f * sr); sg = sg / (1f + 0.9f * sg); sb = sb / (1f + 0.9f * sb);
                float e = k.brightness * v * 1.6f;
                int rr = (int) (clamp(sr * e) * 255f), gg = (int) (clamp(sg * e) * 255f), bl = (int) (clamp(sb * e) * 255f);
                out[y * w + x] = 0xFF000000 | (rr << 16) | (gg << 8) | bl;
            }
        }
    }

    private static float contrast(float v) {
        v = (v - 0.18f) * 1.35f + 0.18f;
        return v < 0 ? 0 : v;
    }

    private static float clamp(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    /** Nearest-neighbour sample of one channel, u/v in 0..1 (clamped). */
    private static float chan(int[] img, int w, int h, float u, float v, int c) {
        int x = (int) (u * (w - 1) + 0.5f), y = (int) (v * (h - 1) + 0.5f);
        if (x < 0) x = 0; else if (x >= w) x = w - 1;
        if (y < 0) y = 0; else if (y >= h) y = h - 1;
        int p = img[y * w + x];
        return (c == 0 ? (p >> 16) & 255 : c == 1 ? (p >> 8) & 255 : p & 255) * (1f / 255f);
    }
}
