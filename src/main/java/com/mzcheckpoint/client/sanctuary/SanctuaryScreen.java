package com.mzcheckpoint.client.sanctuary;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mzcheckpoint.sanctuary.RegistryBook;
import com.mzcheckpoint.sanctuary.RegistryBook.Category;
import com.mzcheckpoint.sanctuary.RegistryBook.Style;
import com.mzcheckpoint.sanctuary.RegistryPager;
import com.mzcheckpoint.sanctuary.RegistryPager.VLine;
import com.mzcheckpoint.sanctuary.SanctuaryModel;
import com.mzcheckpoint.sanctuary.SanctuarySnapshot;
import com.mzcheckpoint.sanctuary.SanctuaryText;
import com.mzcheckpoint.witch.WitchModel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Registro de Memorias: the old book that rests on the lectern of the Sanctuary's archive hall.
 *
 * An open two-page book on a dark ash backdrop, with eight ribbon bookmarks (one per chapter). Parchment, gold inscriptions,
 * a frieze of carved marks on every page, and the "temporal spine" of the cycles running down the margin of the Ciclos chapter.
 * The Witch's scent stains the paper and makes the ink waver. Discreet motion only: falling ash, candle glow, shimmering
 * ornaments, a soft page-turn and a fade-in.
 *
 * Read-only by construction: it only holds a decoded {@link SanctuarySnapshot} (a copy) and draws what {@link RegistryBook}
 * writes from it. It has no way to send anything to the server.
 *
 * Widgets: the ribbons / arrows / close are vanilla {@link Button}s used only as invisible click zones (the screen draws
 * itself in {@link #render}, never calling super.render), so mouse input needs no custom handlers besides the wheel.
 */
public final class SanctuaryScreen extends Screen {

    // ---- palette: ash room, leather cover, aged parchment, sepia ink, gold leaf
    private static final int ASH_TOP = 0xFF0A090C, ASH_BOTTOM = 0xFF17141B, GLOW = 0xFFB07A3A, WITCH = 0xFF3A1F4A;
    private static final int COVER = 0xFF2A1F1A, COVER_EDGE = 0xFF120D0B, GOLD_LEAF = 0xFFB8923F;
    private static final int PAPER_TOP = 0xFFD9CDB0, PAPER_BOTTOM = 0xFFC9BC9B, PAPER = 0xFFD2C5A6, PAPER_SHADE = 0xFF1A1208;
    private static final int INK = 0xFF2B2118, INK_HEAD = 0xFF1B130C, INK_NOTE = 0xFF6B5B45, INK_GOLD = 0xFF8A6414, INK_DEATH = 0xFF7A2A2A;
    private static final int SPINE_INK = 0xFF8C7C62, TRACK = 0xFFB5A78A, TRACK_EDGE = 0xFF8C7C62;
    private static final int OPT1 = 0xFF4F7A8E, OPT2 = 0xFFB5602F, OPT3 = 0xFF7A6A98, CELL_EMPTY = 0xFFBFB192, GOLD_CELL = 0xFFC49A2A;
    private static final int[] RIBBON = {0xFF6F7F95, 0xFF8E4A4A, 0xFF9A8450, 0xFF4F8472, 0xFFC09A3C, 0xFF65558A, 0xFF65814F, 0xFF47295A};

    // ---- geometry
    private static final int BORDER = 6, PAD = 12, GUTTER = 10, LINE_H = 10, RW = 70, TURN_MS = 260, OPEN_MS = 520;

    private final SanctuarySnapshot snap;
    private final float distortion;
    private final long openedAt = System.currentTimeMillis();
    private final Map<Category, List<List<VLine>>> cache = new EnumMap<>(Category.class);

    private Category cat = Category.CYCLES;
    private int spread;
    private long turnAt = -10_000;
    private int turnDir = 1;

    private int bx, by, bw, bh, pageW, leftX, rightX, textTop, cap, ribbonH;

    public SanctuaryScreen(SanctuarySnapshot snap) {
        super(Component.literal("Registro de Memorias"));
        this.snap = snap;
        this.distortion = SanctuaryModel.distortion(snap.scent);
    }

    // ------------------------------------------------------------------ layout and widgets

    private void layout() {
        bw = Math.max(220, Math.min(470, width - RW - 24));
        bh = Math.max(150, Math.min(290, height - 36));
        bx = Math.max(6, (width - RW + 8 - bw) / 2);
        by = Math.max(14, (height - bh) / 2 + 4);
        pageW = (bw - 2 * BORDER - 2 * PAD - GUTTER) / 2;
        leftX = bx + BORDER + PAD;
        rightX = bx + bw - BORDER - PAD - pageW;
        textTop = by + BORDER + 16;
        cap = Math.max(4, (by + bh - BORDER - 16 - textTop) / LINE_H);
        ribbonH = Math.max(14, Math.min(22, (bh - 24) / Category.values().length - 3));
    }

    private int ribbonY(int i) { return by + 12 + i * (ribbonH + 3); }

    @Override
    protected void init() {
        clearWidgets();
        layout();
        cache.clear();
        spread = Math.max(0, Math.min(spreadCount() - 1, spread));
        Category[] all = Category.values();
        for (int i = 0; i < all.length; i++) {
            final Category c = all[i];
            addRenderableWidget(Button.builder(Component.literal(c.tab), b -> setCategory(c))
                .bounds(bx + bw - 2, ribbonY(i), RW, ribbonH).build());
        }
        int ay = by + bh - BORDER - 14;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1)).bounds(leftX - 4, ay, 22, 12).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1)).bounds(rightX + pageW - 18, ay, 22, 12).build());
        addRenderableWidget(Button.builder(Component.literal("x"), b -> onClose()).bounds(bx + bw - 16, by + 2, 14, 12).build());
    }

    private List<List<VLine>> pages() {
        List<List<VLine>> p = cache.get(cat);
        if (p == null) {
            p = RegistryPager.paginate(RegistryBook.rows(cat, snap), cap, pageW, font::width);
            cache.put(cat, p);
        }
        return p;
    }

    private int spreadCount() { return Math.max(1, (pages().size() + 1) / 2); }

    private void setCategory(Category c) {
        if (c == cat) return;
        turnDir = c.ordinal() > cat.ordinal() ? 1 : -1;
        cat = c;
        spread = 0;
        flipped();
    }

    private void turn(int dir) {
        int ns = Math.max(0, Math.min(spreadCount() - 1, spread + dir));
        if (ns == spread) return;
        spread = ns;
        turnDir = dir;
        flipped();
    }

    private void flipped() {
        turnAt = System.currentTimeMillis();
        try {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        } catch (Throwable ignored) {
            // no sound is better than no book
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy == 0) return super.mouseScrolled(mx, my, sx, sy);
        turn(sy > 0 ? -1 : 1);
        return true;
    }

    // ------------------------------------------------------------------ drawing

    private static int alpha(int a, int rgb) { return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF); }

    private void ink(GuiGraphics g, String s, int x, int y, int color) { g.drawString(font, s, x, y, color, false); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long t = System.currentTimeMillis();
        drawBackdrop(g, t);
        drawBook(g, t);
        List<List<VLine>> pages = pages();
        int li = spread * 2;
        drawPage(g, li, li < pages.size() ? pages.get(li) : null, leftX, t);
        drawPage(g, li + 1, li + 1 < pages.size() ? pages.get(li + 1) : null, rightX, t);
        drawArrows(g, mx, my, t);
        drawRibbons(g, mx, my);
        drawTurn(g, t);
        g.drawString(font, "REGISTRO DE MEMORIAS", bx, by - 11, alpha(225, 0xE2B857));
        float open = (t - openedAt) / (float) OPEN_MS;
        if (open < 1f) g.fill(0, 0, width, height, alpha((int) (255 * (1f - open) * (1f - open)), 0x000000));
    }

    private void drawBackdrop(GuiGraphics g, long t) {
        g.fillGradient(0, 0, width, height, ASH_TOP, ASH_BOTTOM);
        int a = (int) (26 * (0.85 + 0.15 * Math.sin(t / 700.0)));       // candle breathing
        int mid = by + bh / 2;
        g.fillGradient(0, Math.max(0, mid - bh), width, mid, alpha(0, GLOW), alpha(a, GLOW));
        g.fillGradient(0, mid, width, Math.min(height, mid + bh), alpha(a, GLOW), alpha(0, GLOW));
        if (distortion > 0f) {                                            // smoke that only exists with the Witch's scent
            double pulse = 0.75 + 0.25 * Math.sin(t / 900.0);
            int h = (int) (distortion * 90 * pulse);
            g.fillGradient(0, 0, width, height / 3, alpha(h, WITCH), alpha(0, WITCH));
            g.fillGradient(0, height - height / 3, width, height, alpha(0, WITCH), alpha(h, WITCH));
        }
        int n = 60;                                                       // slow ash, deterministic per index
        for (int i = 0; i < n; i++) {
            int hx = (i * 7919 + 13) & 0x7FFFFFFF, hy = (i * 104729 + 7) & 0x7FFFFFFF;
            int x = (int) ((hx % Math.max(1, width)) + Math.sin(t / 2500.0 + i) * 3);
            int y = (int) (((hy % Math.max(1, height)) + t / (30 + (i % 7) * 9)) % Math.max(1, height));
            g.fill(x, y, x + 1, y + 1, alpha(28 + (i % 5) * 9, 0xC8C0B4));
        }
    }

    private void drawBook(GuiGraphics g, long t) {
        g.fill(bx + 4, by + 5, bx + bw + 4, by + bh + 5, 0x66000000);                      // shadow
        g.fill(bx, by, bx + bw, by + bh, COVER_EDGE);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, COVER);
        int gl = alpha(150, GOLD_LEAF);                                                      // gold line on the cover
        g.fill(bx + 3, by + 3, bx + bw - 3, by + 4, gl);
        g.fill(bx + 3, by + bh - 4, bx + bw - 3, by + bh - 3, gl);
        g.fill(bx + 3, by + 3, bx + 4, by + bh - 3, gl);
        g.fill(bx + bw - 4, by + 3, bx + bw - 3, by + bh - 3, gl);

        int px0 = bx + BORDER, py0 = by + BORDER, px1 = bx + bw - BORDER, py1 = by + bh - BORDER, mid = bx + bw / 2;
        g.fill(px0 + 2, py1, px1 - 2, py1 + 1, 0xFFB5A78A);                                  // page edges
        g.fill(px0 + 3, py1 + 1, px1 - 3, py1 + 2, 0xFF8C7C62);
        g.fillGradient(px0, py0, mid, py1, PAPER_TOP, PAPER_BOTTOM);
        g.fillGradient(mid, py0, px1, py1, PAPER_TOP, PAPER_BOTTOM);
        for (int i = 0; i < 9; i++) {                                                        // gutter shadow
            int a = 70 - i * 8;
            g.fill(mid - 1 - i, py0, mid - i, py1, alpha(a, PAPER_SHADE));
            g.fill(mid + i, py0, mid + i + 1, py1, alpha(a, PAPER_SHADE));
        }
        g.fill(mid - 1, py0, mid + 1, py1, alpha(190, PAPER_SHADE));
        for (int i = 0; i < 4; i++) {                                                        // worn outer edges
            int a = 46 - i * 11;
            g.fill(px0 + i, py0, px0 + i + 1, py1, alpha(a, PAPER_SHADE));
            g.fill(px1 - i - 1, py0, px1 - i, py1, alpha(a, PAPER_SHADE));
        }
        if (distortion > 0f) {                                                               // the scent stains the paper
            int a = (int) (distortion * 70);
            g.fillGradient(px0, py0, px1, py0 + 26, alpha(a, WITCH), alpha(0, WITCH));
            g.fillGradient(px0, py1 - 30, px1, py1, alpha(0, WITCH), alpha(a, WITCH));
        }
        int shimmer = 150 + (int) (90 * Math.sin(t / 650.0));                                // gold corners
        int gc = alpha(shimmer, GOLD_LEAF);
        for (int k = 0; k < 2; k++) {
            int cx = k == 0 ? bx + 2 : bx + bw - 12, cy0 = by + 2, cy1 = by + bh - 12;
            g.fill(cx, cy0, cx + 10, cy0 + 1, gc);
            g.fill(cx + (k == 0 ? 0 : 9), cy0, cx + (k == 0 ? 1 : 10), cy0 + 10, gc);
            g.fill(cx, cy1 + 9, cx + 10, cy1 + 10, gc);
            g.fill(cx + (k == 0 ? 0 : 9), cy1, cx + (k == 0 ? 1 : 10), cy1 + 10, gc);
        }
    }

    private void drawPage(GuiGraphics g, int pageIdx, List<VLine> lines, int x, long t) {
        int top = by + BORDER + 4;
        int seed = cat.ordinal() * 19349663 ^ pageIdx * 83492791;
        for (int k = 0, n = pageW / 3; k < n; k++) {                                         // frieze of carved marks
            int h = 2 + (((k * 73856093) ^ seed) & 0x7FFFFFFF) % 5;
            g.fill(x + k * 3, top + (7 - h) / 2, x + k * 3 + 1, top + (7 - h) / 2 + h, alpha(105, INK_GOLD));
        }
        g.fill(x, top + 9, x + pageW, top + 10, alpha(90, INK_GOLD));
        int cx = x + pageW / 2, footY = by + bh - BORDER - 12;
        if (lines == null) {                                                                  // blank last page: a small seal
            int cy = by + bh / 2;
            g.fill(cx - 3, cy, cx + 4, cy + 1, alpha(120, INK_GOLD));
            g.fill(cx - 2, cy - 1, cx + 3, cy + 2, alpha(120, INK_GOLD));
            g.fill(cx - 1, cy - 2, cx + 2, cy + 3, alpha(120, INK_GOLD));
            return;
        }
        for (int i = 0; i < lines.size(); i++) drawLine(g, lines.get(i), x, textTop + i * LINE_H, i, t);
        String num = "- " + (pageIdx + 1) + " -";
        ink(g, num, cx - font.width(num) / 2, footY, alpha(170, INK_NOTE));
    }

    private void drawLine(GuiGraphics g, VLine l, int x, int y, int idx, long t) {
        int tx = l.spine() ? x + RegistryPager.SPINE_INDENT : x;
        if (l.spine()) g.fill(x + 3, y - 1, x + 4, y + LINE_H, SPINE_INK);
        String s = l.text();
        int cx = x + pageW / 2;
        switch (l.style()) {
            case TITLE -> {
                if (l.part() == 0) {
                    int w = font.width(s);
                    ink(g, s, cx - w / 2, y, INK_HEAD);
                    ink(g, s, cx - w / 2 + 1, y, INK_HEAD);
                    diamond(g, cx - w / 2 - 10, y + 4, INK_GOLD);
                    diamond(g, cx + w / 2 + 10, y + 4, INK_GOLD);
                } else {
                    int gold = alpha(190, INK_GOLD);
                    g.fill(x + 8, y + 4, cx - 8, y + 5, gold);
                    g.fill(cx + 8, y + 4, x + pageW - 8, y + 5, gold);
                    diamond(g, cx, y + 4, INK_GOLD);
                }
            }
            case EPIGRAPH -> ink(g, s, cx - font.width(s) / 2, y, INK_NOTE);
            case HEAD, CYCLE -> {
                if (l.style() == Style.CYCLE && l.part() == 0) node(g, x + 3, y + 4, l.tag(), t);
                if (l.part() == 0) {
                    ink(g, s, tx, y, INK_HEAD);
                    ink(g, s, tx + 1, y, INK_HEAD);
                    g.fill(tx, y + 9, tx + Math.min(pageW - (tx - x), font.width(s) + 10), y + 10, alpha(120, INK_GOLD));
                } else ink(g, s, tx, y, INK_HEAD);
            }
            case GRID -> drawGrid(g, s, x, y);
            case METER -> drawMeter(g, s, x, y, t);
            case GAP -> { }
            default -> {
                int col = switch (l.style()) {
                    case NOTE -> INK_NOTE;
                    case GOLD -> INK_GOLD;
                    case DEATH -> INK_DEATH;
                    default -> INK;
                };
                if (distortion > 0.3f && ((idx * 31L + t / 180) % 13) == 0)                    // the ink wavers
                    ink(g, s, tx + 1, y + 1, alpha(150, 0x6A3A8A));
                ink(g, s, tx, y, col);
            }
        }
    }

    private void diamond(GuiGraphics g, int cx, int cy, int color) {
        int c = alpha(230, color);
        g.fill(cx - 2, cy, cx + 3, cy + 1, c);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, c);
        g.fill(cx, cy - 2, cx + 1, cy + 3, c);
    }

    private void node(GuiGraphics g, int sx, int cy, int tag, long t) {
        if (tag == 2) {                                                                      // gold branch: this cycle took another path
            g.fill(sx - 9, cy, sx - 3, cy + 1, INK_GOLD);
            diamond(g, sx - 10, cy, INK_GOLD);
        }
        int color = tag == 2 ? GOLD_CELL : tag == 1 ? ((t / 500) % 2 == 0 ? 0xFFFFF4D8 : 0xFFE9D9A8) : 0xFF7B6E5A;
        g.fill(sx - 3, cy - 3, sx + 4, cy + 4, INK_HEAD);
        g.fill(sx - 2, cy - 2, sx + 3, cy + 3, color);
    }

    private void drawGrid(GuiGraphics g, String pointId, int x, int y) {
        List<SanctuarySnapshot.CycleView> cs = snap.cycles;
        int n = Math.min(cs.size(), Math.max(1, pageW / 10));
        for (int k = 0; k < n; k++) {
            int cid = cs.get(cs.size() - n + k).id();
            int cx = x + k * 10;
            int kind = SanctuaryText.cell(snap, cid, pointId);
            if (SanctuaryText.cellChanged(snap, cid, pointId)) g.fill(cx - 1, y, cx + 9, y + 10, GOLD_CELL);
            g.fill(cx, y + 1, cx + 8, y + 9, kind == 0 ? CELL_EMPTY : kind == 1 ? OPT1 : kind == 2 ? OPT2 : OPT3);
            if (kind == 0) g.fill(cx + 1, y + 4, cx + 7, y + 5, TRACK_EDGE);
        }
    }

    private void drawMeter(GuiGraphics g, String scentText, int x, int y, long t) {
        int scent = 0;
        try { scent = Integer.parseInt(scentText); } catch (NumberFormatException ignored) { }
        int w = pageW - 4;
        g.fill(x, y, x + w, y + 10, TRACK_EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + 9, TRACK);
        int fill = (int) ((w - 2) * Math.max(0, Math.min(1000, scent)) / 1000.0);
        int pulse = 200 + (int) (40 * Math.sin(t / 800.0));
        if (fill > 0) g.fillGradient(x + 1, y + 1, x + 1 + fill, y + 9, alpha(pulse, 0x6A3A8A), alpha(pulse, 0x3A1F4A));
        for (int i = 1; i < WitchModel.LEVEL_AT.length; i++) {
            int tx = x + 1 + (int) ((w - 2) * WitchModel.LEVEL_AT[i] / 1000.0);
            g.fill(tx, y + 1, tx + 1, y + 9, alpha(170, INK_HEAD));
        }
    }

    private void drawArrows(GuiGraphics g, int mx, int my, long t) {
        int ay = by + bh - BORDER - 12;
        if (spread > 0) ink(g, "<", leftX + 2, ay, over(mx, my, leftX - 4, ay - 1, 22, 12) ? INK_HEAD : alpha(200, INK_GOLD));
        if (spread < spreadCount() - 1) ink(g, ">", rightX + pageW - 8, ay, over(mx, my, rightX + pageW - 18, ay - 1, 22, 12) ? INK_HEAD : alpha(200, INK_GOLD));
        if (over(mx, my, bx + bw - 16, by + 2, 14, 12)) g.drawString(font, "x", bx + bw - 12, by + 4, 0xFFFFFFFF);
        else g.drawString(font, "x", bx + bw - 12, by + 4, alpha(180, GOLD_LEAF));
    }

    private static boolean over(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private void drawRibbons(GuiGraphics g, int mx, int my) {
        Category[] all = Category.values();
        for (int i = 0; i < all.length; i++) {
            boolean sel = all[i] == cat;
            int x = bx + bw - 2, y = ribbonY(i), w = RW + (sel ? 8 : 0);
            boolean hover = over(mx, my, x, y, RW, ribbonH);
            int base = RIBBON[i];
            int light = hover || sel ? 0x28 : 0;
            int c = 0xFF000000 | (Math.min(255, ((base >> 16) & 0xFF) + light) << 16) | (Math.min(255, ((base >> 8) & 0xFF) + light) << 8) | Math.min(255, (base & 0xFF) + light);
            g.fill(x + 1, y + 2, x + w + 1, y + ribbonH + 2, 0x55000000);
            g.fill(x, y, x + w, y + ribbonH, c);
            g.fill(x, y, x + w, y + 1, alpha(70, 0xFFFFFF));
            g.fill(x, y + ribbonH - 1, x + w, y + ribbonH, alpha(90, 0x000000));
            if (sel) g.fill(x + w - 2, y, x + w, y + ribbonH, GOLD_LEAF);
            String label = font.plainSubstrByWidth(all[i].tab, w - 8);
            g.drawString(font, label, x + 5, y + (ribbonH - 8) / 2, sel ? 0xFFFFFFFF : 0xFFE9E0CE);
        }
    }

    /** Page turn: the text dissolves into bare paper while a soft shadow crosses the book. */
    private void drawTurn(GuiGraphics g, long t) {
        float p = (t - turnAt) / (float) TURN_MS;
        if (p < 0f || p >= 1f) return;
        float q = p * p * (3f - 2f * p);
        int y0 = by + BORDER + 14, y1 = by + bh - BORDER - 2;
        int a = (int) (235 * (1f - q));
        g.fill(leftX - 2, y0, leftX + pageW + 2, y1, alpha(a, PAPER));
        g.fill(rightX - 2, y0, rightX + pageW + 2, y1, alpha(a, PAPER));
        int x0 = bx + BORDER, x1 = bx + bw - BORDER;
        int sx = turnDir > 0 ? (int) (x1 - q * (x1 - x0)) : (int) (x0 + q * (x1 - x0));
        for (int i = 0; i < 7; i++) {
            int xx = turnDir > 0 ? sx + i : sx - i;
            if (xx < x0 || xx >= x1) continue;
            g.fill(xx, by + BORDER, xx + 1, by + bh - BORDER, alpha((int) ((50 - i * 7) * (1f - q * 0.5f)), PAPER_SHADE));
        }
    }
}
