package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.garden.GardenCinematicAckPayload;
import com.mzcheckpoint.garden.GardenCinematicPayload;
import com.mzcheckpoint.garden.GardenService;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Leaving the Garden (client; the server owns the session and the teleport, see GardenIntro). The opposite of the entry:
 *
 *   LIFT  wind and petals, white closes in from the edges, the camera rises away and the table shrinks
 *   DARK  white sinks into black; the server has been told (WHITE) and moves the player
 *   WAKE  eyes open in the cold stone chamber, a drop of water; control returns
 */
public final class GardenExitClient implements ClientModInitializer {
    private enum Phase { IDLE, LIFT, DARK, WAKE }

    private static Phase phase = Phase.IDLE;
    private static double clock, phaseStart;
    private static long lastNs;
    private static boolean arrived, savedHide, dripped;
    private static int ready;
    private static float startYaw, startPitch, homeYaw, homePitch;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(GardenExitClient::lockInput);
        ClientTickEvents.END_CLIENT_TICK.register(GardenExitClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> release(client, -1)));
    }

    public static boolean isActive() { return phase != Phase.IDLE; }
    public static boolean wantsDetached() { return phase == Phase.LIFT && elapsed() > 0.35f; }

    static void onPayload(Minecraft mc, GardenCinematicPayload p) {
        if (p.action() == GardenCinematicPayload.BEGIN_EXIT) {
            if (phase != Phase.IDLE) return;
            if (mc.player == null || mc.level == null || mc.player.isDeadOrDying()) { GardenIntroClient.ack(GardenCinematicAckPayload.DECLINED); return; }
            startYaw = mc.player.getYRot(); startPitch = mc.player.getXRot();
            arrived = dripped = false; ready = 0;
            clock = 0; phaseStart = 0; lastNs = System.nanoTime();
            savedHide = mc.options.hideGui;
            mc.options.hideGui = true;
            phase = Phase.LIFT;
            Cine.play(mc, "wind", 1.0f, 1.15f);
            Cine.play(mc, "close", 0.9f, 1.0f);
        } else if (phase != Phase.IDLE) {
            homeYaw = p.yaw(); homePitch = p.pitch(); arrived = true;
        }
    }

    static void release(Minecraft mc, int ack) {
        if (phase == Phase.IDLE) return;
        phase = Phase.IDLE;
        mc.options.hideGui = savedHide;
        if (ack >= 0) GardenIntroClient.ack(ack);
    }

    private static void advance(Minecraft mc) {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNs) / 1e9);
        lastNs = now;
        if (!mc.isPaused()) clock += dt;
    }

    private static float elapsed() { return (float) (clock - phaseStart); }

    private static void next(Phase p) { phase = p; phaseStart = clock; }

    private static void lockInput(Minecraft mc) {
        if (phase == Phase.IDLE || mc.player == null) return;
        KeyMapping.releaseAll();
        mc.player.setYRot(arrived ? homeYaw : startYaw);
        mc.player.setXRot(arrived ? homePitch : startPitch);
    }

    private static void tick(Minecraft mc) {
        if (phase == Phase.IDLE) return;
        try {
            if (mc.level == null || mc.player == null || mc.player.isDeadOrDying()) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
            advance(mc);
            if (clock > 30) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
            switch (phase) {
                case LIFT -> {
                    if (elapsed() >= GardenIntroTimeline.EXIT_LIFT_S) { next(Phase.DARK); GardenIntroClient.ack(GardenCinematicAckPayload.WHITE); }
                }
                case DARK -> {
                    boolean back = arrived && mc.level.dimension().equals(Level.OVERWORLD) && mc.screen == null
                        && mc.level.hasChunkAt(mc.player.blockPosition());
                    ready = back && elapsed() >= GardenIntroTimeline.EXIT_WHITE_S + GardenIntroTimeline.EXIT_DARK_MIN_S ? ready + 1 : 0;
                    if (ready >= 10) next(Phase.WAKE);
                    else if (elapsed() > 15f) release(mc, GardenCinematicAckPayload.ABORTED);
                }
                case WAKE -> {
                    if (!dripped && elapsed() >= 0.6f) { dripped = true; Cine.play(mc, "drip", 0.9f, 1.0f); }
                    if (elapsed() >= GardenIntroTimeline.EXIT_WAKE_S) release(mc, GardenCinematicAckPayload.FINISHED);
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }

    public static boolean cameraPose(Minecraft mc, float partial, double[] pos, float[] rot) {
        if (phase != Phase.LIFT || mc.player == null || !mc.level.dimension().equals(GardenService.DIM)) return false;
        advance(mc);
        Vec3 at = mc.player.getPosition(partial);
        float w = GardenIntroTimeline.smooth(elapsed() / GardenIntroTimeline.EXIT_LIFT_S);
        GardenIntroTimeline.crane(new double[] {at.x, at.y + mc.player.getEyeHeight(), at.z}, GardenIntroClient.table(), startYaw, startPitch,
            w, 14.0, 13.0, 0.0, pos, rot);
        return true;
    }

    public static void render(Minecraft mc, GuiRenderState state) {
        if (phase == Phase.IDLE) return;
        try {
            advance(mc);
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
            float t = elapsed();
            switch (phase) {
                case LIFT -> {
                    petals(g, w, h, t);
                    whiteEdges(g, w, h, GardenIntroTimeline.exitEdges(t));
                    float white = GardenIntroTimeline.exitWhite(t);
                    if (white > 0f) g.fill(0, 0, w, h, Cine.argb(white, 0xF4F8FF));
                }
                case DARK -> {
                    float k = GardenIntroTimeline.smooth(t / GardenIntroTimeline.EXIT_WHITE_S);
                    int c = (int) (255 * (1f - k));
                    g.fill(0, 0, w, h, 0xFF000000 | ((c * 244 / 255) << 16) | ((c * 248 / 255) << 8) | c);
                }
                case WAKE -> {
                    g.fill(0, 0, w, h, Cine.argb(0.30f * (1f - GardenIntroTimeline.smooth(t / GardenIntroTimeline.EXIT_WAKE_S)), 0x0C1830));
                    SceneOverlay.vignette(g, w, h, 0.75f * (1f - GardenIntroTimeline.smooth((t - 1.2f) / 1.4f)));
                    SceneOverlay.eyelids(g, w, h, GardenIntroTimeline.exitAperture(t));
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }

    /** Petals torn off by the wind: more of them, and faster, as the dream closes. */
    private static void petals(GuiGraphics g, int w, int h, float t) {
        int n = 12 + (int) (t * 30);
        for (int i = 0; i < n; i++) {
            float a = (i * 0.618034f) % 1f, b = (i * 0.754878f) % 1f;
            float x = ((a + t * (0.16f + 0.2f * b) + t * t * 0.03f) % 1.2f - 0.1f) * w;
            float y = ((b + 0.06f * (float) Math.sin(t * 3 + i) - t * 0.05f + 2f) % 1f) * h;
            int s = 1 + i % 3;
            g.fill((int) x, (int) y, (int) x + s * 2, (int) y + s, Cine.argb(0.85f, i % 4 == 0 ? 0xFFFFFF : 0xF2C4DE));
        }
    }

    private static void whiteEdges(GuiGraphics g, int w, int h, float k) {
        if (k <= 0f) return;
        int a = Cine.argb(k, 0xF4F8FF), edge = (int) (h * (0.2f + 0.45f * k));
        g.fillGradient(0, 0, w, edge, a, 0x00F4F8FF);
        g.fillGradient(0, h - edge, w, h, 0x00F4F8FF, a);
        int strips = 20, ew = (int) (w * (0.15f + 0.3f * k));
        for (int i = 0; i < strips; i++) {
            float f = 1f - (i + 0.5f) / strips;
            int al = Cine.argb(k * f * f, 0xF4F8FF), x0 = ew * i / strips, x1 = ew * (i + 1) / strips;
            g.fill(x0, 0, x1, h, al);
            g.fill(w - x1, 0, w - x0, h, al);
        }
    }
}
