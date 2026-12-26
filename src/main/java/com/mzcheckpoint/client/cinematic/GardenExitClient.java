package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.cinematic.GardenExitTimeline;
import com.mzcheckpoint.cinematic.ViewMath;
import com.mzcheckpoint.echidna.TeaCeremony;
import com.mzcheckpoint.garden.GardenCinematicAckPayload;
import com.mzcheckpoint.garden.GardenCinematicPayload;
import com.mzcheckpoint.garden.GardenPlan;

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
 * Garden exit, client side ("El precio saldado"; shots and numbers in {@link GardenExitTimeline}). Its own scene, not the entry played backwards:
 * the view stays seated at the table in first person and nearly still while Echidna acts (the server plays her gestures), then a light born at
 * the table fills everything, the server moves the player while the screen is white, and the player wakes low on the cold stone floor and gets up.
 * The server owns the session and the teleport (GardenIntro); this class is only the picture, for this one player.
 *
 *   SEATED  9.0 s   fixed seat, gaze on Echidna; slow push-in; a small bow answering her curtsy; the light grows from the table
 *   WHITE           full white; the server has been told (WHITE) and moves the player
 *   WAKE    3.4 s   low on the floor, haze and chill, a cough; the player gets up; ends exactly on the normal eye pose
 *
 * Every way out goes through {@link #release}. The clock stops while the game is paused.
 */
public final class GardenExitClient implements ClientModInitializer {
    private enum Phase { IDLE, SEATED, WHITE, WAKE }

    private static Phase phase = Phase.IDLE;
    private static double clock, phaseStart;
    private static long lastNs;
    private static boolean arrived, savedHide, sClink, sTone, sBloom, sDrip, sGasp, sBreath, sHum, sBreath1, sGasp2, sChord;
    private static int ready;
    private static float startYaw, startPitch, homeYaw, homePitch;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(GardenExitClient::lockInput);
        ClientTickEvents.END_CLIENT_TICK.register(GardenExitClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> release(client, -1)));
    }

    public static boolean isActive() { return phase != Phase.IDLE; }
    /** Only the wide side shot (B) draws the player's own body, seated at the table; the other shots are his eyes. */
    public static boolean wantsDetached() { return phase == Phase.SEATED && GardenExitTimeline.shotAt(elapsed()) == 1; }

    // ------------------------------------------------------------------ the fixed seat (the player's chair and Echidna's face)
    private static final double EYE_X = TeaCeremony.PLAYER_CHAIR.getX() + 0.5, EYE_Y = TeaCeremony.PLAYER_FEET_Y + 1.62, EYE_Z = TeaCeremony.PLAYER_CHAIR.getZ() + 0.5;
    private static final double ECH_X = TeaCeremony.ECHIDNA_CHAIR.getX() + 0.5, ECH_Z = TeaCeremony.ECHIDNA_CHAIR.getZ() + 0.5;

    static void onPayload(Minecraft mc, GardenCinematicPayload p) {
        if (p.action() == GardenCinematicPayload.BEGIN_EXIT) {
            if (phase != Phase.IDLE) return;
            if (mc.player == null || mc.level == null || mc.player.isDeadOrDying() || ReviveCinematic.isActive()) { GardenIntroClient.ack(GardenCinematicAckPayload.DECLINED); return; }
            startYaw = mc.player.getYRot(); startPitch = mc.player.getXRot();
            arrived = false; ready = 0;
            sClink = sTone = sBloom = sDrip = sGasp = sBreath = sHum = sBreath1 = sGasp2 = sChord = false;
            clock = 0; phaseStart = 0; lastNs = System.nanoTime();
            com.mzcheckpoint.client.direct.DirectorClient.hold("garden_exit", true, false);        // HUD hidden by the cinematic engine (no hideGui)
            phase = Phase.SEATED;
        } else if (phase != Phase.IDLE) {
            homeYaw = p.yaw(); homePitch = p.pitch(); arrived = true;
        }
    }

    static void release(Minecraft mc, int ack) {
        if (phase == Phase.IDLE) return;
        phase = Phase.IDLE;
        com.mzcheckpoint.client.direct.DirectorClient.release("garden_exit");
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
        boolean back = phase == Phase.WAKE;
        mc.player.setYRot(back ? homeYaw : startYaw);
        mc.player.setXRot(back ? homePitch : startPitch);
    }

    private static void tick(Minecraft mc) {
        if (phase == Phase.IDLE) return;
        try {
            if (mc.level == null || mc.player == null || mc.player.isDeadOrDying()) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
            advance(mc);
            if (clock > GardenExitTimeline.TOTAL_MAX_S) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
            float t = elapsed();
            switch (phase) {
                case SEATED -> {
                    GardenFx.tableAmbience(mc, t < GardenExitTimeline.CUP_DOWN_S ? 1f : Math.max(0f, 1f - (t - GardenExitTimeline.CUP_DOWN_S) / 5.0f));   // the cup goes down and the steam thins
                    if (!sHum && t >= 0.5f) { sHum = true; Cine.play(mc, "tone", 0.4f, 0.6f); }                // a low hum under the silence
                    if (!sClink && t >= GardenExitTimeline.CUP_DOWN_S + 0.05f) { sClink = true; Cine.play(mc, "clink", 0.8f, 1.0f); }
                    if (!sBreath1 && t >= 6.5f) { sBreath1 = true; Cine.play(mc, "breath", 0.5f, 0.8f); }
                    float rt = t - GardenExitTimeline.REACH_S;
                    if (rt >= 0.6f && rt < 3.2f && mc.level.getRandom().nextInt(2) == 0)                       // light gathers on her reaching hand
                        GardenFx.hand(mc, ECH_X - 1.1, TeaCeremony.ECH_Y + 0.95, ECH_Z - 0.3);
                    if (!sTone && t >= GardenExitTimeline.LIGHT_S - 0.2f) { sTone = true; mc.getSoundManager().stop(); Cine.play(mc, "tone", 0.95f, 1.0f); }   // silence, then the tone
                    if (!sBloom && t >= GardenExitTimeline.LIGHT_S) { sBloom = true; Cine.play(mc, "bloom", 0.55f, 1.0f); }
                    if (!sChord && t >= GardenExitTimeline.LIGHT_S + 1.6f) { sChord = true; Cine.play(mc, "chord", 0.7f, 0.85f); }
                    if (t >= GardenExitTimeline.LIGHT_S) {                                                      // the light is born at the table
                        float k = ViewMath.smooth((t - GardenExitTimeline.LIGHT_S) / (GardenExitTimeline.WHITE_S - GardenExitTimeline.LIGHT_S));
                        GardenFx.burst(mc, 0.5, GardenPlan.SURFACE_Y + 2.3, 0.5 + GardenPlan.TABLE_DZ, 2 + (int) (k * 7f), 0.10 + 0.12 * k);
                    }
                    if (t >= GardenExitTimeline.WHITE_S) {
                        next(Phase.WHITE);
                        GardenIntroClient.ack(GardenCinematicAckPayload.WHITE);
                    }
                }
                case WHITE -> {
                    boolean back = arrived && mc.level.dimension().equals(Level.OVERWORLD) && mc.screen == null && mc.level.hasChunkAt(mc.player.blockPosition());
                    ready = back && t >= GardenExitTimeline.WHITE_MIN_S ? ready + 1 : 0;
                    if (ready >= 10) next(Phase.WAKE);
                    else if (t > GardenExitTimeline.WHITE_MAX_S) release(mc, GardenCinematicAckPayload.ABORTED);
                }
                case WAKE -> {
                    if (!sDrip && t >= 0.8f) { sDrip = true; Cine.play(mc, "drip", 0.8f, 1.0f); }
                    if (!sGasp && t >= 0.9f) { sGasp = true; Cine.play(mc, "gasp", 0.7f, 0.85f); }
                    if (!sGasp2 && t >= 2.3f) { sGasp2 = true; Cine.play(mc, "gasp", 0.55f, 0.72f); }
                    if (!sBreath && t >= 3.4f) { sBreath = true; Cine.play(mc, "breath", 0.5f, 0.9f); }
                    if (t >= GardenExitTimeline.WAKE_S) release(mc, GardenCinematicAckPayload.FINISHED);
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }

    /** Classic camera of the seated part (shots A, B and C), a pure function of the scene time: also the source the engine version samples. */
    static void seated(float t, double[] pos, float[] rot) {
        if (GardenExitTimeline.shotAt(t) == 1) {                // shot B: wide side view across the table, drifting slowly
            float k = GardenExitTimeline.drift(t);
            double mx = (EYE_X + ECH_X) / 2.0, mz = (EYE_Z + ECH_Z) / 2.0;
            pos[0] = mx - 0.9 + 1.8 * k; pos[1] = EYE_Y + 0.25 - 0.1 * k; pos[2] = mz - 4.6 + 0.5 * k;
            double ly = EYE_Y - 0.25;
            rot[0] = ViewMath.yawTo(pos[0], pos[2], mx, mz); rot[1] = ViewMath.pitchTo(pos[0], pos[1], pos[2], mx, ly, mz);
            return;
        }
        double push = GardenExitTimeline.dolly(t);
        double faceY = TeaCeremony.ECH_Y + 1.35;
        float yaw = ViewMath.yawTo(EYE_X, EYE_Z, ECH_X, ECH_Z), pitch = ViewMath.pitchTo(EYE_X, EYE_Y, EYE_Z, ECH_X, faceY, ECH_Z);
        double yr = Math.toRadians(yaw);
        pos[0] = EYE_X - Math.sin(yr) * push;
        pos[1] = EYE_Y + GardenExitTimeline.bowDy(t);
        pos[2] = EYE_Z + Math.cos(yr) * push;
        rot[0] = yaw + GardenExitTimeline.swayYaw(t);
        rot[1] = pitch + GardenExitTimeline.swayPitch(t) + GardenExitTimeline.bowPitch(t);
    }

    // ------------------------------------------------------------------ camera (CameraCinematicMixin)
    public static boolean cameraPose(Minecraft mc, float partial, double[] pos, float[] rot) {
        if ((phase != Phase.SEATED && phase != Phase.WAKE) || mc.player == null) return false;
        advance(mc);
        float t = elapsed();
        if (phase == Phase.SEATED) {
            if (com.mzcheckpoint.client.direct.GardenExitEngine.enabled()) {                // cinematic-engine camera (opt-in, /zerocine jardin motor); same three shots, same framing
                try {
                    double[] ep = new double[5];
                    com.mzcheckpoint.client.direct.GardenExitEngine.sample(t, GardenExitClient::seated, ep);
                    pos[0] = ep[0]; pos[1] = ep[1]; pos[2] = ep[2]; rot[0] = (float) ep[3]; rot[1] = (float) ep[4];
                    return true;
                } catch (Throwable ex) { System.err.println("[ZeroCheckpoint] camara de salida del Jardin con el motor, vuelve a la clasica: " + ex); com.mzcheckpoint.client.direct.GardenExitEngine.setEnabled(false); }
            }
            seated(t, pos, rot);
            return true;
        }
        Vec3 feet = mc.player.getPosition(partial);
        double yr = Math.toRadians(homeYaw), back = GardenExitTimeline.wakeBack(t);
        pos[0] = feet.x + Math.sin(yr) * back;
        pos[1] = feet.y + GardenExitTimeline.eyeHeight(t, mc.player.getEyeHeight());
        pos[2] = feet.z - Math.cos(yr) * back;
        rot[0] = homeYaw + GardenExitTimeline.wakeYaw(t);
        rot[1] = homePitch + GardenExitTimeline.wakePitch(t);
        return true;
    }

    // ------------------------------------------------------------------ overlay (GameRendererMemoryMixin)
    public static void render(Minecraft mc, GuiRenderState state) {
        if (phase == Phase.IDLE) return;
        try {
            advance(mc);
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            float diag = (float) Math.hypot(w, h);
            GuiGraphics g = new GuiGraphics(mc, state, 0, 0);
            float t = elapsed();
            switch (phase) {
                case SEATED -> {
                    SceneOverlay.vignette(g, w, h, GardenExitTimeline.vignette(t));
                    float fl = GardenExitTimeline.flash(t);                                              // pale flash on every cut
                    if (fl > 0.01f) g.fill(0, 0, w, h, Cine.argb(0.45f * fl, 0xF4F8FF));
                    int bar = Math.round(h * GardenExitTimeline.bars(t));
                    if (bar > 0) { g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000); }
                    float d = GardenExitTimeline.disc(t);
                    if (d > 0.01f) SceneOverlay.glow(g, w, h, w / 2f, h * 0.62f, diag * d, 0xF8FAFF, 0.95f);
                    float white = GardenExitTimeline.white(t);
                    if (white > 0f) g.fill(0, 0, w, h, Cine.argb(white, 0xF8FAFF));
                }
                case WHITE -> g.fill(0, 0, w, h, 0xFFF8FAFF);
                case WAKE -> {
                    g.fill(0, 0, w, h, Cine.argb(GardenExitTimeline.chill(t), 0x0C1830));
                    float hz = GardenExitTimeline.haze(t);
                    if (hz > 0.004f) g.fill(0, 0, w, h, Cine.argb(hz, 0xF8FAFF));
                    SceneOverlay.vignette(g, w, h, GardenExitTimeline.vignetteWake(t));
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }
}
