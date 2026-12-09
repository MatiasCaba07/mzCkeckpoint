package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.garden.GardenCinematicAckPayload;
import com.mzcheckpoint.garden.GardenCinematicPayload;
import com.mzcheckpoint.garden.GardenService;
import com.mzcheckpoint.echidna.EchidnaEntity;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of the Garden entry cinematic: purely visual and owned by the server's session (GardenIntro). One player, one instance.
 *
 *   FALL  (contact + fall, 1.6 s)  first-person camera tips backwards and drops, eyelids close; at black it tells the server (FADED)
 *   DARK  (>= 2.4 s)               pure black; waits for ARRIVED + Garden dimension + chunks + Echidna + no loading screen
 *   WAKE  (1.35 s)                 eyes open, lying on the grass, the sky
 *   RISE  (2.3 s)                  head, torso, standing; ends exactly on the normal eye pose, controls returned, FINISHED sent
 *
 * Every way out goes through {@link #release}: camera type, HUD, input and phase are always given back. Time is a clock that does not advance
 * while the game is paused. Camera: CameraCinematicMixin calls {@link #cameraPose}; overlay: GameRendererMemoryMixin calls {@link #render}.
 * UNVERIFIED APIs: ClientPlayNetworking.send/canSend, Minecraft#isPaused, Level#getEntitiesOfClass (client level), Entity#yRotO/xRotO.
 */
public final class GardenIntroClient implements ClientModInitializer {
    private enum Phase { IDLE, GLOW, FALL, DARK, WAKE, RISE }

    private static Phase phase = Phase.IDLE;
    private static double clock, runStart, glowStart, darkStart, wakeStart, riseStart;
    private static long lastNs;
    private static float frozenYaw, frozenPitch, finalYaw, finalPitch;
    private static boolean arrived, sentFaded, soundFall, soundGlow, hudDone, cameraTaken, savedHide;
    private static int readyTicks;
    private static CameraType savedCamera;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(GardenCinematicPayload.TYPE, (payload, context) -> context.client().execute(() -> onPayload(context.client(), payload)));
        ClientTickEvents.START_CLIENT_TICK.register(GardenIntroClient::lockInput);
        ClientTickEvents.END_CLIENT_TICK.register(GardenIntroClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> release(client, -1)));
    }

    public static boolean isActive() { return phase != Phase.IDLE; }

    // ------------------------------------------------------------------ server messages
    private static void onPayload(Minecraft mc, GardenCinematicPayload p) {
        try {
            switch (p.action()) {
                case GardenCinematicPayload.BEGIN -> {
                    if (phase != Phase.IDLE) return;                                   // never restarted
                    if (mc.player == null || mc.level == null || mc.player.isDeadOrDying() || ReviveCinematic.isActive()) { ack(GardenCinematicAckPayload.DECLINED); return; }
                    start(mc);
                }
                case GardenCinematicPayload.ARRIVED -> {
                    if (phase == Phase.IDLE) return;
                    finalYaw = p.yaw(); finalPitch = p.pitch(); arrived = true;
                }
                case GardenCinematicPayload.CANCEL -> release(mc, -1);
                default -> { }
            }
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] cinematica del Jardin: " + t);
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }

    private static void ack(int action) {
        try { if (ClientPlayNetworking.canSend(GardenCinematicAckPayload.TYPE)) ClientPlayNetworking.send(new GardenCinematicAckPayload(action)); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] ack de la cinematica: " + t); }
    }

    // ------------------------------------------------------------------ lifecycle
    private static void start(Minecraft mc) {
        frozenYaw = mc.player.getYRot(); frozenPitch = mc.player.getXRot();
        arrived = sentFaded = soundFall = soundGlow = hudDone = false;
        readyTicks = 0;
        lastNs = System.nanoTime();
        clock = 0; runStart = 0;
        try {
            savedCamera = mc.options.getCameraType(); savedHide = mc.options.hideGui; cameraTaken = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] camara: " + t); }
        glowStart = clock;
        phase = Phase.GLOW;
        play(mc, "block.amethyst_block.chime", 0.5f, 1.4f);
    }

    /** The single way out: gives back camera, HUD, input and state. {@code ackAction} < 0 = tell the server nothing. */
    private static void release(Minecraft mc, int ackAction) {
        if (phase == Phase.IDLE && !cameraTaken) return;
        phase = Phase.IDLE;
        if (cameraTaken && mc != null) {
            try {
                mc.options.setCameraType(savedCamera != null ? savedCamera : CameraType.FIRST_PERSON);
                if (!hudDone) mc.options.hideGui = savedHide;
            } catch (Throwable t) { System.err.println("[ZeroCheckpoint] restaurar camara: " + t); }
        }
        cameraTaken = false; hudDone = false; arrived = false; readyTicks = 0;
        if (ackAction >= 0) ack(ackAction);
    }

    // ------------------------------------------------------------------ clock
    private static void advance(Minecraft mc) {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNs) / 1e9);
        lastNs = now;
        if (!mc.isPaused()) clock += dt;
    }

    // ------------------------------------------------------------------ input (start of every tick)
    private static void lockInput(Minecraft mc) {
        if (phase == Phase.IDLE) return;
        try {
            KeyMapping.releaseAll();
            if (mc.player != null) {
                boolean fin = arrived && phase != Phase.FALL;
                mc.player.setYRot(fin ? finalYaw : frozenYaw);
                mc.player.setXRot(fin ? finalPitch : frozenPitch);
            }
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] bloqueo de controles: " + t); }
    }

    // ------------------------------------------------------------------ state machine (end of every tick)
    private static void tick(Minecraft mc) {
        if (phase == Phase.IDLE) return;
        try {
            if (mc.level == null || mc.player == null) { release(mc, -1); return; }
            if (mc.player.isDeadOrDying()) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
            advance(mc);
            float t = (float) (clock - runStart);
            if (t > GardenIntroTimeline.TOTAL_MAX_S) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
            switch (phase) {
                case GLOW -> {
                    float g = (float) (clock - glowStart);
                    if (!soundGlow && g >= 1.3f) { soundGlow = true; play(mc, "block.beacon.activate", 0.6f, 1.9f); }
                    if (g >= GardenIntroTimeline.GLOW_S) { phase = Phase.FALL; runStart = clock; play(mc, "block.amethyst_cluster.break", 0.8f, 0.6f); }
                }
                case FALL -> {
                    if (!soundFall && t >= 0.5f) { soundFall = true; play(mc, "block.amethyst_block.resonate", 0.30f, 0.5f); }
                    if (t >= GardenIntroTimeline.FALL_END_S) {
                        phase = Phase.DARK; darkStart = clock; readyTicks = 0;
                        if (!sentFaded) { sentFaded = true; ack(GardenCinematicAckPayload.FADED); }
                    }
                }
                case DARK -> {
                    float d = (float) (clock - darkStart);
                    if (d > GardenIntroTimeline.DARK_MAX_S) { System.err.println("[ZeroCheckpoint] El Jardin no estuvo listo a tiempo"); release(mc, GardenCinematicAckPayload.ABORTED); return; }
                    boolean ready = arrived && d >= GardenIntroTimeline.DARK_MIN_S && mc.screen == null
                        && mc.level.dimension().equals(GardenService.DIM) && chunksReady(mc) && echidnaReady(mc, d);
                    readyTicks = ready ? readyTicks + 1 : 0;
                    if (readyTicks >= 12) beginWake(mc);
                }
                case WAKE -> { if (clock - wakeStart >= GardenIntroTimeline.WAKE_S) { phase = Phase.RISE; riseStart = clock; } }
                case RISE -> {
                    float r = (float) (clock - riseStart);
                    if (!hudDone && r >= GardenIntroTimeline.RISE_S * 0.9f) { mc.options.hideGui = savedHide; hudDone = true; }
                    if (r >= GardenIntroTimeline.RISE_S) release(mc, GardenCinematicAckPayload.FINISHED);
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }

    private static void beginWake(Minecraft mc) {
        try {
            mc.player.setYRot(finalYaw); mc.player.setXRot(finalPitch);
            mc.player.yRotO = finalYaw; mc.player.xRotO = finalPitch;       // no interpolation pop at the end
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] rotacion de llegada: " + t); }
        phase = Phase.WAKE; wakeStart = clock;
        play(mc, "block.amethyst_block.chime", 0.30f, 1.0f);
    }

    /** The ground around the player (and so the sky and the table) is on the client, not a loading screen. */
    private static boolean chunksReady(Minecraft mc) {
        BlockPos b = mc.player.blockPosition();
        for (int dx = -16; dx <= 16; dx += 16) for (int dz = -16; dz <= 16; dz += 16)
            if (!mc.level.hasChunkAt(b.offset(dx, 0, dz))) return false;
        return true;
    }

    /** Echidna is known by the client (or, if she never shows, a grace period so a broken Garden cannot hold the player). */
    private static boolean echidnaReady(Minecraft mc, float darkT) {
        if (darkT > GardenIntroTimeline.DARK_MIN_S + 6f) return true;
        Vec3 p = mc.player.position();
        return !mc.level.getEntitiesOfClass(EchidnaEntity.class, new AABB(p.x - 12, p.y - 6, p.z - 12, p.x + 12, p.y + 8, p.z + 12)).isEmpty();
    }

    private static void play(Minecraft mc, String vanillaId, float vol, float pitch) {
        try {
            mc.getSoundManager().play(new SimpleSoundInstance(Identifier.fromNamespaceAndPath("minecraft", vanillaId), SoundSource.MASTER, vol, pitch,
                RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] sonido " + vanillaId + ": " + t); }
    }

    // ------------------------------------------------------------------ camera (CameraCinematicMixin)
    /** Fills {@code pos} (x,y,z) and {@code rot} (yaw,pitch); false = leave the camera alone. */
    public static boolean cameraPose(Minecraft mc, float partial, double[] pos, float[] rot) {
        if (phase == Phase.IDLE || phase == Phase.DARK || phase == Phase.GLOW || mc.player == null) return false;
        advance(mc);
        GardenIntroTimeline.Pose o = new GardenIntroTimeline.Pose();
        double eye = mc.player.getEyeHeight();
        float yawB;
        switch (phase) {
            case FALL -> { yawB = frozenYaw; GardenIntroTimeline.fall((float) (clock - runStart), frozenYaw, frozenPitch, eye, o); }
            case WAKE -> { yawB = finalYaw; GardenIntroTimeline.wake((float) (clock - wakeStart), finalYaw, eye, o); }
            case RISE -> { yawB = finalYaw; GardenIntroTimeline.rise((float) (clock - riseStart), finalYaw, finalPitch, eye, o); }
            default -> { return false; }
        }
        Vec3 base = mc.player.getPosition(partial);
        double yr = Math.toRadians(yawB);
        pos[0] = base.x + Math.sin(yr) * o.back - Math.cos(yr) * o.side;
        pos[2] = base.z - Math.cos(yr) * o.back - Math.sin(yr) * o.side;
        pos[1] = Math.max(base.y + 0.22, base.y + eye + o.dy);            // never through the ground
        rot[0] = o.yaw; rot[1] = o.pitch;
        return true;
    }

    // ------------------------------------------------------------------ pendant (GLOW phase): drawn with plain fills, no textures
    private static void diamond(GuiGraphics g, int cx, int cy, int r, int argb) {
        for (int dy = -r; dy <= r; dy++) { int half = r - Math.abs(dy); g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, argb); }
    }

    private static void drawPendant(GuiGraphics g, int w, int h, float t) {
        float k = GardenIntroTimeline.glow(t);
        float rise = GardenIntroTimeline.smooth(t / 0.9f);
        float sway = (float) Math.sin(t * 2.3) * 2.5f * (1f - k * 0.6f);
        int cx = w / 2 + (int) sway, cy = (int) (h * (1.05f - 0.43f * rise)), r = Math.max(10, h / 14);
        int top = Math.max(0, cy - r - h);
        float dark = 0.45f * GardenIntroTimeline.smooth(t / 0.6f);
        g.fill(0, 0, w, h, ((int) (dark * 255f) << 24));                              // dim the world so the crystal reads
        for (int y = 0; y < cy - r; y++) {                                           // black cord: a V from the shoulders to the crystal
            float u = (float) y / Math.max(1, cy - r);
            int xo = (int) (w * 0.20f * (1f - u) + 3f * u);
            g.fill(cx - xo - 1, y, cx - xo + 2, y + 1, 0xFF0B0B10);
            g.fill(cx + xo - 1, y, cx + xo + 2, y + 1, 0xFF0B0B10);
        }
        for (int i = 6; i >= 1; i--) {                                                // halo: wider and fainter layers
            int a = (int) (k * 70f / i);
            diamond(g, cx, cy, r + (int) (i * r * 0.55f * (0.4f + k)), (a << 24) | 0x003C9BFF);
        }
        diamond(g, cx, cy, r, 0xFF1C4F9E);                                            // body
        diamond(g, cx, cy, (int) (r * 0.78f), 0xFF2F7BE0);
        for (int dy = -r; dy <= 0; dy++) { int half = r - Math.abs(dy); g.fill(cx - half + 2, cy + dy, cx, cy + dy + 1, 0x553C9BFF | ((int) (k * 90f) << 24)); }   // lit facet
        int core = (int) (r * (0.25f + 0.55f * k));
        diamond(g, cx, cy, core, ((int) (255f * Math.min(1f, 0.35f + k)) << 24) | 0x00DDF2FF);   // blinding core
        if (k > 0.85f) g.fill(0, 0, w, h, ((int) ((k - 0.85f) / 0.15f * 0.55f * 255f) << 24) | 0x00BFE4FF);   // the light floods the screen
    }

    // ------------------------------------------------------------------ overlay (GameRendererMemoryMixin)
    public static void render(Minecraft mc, GuiRenderState state) {
        if (phase == Phase.IDLE) return;
        try {
            advance(mc);
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
            switch (phase) {
                case GLOW -> drawPendant(g, w, h, (float) (clock - glowStart));
                case FALL -> {
                    float t = (float) (clock - runStart);
                    float fl = GardenIntroTimeline.flash(t);
                    int dim = (int) (0.35f * GardenIntroTimeline.smooth((t - 0.3f) / 1.1f) * 255f);
                    if (dim > 0) g.fill(0, 0, w, h, dim << 24);
                    SceneOverlay.vignette(g, w, h, GardenIntroTimeline.fallVignette(t));
                    SceneOverlay.eyelids(g, w, h, GardenIntroTimeline.fallAperture(t));
                    if (fl > 0.01f) g.fill(0, 0, w, h, ((int) (fl * 255f) << 24) | 0x00BFE4FF);
                }
                case DARK -> g.fill(0, 0, w, h, 0xFF000000);
                case WAKE -> {
                    float k = (float) (clock - wakeStart);
                    int haze = (int) (GardenIntroTimeline.wakeHaze(k) * 255f);
                    if (haze > 0) g.fill(0, 0, w, h, (haze << 24) | 0x00E8F4FF);
                    SceneOverlay.vignette(g, w, h, 0.6f);
                    SceneOverlay.eyelids(g, w, h, GardenIntroTimeline.wakeAperture(k));
                }
                case RISE -> SceneOverlay.vignette(g, w, h, GardenIntroTimeline.riseVignette((float) (clock - riseStart)));
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }
}
