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
    private static net.minecraft.client.KeyMapping key;
    private static boolean visible = true;
    private static String position = "abajo_derecha";
    private static double scale = 1.0;

    @Override
    public void onInitializeClient() {
        load();
        ClientPlayNetworking.registerGlobalReceiver(BodyHudPayload.TYPE, (payload, context) -> context.client().execute(() -> current = payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> current = null);
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, LAYER, BodyHudClient::render);
        key = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
            new net.minecraft.client.KeyMapping("key.mzcheckpoint.cuerpo", com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_H, net.minecraft.client.KeyMapping.Category.MISC));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new BodyScreen());
        });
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
        vignette(g, p, sw, sh);
        if ((p.flags() & (1 << 9)) != 0) downedOverlay(g, mc, p, sw, sh);
        statusLines(g, mc, p, right, bottom, x0, y0, w, h);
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

    /** Derribado: pantalla oscurecida con el tiempo que queda y cómo rendirse. */
    private static void downedOverlay(GuiGraphics g, Minecraft mc, BodyHudPayload p, int sw, int sh) {
        g.fill(0, 0, sw, sh, 0xB0000000);
        int secs = (p.flags() >> 10) & 0xFFFF;
        Component[] t = {Component.translatable("mzcheckpoint.derribo.hud.titulo"), Component.translatable("mzcheckpoint.derribo.hud.tiempo", secs), Component.translatable("mzcheckpoint.derribo.hud.rendirse")};
        int[] col = {0xFFE05050, 0xFFFFFFFF, 0xFFB0B0B0};
        int y = sh / 2 - 20;
        for (int i = 0; i < t.length; i++) { g.drawString(mc.font, t[i], (sw - mc.font.width(t[i])) / 2, y + i * 14, col[i], true); }
    }

    /** Red edges of the screen that grow with the pain (First Aid uses a shader; plain gradients here). Nothing while a painkiller or morphine suppresses it. */
    private static void vignette(GuiGraphics g, BodyHudPayload p, int sw, int sh) {
        if (p.pain() < 2 || (p.flags() & 1) != 0 || p.morphineTicks() > 0) return;
        int alpha = Math.min(110, 18 * (p.pain() - 1));
        int edge = Math.max(24, sh / 7);
        int c0 = (alpha << 24) | 0x8A0A0A, c1 = 0x008A0A0A;
        g.fillGradient(0, 0, sw, edge, c0, c1);
        g.fillGradient(0, sh - edge, sw, sh, c1, c0);
    }

    /** Text lines with the medical state (pain, analgesic, adrenaline, blood, bleeding, fracture, infection), stacked next to the figure. */
    private static void statusLines(GuiGraphics g, Minecraft mc, BodyHudPayload p, boolean right, boolean bottom, int x0, int y0, int w, int h) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        java.util.List<Integer> colors = new java.util.ArrayList<>();
        if (p.pain() > 0) {
            boolean sup = (p.flags() & 1) != 0 || p.morphineTicks() > 0;
            lines.add(sup ? Component.translatable("mzcheckpoint.hud.dolor_suprimido") : Component.translatable("mzcheckpoint.hud.dolor", Component.translatable("mzcheckpoint.hud.dolor." + Math.min(5, p.pain()))));
            colors.add(sup ? 0x9FD0FF : 0xFF8A70);
        }
        if ((p.flags() & 1) != 0) { lines.add(Component.translatable("mzcheckpoint.hud.analgesico")); colors.add(0x8DA6FF); }
        if (p.morphineTicks() >= 20) { lines.add(Component.translatable("mzcheckpoint.hud.morfina", String.format(java.util.Locale.ROOT, "%d:%02d", p.morphineTicks() / 1200, (p.morphineTicks() / 20) % 60))); colors.add(0xFFFFFF); }
        if (p.adrenaline() > 0) { lines.add(Component.translatable("mzcheckpoint.hud.adrenalina", Component.translatable("mzcheckpoint.hud.adrenalina." + (p.adrenaline() <= 1 ? "bajo" : p.adrenaline() == 2 ? "medio" : "alto")))); colors.add(0xC0E86A); }
        if (p.blood() < 95) { lines.add(Component.translatable("mzcheckpoint.hud.sangre", p.blood())); colors.add(p.blood() < 60 ? 0xFF4040 : 0xFFA0A0); }
        if (p.bleedMask() != 0) { lines.add(Component.translatable("mzcheckpoint.hud.sangrado")); colors.add(0xFF5050); }
        if (p.fractureMask() != 0) { lines.add(Component.translatable("mzcheckpoint.hud.fractura")); colors.add(0xFFFFFF); }
        if (p.infectionMask() != 0) { lines.add(Component.translatable("mzcheckpoint.hud.infeccion")); colors.add(0x9CFF50); }
        if (lines.isEmpty()) return;
        int lh = mc.font.lineHeight + 1;
        int y = bottom ? y0 - 3 - lines.size() * lh : y0 + h + 3;
        for (int i = 0; i < lines.size(); i++) {
            Component c = lines.get(i);
            int tw = mc.font.width(c);
            int x = right ? x0 + w - tw : x0;
            g.drawString(mc.font, c, x, y + i * lh, 0xFF000000 | colors.get(i), true);
        }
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
        int edge = (p.bleedMask() & (1 << i)) != 0 ? 0xFFFF2020 : (p.aidMask() & (1 << i)) != 0 ? 0xFF4AA3FF : (lost ? 0xAA888888 : 0xFF202020);
        if ((p.fractureMask() & (1 << i)) != 0 && !lost) g.fill(x + w / 2 - 1, y + 1, x + w / 2 + 1, y + h - 1, 0xFFFFFFFF);   // fractura: raya blanca
        if ((p.infectionMask() & (1 << i)) != 0 && !lost) g.fill(x + 1, y + 1, x + 3, y + 3, 0xFF7CFC00);                       // infección: punto verde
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

    // acceso de la pantalla del cuerpo
    static BodyHudPayload payload() { return current; }
    static boolean isVisible() { return visible; }
    static void toggleVisible() { visible = !visible; save(); }
    static String position() { return position; }
    static void cyclePosition() { int i = 0; for (int k = 0; k < POSITIONS.length; k++) if (POSITIONS[k].equals(position)) i = k; position = POSITIONS[(i + 1) % POSITIONS.length]; save(); }
    static double scale() { return scale; }
    static void adjustScale(double d) { scale = Math.max(0.5, Math.min(3.0, Math.round((scale + d) * 10) / 10.0)); save(); }
    static int colorFor(BodyPart part, BodyHudPayload p) {
        int i = part.ordinal();
        if ((p.lostMask() & (1 << i)) != 0) return 0xFF303030;
        return 0xFF000000 | colorOf(BodyState.stateOf(p.hp10()[i] / (double) Math.max(1, p.max10()[i])));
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
