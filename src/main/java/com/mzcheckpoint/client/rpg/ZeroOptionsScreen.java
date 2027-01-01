package com.mzcheckpoint.client.rpg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/**
 * Opciones: pestañas arriba y los ajustes más usados en filas. Cambian las mismas opciones de Minecraft; el resto queda
 * en «Todos los ajustes». SIN COMPILAR NI PROBAR.
 */
final class ZeroOptionsScreen extends Screen {
    private enum Tab { GAME, GRAPHICS, AUDIO, CONTROLS }

    private static final int PANEL = 280, ROW = 22;
    private static Tab tab = Tab.GAME;

    /** Fila dibujada: nombre, valor y cuánto llena la barra (negativo: sin barra). */
    private record Row(Component name, Supplier<String> value, Supplier<Float> fill) {}

    private final Screen parent;
    private final long openedAt = System.currentTimeMillis();
    private final List<Row> rows = new ArrayList<>();

    ZeroOptionsScreen(Screen parent) {
        super(Component.translatable("menu.mzcheckpoint.options"));
        this.parent = parent;
    }

    private int left() { return (width - PANEL) / 2; }
    private int top() { return Math.max(4, (height - 220) / 2); }

    @Override
    protected void init() {
        rows.clear();
        int x = left(), y = top();
        int tabW = PANEL / Tab.values().length;
        for (Tab t : Tab.values()) {
            Button b = Button.builder(Component.translatable("ui.mzcheckpoint.options." + t.name().toLowerCase(java.util.Locale.ROOT)), btn -> {
                tab = t;
                rebuildWidgets();
            }).bounds(x + t.ordinal() * tabW, y + 18, tabW, 18).build();
            b.active = t != tab;
            addRenderableWidget(b);
        }
        var o = minecraft.options;
        switch (tab) {
            case GAME -> {
                whole("fov", o.fov(), 30, 110, 5);
                fraction("sensitivity", o.sensitivity());
                toggle("subtitles", o.showSubtitles());
                toggle("bobbing", o.bobView());
            }
            case GRAPHICS -> {
                whole("distance", o.renderDistance(), 2, 32, 1);
                whole("fps", o.framerateLimit(), 10, 260, 10);
                fraction("brightness", o.gamma());
                toggle("fullscreen", o.fullscreen());
            }
            case AUDIO -> {
                for (SoundSource s : new SoundSource[] {SoundSource.MASTER, SoundSource.MUSIC, SoundSource.VOICE,
                        SoundSource.HOSTILE, SoundSource.AMBIENT, SoundSource.PLAYERS})
                    fraction("sound." + s.getName(), o.getSoundSourceOptionInstance(s));
            }
            case CONTROLS -> addRenderableWidget(Button.builder(Component.translatable("ui.mzcheckpoint.options.keys"),
                b -> minecraft.setScreen(new KeyBindsScreen(this, o))).bounds(width / 2 - 90, y + 70, 180, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("ui.mzcheckpoint.options.all"),
            b -> minecraft.setScreen(new OptionsScreen(this, o))).bounds(x, y + 192, 136, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
            .bounds(x + PANEL - 136, y + 192, 136, 20).build());
    }

    private int rowY(int i) { return top() + 44 + i * ROW; }

    private void step(int x, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, rowY(rows.size()), 18, 18).build());
    }

    private void whole(String key, OptionInstance<Integer> option, int min, int max, int by) {
        step(left() + 130, "<", () -> option.set(Math.max(min, option.get() - by)));
        step(left() + PANEL - 18, ">", () -> option.set(Math.min(max, option.get() + by)));
        rows.add(new Row(Component.translatable("ui.mzcheckpoint.option." + key), () -> String.valueOf(option.get()),
            () -> (option.get() - min) / (float) (max - min)));
    }

    private void fraction(String key, OptionInstance<Double> option) {
        step(left() + 130, "<", () -> option.set(Math.max(0.0, Math.round(option.get() * 20 - 1) / 20.0)));
        step(left() + PANEL - 18, ">", () -> option.set(Math.min(1.0, Math.round(option.get() * 20 + 1) / 20.0)));
        rows.add(new Row(Component.translatable("ui.mzcheckpoint.option." + key), () -> Math.round(option.get() * 100) + " %",
            () -> (float) (double) option.get()));
    }

    private void toggle(String key, OptionInstance<Boolean> option) {
        int y = rowY(rows.size());
        addRenderableWidget(Button.builder(onOff(option.get()), b -> {
            option.set(!option.get());
            b.setMessage(onOff(option.get()));
        }).bounds(left() + 130, y, PANEL - 130, 18).build());
        rows.add(new Row(Component.translatable("ui.mzcheckpoint.option." + key), () -> "", () -> -1.0F));
    }

    private static Component onOff(boolean on) { return Component.translatable(on ? "gui.yes" : "gui.no"); }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        ZeroUi.backdrop(g, width, height);
        ZeroUi.panel(g, left() - 8, top(), PANEL + 16, 218);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        ZeroUi.skin(g, font, this);
        g.drawCenteredString(font, title, width / 2, top() + 6, ZeroUi.TITLE);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int y = rowY(i);
            g.drawString(font, r.name(), left() + 4, y + 5, ZeroUi.TEXT, true);
            float fill = r.fill().get();
            if (fill < 0) continue;
            int x = left() + 154, w = PANEL - 178;
            g.drawCenteredString(font, r.value().get(), x + w / 2, y + 2, ZeroUi.SILVER);
            ZeroUi.bar(g, x, y + 13, w, 3, fill, ZeroUi.VIOLET);
        }
        ZeroUi.fadeIn(g, width, height, openedAt);
    }

    @Override
    public void removed() { minecraft.options.save(); }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
