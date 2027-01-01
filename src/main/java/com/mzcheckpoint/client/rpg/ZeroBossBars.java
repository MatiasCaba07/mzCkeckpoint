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
            g.drawCenteredString(mc.font, boss.getName(), width / 2, y, ZeroUi.TITLE);
            ZeroUi.bar(g, x, y + 12, w, 6, boss.getProgress(), 0xFFB0303C);
            // remates plateados en los extremos
            for (int end : new int[] {x - 4, x + w + 3}) {
                g.fill(end, y + 11, end + 1, y + 19, ZeroUi.SILVER);
                g.fill(end - 1, y + 13, end + 2, y + 17, ZeroUi.SILVER);
            }
            y += 24;
            if (++shown == 3) break;
        }
    }
}
