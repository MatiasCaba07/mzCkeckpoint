package com.mzcheckpoint.client.body;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.body.BodyState;
import com.mzcheckpoint.body.mc.BodyHudPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Indicador del cuerpo (estilo First Aid): un muñeco pequeño con el color del estado de cada parte. Por defecto abajo a la derecha.
 * Solo dibuja rectángulos (sin texturas): no puede quedar "sin textura" ni parpadear; el estado solo cambia cuando llega un paquete nuevo del
 * servidor. Se oculta con F1 y con cualquier pantalla abierta (inventario, menús) para no tapar nada. Configurable con /cuerpohud.
 * UNVERIFIED APIs (1.21.11): HudElementRegistry.attachElementAfter, GuiGraphics#fill/renderOutline, Minecraft#getWindow().getGuiScale().
 */
public final class BodyHudClient implements ClientModInitializer {
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath("mzcheckpoint", "body_hud");
    private static final String CONFIG = "mzcheckpoint-cuerpohud.properties";
    private static final String[] POSITIONS = {"abajo_derecha", "abajo_izquierda", "arriba_derecha", "arriba_izquierda"};
    /** Tamaño del muñeco en píxeles de pantalla a escala 1 (16 de ancho, 32 de alto) y margen al borde. */
    private static final int W = 16, H = 32, MARGIN = 6;

    private static volatile BodyHudPayload current;
    private static boolean visible = true;
    private static String position = "abajo_derecha";
    private static double scale = 1.0;

    @Override
    public void onInitializeClient() {
        load();
        ClientPlayNetworking.registerGlobalReceiver(BodyHudPayload.TYPE, (payload, context) -> context.client().execute(() -> current = payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> current = null);
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, BodyHudClient::render);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("cuerpohud")
                .then(ClientCommandManager.literal("visible").then(ClientCommandManager.argument("valor", StringArgumentType.word()).executes(ctx -> {
                    String v = StringArgumentType.getString(ctx, "valor");
                    visible = !(v.equals("no") || v.equals("false") || v.equals("0") || v.equals("off"));
                    save();
                    ctx.getSource().sendFeedback(Component.translatable(visible ? "mzcheckpoint.hud.visible.si" : "mzcheckpoint.hud.visible.no"));
                    return 1;
                })))
                .then(ClientCommandManager.literal("posicion").then(ClientCommandManager.argument("lugar", StringArgumentType.word())
                    .suggests((c, b) -> { for (String s : POSITIONS) b.suggest(s); return b.buildFuture(); })
                    .executes(ctx -> {
                        String v = StringArgumentType.getString(ctx, "lugar");
                        boolean ok = false;
                        for (String s : POSITIONS) ok |= s.equals(v);
                        if (!ok) return 0;
                        position = v; save();
                        ctx.getSource().sendFeedback(Component.translatable("mzcheckpoint.hud.posicion.ok", Component.translatable("mzcheckpoint.hud.posicion." + v)));
                        return 1;
                    })))
                .then(ClientCommandManager.literal("escala").then(ClientCommandManager.argument("valor", DoubleArgumentType.doubleArg(0.5, 3.0)).executes(ctx -> {
                    scale = DoubleArgumentType.getDouble(ctx, "valor"); save();
                    ctx.getSource().sendFeedback(Component.translatable("mzcheckpoint.hud.escala.ok", String.format(java.util.Locale.ROOT, "%.1f", scale)));
                    return 1;
                })))));
    }

    private static void render(GuiGraphics g, net.minecraft.client.DeltaTracker delta) {
        BodyHudPayload p = current;
        Minecraft mc = Minecraft.getInstance();
        if (p == null || !visible || mc.player == null || mc.options.hideGui || mc.screen != null) return;
        int sw = g.guiWidth(), sh = g.guiHeight();
        // el tamaño real en pantalla es el mismo con cualquier escala de interfaz: se compensa con el factor de la ventana
        double gui = Math.max(1, mc.getWindow().getGuiScale());
        float s = (float) (scale * 2.0 / gui);
        s = Math.max(0.5f, s);
        int w = Math.round(W * s), h = Math.round(H * s);
        boolean right = position.endsWith("derecha"), bottom = position.startsWith("abajo");
        int x0 = right ? sw - MARGIN - w : MARGIN;
        int y0 = bottom ? sh - MARGIN - h : MARGIN;
        g.pose().pushMatrix();
        g.pose().translate(x0, y0);
        g.pose().scale(s, s);
        // vista de frente: el brazo/pierna derechos del jugador quedan a la izquierda de la pantalla
        part(g, p, BodyPart.HEAD, 4, 0, 8, 8);
        part(g, p, BodyPart.TORSO, 4, 8, 8, 12);
        part(g, p, BodyPart.ARM_R, 0, 8, 4, 12);
        part(g, p, BodyPart.ARM_L, 12, 8, 4, 12);
        part(g, p, BodyPart.LEG_R, 4, 20, 4, 6);
        part(g, p, BodyPart.LEG_L, 8, 20, 4, 6);
        part(g, p, BodyPart.FOOT_R, 4, 26, 4, 6);
        part(g, p, BodyPart.FOOT_L, 8, 26, 4, 6);
        g.pose().popMatrix();
    }

    private static void part(GuiGraphics g, BodyHudPayload p, BodyPart part, int x, int y, int w, int h) {
        int i = part.ordinal();
        boolean lost = (p.lostMask() & (1 << i)) != 0;
        int fill;
        if (lost) {
            fill = 0x66000000;
        } else {
            double max = Math.max(1, p.max10()[i]);
            double frac = p.hp10()[i] / max;
            fill = 0xFF000000 | colorOf(BodyState.stateOf(frac));
        }
        g.fill(x, y, x + w, y + h, fill);
        // contorno oscuro para separar las partes; azul si tiene una cura en curso
        int edge = (p.aidMask() & (1 << i)) != 0 ? 0xFF4AA3FF : (lost ? 0xAA888888 : 0xFF202020);
        g.fill(x, y, x + w, y + 1, edge);
        g.fill(x, y + h - 1, x + w, y + h, edge);
        g.fill(x, y, x + 1, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);
    }

    private static int colorOf(BodyState.PartState s) {
        return switch (s) {
            case SANA -> 0x4CC24C;
            case LESIONADA -> 0xE6C229;
            case CRITICA -> 0xE0431F;
            case INUTILIZADA -> 0x7A1010;
            case PERDIDA -> 0x303030;
        };
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve(CONFIG); }

    private static void load() {
        Path f = file();
        if (!Files.isRegularFile(f)) return;
        try (InputStream in = Files.newInputStream(f)) {
            Properties pr = new Properties();
            pr.load(in);
            visible = Boolean.parseBoolean(pr.getProperty("visible", "true"));
            String pos = pr.getProperty("posicion", "abajo_derecha");
            for (String s : POSITIONS) if (s.equals(pos)) position = pos;
            double sc = Double.parseDouble(pr.getProperty("escala", "1.0"));
            scale = Math.max(0.5, Math.min(3.0, sc));
        } catch (IOException | NumberFormatException ignored) { /* se queda con los valores por defecto */ }
    }

    private static void save() {
        Properties pr = new Properties();
        pr.setProperty("visible", Boolean.toString(visible));
        pr.setProperty("posicion", position);
        pr.setProperty("escala", Double.toString(scale));
        try (OutputStream out = Files.newOutputStream(file())) {
            pr.store(out, "Indicador del cuerpo de ZeroCheckpoint");
        } catch (IOException ignored) { /* no es crítico */ }
    }
}
