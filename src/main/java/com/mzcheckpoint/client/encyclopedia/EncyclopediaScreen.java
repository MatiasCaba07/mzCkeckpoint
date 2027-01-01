package com.mzcheckpoint.client.encyclopedia;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.encyclopedia.EncyclopediaCatalog;
import com.mzcheckpoint.encyclopedia.EncyclopediaCatalog.Category;
import com.mzcheckpoint.encyclopedia.EncyclopediaCatalog.Entry;
import com.mzcheckpoint.encyclopedia.EncyclopediaSheets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * The Encyclopedia screen: opening animation (the panel grows and fades in), cover, category cards that appear one after another, and per-category entry lists with sliding page changes.
 * Everything is drawn by hand (fills + text, no external textures yet); clicks go through invisible Buttons so the code does not depend on mouse-event signatures.
 * Locked entries are shown as "???" silhouettes: no information is revealed. Entry sheets (description, 3D model, stats) arrive per category in later blocks; until then an unlocked entry
 * says so plainly. 3D model: EntityRenderDispatcher#extractEntity + GuiGraphics#submitEntityRenderState (signatures confirmed with javap in CI).
 */
public final class EncyclopediaScreen extends Screen {
    private enum View { COVER, HOME, CATEGORY, ENTRY }
    private View view = View.COVER;
    private Category cat; private int page, selected = -1;
    private final long t0 = System.currentTimeMillis(); private long viewAt = t0, changeAt = -100000; private int changeDir = 1;
    private static final int[] ACCENT = {0xC0504D, 0xE3D8FF, 0xB794FF, 0x6CC070, 0xB68CFF, 0xE08A5A};
    private static final Identifier BG = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/gui/encyclopedia_bg.png");
    private boolean bgFailed;
    private int px, py, pw, ph;
    private Entry entry; private int tab, scroll; private float yawOff; private LivingEntity model; private boolean modelFailed;

    public EncyclopediaScreen() { super(Component.literal("Enciclopedia de ZeroCheckpoint")); }

    @Override public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------------ helpers
    private static float ease(float u) { u = Math.max(0F, Math.min(1F, u)); return 1F - (1F - u) * (1F - u) * (1F - u); }
    private static int col(int rgb, float a) { int al = Math.max(0, Math.min(255, (int) (a * 255F))); return (al << 24) | (rgb & 0xFFFFFF); }
    private long now() { return System.currentTimeMillis(); }
    private void click(float pitch) { try { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch)); } catch (Throwable ignored) { } }
    private void text(GuiGraphics g, String s, int x, int y, int rgb, float a) { if (a > 0.04F) g.drawString(font, s, x, y, col(rgb, a), false); }
    private void textC(GuiGraphics g, String s, int cx, int y, int rgb, float a) { text(g, s, cx - font.width(s) / 2, y, rgb, a); }
    private int found(Category c) { int n = 0; for (Entry e : EncyclopediaCatalog.of(c)) if (EncyclopediaClient.FOUND.contains(e.id())) n++; return n; }

    private void frame(GuiGraphics g, int x, int y, int w, int h, int fill, int edge, float a) {
        g.fill(x, y, x + w, y + h, col(fill, a)); g.fill(x, y, x + w, y + 1, col(edge, a)); g.fill(x, y + h - 1, x + w, y + h, col(edge, a));
        g.fill(x, y, x + 1, y + h, col(edge, a)); g.fill(x + w - 1, y, x + w, y + h, col(edge, a));
    }
    private void corners(GuiGraphics g, int x, int y, int w, int h, float a) {                                           // small silver ornaments in the four corners
        int silver = 0xB9C6E0;
        for (int i = 0; i < 7; i++) {
            g.fill(x + 3 + i, y + 3, x + 4 + i, y + 4, col(silver, a)); g.fill(x + 3, y + 3 + i, x + 4, y + 4 + i, col(silver, a));
            g.fill(x + w - 4 - i, y + 3, x + w - 3 - i, y + 4, col(silver, a)); g.fill(x + w - 4, y + 3 + i, x + w - 3, y + 4 + i, col(silver, a));
            g.fill(x + 3 + i, y + h - 4, x + 4 + i, y + h - 3, col(silver, a)); g.fill(x + 3, y + h - 4 - i, x + 4, y + h - 3 - i, col(silver, a));
            g.fill(x + w - 4 - i, y + h - 4, x + w - 3 - i, y + h - 3, col(silver, a)); g.fill(x + w - 4, y + h - 4 - i, x + w - 3, y + h - 3 - i, col(silver, a));
        }
    }
    private void bar(GuiGraphics g, int x, int y, int w, int h, float f, float a) {                                    // progress bar
        g.fill(x, y, x + w, y + h, col(0x0D0B22, a)); g.fill(x, y, x + w, y + 1, col(0x4B3A7A, a)); g.fill(x, y + h - 1, x + w, y + h, col(0x4B3A7A, a));
        int fw = (int) ((w - 2) * Math.max(0F, Math.min(1F, f))); if (fw > 0) { g.fill(x + 1, y + 1, x + 1 + fw, y + h - 1, col(0xB9C6E0, a)); g.fill(x + 1, y + 1, x + 1 + fw, y + 2, col(0xFFFFFF, a * 0.7F)); }
    }
    private void lock(GuiGraphics g, int x, int y, float a) { g.fill(x, y + 4, x + 7, y + 9, col(0x7A8499, a)); g.fill(x + 1, y + 1, x + 2, y + 4, col(0x7A8499, a)); g.fill(x + 5, y + 1, x + 6, y + 4, col(0x7A8499, a)); g.fill(x + 1, y, x + 6, y + 1, col(0x7A8499, a)); }

    // ------------------------------------------------------------------ layout and widgets
    @Override
    protected void init() {
        pw = Math.min(width - 16, 540); ph = Math.min(height - 16, 320); px = (width - pw) / 2; py = (height - ph) / 2;
        rebuild();
    }

    private Button hit(int x, int y, int w, int h, Runnable r) {
        Button b = Button.builder(Component.empty(), bb -> r.run()).bounds(x, y, w, h).build();
        b.setAlpha(0F); addRenderableWidget(b); return b;
    }

    private int cardW() { return (pw - 24 - 16) / 3; }
    private int cardH() { return (ph - 64 - 10) / 2; }
    private int cardX(int i) { return px + 12 + (i % 3) * (cardW() + 8); }
    private int cardY(int i) { return py + 54 + (i / 3) * (cardH() + 10); }
    private int perPage() { return Math.max(3, (ph - 84) / 26); }
    private List<Entry> entries() { return cat == null ? List.of() : EncyclopediaCatalog.of(cat); }
    private int rowY(int r) { return py + 52 + r * 26; }
    private int listW() { return Math.max(120, pw * 38 / 100); }

    private void rebuild() {
        clearWidgets();
        switch (view) {
            case COVER -> hit(0, 0, width, height, () -> go(View.HOME, null));
            case HOME -> { Category[] cs = Category.values(); for (int i = 0; i < cs.length; i++) { final Category c = cs[i]; hit(cardX(i), cardY(i), cardW(), cardH(), () -> go(View.CATEGORY, c)); } }
            case CATEGORY -> {
                hit(px + 10, py + 10, 60, 16, () -> go(View.HOME, null));
                List<Entry> es = entries(); int pp = perPage(), from = page * pp;
                for (int r = 0; r < pp && from + r < es.size(); r++) { final int idx = from + r; hit(px + 12, rowY(r), listW(), 23, () -> {
                    Entry en = es.get(idx); selected = idx; changeAt = now(); changeDir = 1; click(1.3F);
                    if (EncyclopediaClient.FOUND.contains(en.id()) && EncyclopediaSheets.of(en.id()) != null) openEntry(en); }); }
                if (page > 0) hit(px + 12, py + ph - 24, 40, 14, () -> turn(-1));
                if ((page + 1) * pp < es.size()) hit(px + 12 + listW() - 40, py + ph - 24, 40, 14, () -> turn(1));
            }
            case ENTRY -> {
                hit(px + 10, py + 10, 60, 16, () -> { view = View.CATEGORY; viewAt = now(); changeAt = now(); changeDir = -1; click(0.9F); rebuild(); });
                int tx = textX(); int tw = textW() / tabNames().size();
                for (int i = 0; i < tabNames().size(); i++) { final int ti = i; hit(tx + i * tw, py + 48, tw, 14, () -> { tab = ti; scroll = 0; changeAt = now(); click(1.2F); }); }
                if (neighbour(-1) != null) hit(textX(), py + ph - 24, 70, 14, () -> openEntry(neighbour(-1)));
                if (neighbour(1) != null) hit(textX() + textW() - 70, py + ph - 24, 70, 14, () -> openEntry(neighbour(1)));
                if (isBestiary()) {
                    hit(modelX(), py + ph - 26, 28, 14, () -> { yawOff -= 35F; click(1.4F); });
                    hit(modelX() + modelW() - 28, py + ph - 26, 28, 14, () -> { yawOff += 35F; click(1.4F); });
                }
            }
        }
    }

    /** Fauna sheets unlock tab by tab (know/ keys sent by the server); every other sheet shows all its tabs. */
    private boolean tabLocked(int i) {
        if (entry == null || i <= 0 || !com.mzcheckpoint.encyclopedia.FaunaLore.isFauna(entry.id())) return false;
        return !EncyclopediaClient.FOUND.contains(com.mzcheckpoint.encyclopedia.FaunaLore.key(entry.id().substring(9), i));
    }

    private List<String> tabNames() { var sh = entry == null ? null : EncyclopediaSheets.of(entry.id()); return sh == null ? EncyclopediaSheets.TABS : sh.tabNames(); }
    private boolean isBestiary() { return entry != null && entry.category() == Category.BESTIARY; }
    private int modelX() { return px + 12; }
    private int modelW() { return pw * 38 / 100; }
    private int textX() { return modelX() + modelW() + 10; }
    private int textW() { return px + pw - 12 - textX(); }

    /** Previous/next discovered entry (with a sheet) of the same category, or null. */
    private Entry neighbour(int d) {
        if (entry == null) return null; List<Entry> es = EncyclopediaCatalog.of(entry.category()); int i = es.indexOf(entry);
        for (int j = i + d; j >= 0 && j < es.size(); j += d) { Entry e = es.get(j); if (EncyclopediaClient.FOUND.contains(e.id()) && EncyclopediaSheets.of(e.id()) != null) return e; }
        return null;
    }

    private void openEntry(Entry en) {
        entry = en; tab = 0; scroll = 0; yawOff = 0F; model = null; modelFailed = false; view = View.ENTRY; viewAt = now(); changeAt = now();
        var sh = EncyclopediaSheets.of(en.id());
        try {
            Minecraft mc = Minecraft.getInstance();
            if (en.category() == Category.BESTIARY && sh != null && sh.model() != null && mc.level != null) {
                var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("mzcheckpoint", sh.model()));
                Entity e = type == null ? null : type.create(mc.level, EntitySpawnReason.LOAD);
                if (e instanceof LivingEntity le) model = le; else modelFailed = true;
            } else if (en.category() == Category.BESTIARY) modelFailed = true;
        } catch (Throwable t) { modelFailed = true; System.out.println("[ZeroCheckpoint] Enciclopedia: modelo 3D no disponible (" + en.id() + "): " + t); }
        rebuild();
    }

    private void go(View v, Category c) { view = v; cat = c; page = 0; selected = -1; viewAt = now(); changeAt = now(); changeDir = v == View.HOME && c == null ? -1 : 1; click(v == View.CATEGORY ? 0.9F : 1.1F); rebuild(); }
    private void turn(int d) { page += d; selected = -1; changeAt = now(); changeDir = d; click(1.0F); rebuild(); }

    // ------------------------------------------------------------------ render
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        float open = ease((now() - t0) / (float) EncyclopediaConfig.openMs);
        g.fill(0, 0, width, height, col(0x07040F, 0.78F * open));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);                                                                                    // dim background + the invisible hit buttons
        long t = now(); float open = ease((t - t0) / (float) EncyclopediaConfig.openMs);
        int w = (int) (pw * (0.78F + 0.22F * open)), h = (int) (ph * (0.55F + 0.45F * open)), x = (width - w) / 2, y = (height - h) / 2 + (int) ((1F - open) * 10);
        g.fill(x + 4, y + 5, x + w + 4, y + h + 5, col(0x000000, 0.35F * open));
        frame(g, x, y, w, h, 0x16102E, 0x8F80C4, open);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, col(0x8A4FD0, 0.6F * open)); g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, col(0x8A4FD0, 0.6F * open));
        for (int i = 0; i < h - 6; i += 2) g.fill(x + 2, y + 3 + i, x + w - 2, y + 4 + i, col(0x2A1C52, 0.10F * open * (1F - i / (float) h)));
        bg(g, x, y, w, h, now(), open);
        corners(g, x, y, w, h, open);
        if (EncyclopediaConfig.particles) motes(g, x, y, w, h, t, open);
        if (open < 0.85F) return;                                                                                        // content only once the book is (almost) open
        float cf = Math.min(1F, (open - 0.85F) / 0.15F);
        if (view != View.COVER) {
            int tot = 0, got = 0; for (Category c : Category.values()) { tot += EncyclopediaCatalog.of(c).size(); got += found(c); }
            String pr = got + " / " + tot; text(g, pr, x + w - 14 - font.width(pr), y + 12, 0xE4E0F5, cf); bar(g, x + w - 14 - 70, y + 24, 70, 5, tot == 0 ? 0F : got / (float) tot, cf);
        }
        switch (view) {
            case COVER -> {
                float a = cf; int cx = x + w / 2, cy = y + h / 2;
                float sh = 0.65F + 0.35F * (float) Math.sin((t - t0) / 380.0);
                textC(g, "Z E R O", cx, cy - 26, 0xC9B6F2, a * sh); textC(g, "C H E C K P O I N T", cx, cy - 14, 0xE3D8FF, a);
                g.fill(cx - 60, cy - 2, cx + 60, cy - 1, col(0x8F80C4, a * 0.8F)); g.fill(cx - 3, cy - 4, cx + 3, cy + 1, col(0x8F80C4, a));
                textC(g, "Enciclopedia del universo", cx, cy + 8, 0xE4E0F5, a * 0.9F);
                textC(g, "Haz clic para abrir", cx, y + h - 22, 0x8F85B5, a * (0.5F + 0.5F * (float) Math.sin((t - t0) / 260.0)));
                if (t - t0 > EncyclopediaConfig.openMs + EncyclopediaConfig.coverHoldMs) go(View.HOME, null);
            }
            case HOME -> home(g, x, y, w, mx, my, t, cf);
            case CATEGORY -> category(g, x, y, w, h, mx, my, t, cf);
            case ENTRY -> entry(g, x, y, w, h, mx, my, t);
        }
    }

    /** Background: the shadow hands of the Witch (generated texture, see tools/gen_enciclopedia_bg.py). It sways slowly and breathes; the centre is dark and clear so the text stays readable. */
    private void bg(GuiGraphics g, int x, int y, int w, int h, long t, float a) {
        try {
            double tt = (t - t0) / 1000.0; int u = 50 + (int) Math.round(Math.sin(tt * 0.45) * 38), v = 30 + (int) Math.round(Math.cos(tt * 0.33) * 24);
            float breathe = 0.82F + 0.18F * (float) Math.sin(tt * 0.9);
            g.blit(RenderPipelines.GUI_TEXTURED, BG, x + 1, y + 1, (float) u, (float) v, w - 2, h - 2, 1100, 660, 1200, 720, col(0xFFFFFF, a * breathe));
        } catch (Throwable e) { if (!bgFailed) { bgFailed = true; System.out.println("[ZeroCheckpoint] Enciclopedia: fondo no disponible: " + e); } }
    }

    private void motes(GuiGraphics g, int x, int y, int w, int h, long t, float a) {
        for (int i = 0; i < 14; i++) {
            double ph0 = i * 1.913, sp = 0.00004 + (i % 5) * 0.000012;
            float u = (float) ((t * sp + ph0) % 1.0), mx = x + 8 + (int) (((Math.sin(ph0 * 3.1) * 0.5 + 0.5) * (w - 16)) + Math.sin(t * 0.0007 + i) * 5);
            int my = y + h - 6 - (int) (u * (h - 12));
            g.fill((int) mx, my, (int) mx + 1, my + 1, col(i % 3 == 0 ? 0xE3D8FF : 0xB794FF, 0.55F * a * (float) Math.sin(u * Math.PI)));
        }
    }

    private void home(GuiGraphics g, int x, int y, int w, int mx, int my, long t, float cf) {
        float ta = ease((t - viewAt) / (float) EncyclopediaConfig.pageMs);
        textC(g, "ENCICLOPEDIA", x + w / 2, y + 14, 0xE3D8FF, ta); textC(g, "Elige una sección", x + w / 2, y + 27, 0xA79FC4, ta * 0.9F);
        g.fill(x + w / 2 - 40, y + 40, x + w / 2 + 40, y + 41, col(0x8F80C4, ta * 0.6F));
        Category[] cs = Category.values();
        for (int i = 0; i < cs.length; i++) {
            float u = ease((t - viewAt - (long) i * EncyclopediaConfig.cardStaggerMs) / (float) EncyclopediaConfig.cardInMs); if (u <= 0F) continue;
            int cx0 = cardX(i), cy0 = cardY(i) + (int) ((1F - u) * 14), cw = cardW(), ch = cardH();
            boolean hov = mx >= cardX(i) && mx < cardX(i) + cw && my >= cardY(i) && my < cardY(i) + ch;
            int total = EncyclopediaCatalog.of(cs[i]).size(), got = found(cs[i]);
            frame(g, cx0, cy0, cw, ch, hov ? 0x2E2156 : 0x1C1438, hov ? 0xE3D8FF : 0x6A55A8, u);
            if (hov) { g.fill(cx0 + 1, cy0 + 1, cx0 + cw - 1, cy0 + 3, col(0xB794FF, 0.55F * u)); }
            textC(g, cs[i].title, cx0 + cw / 2, cy0 + ch / 2 - 14, hov ? 0xFFFFFF : 0xE3D8FF, u);
            textC(g, cs[i].subtitle, cx0 + cw / 2, cy0 + ch / 2 - 3, 0xA79FC4, u * 0.9F);
            g.fill(cx0 + 1, cy0 + 1, cx0 + cw - 1, cy0 + 2, col(ACCENT[i % ACCENT.length], u * 0.9F));
            if (total > 0) bar(g, cx0 + 12, cy0 + ch - 14, cw - 24, 5, got / (float) total, u);
            textC(g, total == 0 ? "Sin registros todavía" : got + " / " + total, cx0 + cw / 2, cy0 + ch / 2 + 9, total == 0 ? 0x776E99 : (got == total ? 0x9FE08A : 0xE4E0F5), u * 0.9F);
        }
    }

    private void category(GuiGraphics g, int x, int y, int w, int h, int mx, int my, long t, float cf) {
        float ta = ease((t - viewAt) / (float) EncyclopediaConfig.pageMs);
        boolean back = mx >= px + 10 && mx < px + 70 && my >= py + 10 && my < py + 26;
        text(g, "‹ Volver", px + 12, py + 14, back ? 0xFFFFFF : 0xB9C6E0, ta);
        textC(g, cat.title.toUpperCase(java.util.Locale.ROOT), x + w / 2, y + 14, 0xE3D8FF, ta); textC(g, cat.subtitle, x + w / 2, y + 27, 0xA79FC4, ta * 0.9F);
        g.fill(x + 12, y + 42, x + w - 12, y + 43, col(0x8F80C4, ta * 0.5F));
        List<Entry> es = entries();
        if (es.isEmpty()) { textC(g, "Todavía no hay entradas reales en esta sección.", x + w / 2, y + h / 2 - 4, 0xA79FC4, ta); textC(g, "Se completará cuando existan datos verificados en el mod.", x + w / 2, y + h / 2 + 8, 0x776E99, ta); return; }
        float slide = ease((t - changeAt) / (float) EncyclopediaConfig.pageMs); int off = (int) ((1F - slide) * 26 * changeDir); float la = Math.min(ta, slide);
        int pp = perPage(), from = page * pp; int hoverIdx = -1;
        for (int r = 0; r < pp && from + r < es.size(); r++) {
            Entry e = es.get(from + r); boolean got = EncyclopediaClient.FOUND.contains(e.id()), sel = selected == from + r;
            int rx = px + 12 + off, ry = rowY(r); boolean hov = mx >= px + 12 && mx < px + 12 + listW() && my >= ry && my < ry + 23;
            float glow = e.id().equals(EncyclopediaClient.lastUnlocked) ? Math.max(0F, 1F - (t - EncyclopediaClient.lastUnlockedAt) / (float) EncyclopediaConfig.unlockGlowMs) : 0F;
            frame(g, rx, ry, listW(), 23, sel ? 0x4A2E80 : (hov ? 0x2E2156 : 0x171130), sel ? 0xE3D8FF : (got ? 0x6A55A8 : 0x332A55), la);
            if (glow > 0F) g.fill(rx + 1, ry + 1, rx + listW() - 1, ry + 22, col(0xFFD866, 0.35F * glow * la));
            if (hov) hoverIdx = from + r;
            g.fill(rx + 1, ry + 1, rx + 3, ry + 22, col(got ? 0xE3D8FF : 0x332A55, la * (sel || hov ? 1F : 0.7F)));
            if (got) text(g, e.name(), rx + 9, ry + 7, sel ? 0xFFFFFF : 0xE3D8FF, la);
            else { lock(g, rx + 9, ry + 7, la * 0.9F); text(g, "???", rx + 22, ry + 7, 0x776E99, la); }
        }
        // detail: hovered or selected entry (preview of the real sheet), or the section summary
        int dx = px + 12 + listW() + 10, dw = x + w - 12 - dx, dy = py + 52, dh = ph - 80;
        frame(g, dx, dy, dw, dh, 0x120E2A, 0x4B3A7A, ta);
        int show = hoverIdx >= 0 ? hoverIdx : selected; float da = ease((t - changeAt) / (float) EncyclopediaConfig.pageMs);
        if (show >= 0 && show < es.size()) {
            Entry e = es.get(show); boolean got = EncyclopediaClient.FOUND.contains(e.id()); var sh = EncyclopediaSheets.of(e.id());
            if (got) {
                text(g, e.name(), dx + 10, dy + 9, 0xE3D8FF, ta); g.fill(dx + 10, dy + 22, dx + dw - 10, dy + 23, col(0x8F80C4, ta * 0.5F));
                if (sh != null) {
                    int ly = dy + 30, maxL = Math.max(1, (dh - 54) / 10);
                    List<String> ls = wrap(sh.tabs()[0], dw - 20);
                    for (int i = 0; i < Math.min(maxL, ls.size()); i++) { text(g, i == maxL - 1 && ls.size() > maxL ? ls.get(i) + "…" : ls.get(i), dx + 10, ly, 0xC4BDDD, ta); ly += 10; }
                    textC(g, "Clic para abrir la ficha completa", dx + dw / 2, dy + dh - 14, 0xB794FF, ta * (0.6F + 0.4F * (float) Math.sin((t - t0) / 300.0)));
                } else text(g, "Entrada descubierta (sin ficha todavía).", dx + 10, dy + 30, 0xC4BDDD, ta);
            } else {
                lock(g, dx + 10, dy + 9, ta); text(g, "Sin descubrir", dx + 22, dy + 9, 0x7A8499, ta);
                int ly = dy + 30; for (String l : wrap("Aún no conoces esta entrada. Se desbloquea al encontrarla en el mundo.", dw - 20)) { text(g, l, dx + 10, ly, 0x776E99, ta); ly += 10; }
            }
        } else {
            int got = found(cat), tot = es.size();
            text(g, cat.title, dx + 10, dy + 9, 0xE3D8FF, ta); g.fill(dx + 10, dy + 22, dx + dw - 10, dy + 23, col(0x8F80C4, ta * 0.5F));
            text(g, cat.subtitle, dx + 10, dy + 30, 0xA79FC4, ta);
            text(g, "Descubiertas: " + got + " de " + tot, dx + 10, dy + 46, 0xE4E0F5, ta);
            bar(g, dx + 10, dy + 60, dw - 20, 5, tot == 0 ? 0F : got / (float) tot, ta);
            int ly = dy + 76; for (String l : wrap("Pasa el cursor sobre una entrada para ver un adelanto; haz clic para abrir su ficha.", dw - 20)) { text(g, l, dx + 10, ly, 0x776E99, ta); ly += 10; }
        }
        // paging
        int pages = (es.size() + pp - 1) / pp;
        if (pages > 1) {
            textC(g, (page + 1) + " / " + pages, px + 12 + listW() / 2, py + ph - 21, 0xA79FC4, ta);
            if (page > 0) text(g, "‹", px + 20, py + ph - 21, 0xE3D8FF, ta);
            if ((page + 1) * pp < es.size()) text(g, "›", px + 12 + listW() - 26, py + ph - 21, 0xE3D8FF, ta);
        }
    }

    private static ItemStack stackOf(String id) {
        try { var it = BuiltInRegistries.ITEM.getValue(Identifier.parse(id.contains(":") ? id : "mzcheckpoint:" + id)); return it == null ? ItemStack.EMPTY : new ItemStack(it); } catch (RuntimeException e) { return ItemStack.EMPTY; }
    }
    /** Draws an item icon centred at (cx, cy), scaled (the item renders through the normal GUI item path, so custom item models are used). */
    private void drawItem(GuiGraphics g, ItemStack st, int cx, int cy, float scale, float a) {
        if (st.isEmpty() || scale <= 0.05F) return;
        g.pose().pushMatrix(); g.pose().translate(cx, cy); g.pose().scale(scale, scale); g.renderItem(st, -8, -8); g.pose().popMatrix();
    }

    /** Animated recipe: the real ingredients appear one by one in the grid, shrink towards the centre while a light runs down, and the result pops out (loops). */
    private void recipeBox(GuiGraphics g, int bx, int by, int bw, int bh, long t, float ta) {
        var r = EncyclopediaRecipes.load(entry.id().substring(entry.id().indexOf('/') + 1));
        if (r == null) { textC(g, "Receta no disponible", bx + bw / 2, by + bh / 2 - 4, 0x776E99, ta); return; }
        final int SLOT = 20, gx = bx + (bw - SLOT * 3) / 2, gy = by + 8;
        int n = 0; for (String row : r.pattern()) for (char c : row.toCharArray()) if (c != ' ') n++;
        long cyc = (t - viewAt) % (n * 240L + 4200L); int shown = (int) Math.min(n, cyc / 240L); long after = cyc - n * 240L;
        float merge = after < 900 ? 0F : Math.min(1F, (after - 900) / 700F), pop = after < 1600 ? 0F : Math.min(1F, (after - 1600) / 380F);
        int k = 0;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) {
            int sx = gx + col * SLOT, sy = gy + row * SLOT; frame(g, sx, sy, SLOT, SLOT, 0x171130, 0x4B3A7A, ta);
            char c = row < r.pattern().length && col < r.pattern()[row].length() ? r.pattern()[row].charAt(col) : ' ';
            if (c == ' ') continue;
            if (k++ >= shown) continue;
            float u = Math.min(1F, (cyc - (k - 1) * 240L) / 200F);
            float sc = (0.5F + 0.5F * u) * (1F - 0.45F * merge);
            int icx = sx + SLOT / 2 + (int) ((gx + SLOT * 3 / 2 - (sx + SLOT / 2)) * merge * 0.35F), icy = sy + SLOT / 2 + (int) ((gy + SLOT * 3 / 2 - (sy + SLOT / 2)) * merge * 0.35F);
            drawItem(g, stackOf(r.key().getOrDefault(c, "minecraft:air")), icx, icy, sc, 1F);
        }
        int ax = bx + bw / 2, ay = gy + SLOT * 3 + 6;
        g.fill(ax - 1, ay, ax + 1, ay + 14, col(0x6A55A8, ta));
        if (merge > 0F) g.fill(ax - 1, ay, ax + 1, ay + (int) (14 * merge), col(0xFFD866, ta));
        g.fill(ax - 4, ay + 14, ax + 4, ay + 15, col(0x6A55A8, ta)); g.fill(ax - 2, ay + 15, ax + 2, ay + 16, col(0x6A55A8, ta));
        int rx = ax, ry = ay + 34;
        frame(g, rx - 14, ry - 14, 28, 28, 0x2E2156, pop > 0F ? 0xE3D8FF : 0x4B3A7A, ta);
        if (pop > 0F) {
            float ps = pop < 0.7F ? pop / 0.7F * 1.35F : 1.35F - (pop - 0.7F) / 0.3F * 0.35F;
            drawItem(g, stackOf(r.result()), rx, ry, 1.5F * ps, 1F);
            if (r.count() > 1) text(g, "x" + r.count(), rx + 8, ry + 8, 0xFFFFFF, ta);
            for (int i = 0; i < 8; i++) { double an = i * Math.PI / 4 + (t - t0) / 900.0, rad = 10 + 10 * pop; g.fill(rx + (int) (Math.cos(an) * rad), ry + (int) (Math.sin(an) * rad), rx + (int) (Math.cos(an) * rad) + 1, ry + (int) (Math.sin(an) * rad) + 1, col(0xFFD866, 0.7F * (1F - pop * 0.5F) * ta)); }
        }
    }

    /** Place picture: a plan of the real footprint (proportional, from the exported structure sizes) with a scanning light. It is a size diagram, not a render of the place. */
    private void placeBox(GuiGraphics g, int bx, int by, int bw, int bh, long t, float ta, String size) {
        int cx = bx + bw / 2, cy = by + bh / 2 - 6;
        if (size == null) {                                                                                           // own dimension: a lone hill over the void
            for (int i = 0; i < 18; i++) { double ph0 = i * 2.17; int sx = bx + 6 + (int) ((Math.sin(ph0 * 5.3) * 0.5 + 0.5) * (bw - 12)), sy = by + 6 + (int) ((Math.cos(ph0 * 3.7) * 0.5 + 0.5) * (bh - 30)); g.fill(sx, sy, sx + 1, sy + 1, col(0xB794FF, (0.25F + 0.35F * (float) Math.sin((t - t0) / 700.0 + i)) * ta)); }
            g.fill(cx - 22, cy + 6, cx + 22, cy + 12, col(0x2F4A2A, ta)); g.fill(cx - 14, cy, cx + 14, cy + 6, col(0x3E6A34, ta)); g.fill(cx - 6, cy - 5, cx + 6, cy, col(0x4C8240, ta));
            textC(g, "Dimensión propia", cx, by + bh - 14, 0xA79FC4, ta); return;
        }
        String[] p = size.split("x"); int wb = Integer.parseInt(p[0]), db = Integer.parseInt(p[1]);
        float k = Math.min((bw - 24) / (float) wb, (bh - 40) / (float) db); int rw = Math.max(8, (int) (wb * k)), rh = Math.max(8, (int) (db * k)), rx = cx - rw / 2, ry = cy - rh / 2;
        g.fill(rx, ry, rx + rw, ry + rh, col(0x1C1438, ta)); frame(g, rx, ry, rw, rh, 0x1C1438, 0x8F80C4, ta);
        for (int i = 1; i < 6; i++) { g.fill(rx + rw * i / 6, ry + 1, rx + rw * i / 6 + 1, ry + rh - 1, col(0x4B3A7A, 0.5F * ta)); g.fill(rx + 1, ry + rh * i / 6, rx + rw - 1, ry + rh * i / 6 + 1, col(0x4B3A7A, 0.5F * ta)); }
        int sweep = (int) (((t - t0) % 3200L) / 3200F * rw); g.fill(rx + sweep, ry + 1, rx + Math.min(rw - 1, sweep + 3), ry + rh - 1, col(0xB794FF, 0.45F * ta));
        textC(g, wb + " x " + db + " bloques", cx, by + bh - 14, 0xA79FC4, ta);
    }

    /** Own emblem of a magic/history entry ("rrggbb:n"): a rune ring with n points, an inner star turning the other way, a pulsing core and rising sparks. Colour and point count differ per entry. */
    private void emblemBox(GuiGraphics g, int bx, int by, int bw, int bh, long t, float ta, String spec) {
        int rgb = 0xC9B6F2, n = 5; try { String[] p = spec.split(":"); rgb = Integer.parseInt(p[0], 16); n = Integer.parseInt(p[1]); } catch (RuntimeException e) { }
        int cx = bx + bw / 2, cy = by + bh / 2 - 6; float R = Math.min(bw, bh) * 0.36F; double tt = (t - t0) / 1000.0;
        for (int i = 0; i < 72; i++) { double a = i * Math.PI / 36 + tt * 0.25; boolean mark = i % 6 == 0; int r = (int) (R + (mark ? 3 : 0)); int x = cx + (int) (Math.cos(a) * r), y = cy + (int) (Math.sin(a) * r); g.fill(x, y, x + (mark ? 2 : 1), y + (mark ? 2 : 1), col(rgb, (mark ? 0.95F : 0.5F) * ta)); }
        for (int i = 0; i < 48; i++) { double a = i * Math.PI / 24; int x = cx + (int) (Math.cos(a) * R * 0.62), y = cy + (int) (Math.sin(a) * R * 0.62); g.fill(x, y, x + 1, y + 1, col(0x8F80C4, 0.55F * ta)); }
        for (int k = 0; k < n; k++) {                                                                                  // star: each point joined to the next-but-one
            double a0 = -tt * 0.5 + k * 2 * Math.PI / n - Math.PI / 2, a1 = -tt * 0.5 + ((k + 2) % n) * 2 * Math.PI / n - Math.PI / 2;
            for (int s2 = 0; s2 <= 14; s2++) { double u = s2 / 14.0; int x = cx + (int) ((Math.cos(a0) * (1 - u) + Math.cos(a1) * u) * R * 0.6), y = cy + (int) ((Math.sin(a0) * (1 - u) + Math.sin(a1) * u) * R * 0.6); g.fill(x, y, x + 1, y + 1, col(rgb, 0.8F * ta)); }
        }
        float pulse = 0.5F + 0.5F * (float) Math.sin(tt * 2.2); int cr = 2 + (int) (pulse * 2);
        g.fill(cx - cr, cy - cr, cx + cr + 1, cy + cr + 1, col(rgb, (0.55F + 0.45F * pulse) * ta)); g.fill(cx - 1, cy - 1, cx + 2, cy + 2, col(0xFFFFFF, 0.9F * ta));
        for (int i = 0; i < 10; i++) { double ph0 = i * 1.37, u = (tt * 0.18 + ph0) % 1.0; int x = cx + (int) (Math.sin(ph0 * 7 + tt * 0.4) * R * 0.9), y = cy + (int) (R - u * R * 2.1); g.fill(x, y, x + 1, y + 1, col(rgb, 0.7F * (float) Math.sin(u * Math.PI) * ta)); }
        textC(g, entry.name(), bx + bw / 2, by + bh - 14, 0xA79FC4, ta);
    }

    private void entry(GuiGraphics g, int x, int y, int w, int h, int mx, int my, long t) {
        float ta = ease((t - viewAt) / (float) EncyclopediaConfig.pageMs);
        var sh = EncyclopediaSheets.of(entry.id()); if (sh == null) return;
        boolean back = mx >= px + 10 && mx < px + 70 && my >= py + 10 && my < py + 26;
        text(g, "‹ Volver", px + 12, py + 14, back ? 0xFFFFFF : 0xB9C6E0, ta);
        textC(g, entry.name(), x + w / 2, y + 14, 0xE3D8FF, ta); textC(g, entry.category().title, x + w / 2, y + 27, 0xA79FC4, ta * 0.9F);
        g.fill(x + 12, y + 42, x + w - 12, y + 43, col(0x8F80C4, ta * 0.5F));
        // 3D model box
        int bx = modelX(), by = py + 48, bw = modelW(), bh = ph - 48 - 32;
        frame(g, bx, by, bw, bh, 0x0D0B22, 0x4B3A7A, ta);
        g.fill(bx + 1, by + bh - 14, bx + bw - 1, by + bh - 1, col(0x2E2156, 0.5F * ta));                                // floor glow
        if (isBestiary()) {
            if (model != null && !modelFailed) {
                try {
                    float yaw = 200F + (t - t0) * 0.02F + yawOff;
                    model.yBodyRot = yaw; model.yBodyRotO = yaw; model.setYRot(yaw); model.yRotO = yaw; model.yHeadRot = yaw; model.yHeadRotO = yaw; model.tickCount = (int) ((t - t0) / 50);
                    float hh = Math.max(model.getBbHeight(), model.getBbWidth() * 0.75F);
                    float scale = (bh - 10) * 0.8F / Math.max(0.3F, hh);
                    var rs = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(model, 1.0F);
                    rs.shadowPieces.clear(); rs.outlineColor = 0;
                    g.submitEntityRenderState(rs, scale, new Vector3f(0F, model.getBbHeight() / 2F + 0.0625F, 0F), new Quaternionf().rotateZ((float) Math.PI), null, bx + 1, by + 1, bx + bw - 1, by + bh - 1);
                } catch (Throwable e) { modelFailed = true; System.out.println("[ZeroCheckpoint] Enciclopedia: fallo al dibujar el modelo 3D de " + entry.id() + ": " + e); }
            }
            if (model == null || modelFailed) { textC(g, "Modelo 3D no disponible", bx + bw / 2, by + bh / 2 - 4, 0x776E99, ta); }
            else { text(g, "◀", bx + 10, py + ph - 23, 0xE3D8FF, ta); text(g, "▶", bx + bw - 18, py + ph - 23, 0xE3D8FF, ta); textC(g, "Girar", bx + bw / 2, py + ph - 23, 0x776E99, ta); }
        } else if (entry.category() == Category.ITEMS) {
            float bob = (float) Math.sin((t - t0) / 420.0) * 3F;
            g.fill(bx + bw / 2 - 26, by + bh / 2 + 34, bx + bw / 2 + 26, by + bh / 2 + 36, col(0xB794FF, 0.25F * ta));
            drawItem(g, stackOf(sh.model()), bx + bw / 2, by + bh / 2 - 4 + (int) bob, Math.min(bw, bh) / 18F, 1F);
            textC(g, entry.name(), bx + bw / 2, by + bh - 14, 0xA79FC4, ta);
        } else if (entry.category() == Category.CRAFTING) recipeBox(g, bx, by, bw, bh, t, ta);
        else if (entry.category() == Category.PLACES) placeBox(g, bx, by, bw, bh, t, ta, sh.model());
        else emblemBox(g, bx, by, bw, bh, t, ta, sh.model());
        // tabs
        int tx = textX(), tw = textW() / tabNames().size();
        for (int i = 0; i < tabNames().size(); i++) {
            boolean on = i == tab, hov = mx >= tx + i * tw && mx < tx + (i + 1) * tw && my >= py + 48 && my < py + 62;
            frame(g, tx + i * tw, py + 48, tw, 14, on ? 0x4A2E80 : 0x171130, on ? 0xE3D8FF : (hov ? 0xB794FF : 0x4B3A7A), ta);
            String n = tabLocked(i) ? "???" : tabNames().get(i); if (font.width(n) > tw - 2) n = n.substring(0, Math.max(1, n.length() - 3)) + ".";
            textC(g, n, tx + i * tw + tw / 2, py + 52, on ? 0xFFFFFF : 0xC4BDDD, ta);
        }
        // text with scroll (mouse wheel)
        int ty = py + 68, th = ph - 68 - 30, maxLines = Math.max(1, th / 10);
        List<String> ls = wrap(tabLocked(tab) ? "Sin descubrir. " + com.mzcheckpoint.encyclopedia.FaunaLore.hint(tab) : sh.tabs()[tab], textW() - 4);
        scroll = Math.max(0, Math.min(Math.max(0, ls.size() - maxLines), scroll));
        float fa = Math.min(ta, ease((t - changeAt) / (float) EncyclopediaConfig.pageMs));
        for (int i = 0; i < maxLines && scroll + i < ls.size(); i++) text(g, ls.get(scroll + i), tx + 2, ty + i * 10, 0xE4E0F5, fa);
        Entry pv = neighbour(-1), nx = neighbour(1);
        g.fill(tx, py + ph - 27, tx + textW(), py + ph - 26, col(0x4B3A7A, 0.7F * ta));
        if (pv != null) { boolean hv = mx >= tx && mx < tx + 70 && my >= py + ph - 24 && my < py + ph - 10; text(g, "‹ Anterior", tx + 2, py + ph - 21, hv ? 0xFFFFFF : 0xB9C6E0, ta); }
        if (nx != null) { boolean hv = mx >= tx + textW() - 70 && mx < tx + textW() && my >= py + ph - 24 && my < py + ph - 10; String sg = "Siguiente ›"; text(g, sg, tx + textW() - 2 - font.width(sg), py + ph - 21, hv ? 0xFFFFFF : 0xB9C6E0, ta); }
        if (ls.size() > maxLines) { textC(g, scroll > 0 ? "▲" : " ", tx + textW() - 6, ty, 0xE3D8FF, ta); text(g, scroll + maxLines < ls.size() ? "▼" : " ", tx + textW() - 10, ty + th - 8, 0xE3D8FF, ta); }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (view == View.ENTRY && sy != 0) { scroll -= (int) Math.signum(sy) * 2; return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    private List<String> wrap(String s, int maxW) {
        List<String> out = new ArrayList<>(); StringBuilder cur = new StringBuilder();
        for (String wd : s.split(" ")) { String t = cur.length() == 0 ? wd : cur + " " + wd; if (font.width(t) > maxW && cur.length() > 0) { out.add(cur.toString()); cur = new StringBuilder(wd); } else cur = new StringBuilder(t); }
        if (cur.length() > 0) out.add(cur.toString()); return out;
    }
}
