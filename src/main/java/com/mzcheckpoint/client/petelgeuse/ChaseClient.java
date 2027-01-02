package com.mzcheckpoint.client.petelgeuse;

import com.mzcheckpoint.client.direct.DirectorClient;
import com.mzcheckpoint.direct.Handheld;
import com.mzcheckpoint.direct.Sequence;
import com.mzcheckpoint.direct.Shot;
import com.mzcheckpoint.direct.Track;
import com.mzcheckpoint.petelgeuse.ChasePackets;
import com.mzcheckpoint.petelgeuse.ChasePath;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * La huida en el cliente: mueve al jugador por el recorrido, pone la camara delante mirando hacia atras (se ve a la arana),
 * y muestra los QTE con las teclas normales. Como la camara mira de frente al jugador, izquierda y derecha son las de la PANTALLA.
 */
public final class ChaseClient {
    private static final int DODGE_TICKS = 18;
    private static ChasePath path;
    private static int mode, bossId, ticks;
    private static double s, serverS, speed, lane, x, y, z, camS;
    private static int silent;                          // ticks sin noticias del servidor
    private static int qteId = -1, qteKind, qteWindow, qteAge, pressed = -1, dodge, dodgeKind;
    private static String qteText = "";
    private static final boolean[] was = new boolean[4];

    private ChaseClient() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ChasePackets.Start.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            path = new ChasePath(p.points());
            s = serverS = -1;
            mode = 0;
        }));
        ClientPlayNetworking.registerGlobalReceiver(ChasePackets.Sync.TYPE, (p, ctx) -> ctx.client().execute(() -> sync(ctx.client(), p)));
        ClientPlayNetworking.registerGlobalReceiver(ChasePackets.Qte.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            qteId = p.id(); qteKind = Math.floorMod(p.kind(), 4); qteWindow = Math.max(1, p.window()); qteText = p.text(); qteAge = 0; pressed = -1;
            for (int i = 0; i < was.length; i++) was[i] = key(ctx.client(), i).isDown();
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(ChaseClient::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("mzcheckpoint", "petel_qte"),
            (g, d) -> render(g));
    }

    private static void reset() { mode = 0; qteId = -1; path = null; dodge = 0; }

    private static void sync(Minecraft mc, ChasePackets.Sync p) {
        if (path == null || mc.player == null) return;
        if (p.mode() == 0) { reset(); DirectorClient.stop(); return; }
        boolean changed = mode != p.mode();
        silent = 0;
        serverS = p.s(); speed = p.speed(); lane = p.lane(); bossId = p.bossId(); mode = p.mode();
        if (s < 0 || Math.abs(serverS - s) > 3) { s = serverS; camS = s; double[] at = path.at(s); x = at[0]; y = at[1]; z = at[2]; }
        if (changed || !DirectorClient.playing()) camera(mc);
    }

    /** Verdadero mientras esa entidad es nuestro jugador corriendo en una huida (lo usa ChaseRunMixin para animar las piernas). */
    public static boolean running(net.minecraft.world.entity.Entity e) { return mode != 0 && speed > 0 && e == Minecraft.getInstance().player; }

    /** Avance de la zancada, para el estado de dibujo del jugador. */
    public static float stride(float partialTick) { return (ticks + partialTick) * 1.1f; }

    private static KeyMapping key(Minecraft mc, int kind) {
        return switch (kind) { case 0 -> mc.options.keyJump; case 1 -> mc.options.keyLeft; case 2 -> mc.options.keyRight; default -> mc.options.keyShift; };
    }

    /** Lo llama el motor de camara antes de soltar las teclas: cuenta la primera tecla pulsada de este aviso. */
    private static void poll() {
        Minecraft mc = Minecraft.getInstance();
        if (qteId < 0 || pressed >= 0) return;
        for (int i = 0; i < was.length; i++) {
            boolean down = key(mc, i).isDown();
            if (down && !was[i]) {
                pressed = i;
                ClientPlayNetworking.send(new ChasePackets.Press(qteId, i));
                if (i == qteKind && mode == 1) { dodge = DODGE_TICKS; dodgeKind = i; }
                return;
            }
            was[i] = down;
        }
    }

    private static void tick(Minecraft mc) {
        if (qteId >= 0 && ++qteAge > qteWindow + 6) qteId = -1;
        if (mode == 0 || path == null) return;
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || player.isDeadOrDying()) { reset(); return; }
        if (mc.isPaused()) return;
        if (++silent > 80) { reset(); DirectorClient.stop(); return; }       // se cancelo la huida sin avisar
        ticks++;
        if (speed > 0) s = Math.min(path.length(), s + speed + (serverS - s) * 0.04);
        else s += (serverS - s) * 0.2;
        serverS = Math.min(path.length(), serverS + speed);
        camS += (s - camS) * 0.35;

        double[] at = path.at(s), d = path.dir(s);
        double side = lane, up = 0;
        if (dodge > 0) {
            double k = Math.sin(Math.PI * (DODGE_TICKS - dodge) / DODGE_TICKS);
            if (dodgeKind == 1) side += 1.3 * k;                             // izquierda de pantalla = derecha del que corre
            if (dodgeKind == 2) side -= 1.3 * k;
            if (dodgeKind == 0) up = 1.1 * k;
            dodge--;
        }
        double tx = at[0] - d[1] * side, tz = at[2] + d[0] * side;           // (-dz, dx) es la derecha del que corre
        double floor = floor(mc, tx, at[1], tz);
        x = tx;
        z = tz;
        y += (floor - y) * 0.5;
        player.setDeltaMovement(0, 0, 0);
        player.setPos(x, y + up, z);
        player.fallDistance = 0;
        // en la salida se gira para encararlo
        float yaw = (float) Math.toDegrees(Math.atan2(-d[0], d[1])) + (mode == 2 ? 180f : 0f);   // en la parada se da la vuelta
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setYBodyRot(yaw);
        player.setXRot(0);
    }

    /** Altura del suelo en esa columna, buscando cerca de la altura del recorrido. */
    private static double floor(Minecraft mc, double px, double base, double pz) {
        for (int dy = 1; dy >= -4; dy--) {
            BlockPos at = BlockPos.containing(px, base + dy - 0.5, pz);
            var shape = mc.level.getBlockState(at).getCollisionShape(mc.level, at);
            if (shape.isEmpty()) continue;
            double top = at.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
            BlockPos above = at.above();
            if (mc.level.getBlockState(above).getCollisionShape(mc.level, above).isEmpty()) return top;
        }
        return base;
    }

    private static void camera(Minecraft mc) {
        boolean stopped = mode == 2, tree = bossId < 0;                     // tree: la huida del Arbol de Flugel (sin jefe detras)
        boolean throwing = stopped && !tree;
        Shot shot = Shot.on(600f, (u, out) -> {
            if (path == null) return;
            double[] d = path.dir(camS), a = path.at(throwing ? camS - 2 : camS + (tree ? 7.5 : 6.5));
            double side = throwing ? 4.5 : tree ? 1.5 : 0;
            out[0] = a[0] - d[1] * side; out[1] = a[1] + (throwing ? 2.4 : tree ? 2.0 : 2.6); out[2] = a[2] + d[0] * side;
        }).aimAt(out -> {
            if (path == null) return;
            double[] a = path.at(throwing ? camS - 3.5 : camS - (tree ? 5 : 1.5));
            double up = throwing ? 1.8 : tree ? (stopped ? 9 : 4) : 1.2;   // mira por encima del jugador para que se vea el arbol
            out[0] = a[0]; out[1] = a[1] + up; out[2] = a[2];
        }, 0, 0, 0, 7.0, 1.0)
            .fov(Track.constant(throwing ? 68f : 78f))
            .handheld(new Handheld(stopped ? 0.3 : 0.9, stopped ? 0.9 : 2.2, 23, 0, 1));
        DirectorClient.playInteractive(mc, Sequence.begin().shot(shot).bars(Track.constant(0.11f)).build(), ChaseClient::poll);
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (qteId < 0 || mode == 0 || mc.options.hideGui || mc.player == null) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int pw = 210, ph = 38, px = (w - pw) / 2, py = (int) (h * 0.64);
        float left = Math.max(0f, 1f - qteAge / (float) qteWindow);
        boolean ok = pressed == qteKind, bad = pressed >= 0 && !ok;
        g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, ok ? 0xFF50D070 : bad ? 0xFFD03040 : 0xFF0A0A0F);
        g.fill(px, py, px + pw, py + ph, 0xD0141418);
        String head = "[" + key(mc, qteKind).getTranslatedKeyMessage().getString() + "]";
        g.drawString(mc.font, qteText, px + (pw - mc.font.width(qteText)) / 2, py + 5, 0xFFFFFFFF, true);
        g.drawString(mc.font, head, px + (pw - mc.font.width(head)) / 2, py + 17, 0xFFFFD060, true);
        g.fill(px + 6, py + ph - 8, px + pw - 6, py + ph - 4, 0xFF2A2A32);
        g.fill(px + 6, py + ph - 8, px + 6 + Math.round((pw - 12) * left), py + ph - 4, left > 0.3f ? 0xFFF2F2F8 : 0xFFD03040);
    }
}
