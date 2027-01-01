package com.mzcheckpoint.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mzcheckpoint.client.rpg.RpgClient;
import com.mzcheckpoint.client.rpg.ZeroUi;
import com.mzcheckpoint.npc.QuestPayload;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Las misiones en pantalla: un recuadro con la que se está siguiendo (qué hacer, a qué distancia y hacia dónde), un rombo
 * sobre el lugar, y la lista completa con la tecla J. Si no se eligió ninguna, se sigue la principal.
 * El rombo se proyecta a mano desde la cámara (ojos o sobre el hombro).
 * APIs SIN VERIFICAR (1.21.11): KeyBindingHelper, KeyMapping.Category.MISC, Button.builder/tooltip, Screen#render.
 */
public final class QuestClient implements ClientModInitializer {
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "quests");
    private static final String ARROWS = "↑↗→↘↓↙←↖";
    private static final int WIDTH = 170;

    private static List<QuestPayload.Entry> quests = List.of();
    private static String tracked = "main";
    private static KeyMapping key;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.mzcheckpoint.quests", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, KeyMapping.Category.MISC));
        ClientPlayNetworking.registerGlobalReceiver(QuestPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> quests = p.quests()));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            quests = List.of();
            tracked = "main";
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new QuestScreen());
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, QuestClient::render);
    }

    private static QuestPayload.Entry current() {
        for (QuestPayload.Entry q : quests) if (q.id().equals(tracked)) return q;
        return quests.isEmpty() ? null : quests.get(0);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        QuestPayload.Entry q = current();
        if (q == null || mc.player == null || mc.options.hideGui || mc.screen != null) return;
        Font font = mc.font;
        List<FormattedCharSequence> lines = font.split(Component.literal(q.goal()), WIDTH);
        // en modo RPG la vida y la resistencia ocupan la esquina: el objetivo va debajo
        int x = 8, y = RpgClient.active() ? 52 : 8, height = 12 + lines.size() * 10 + (q.located() ? 11 : 0) + 10;
        ZeroUi.panel(g, x - 4, y - 4, WIDTH + 8, height + 6);
        g.drawString(font, (q.main() ? "★ " : "◇ ") + q.title(), x, y, q.main() ? 0xFFFFD866 : 0xFF9AD9FF, true);
        y += 12;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, x, y, 0xFFFFFFFF, true);
            y += 10;
        }
        float pt = delta.getGameTimeDeltaPartialTick(true);
        if (q.located()) {
            Vec3 eye = mc.player.getEyePosition(pt), target = new Vec3(q.x() + 0.5, q.y() + 2.2, q.z() + 0.5);
            double dx = target.x - eye.x, dz = target.z - eye.z, up = q.y() - mc.player.getY();
            double yaw = mc.player.getViewYRot(pt);
            float turn = Mth.wrapDegrees((float) (Math.toDegrees(Math.atan2(-dx, dz)) - yaw));
            int meters = (int) Math.round(Math.hypot(dx, dz));
            String height2 = up > 4 ? " · arriba" : up < -4 ? " · abajo" : "";
            g.drawString(font, ARROWS.charAt(Math.floorMod(Math.round(turn / 45F), 8)) + " " + meters + " m" + height2, x, y + 1,
                0xFF8CFF8C, true);
            y += 11;
            marker(g, mc, target, eye, yaw, mc.player.getViewXRot(pt), meters);
        }
        g.drawString(font, "[" + key.getTranslatedKeyMessage().getString() + "] misiones", x, y, 0xFFAAAAAA, true);
    }

    private static void marker(GuiGraphics g, Minecraft mc, Vec3 target, Vec3 eye, double yaw, double pitch, int meters) {
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        Vec3 f = new Vec3(-Math.sin(ry) * Math.cos(rp), -Math.sin(rp), Math.cos(ry) * Math.cos(rp));
        Vec3 r = new Vec3(-Math.cos(ry), 0, -Math.sin(ry));
        Vec3 d = target.subtract(com.mzcheckpoint.client.rpg.ZeroCamera.viewPos(eye));
        double depth = d.dot(f);
        if (depth < 0.5) return; // detrás: alcanza con la flecha
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        double scale = (h / 2.0) / Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        int sx = (int) (w / 2.0 + d.dot(r) / depth * scale), sy = (int) (h / 2.0 - d.dot(r.cross(f)) / depth * scale);
        if (sx < 10 || sx > w - 10 || sy < 10 || sy > h - 20) return;
        g.drawCenteredString(mc.font, "◆", sx, sy - 4, 0xFFFFD866);
        g.drawCenteredString(mc.font, meters + " m", sx, sy + 7, 0xFFFFFFFF);
    }

    /** La lista: tocar una misión la deja marcada. */
    private static final class QuestScreen extends Screen {
        private QuestScreen() { super(Component.literal("Misiones")); }

        /** Se está mirando «Lo que sabes» en vez de las misiones. */
        private boolean clues;

        @Override
        protected void init() {
            int w = Math.min(320, width - 20), x = (width - w) / 2, y = 36;
            int known = (int) quests.stream().filter(q -> q.id().startsWith("pista_")).count();
            for (QuestPayload.Entry q : quests) {
                if (q.id().startsWith("pista_") != clues) continue;
                if (y > height - 74) break;
                QuestPayload.Entry on = current();
                String text = (on != null && on.id().equals(q.id()) ? "▶ " : "") + (q.main() ? "★ Principal: " : "◇ ")
                    + (q.main() ? q.goal() : q.title());
                addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(text, w - 12)), b -> {
                    if (clues) return; // una pista se lee al pasar el cursor; no se marca
                    tracked = q.id();
                    onClose();
                }).bounds(x, y, w, 20).tooltip(Tooltip.create(Component.literal(q.title() + "\n" + q.goal()))).build());
                y += 23;
            }
            if (known > 0 || clues)
                addRenderableWidget(Button.builder(Component.literal(clues ? "Volver a las misiones" : "Lo que sabes (" + known + ")"), b -> {
                    clues = !clues;
                    rebuildWidgets();
                }).bounds(width / 2 - 75, height - 52, 150, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose()).bounds(width / 2 - 50, height - 28, 100, 20).build());
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
            super.render(g, mouseX, mouseY, delta);
            ZeroUi.skin(g, font, this);
            g.drawCenteredString(font, quests.isEmpty() ? "Todavía no hay misiones" : clues ? "Lo que sabes" : "Misiones: toca una para marcarla",
                width / 2, 18, 0xFFFFFFFF);
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
            ZeroUi.backdrop(g, width, height);
            int w = Math.min(320, width - 20);
            ZeroUi.panel(g, (width - w) / 2 - 8, 10, w + 16, height - 16);
        }

        @Override
        public boolean isPauseScreen() { return false; }
    }
}
