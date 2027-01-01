package com.mzcheckpoint.client.rpg;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;

/**
 * Muerte sin cinemática de Return by Death (no había un punto de regreso). Con punto de regreso, {@link ReviveCinematic}
 * tapa esta pantalla y reaparece sola; aquí no se toca esa lógica. SIN COMPILAR NI PROBAR.
 */
final class ZeroDeathScreen extends Screen {
    private static final int WIDTH = 180, DELAY_TICKS = 20;
    private final long openedAt = System.currentTimeMillis();
    private int ticks;

    ZeroDeathScreen() { super(Component.translatable("ui.mzcheckpoint.death.title")); }

    @Override
    protected void init() {
        int x = width / 2 - WIDTH / 2, y = height / 2 + 14;
        button("ui.mzcheckpoint.death.retry", x, y, () -> {
            if (minecraft.player != null) minecraft.player.respawn();
        });
        button("ui.mzcheckpoint.to_title", x, y + 24, () -> {
            boolean local = minecraft.isLocalServer();
            minecraft.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
            if (local) minecraft.disconnectWithSavingScreen();
            else minecraft.disconnectWithProgressScreen();
            TitleScreen title = new TitleScreen();
            minecraft.setScreen(local ? title : new JoinMultiplayerScreen(title));
        });
    }

    private void button(String key, int x, int y, Runnable action) {
        Button b = Button.builder(Component.translatable(key), btn -> action.run()).bounds(x, y, WIDTH, 20).build();
        b.active = ticks >= DELAY_TICKS;
        addRenderableWidget(b);
    }

    @Override
    public void tick() {
        if (minecraft.player == null) return;
        if (!minecraft.player.isDeadOrDying()) {
            minecraft.setScreen(null);
            return;
        }
        ticks++;
        boolean ready = ticks >= DELAY_TICKS && !ReviveCinematic.isActive();
        for (var child : children()) if (child instanceof Button b) b.active = ready;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1.0F, (System.currentTimeMillis() - openedAt) / 900.0F);
        int alpha = (int) (235 * in) << 24;
        g.fillGradient(0, 0, width, height, alpha | 0x12061F, alpha | 0x2A0E4A);
        // grietas de luz violeta que suben desde abajo
        for (int i = 0; i < 24; i++) {
            int x = (i * 97 + 31) % Math.max(1, width);
            int len = 20 + (i * 53) % Math.max(20, height / 2);
            g.fillGradient(x, height - (int) (len * in), x + 1 + i % 2, height, 0x008A4FD0, 0x808A4FD0);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        ZeroUi.skin(g, font, this);
        g.fillGradient(0, 0, width, height / 4, 0x90000000, 0x00000000);
        g.fillGradient(0, height * 3 / 4, width, height, 0x00000000, 0x90000000);
        g.pose().pushMatrix();
        g.pose().translate(width / 2.0F - 3.5F * 3, height / 2.0F - 78);
        g.pose().scale(3.0F, 3.0F);
        ZeroUi.icon(g, "skull", 0, 0, ZeroUi.RED);
        g.pose().popMatrix();
        g.pose().pushMatrix();
        g.pose().translate(width / 2.0F, height / 2.0F - 46);
        g.pose().scale(2.5F, 2.5F);
        g.drawCenteredString(font, title, 0, 0, 0xFFC9A7FF);
        g.pose().popMatrix();
        g.drawCenteredString(font, Component.translatable("ui.mzcheckpoint.death.hope"), width / 2, height / 2 - 14, ZeroUi.SILVER);
        ZeroUi.fadeIn(g, width, height, openedAt);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean isPauseScreen() { return false; }
}
