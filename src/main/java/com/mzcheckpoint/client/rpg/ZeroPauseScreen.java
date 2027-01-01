package com.mzcheckpoint.client.rpg;

import com.mzcheckpoint.rpg.RpgProfile;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;

/** Pausa: columna de acciones a la izquierda y el mundo a la vista a la derecha. SIN COMPILAR NI PROBAR. */
final class ZeroPauseScreen extends Screen {
    private static final int COLUMN = 160;
    private final long openedAt = System.currentTimeMillis();

    ZeroPauseScreen() { super(Component.translatable("ui.mzcheckpoint.pause")); }

    private int left() { return Math.max(12, width / 10); }
    private int top() { return Math.max(34, height / 2 - 82); }

    @Override
    protected void init() {
        int x = left(), y = top();
        button("ui.mzcheckpoint.resume", x, y, () -> minecraft.setScreen(null));
        button("rpg.mzcheckpoint.screen", x, y + 24, () -> minecraft.setScreen(new RpgScreen()));
        button("menu.mzcheckpoint.options", x, y + 48, () -> minecraft.setScreen(new ZeroOptionsScreen(this)));
        button("ui.mzcheckpoint.to_title", x, y + 72, this::toTitle);
        button("menu.mzcheckpoint.quit", x, y + 96, () -> minecraft.stop());
        // la pausa de Minecraft sigue a mano: logros, estadísticas, abrir en LAN y botones de otros mods
        button("menu.mzcheckpoint.classic", x, y + 128, () -> {
            ZeroScreens.classicPause = true;
            minecraft.setScreen(new PauseScreen(true));
        });
    }

    private void button(String key, int x, int y, Runnable action) {
        addRenderableWidget(Button.builder(Component.translatable(key), b -> action.run()).bounds(x, y, COLUMN, 20).build());
    }

    /** Lo mismo que «Guardar y salir» de Minecraft. */
    private void toTitle() {
        boolean local = minecraft.isLocalServer();
        minecraft.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
        if (local) minecraft.disconnectWithSavingScreen();
        else minecraft.disconnectWithProgressScreen();
        TitleScreen title = new TitleScreen();
        minecraft.setScreen(local ? title : new JoinMultiplayerScreen(title));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0x901A0F33, 0xC005081A);
        ZeroUi.panel(g, left() - 10, top() - 28, COLUMN + 20, 184);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        ZeroUi.skin(g, font, this);
        g.drawCenteredString(font, title, left() + COLUMN / 2, top() - 18, ZeroUi.TITLE);
        int x = width - 148, y = height - 52;
        if (RpgClient.state != null && minecraft.player != null && x > left() + COLUMN + 16) {
            ZeroUi.panel(g, x, y, 136, 40);
            g.drawString(font, Component.translatable("rpg.mzcheckpoint.rank", RpgProfile.rankOf(RpgClient.state.xp())),
                x + 8, y + 7, ZeroUi.GOLD, true);
            float health = minecraft.player.getHealth(), max = Math.max(1.0F, minecraft.player.getMaxHealth());
            String hp = (int) Math.ceil(health) + " / " + (int) Math.ceil(max);
            g.drawString(font, hp, x + 128 - font.width(hp), y + 7, ZeroUi.TEXT, true);
            ZeroUi.bar(g, x + 8, y + 24, 120, 6, health / max, 0xFFB0305C);
        }
        ZeroUi.fadeIn(g, width, height, openedAt);
    }
}
