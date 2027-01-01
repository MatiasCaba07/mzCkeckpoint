package com.mzcheckpoint.client.rpg;

import java.util.Collection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;

/**
 * Barras de jefe comunes (hoy, Elsa). La Ballena Blanca y Petelgeuse conservan las suyas. La usa
 * {@code BossBarSkinMixin}. SIN COMPILAR NI PROBAR.
 */
public final class ZeroBossBars {
    private ZeroBossBars() {}

    public static boolean active() { return RpgClient.active(); }

    public static void render(GuiGraphics g, Collection<LerpingBossEvent> bosses) {
        Minecraft mc = Minecraft.getInstance();
        int width = g.guiWidth();
        // no pisa el panel del jugador, arriba a la izquierda
        int w = Math.max(120, Math.min(220, width - 330)), x = (width - w) / 2, y = 6, shown = 0;
        for (LerpingBossEvent boss : bosses) {
            ZeroUi.icon(g, "skull", x, y + 1, ZeroUi.RED);
            g.drawCenteredString(mc.font, boss.getName(), width / 2, y, ZeroUi.TITLE);
            ZeroUi.bar(g, x, y + 12, w, 7, boss.getProgress(), 0xFFD2264E);
            // marco dorado y rombos en los extremos
            g.fill(x - 2, y + 10, x + w + 2, y + 11, 0x90E8C97A);
            g.fill(x - 2, y + 20, x + w + 2, y + 21, 0x90E8C97A);
            ZeroUi.icon(g, "diamond", x - 8, y + 12, ZeroUi.GOLD);
            ZeroUi.icon(g, "diamond", x + w + 3, y + 12, ZeroUi.GOLD);
            y += 28;
            if (++shown == 3) break;
        }
    }
}
