package com.mzcheckpoint.client.cult;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Reading screen of the Witch Cult's Gospels and documents: a dark leather cover around one page of aged paper, with the cult's red eye as a watermark. Gospels get a thick cover,
 * documents a plain sheet. Buttons turn pages; the server decides the text (dynamic clue page included). Like SanctuaryScreen it draws its own background (no vanilla blur).
 * UNVERIFIED APIs: Screen#renderBackground(GuiGraphics,int,int,float), Screen#init/addRenderableWidget, Button.builder(...).bounds(...).build(), GuiGraphics#fill/drawString(Font,String,int,int,int,boolean).
 */
public final class GospelScreen extends Screen {
    private final boolean gospel; private final String heading; private final List<String> pages;
    private int page, bx, by, bw, bh;
    private List<String> lines = new ArrayList<>();
    private Button prev, next;

    public GospelScreen(String kind, String title, String body) {
        super(Component.literal(title));
        this.gospel = kind.startsWith("witch_gospel");
        this.heading = title;
        List<String> p = new ArrayList<>();
        for (String s : body.split("\u0001")) if (!s.isBlank()) p.add(s);
        this.pages = p.isEmpty() ? List.of("...") : p;
    }

    @Override
    protected void init() {
        clearWidgets();
        bw = Math.min(width - 16, 230); bh = Math.min(height - 16, 190);
        bx = (width - bw) / 2; by = (height - bh) / 2;
        prev = Button.builder(Component.literal("<"), b -> turn(-1)).bounds(bx + 8, by + bh - 20, 22, 14).build();
        next = Button.builder(Component.literal(">"), b -> turn(1)).bounds(bx + bw - 30, by + bh - 20, 22, 14).build();
        addRenderableWidget(prev); addRenderableWidget(next);
        addRenderableWidget(Button.builder(Component.literal("x"), b -> onClose()).bounds(bx + bw - 18, by + 3, 14, 12).build());
        wrap(); update();
    }

    private void turn(int d) { page = Math.max(0, Math.min(pages.size() - 1, page + d)); wrap(); update(); }
    private void update() { if (prev != null) { prev.active = page > 0; next.active = page < pages.size() - 1; } }

    private void wrap() {
        lines = new ArrayList<>();
        int maxW = bw - 36;
        for (String para : pages.get(page).split("\n", -1)) {
            if (para.isEmpty()) { lines.add(""); continue; }
            StringBuilder cur = new StringBuilder();
            for (String w : para.split(" ")) {
                String t = cur.length() == 0 ? w : cur + " " + w;
                if (font.width(t) > maxW && cur.length() > 0) { lines.add(cur.toString()); cur = new StringBuilder(w); } else cur = new StringBuilder(t);
            }
            lines.add(cur.toString());
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xC0050208);
        int cover = gospel ? 0xFF2A1F3C : 0xFF3A3028, edge = gospel ? 0xFF140E1E : 0xFF1E1812;
        g.fill(bx + 4, by + 5, bx + bw + 4, by + bh + 5, 0x66000000);
        g.fill(bx, by, bx + bw, by + bh, edge);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, cover);
        int m = gospel ? 8 : 5;
        g.fill(bx + m, by + m, bx + bw - m, by + bh - m, 0xFFC9BC98);                                  // paper
        g.fill(bx + m, by + bh - m - 1, bx + bw - m, by + bh - m, 0xFF9C8E6C);
        if (gospel) {                                                                                   // gold corners + eye watermark
            int gl = 0xFFB89A44;
            for (int i = 0; i < 6; i++) { g.fill(bx + 2 + i, by + 2, bx + 3 + i, by + 3, gl); g.fill(bx + 2, by + 2 + i, bx + 3, by + 3 + i, gl); g.fill(bx + bw - 3 - i, by + bh - 3, bx + bw - 2 - i, by + bh - 2, gl); g.fill(bx + bw - 3, by + bh - 3 - i, bx + bw - 2, by + bh - 2 - i, gl); }
        }
        int cx = bx + bw / 2, cy = by + bh / 2;
        for (int i = -14; i <= 14; i++) { int h = (int) (6 * Math.sqrt(Math.max(0, 1 - (i / 14.0) * (i / 14.0)))); g.fill(cx + i, cy - h, cx + i + 1, cy - h + 1, 0x30A03030); g.fill(cx + i, cy + h, cx + i + 1, cy + h + 1, 0x30A03030); }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0x40A03030);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);                                                                    // background above, then the buttons
        int x = bx + (gospel ? 18 : 14), y = by + (gospel ? 16 : 12);
        for (String l : lines) { if (y > by + bh - 30) break; g.drawString(font, l, x, y, 0xFF2A2018, false); y += 10; }
        String num = (page + 1) + " / " + pages.size();
        g.drawString(font, num, bx + (bw - font.width(num)) / 2, by + bh - 17, 0xFF4A3C2A, false);
        g.drawString(font, heading, bx + 4, by - 11, 0xFFD8C890, false);
    }
}
