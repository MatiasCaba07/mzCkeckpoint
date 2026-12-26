package com.mzcheckpoint.client.cinematic;

import com.mzcheckpoint.cinematic.GardenEntryTimeline;
import com.mzcheckpoint.cinematic.ViewMath;
import com.mzcheckpoint.echidna.EchidnaEntity;
import com.mzcheckpoint.garden.GardenCinematicAckPayload;
import com.mzcheckpoint.garden.GardenCinematicPayload;
import com.mzcheckpoint.echidna.TeaCeremony;
import com.mzcheckpoint.garden.GardenPendant;
import net.minecraft.world.item.ItemStack;
import com.mzcheckpoint.garden.GardenService;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Garden entry, client side ("El pecho se hunde"; the shots and numbers are {@link GardenEntryTimeline}). Purely visual and owned by the server's
 * session (GardenIntro); one player, one instance, nothing shared with other players.
 *
 *   SCENE  7.6 s   third person around the real player model: over the shoulder, the chest, the fall to the floor, a disc of light that fills the screen.
 *                  The player's head hangs and (client side) the sneak key is held, so the real model doubles over. Tells the server FADED when covered.
 *   WHITE          full light until the server has moved and seated the player and the Garden is loaded here
 *   OPEN   6.0 s   an iris of clear world opens from the centre; first person, seated at the table; the head lifts; ends on the seat's own view
 *
 * Every way out goes through {@link #release}: camera type, HUD, sneak key and phase are always given back. The clock stops while the game is paused.
 * UNVERIFIED APIs (1.21.11): Level#clip(ClipContext), ClipContext(Vec3,Vec3,Block,Fluid,Entity), Options#keyShift, KeyMapping#setDown, Level#addParticle.
 */
public final class GardenIntroClient implements ClientModInitializer {
    private enum Phase { IDLE, SCENE, WHITE, OPEN }

    private static Phase phase = Phase.IDLE;
    private static double clock, phaseStart;
    private static long lastNs;
    private static Vec3 feet = Vec3.ZERO;
    private static float frozenYaw, frozenPitch, finalYaw, finalPitch;
    private static boolean arrived, sentFaded, cameraTaken, savedHide, sBreath, sTone, sChord, sWind, sBloom, sClink, sChair, sB2, sB3, sT2, sImp, sFallWind;
    private static int readyTicks, beatIdx;
    private static CameraType savedCamera;
    private static double clipFrac = 1.0;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(GardenCinematicPayload.TYPE, (payload, context) -> context.client().execute(() -> onPayload(context.client(), payload)));
        ClientTickEvents.START_CLIENT_TICK.register(GardenIntroClient::lockInput);
        ClientTickEvents.END_CLIENT_TICK.register(GardenIntroClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> release(client, -1)));
    }

    public static boolean isActive() { return phase != Phase.IDLE; }
    /** The player model must be drawn: the camera is outside the body. */
    public static boolean wantsDetached() { return phase == Phase.SCENE; }

    // ------------------------------------------------------------------ server messages
    private static void onPayload(Minecraft mc, GardenCinematicPayload p) {
        try {
            if (p.action() == GardenCinematicPayload.BEGIN_EXIT || p.action() == GardenCinematicPayload.EXIT_ARRIVED) { GardenExitClient.onPayload(mc, p); return; }
            if (p.action() == GardenCinematicPayload.CANCEL) GardenExitClient.release(mc, -1);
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

    static void ack(int action) {
        try { if (ClientPlayNetworking.canSend(GardenCinematicAckPayload.TYPE)) ClientPlayNetworking.send(new GardenCinematicAckPayload(action)); }
        catch (Throwable t) { System.err.println("[ZeroCheckpoint] ack de la cinematica: " + t); }
    }

    // ------------------------------------------------------------------ lifecycle
    private static void start(Minecraft mc) {
        frozenYaw = mc.player.getYRot(); frozenPitch = mc.player.getXRot();
        feet = mc.player.position();
        arrived = sentFaded = sBreath = sTone = sChord = sWind = sBloom = sClink = sChair = sB2 = sB3 = sT2 = sImp = sFallWind = false;
        readyTicks = 0; beatIdx = 0; clipFrac = 1.0;
        com.mzcheckpoint.client.direct.GardenEntryEngine.reset();
        lastNs = System.nanoTime();
        clock = 0; phaseStart = 0;
        try {
            savedCamera = mc.options.getCameraType(); cameraTaken = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            com.mzcheckpoint.client.direct.DirectorClient.hold("garden_intro", true, false);        // HUD hidden by the cinematic engine (no hideGui); the pendant in the hand stays visible
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] camara: " + t); }
        phase = Phase.SCENE;
        holdPendant(mc);
        mc.getSoundManager().stop();                       // the world goes silent
    }

    /** The single way out: gives back camera, HUD, input and state. {@code ackAction} < 0 = tell the server nothing. */
    private static ItemStack savedHand; private static int savedSlot = -1;

    /** The crystal pendant in the player's own hand while the scene lasts (client only; the real stack is put back before the white and on every way out). */
    private static void holdPendant(Minecraft mc) {
        try {
            if (GardenPendant.ITEM == null || savedSlot >= 0) return;
            var inv = mc.player.getInventory();
            savedSlot = inv.getSelectedSlot(); savedHand = inv.getItem(savedSlot).copy();
            inv.setItem(savedSlot, new ItemStack(GardenPendant.ITEM));
        } catch (Throwable t) { savedSlot = -1; System.err.println("[ZeroCheckpoint] colgante en la mano: " + t); }
    }

    private static void releaseHand(Minecraft mc) {
        if (savedSlot < 0) return;
        try { if (mc != null && mc.player != null) mc.player.getInventory().setItem(savedSlot, savedHand); } catch (Throwable t) { System.err.println("[ZeroCheckpoint] devolver la mano: " + t); }
        savedSlot = -1; savedHand = null;
    }

    private static void release(Minecraft mc, int ackAction) {
        if (phase == Phase.IDLE && !cameraTaken) return;
        phase = Phase.IDLE;
        com.mzcheckpoint.client.direct.DirectorClient.release("garden_intro");
        releaseHand(mc);
        if (mc != null) {
            try { mc.options.keyShift.setDown(false); } catch (Throwable ignored) { }
            if (cameraTaken) {
                try {
                    mc.options.setCameraType(savedCamera != null ? savedCamera : CameraType.FIRST_PERSON);
                } catch (Throwable t) { System.err.println("[ZeroCheckpoint] restaurar camara: " + t); }
            }
        }
        cameraTaken = false; arrived = false; readyTicks = 0;
        if (ackAction >= 0) ack(ackAction);
    }

    // ------------------------------------------------------------------ clock
    private static void advance(Minecraft mc) {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNs) / 1e9);
        lastNs = now;
        if (!mc.isPaused()) clock += dt;
    }

    private static float elapsed() { return (float) (clock - phaseStart); }

    private static void next(Phase p) { phase = p; phaseStart = clock; }

    // ------------------------------------------------------------------ input (start of every tick)
    private static void lockInput(Minecraft mc) {
        if (phase == Phase.IDLE) return;
        try {
            KeyMapping.releaseAll();
            if (mc.player == null) return;
            switch (phase) {
                case SCENE -> {
                    float t = elapsed();
                    mc.player.setYRot(frozenYaw);
                    mc.player.setXRot(frozenPitch + GardenEntryTimeline.headDroop(t));
                    if (GardenEntryTimeline.crouching(t)) mc.options.keyShift.setDown(true);       // the real model doubles over
                }
                case WHITE -> { mc.player.setYRot(frozenYaw); mc.player.setXRot(frozenPitch); }
                case OPEN -> { mc.player.setYRot(finalYaw); mc.player.setXRot(finalPitch); }
                default -> { }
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
            if (clock > GardenEntryTimeline.TOTAL_MAX_S) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
            float t = elapsed();
            switch (phase) {
                case SCENE -> {
                    if (!mc.level.dimension().equals(Level.OVERWORLD)) { release(mc, GardenCinematicAckPayload.ABORTED); return; }
                    sceneSounds(mc, t);
                    sceneParticles(mc, t);
                    if (t >= GardenEntryTimeline.SCENE_S) {
                        releaseHand(mc);
                        next(Phase.WHITE);
                        try { mc.options.keyShift.setDown(false); } catch (Throwable ignored) { }
                        if (!sentFaded) { sentFaded = true; ack(GardenCinematicAckPayload.FADED); }
                        Cine.play(mc, "chord", 0.85f, 1.0f);
                    }
                }
                case WHITE -> {
                    if (t > GardenEntryTimeline.WHITE_MAX_S) { System.err.println("[ZeroCheckpoint] El Jardin no estuvo listo a tiempo"); release(mc, GardenCinematicAckPayload.ABORTED); return; }
                    boolean ready = arrived && t >= GardenEntryTimeline.WHITE_MIN_S && mc.screen == null
                        && mc.level.dimension().equals(GardenService.DIM) && chunksReady(mc) && echidnaReady(mc, t);
                    readyTicks = ready ? readyTicks + 1 : 0;
                    if (readyTicks >= 12) {
                        try {
                            mc.player.setYRot(finalYaw); mc.player.setXRot(finalPitch);
                            mc.player.yRotO = finalYaw; mc.player.xRotO = finalPitch;       // no interpolation pop
                        } catch (Throwable e) { System.err.println("[ZeroCheckpoint] rotacion de llegada: " + e); }
                        next(Phase.OPEN);
                    }
                }
                case OPEN -> {
                    GardenFx.tableAmbience(mc, 1f);                                                  // steam from the cups, petals from the parasol
                    if (!sChair && t >= 0.25f) { sChair = true; Cine.play(mc, "clink", 0.35f, 0.6f); GardenFx.chairSettle(mc, TeaCeremony.PLAYER_CHAIR.getX(), TeaCeremony.PLAYER_CHAIR.getY(), TeaCeremony.PLAYER_CHAIR.getZ()); }
                    if (!sWind) { sWind = true; Cine.play(mc, "wind", 0.55f, 0.85f); }
                    if (!sBloom && t >= 1.8f) { sBloom = true; Cine.play(mc, "bloom", 0.5f, 1.0f); }
                    if (!sClink && t >= 5.6f) { sClink = true; Cine.play(mc, "clink", 0.7f, 1.0f); }
                    if (t >= GardenEntryTimeline.OPEN_S) release(mc, GardenCinematicAckPayload.FINISHED);
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }

    private static void sceneSounds(Minecraft mc, float t) {
        if (!sBreath && t >= 0.3f) { sBreath = true; Cine.play(mc, "breath", 0.9f, 0.95f); }
        if (!sTone && t >= 0.8f) { sTone = true; Cine.play(mc, "tone", 0.45f, 0.62f); }             // a low hum under the silence
        if (!sB2 && t >= 11.2f) { sB2 = true; Cine.play(mc, "breath", 0.95f, 1.12f); }              // faster, shallower
        if (!sT2 && t >= 12.2f) { sT2 = true; Cine.play(mc, "tone", 0.6f, 0.78f); }
        if (!sB3 && t >= 17.0f) { sB3 = true; Cine.play(mc, "breath", 1.0f, 1.3f); }
        float[] b = GardenEntryTimeline.BEATS;
        while (beatIdx < b.length && t >= b[beatIdx]) {
            Cine.play(mc, "heartbeat", Math.min(1f, 0.45f + 0.04f * beatIdx), 0.88f + 0.018f * beatIdx);
            beatIdx++;
        }
        if (!sImp && t >= GardenEntryTimeline.IMPACT_S) {                                            // the chest caves in
            sImp = true;
            mc.getSoundManager().stop();
            Cine.play(mc, "heartbeat", 1.0f, 0.55f); Cine.play(mc, "tone", 1.0f, 0.5f);
        }
        if (!sFallWind && t >= GardenEntryTimeline.FALL_S + 0.6f) { sFallWind = true; Cine.play(mc, "wind", 0.6f, 0.55f); }
    }

    private static void sceneParticles(Minecraft mc, float t) {
        double yr = Math.toRadians(frozenYaw);
        double cx = feet.x - Math.sin(yr) * 0.22, cz = feet.z + Math.cos(yr) * 0.22, cy = feet.y + GardenEntryTimeline.chestUp(t);
        float glow = GardenEntryTimeline.chestGlow(t), gather = GardenEntryTimeline.gather(t);
        if (glow > 0.02f) GardenFx.pendant(mc, cx, cy, cz, glow, false);
        if (gather > 0.02f && mc.level.getRandom().nextInt(2) == 0) GardenFx.inward(mc, cx, cy, cz, 1 + (int) (gather * 5f), 1.4);
        if (GardenEntryTimeline.pulse(t) > 0.9f) GardenFx.pendant(mc, cx, cy, cz, 1f, true);
        float col = GardenEntryTimeline.column(t);
        if (col > 0.02f) GardenFx.column(mc, feet.x, feet.y, feet.z, 3.2, 1 + (int) (col * 4f));
    }

    /** The ground around the player (and so the sky and the table) is on the client, not a loading screen. */
    private static boolean chunksReady(Minecraft mc) {
        BlockPos b = mc.player.blockPosition();
        for (int dx = -16; dx <= 16; dx += 16) for (int dz = -16; dz <= 16; dz += 16)
            if (!mc.level.hasChunkAt(b.offset(dx, 0, dz))) return false;
        return true;
    }

    /** Echidna is known by the client (or, if she never shows, a grace period so a broken Garden cannot hold the player). */
    private static boolean echidnaReady(Minecraft mc, float whiteT) {
        if (whiteT > GardenEntryTimeline.WHITE_MIN_S + 6f) return true;
        Vec3 p = mc.player.position();
        return !mc.level.getEntitiesOfClass(EchidnaEntity.class, new AABB(p.x - 12, p.y - 6, p.z - 12, p.x + 12, p.y + 8, p.z + 12)).isEmpty();
    }

    // ------------------------------------------------------------------ camera (CameraCinematicMixin)
    /** Fills {@code pos} (x,y,z) and {@code rot} (yaw,pitch); false = leave the camera alone. */
    public static boolean cameraPose(Minecraft mc, float partial, double[] pos, float[] rot) {
        if ((phase != Phase.SCENE && phase != Phase.OPEN) || mc.player == null) return false;
        advance(mc);
        if (phase == Phase.OPEN) {                                                // seated, first person: the seat's own view plus the head lifting
            float u = elapsed();
            Vec3 eye = mc.player.getEyePosition(partial);
            double yr = Math.toRadians(GardenEntryTimeline.SEAT_YAW), push = GardenEntryTimeline.openPush(u);
            pos[0] = eye.x - Math.sin(yr) * push;
            pos[1] = eye.y + GardenEntryTimeline.openDy(u);
            pos[2] = eye.z + Math.cos(yr) * push;
            rot[0] = finalYaw; rot[1] = finalPitch + GardenEntryTimeline.openPitch(u);
            return true;
        }
        if (com.mzcheckpoint.client.direct.GardenEntryEngine.enabled()) {          // cinematic-engine camera (opt-in, /zerocine jardin motor); same four shots, same framing
            try {
                double[] ep = new double[5];
                com.mzcheckpoint.client.direct.GardenEntryEngine.sample(elapsed(), feet, frozenYaw, ep);
                Vec3 at = clipped(mc, new Vec3(feet.x, feet.y + 1.2, feet.z), new Vec3(ep[0], ep[1], ep[2]));
                pos[0] = at.x; pos[1] = at.y; pos[2] = at.z; rot[0] = (float) ep[3]; rot[1] = (float) ep[4];
                return true;
            } catch (Throwable t) { System.err.println("[ZeroCheckpoint] camara del Jardin con el motor, vuelve a la clasica: " + t); com.mzcheckpoint.client.direct.GardenEntryEngine.setEnabled(false); }
        }
        double[] cam = new double[3], tgt = new double[3];
        GardenEntryTimeline.shot(elapsed(), cam, tgt);
        double yr = Math.toRadians(frozenYaw), fx = -Math.sin(yr), fz = Math.cos(yr), rx = -Math.cos(yr), rz = -Math.sin(yr);
        Vec3 want = new Vec3(feet.x + fx * cam[0] + rx * cam[1], feet.y + cam[2], feet.z + fz * cam[0] + rz * cam[1]);
        Vec3 look = new Vec3(feet.x + fx * tgt[0] + rx * tgt[1], feet.y + tgt[2], feet.z + fz * tgt[0] + rz * tgt[1]);
        Vec3 at = clipped(mc, new Vec3(feet.x, feet.y + 1.2, feet.z), want);
        pos[0] = at.x; pos[1] = at.y; pos[2] = at.z;
        rot[0] = ViewMath.yawTo(at.x, at.z, look.x, look.z);
        rot[1] = ViewMath.pitchTo(at.x, at.y, at.z, look.x, look.y, look.z);
        return true;
    }

    /** The wanted camera spot pulled back along the line from the player if a wall is in the way; it moves in quickly and out slowly, never jumps. */
    private static Vec3 clipped(Minecraft mc, Vec3 from, Vec3 to) {
        double frac = 1.0;
        try {
            var hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) {
                double len = Math.max(1e-6, to.subtract(from).length());
                frac = Math.max(0.12, Math.min(1.0, hit.getLocation().subtract(from).length() / len - 0.25 / len));
            }
        } catch (Throwable t) { frac = 1.0; }
        clipFrac = frac < clipFrac ? frac : clipFrac + (frac - clipFrac) * 0.08;
        return from.add(to.subtract(from).scale(clipFrac));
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
                case SCENE -> {
                    g.fill(0, 0, w, h, Cine.argb(GardenEntryTimeline.tint(t), 0x1C3A5E));
                    float pulse = GardenEntryTimeline.pulse(t), glow = GardenEntryTimeline.chestGlow(t);
                    if (pulse > 0.01f && glow > 0.05f) g.fill(0, 0, w, h, Cine.argb(0.10f * pulse * glow, 0x3C9BFF));
                    SceneOverlay.vignette(g, w, h, GardenEntryTimeline.vignette(t) + 0.25f * pulse);
                    float fl = GardenEntryTimeline.flash(t);                                              // cold flash on every cut
                    if (fl > 0.01f) g.fill(0, 0, w, h, Cine.argb(0.55f * fl, 0xCFE6FF));
                    int bar = Math.round(h * GardenEntryTimeline.bars(t));
                    if (bar > 0) { g.fill(0, 0, w, bar, 0xFF000000); g.fill(0, h - bar, w, h, 0xFF000000); }
                    float d = GardenEntryTimeline.disc(t);
                    if (d > 0.01f) {
                        SceneOverlay.glow(g, w, h, w / 2f, h * 0.55f, diag * d, 0xEAF4FF, 0.95f);
                        float cover = ViewMath.smooth((d - 0.85f) / 0.2f);
                        if (cover > 0f) g.fill(0, 0, w, h, Cine.argb(cover, 0xF2F8FF));
                    }
                }
                case WHITE -> g.fill(0, 0, w, h, 0xFFF2F8FF);
                case OPEN -> {
                    SceneOverlay.outsideDisc(g, w, h, w / 2f, h / 2f, diag * GardenEntryTimeline.hole(t), 0xF2F8FF, 1f);
                    float hz = GardenEntryTimeline.haze(t);
                    if (hz > 0.005f) g.fill(0, 0, w, h, Cine.argb(hz, 0xE8F4FF));
                    SceneOverlay.vignette(g, w, h, GardenEntryTimeline.openVignette(t));
                    int ob = Math.round(h * GardenEntryTimeline.openBars(t));
                    if (ob > 0) { g.fill(0, 0, w, ob, 0xFF000000); g.fill(0, h - ob, w, h, 0xFF000000); }
                }
                default -> { }
            }
        } catch (Throwable t) {
            t.printStackTrace();
            release(mc, GardenCinematicAckPayload.ABORTED);
        }
    }
}
