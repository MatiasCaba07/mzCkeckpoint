package com.mzcheckpoint.client.rpg;

import com.mzcheckpoint.rpg.RpgActionPayload;
import com.mzcheckpoint.rpg.RpgInventory;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * Inventario de ZeroCheckpoint: equipo a la izquierda, objetos por categoría y el detalle del elegido. Sin cuadrícula de
 * fabricación. Reemplaza al inventario de Minecraft en modo RPG.
 */
final class InventoryRpgScreen extends Screen {
    private enum Category { ALL, WEAPONS, ARMOR, CONSUMABLES, RELICS, OTHER }

    private static final int CELL = 20, COLUMNS = 9, ROWS = 4, PANEL = 210;
    private static Category category = Category.ALL;

    /** Casilla elegida: de la mochila, o de lo puesto si {@code worn}. */
    private int selected = -1;
    private final long openedAt = System.currentTimeMillis();
    private boolean worn, confirmDrop;
    private final List<Integer> shown = new ArrayList<>();
    private final List<ItemStack> seen = new ArrayList<>();

    InventoryRpgScreen() { super(Component.translatable("rpg.mzcheckpoint.inventory")); }

    private int left() { return (width - PANEL) / 2; }
    private int top() { return Math.max(2, (height - 220) / 2); }

    private static Category categoryOf(ItemStack s) {
        if (RpgInventory.armorSlot(s) != null) return Category.ARMOR;
        if (s.has(DataComponents.WEAPON) || s.has(DataComponents.TOOL)) return Category.WEAPONS;
        if (s.has(DataComponents.CONSUMABLE)) return Category.CONSUMABLES;
        if (BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("mzcheckpoint")) return Category.RELICS;
        return Category.OTHER;
    }

    private ItemStack selectedStack() {
        if (selected < 0 || minecraft.player == null) return ItemStack.EMPTY;
        return worn ? minecraft.player.getItemBySlot(RpgInventory.WORN[selected]) : minecraft.player.getInventory().getItem(selected);
    }

    private List<ItemStack> snapshot() {
        List<ItemStack> out = new ArrayList<>();
        Inventory inv = minecraft.player.getInventory();
        for (int i = 0; i < RpgInventory.CARRIED; i++) out.add(inv.getItem(i).copy());
        for (var slot : RpgInventory.WORN) out.add(minecraft.player.getItemBySlot(slot).copy());
        return out;
    }

    @Override
    protected void init() {
        if (minecraft.player == null) return;
        seen.clear();
        seen.addAll(snapshot());
        if (selectedStack().isEmpty()) selected = -1;
        int x = left(), y = top();

        int tabW = PANEL / 3;
        for (Category c : Category.values()) {
            Button b = Button.builder(Component.translatable("rpg.mzcheckpoint.category." + c.name().toLowerCase(java.util.Locale.ROOT)), btn -> {
                category = c;
                selected = -1;
                rebuildWidgets();
            }).bounds(x + (c.ordinal() % 3) * tabW, y + 14 + (c.ordinal() / 3) * 18, tabW, 18).build();
            b.active = c != category;
            addRenderableWidget(b);
        }

        // los objetos de la categoría se compactan al principio de la cuadrícula
        shown.clear();
        Inventory inv = minecraft.player.getInventory();
        for (int i = 0; i < RpgInventory.CARRIED; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && (category == Category.ALL || categoryOf(s) == category)) shown.add(i);
        }
        for (int n = 0; n < COLUMNS * ROWS; n++) {
            int slot = n < shown.size() ? shown.get(n) : -1;
            cell(gridX(n), gridY(n), slot, false);
        }
        for (int i = 0; i < RpgInventory.WORN.length; i++) cell(wornX(), wornY(i), i, true);

        int by = y + 188;
        ItemStack s = selectedStack();
        if (!s.isEmpty()) {
            if (worn) {
                action("unequip", x, by, PANEL, RpgActionPayload.UNEQUIP);
            } else {
                action(RpgInventory.armorSlot(s) != null ? "equip" : "wield", x, by, 70, RpgActionPayload.EQUIP);
                action("offhand", x + 70, by, 70, RpgActionPayload.OFFHAND);
                addRenderableWidget(Button.builder(Component.translatable("rpg.mzcheckpoint.item." + (confirmDrop ? "confirm" : "drop")), btn -> {
                    if (confirmDrop) {
                        RpgClient.send(RpgActionPayload.DROP, selected, 0, 0);
                        selected = -1;
                    }
                    confirmDrop = !confirmDrop;
                    rebuildWidgets();
                }).bounds(x + 140, by, 70, 20).build());
            }
        }
        addRenderableWidget(Button.builder(Component.translatable("rpg.mzcheckpoint.screen"), b -> minecraft.setScreen(new RpgScreen()))
            .bounds(width - 86, 4, 80, 20).build());
    }

    private int gridX(int n) { return left() + (PANEL - COLUMNS * CELL) / 2 + (n % COLUMNS) * CELL; }
    private int gridY(int n) { return top() + 54 + (n / COLUMNS) * CELL; }
    private int wornX() { return left() - CELL - 8; }
    private int wornY(int i) { return top() + 54 + i * CELL; }

    private void cell(int x, int y, int slot, boolean isWorn) {
        Button b = Button.builder(Component.empty(), btn -> {
            selected = slot;
            worn = isWorn;
            confirmDrop = false;
            rebuildWidgets();
        }).bounds(x, y, CELL, CELL).build();
        b.active = slot >= 0 && (!isWorn || !minecraft.player.getItemBySlot(RpgInventory.WORN[slot]).isEmpty());
        addRenderableWidget(b);
    }

    private void action(String name, int x, int y, int w, int action) {
        addRenderableWidget(Button.builder(Component.translatable("rpg.mzcheckpoint.item." + name),
            b -> RpgClient.send(action, selected, 0, 0)).bounds(x, y, w, 20).build());
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !RpgClient.active()) {
            onClose();
            return;
        }
        List<ItemStack> now = snapshot();
        for (int i = 0; i < now.size(); i++)
            if (i >= seen.size() || !ItemStack.matches(now.get(i), seen.get(i))) {
                confirmDrop = false;
                rebuildWidgets();
                return;
            }
    }

    private void icon(GuiGraphics g, ItemStack s, int x, int y) {
        if (s.isEmpty()) return;
        g.renderItem(s, x + 2, y + 2);
        g.renderItemDecorations(font, s, x + 2, y + 2);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        if (minecraft.player == null) return;
        ZeroUi.skin(g, font, this);
        g.drawCenteredString(font, title, width / 2, top() + 2, ZeroUi.TITLE);
        Inventory inv = minecraft.player.getInventory();
        for (int n = 0; n < shown.size(); n++) {
            int slot = shown.get(n);
            icon(g, inv.getItem(slot), gridX(n), gridY(n));
            // marca plateada: está en la barra rápida
            if (slot < 9) g.fill(gridX(n) + 3, gridY(n) + CELL - 2, gridX(n) + CELL - 3, gridY(n) + CELL - 1, 0xFFB9C6E0);
        }
        for (int i = 0; i < RpgInventory.WORN.length; i++)
            icon(g, minecraft.player.getItemBySlot(RpgInventory.WORN[i]), wornX(), wornY(i));

        ZeroUi.fadeIn(g, width, height, openedAt);
        ItemStack s = selectedStack();
        if (s.isEmpty()) return;
        int x = left(), y = top() + 138;
        g.drawString(font, s.getHoverName().copy().withStyle(s.getRarity().color()), x, y, 0xFFFFFFFF, true);
        ItemLore lore = s.get(DataComponents.LORE);
        if (lore == null) return;
        y += 12;
        for (Component line : lore.lines())
            for (var row : font.split(line, PANEL)) {
                if (y > top() + 176) return;
                g.drawString(font, row, x, y, 0xFFC9C9D8, true);
                y += 10;
            }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        ZeroUi.backdrop(g, width, height);
        ZeroUi.panel(g, left() - 6, top() - 2, PANEL + 12, 214);
        ZeroUi.panel(g, wornX() - 4, wornY(0) - 4, CELL + 8, RpgInventory.WORN.length * CELL + 8);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
