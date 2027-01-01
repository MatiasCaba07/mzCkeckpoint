package com.mzcheckpoint.client.rpg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/**
 * Menú principal de ZeroCheckpoint. Reemplaza al de Minecraft; "Menú clásico" lo devuelve durante la sesión, para
 * llegar a los botones de otros mods.
 */
public final class ZeroTitleScreen extends Screen {
    private static boolean classic;
    private final long openedAt = System.currentTimeMillis();

    private ZeroTitleScreen() { super(Component.literal("ZeroCheckpoint")); }

    static void replaceVanilla(Minecraft mc) {
        if (!classic && mc.screen != null && mc.screen.getClass() == TitleScreen.class) mc.setScreen(new ZeroTitleScreen());
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 30;
        button("play", x, y, 200, () -> minecraft.setScreen(new SelectWorldScreen(this)));
        button("multiplayer", x, y + 24, 200, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        button("options", x, y + 48, 200, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        button("quit", x, y + 72, 200, () -> minecraft.stop());
        button("classic", width - 106, height - 24, 100, () -> {
            classic = true;
            minecraft.setScreen(new TitleScreen());
        });
    }

    private void button(String id, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.translatable("menu.mzcheckpoint." + id), b -> action.run())
            .bounds(x, y, w, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF1A0F33, 0xFF05081A);
        g.fill(width / 2 - 110, height / 2 - 44, width / 2 + 110, height / 2 - 43, 0xFFB9C6E0);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.pose().pushMatrix();
        g.pose().translate(width / 2.0F, height / 2.0F - 78);
        g.pose().scale(2.5F, 2.5F);
        g.drawCenteredString(font, title, 0, 0, 0xFFC9B6F2);
        g.pose().popMatrix();
        g.drawCenteredString(font, Component.translatable("menu.mzcheckpoint.subtitle"), width / 2, height / 2 - 58, ZeroUi.SILVER);
        ZeroUi.skin(g, font, this);
        ZeroUi.fadeIn(g, width, height, openedAt);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
