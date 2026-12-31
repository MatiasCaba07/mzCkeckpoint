package com.mzcheckpoint.client.body;

import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.body.mc.BodyHudPayload;
import com.mzcheckpoint.body.mc.BodyTreatPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Pantalla del cuerpo (como la de First Aid): muestra la vida de cada parte y, con una venda o una curita en la mano principal, tocar una parte la trata.
 * También tiene los ajustes del indicador (visible, posición, tamaño). La decisión final la toma el servidor.
 * UNVERIFIED APIs (1.21.11): Screen#mouseClicked(MouseButtonEvent, boolean) — se usa un botón por parte para no depender de ella; Button.builder, GuiGraphics#drawString.
 */
public final class BodyScreen extends Screen {
    private static final int[][] BOX = { // x, y, w, h en unidades del dibujo (16×32)
        {4, 0, 8, 8}, {4, 8, 8, 12}, {12, 8, 4, 12}, {0, 8, 4, 12}, {8, 20, 4, 6}, {4, 20, 4, 6}, {8, 26, 4, 6}, {4, 26, 4, 6}
    };
    private static final BodyPart[] ORDER = {BodyPart.HEAD, BodyPart.TORSO, BodyPart.ARM_L, BodyPart.ARM_R, BodyPart.LEG_L, BodyPart.LEG_R, BodyPart.FOOT_L, BodyPart.FOOT_R};

    private static final int U = 8;   // píxeles por unidad

    public BodyScreen() { super(Component.translatable("mzcheckpoint.pantalla.cuerpo")); }

    @Override
    protected void init() {
        int ox = width / 2 - 8 * U, oy = 30;
        for (int k = 0; k < ORDER.length; k++) {
            BodyPart part = ORDER[k];
            int[] b = BOX[k];
            addRenderableWidget(Button.builder(Component.empty(), btn -> {
                if (ClientPlayNetworking.canSend(BodyTreatPayload.TYPE)) ClientPlayNetworking.send(new BodyTreatPayload(part.ordinal()));
            }).bounds(ox + b[0] * U, oy + b[1] * U, b[2] * U, b[3] * U).build());
        }
        int by = height - 28, bw = 90;
        addRenderableWidget(Button.builder(Component.translatable(BodyHudClient.isVisible() ? "mzcheckpoint.pantalla.hud_si" : "mzcheckpoint.pantalla.hud_no"), b -> { BodyHudClient.toggleVisible(); rebuildWidgets(); })
            .bounds(width / 2 - 2 * bw - 6, by, bw, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mzcheckpoint.hud.posicion." + BodyHudClient.position()), b -> { BodyHudClient.cyclePosition(); rebuildWidgets(); })
            .bounds(width / 2 - bw - 2, by, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("−"), b -> { BodyHudClient.adjustScale(-0.1); rebuildWidgets(); }).bounds(width / 2 + 2, by, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> { BodyHudClient.adjustScale(0.1); rebuildWidgets(); }).bounds(width / 2 + 24, by, 20, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mzcheckpoint.pantalla.cerrar"), b -> onClose()).bounds(width / 2 + 50, by, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        BodyHudPayload p = BodyHudClient.payload();
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
        int ox = width / 2 - 8 * U, oy = 30;
        if (p == null) { g.drawCenteredString(font, Component.translatable("mzcheckpoint.pantalla.sin_datos"), width / 2, oy + 60, 0xFFAAAAAA); return; }
        for (int k = 0; k < ORDER.length; k++) {
            BodyPart part = ORDER[k];
            int[] b = BOX[k];
            int x = ox + b[0] * U, y = oy + b[1] * U, w = b[2] * U, h = b[3] * U;
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, BodyHudClient.colorFor(part, p));
            if ((p.aidMask() & (1 << part.ordinal())) != 0) g.fill(x + 1, y + h - 4, x + w - 1, y + h - 1, 0xFF4AA3FF);
            if (mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h) {
                boolean lost = (p.lostMask() & (1 << part.ordinal())) != 0;
                Component name = Component.translatable("mzcheckpoint.cuerpo.parte." + part.key());
                Component line = lost ? Component.translatable("mzcheckpoint.cuerpo.estado.perdida")
                    : Component.translatable("mzcheckpoint.pantalla.vida", name, String.format(Locale.ROOT, "%.1f", p.hp10()[part.ordinal()] / 10.0), String.format(Locale.ROOT, "%.0f", p.max10()[part.ordinal()] / 10.0));
                g.drawCenteredString(font, line, width / 2, oy + 32 * U + 6, 0xFFFFFFFF);
            }
        }
        g.drawCenteredString(font, Component.translatable("mzcheckpoint.pantalla.ayuda"), width / 2, oy + 32 * U + 20, 0xFFB0B0B0);
    }

    @Override public boolean isPauseScreen() { return false; }
}
