package com.mzcheckpoint.cinematic;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Renders the death overlays to PNG frames with the SAME timeline and draw lists the game uses.
 * The scenery behind is a stand-in. Args: textures dir, output dir.
 */
public final class ShadowPreview {
    static final int W = 640, H = 360, FPS = 30;

    public static void main(String[] a) throws Exception {
        String[] names = {"shadow_hand", "miasma", "blood", "drip"};
        BufferedImage[] tex = new BufferedImage[4];
        for (int i = 0; i < 4; i++) tex[i] = ImageIO.read(new File(a[0], names[i] + ".png"));
        int n = 0;
        for (RbdTimeline.Tier tier : RbdTimeline.Tier.values()) {
            float dur = RbdTimeline.deathS(tier);
            for (int f = 0; f < (int) ((dur + 0.4f) * FPS); f++) {
                float t = f / (float) FPS;
                BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = img.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                float grey = RbdTimeline.grey(tier, t);
                scene(g, grey);
                List<ShadowFx.Sprite> list = new ArrayList<>();
                if (tier == RbdTimeline.Tier.SHORT) {
                    float bt = t - 0.25f;                                       // a beat of clean scenery before the burst
                    if (bt >= 0f) fill(g, 0x6A0006, 0.38f * (1f - RbdTimeline.smooth(bt / 0.3f)) + 0.12f);
                    ShadowFx.blood(list, W, H, bt, 195f);
                    t = bt;
                } else {
                    float reach = RbdTimeline.reach(tier, t);
                    ShadowFx.miasma(list, W, H, t, Math.max(grey * 0.35f, reach));
                    ShadowFx.hands(list, tier, W, H, t, reach, RbdTimeline.pulse(tier, t), 0f);
                }
                for (ShadowFx.Sprite s : list) {
                    AffineTransform m = new AffineTransform();
                    m.translate(s.px(), s.py());
                    m.rotate(s.angle());
                    m.translate(s.x(), s.y());
                    m.scale(s.w() / s.uw(), s.h() / s.vh());
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, s.alpha()));
                    g.drawImage(tex[s.tex()].getSubimage(s.u(), s.v(), s.uw(), s.vh()), m, null);
                }
                fill(g, 0, RbdTimeline.black(tier, t));
                g.setComposite(AlphaComposite.SrcOver);
                g.setColor(Color.WHITE);
                g.drawString(tier == RbdTimeline.Tier.SHORT ? "Muerte comun" : tier == RbdTimeline.Tier.FULL ? "Muerte tras 5 minutos" : "10 muertes", 10, 18);
                g.dispose();
                ImageIO.write(img, "png", new File(a[1], String.format("f%05d.png", n++)));
            }
        }
        System.out.println(n + " cuadros");
    }

    static void fill(Graphics2D g, int rgb, float a) {
        if (a <= 0f) return;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, a)));
        g.setColor(new Color(rgb));
        g.fillRect(0, 0, W, H);
    }

    static void scene(Graphics2D g, float grey) {
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(mix(0x86B4F0, grey)); g.fillRect(0, 0, W, H);
        for (int x = 0; x < W; x += 20) {
            int top = 200 + (int) (18 * Math.sin(x * 0.011)) / 6 * 6;
            for (int y = top; y < H; y += 20) {
                int c = y == top ? 0x5E9A3C : 0x79553A;
                int shade = ((x * 31 + y * 17) % 5) * 4;
                g.setColor(mix(c - (shade << 16) - (shade << 8), grey));
                g.fillRect(x, y, 20, 20);
            }
        }
    }

    static Color mix(int rgb, float grey) {
        int r = rgb >> 16 & 255, gr = rgb >> 8 & 255, b = rgb & 255, l = (r * 77 + gr * 150 + b * 29) >> 8;
        float dim = 1f - 0.25f * grey;
        return new Color((int) ((r + (l - r) * grey) * dim), (int) ((gr + (l - gr) * grey) * dim), (int) ((b + (l - b) * grey) * dim));
    }
}
