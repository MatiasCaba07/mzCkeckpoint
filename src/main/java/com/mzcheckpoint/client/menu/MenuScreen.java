package com.mzcheckpoint.client.menu;

import com.mzcheckpoint.menu.MenuPackets;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Draws whatever menu the server describes: tabs, scrollable rows with buttons and optional text fields. */
public final class MenuScreen extends Screen {
    private record Line(FormattedCharSequence text, int y) { }

    private MenuPackets.Page page;
    private int scroll, left, top, panelWidth, panelHeight;
    private final List<Line> lines = new ArrayList<>();
    private final List<EditBox> boxes = new ArrayList<>();
    private final List<String> typed = new ArrayList<>();

    public MenuScreen(MenuPackets.Page page) {
        super(page.title());
        this.page = page;
    }

    public boolean shows(MenuPackets.Page other) { return page.menu().equals(other.menu()); }

    public void update(MenuPackets.Page next) {
        if (next.tab() != page.tab()) scroll = 0;
        page = next;
        rebuildWidgets();
    }

    private void send(String action) {
        List<String> values = new ArrayList<>();
        for (EditBox b : boxes) values.add(b.getValue());
        ClientPlayNetworking.send(new MenuPackets.Action(page.menu(), page.tab(), action, values));
    }

    @Override
    protected void init() {
        typed.clear();
        for (EditBox b : boxes) typed.add(b.getValue());
        lines.clear();
        boxes.clear();
        panelWidth = Math.min(width - 16, 330);
        panelHeight = height - 16;
        left = (width - panelWidth) / 2;
        top = 8;
        int y = top + 20;
        if (!page.tabs().isEmpty()) {
            int w = (panelWidth - 12) / page.tabs().size();
            for (int i = 0; i < page.tabs().size(); i++) {
                int tab = i;
                Button b = Button.builder(page.tabs().get(i), bb -> {
                    scroll = 0;
                    ClientPlayNetworking.send(new MenuPackets.Action(page.menu(), tab, "open", List.of()));
                }).bounds(left + 6 + i * w, y, w - 2, 16).build();
                b.active = i != page.tab();
                addRenderableWidget(b);
            }
            y += 22;
        }
        int bottom = top + panelHeight - (page.inputs().isEmpty() ? 24 : 46);
        scroll = Math.max(0, Math.min(scroll, page.rows().size() - 1));
        for (int i = scroll; i < page.rows().size(); i++) {
            MenuPackets.Row row = page.rows().get(i);
            int buttonsWidth = 0;
            for (MenuPackets.Btn b : row.buttons()) buttonsWidth += font.width(b.label()) + 12;
            boolean below = buttonsWidth > panelWidth / 2;                 // wide button groups go under their text
            List<FormattedCharSequence> wrapped = font.split(row.text(), panelWidth - 16 - (below ? 0 : buttonsWidth));
            int textHeight = wrapped.size() * 10;
            int rowHeight = below ? textHeight + 18 : Math.max(textHeight, row.buttons().isEmpty() ? 10 : 16);
            if (y + rowHeight > bottom && i > scroll) break;
            for (int k = 0; k < wrapped.size(); k++) lines.add(new Line(wrapped.get(k), y + k * 10 + (below ? 0 : 3)));
            int x = below ? left + 8 : left + panelWidth - 8 - buttonsWidth;
            for (MenuPackets.Btn b : row.buttons()) {
                int w = font.width(b.label()) + 10;
                addRenderableWidget(Button.builder(b.label(), bb -> send(b.action()))
                        .bounds(x, below ? y + textHeight : y, w, 16).build());
                x += w + 2;
            }
            y += rowHeight + 3;
        }
        for (int i = 0; i < page.inputs().size(); i++) {
            int w = (panelWidth - 16) / page.inputs().size();
            EditBox box = new EditBox(font, left + 8 + i * w, top + panelHeight - 42, w - 6, 16, Component.literal(page.inputs().get(i)));
            box.setMaxLength(9);
            box.setHint(Component.literal(page.inputs().get(i)));
            if (i < typed.size()) box.setValue(typed.get(i));
            boxes.add(box);
            addRenderableWidget(box);
        }
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(left + panelWidth / 2 - 30, top + panelHeight - 20, 60, 16).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int next = Math.max(0, Math.min(page.rows().size() - 1, scroll - (int) Math.signum(scrollY)));
        if (next != scroll) {
            scroll = next;
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xA0000000);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xF0181420);
        g.fill(left, top, left + panelWidth, top + 1, 0xFFB89A44);
        g.fill(left, top + panelHeight - 1, left + panelWidth, top + panelHeight, 0xFFB89A44);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawString(font, title, left + (panelWidth - font.width(title)) / 2, top + 7, 0xFFE9D08A, false);
        for (Line line : lines) g.drawString(font, line.text(), left + 8, line.y(), 0xFFE8E4F0, false);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
