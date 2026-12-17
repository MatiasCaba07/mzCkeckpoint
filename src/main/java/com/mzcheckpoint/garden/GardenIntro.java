package com.mzcheckpoint.garden;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mzcheckpoint.cinematic.GardenEntryTimeline;
import com.mzcheckpoint.cinematic.GardenExitTimeline;
import com.mzcheckpoint.cinematic.ViewMath;
import com.mzcheckpoint.echidna.EchidnaEntity;
import com.mzcheckpoint.echidna.TeaCeremony;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;

/**
 * Server side of the Garden entry cinematic. One {@link Session} per player (never global), so two players entering together do not
 * interfere. The server owns every decision; the client only plays the picture:
 *
 *   FADING     BEGIN sent; the client plays the scene up to the light that covers the screen. Waits for the client's FADED ack, or {@link #FADE_FALLBACK} ticks.
 *   TRANSFER   {@link GardenService#beginTransfer}: the existing flow (build if needed, chunk loaded, teleport) runs while the client is in the light.
 *   AWAKENING  the player is seated in the table chair (so the first-person view of the client matches the real body) and ARRIVED is sent; the client opens
 *              its iris. Waits for FINISHED (or {@link #AWAKEN_MAX}); then Echidna's greeting starts and the ceremony takes over the seat.
 *   Exit: CLOSING (client: seated scene; here: Echidna's gestures by tick, see {@link #directExit}) -> the teleport under the white -> WAKING_OUT.
 *
 * Every way out (disconnect, death, dimension change, timeouts, ABORTED) ends in {@link #cancel}, which sends CANCEL and forgets the player.
 * Damage is denied while a session runs (the player is helpless in the niche for ~1.5 s). Return by Death and checkpoints are not touched.
 * UNVERIFIED APIs: PayloadTypeRegistry.playC2S, ServerPlayNetworking.registerGlobalReceiver (context.player()/server()), ServerPlayNetworking.canSend.
 */
public final class GardenIntro implements ModInitializer {
    static final int FADE_FALLBACK = 20 * 10, TRANSFER_MAX = 20 * 16, AWAKEN_MAX = 20 * 14, AFTER_COOLDOWN = 100;
    static final int CLOSING_MAX = 20 * 12, WAKING_OUT_MAX = 20 * 10;
    private static final String SEAT_TAG = "mzcheckpoint_seat";

    /** Entry: FADING -> TRANSFER -> AWAKENING. Exit: CLOSING (dream closes, then the teleport) -> WAKING_OUT. */
    private enum Stage { FADING, TRANSFER, AWAKENING, CLOSING, WAKING_OUT }

    private static final class Session {
        final UUID id; Stage stage = Stage.FADING; long stageTick; boolean cinematic = true; Runnable after; int checks; ArmorStand stand;
        Session(UUID id, long now) { this.id = id; this.stageTick = now; }
    }

    private static final Map<UUID, Session> sessions = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(GardenCinematicPayload.TYPE, GardenCinematicPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(GardenCinematicAckPayload.TYPE, GardenCinematicAckPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(GardenCinematicAckPayload.TYPE, (payload, context) -> {
            ServerPlayer p = context.player();
            int action = payload.action();
            context.server().execute(() -> { try { onAck(p, action); } catch (Throwable t) { System.out.println("[mzcheckpoint] intro del Jardin (ack): " + t); } });
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] intro del Jardin: " + t); } });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> forget(h.getPlayer().getUUID()));
        GardenProps.init();                                   // parasol and chairs that move during the cinematics (see GardenProps)
        ServerLifecycleEvents.SERVER_STARTED.register(s -> sessions.clear());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> sessions.clear());
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> !(e instanceof ServerPlayer p && sessions.containsKey(p.getUUID()))
            || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
    }

    // ------------------------------------------------------------------ API for GardenService
    public static boolean isActive(UUID id) { Session s = sessions.get(id); return s != null && s.cinematic; }

    /**
     * Called by {@link GardenService#enter} once the entry is validated. True = the cinematic took over (the transfer is queued later by
     * this class); false = this client cannot play it, use the plain transfer. Safe to call every few ticks: a running session is never restarted.
     */
    public static boolean begin(ServerPlayer p) {
        if (sessions.containsKey(p.getUUID())) return true;
        if (!ServerPlayNetworking.canSend(p, GardenCinematicPayload.TYPE)) return false;
        MinecraftServer srv = p.level().getServer();
        if (srv == null) return false;
        Session s = new Session(p.getUUID(), srv.getTickCount());
        sessions.put(p.getUUID(), s);
        ServerPlayNetworking.send(p, new GardenCinematicPayload(GardenCinematicPayload.BEGIN, 0f, 0f));
        return true;
    }

    /** Leaving the Garden. True = the exit cinematic took over (the teleport happens when the screen is white). */
    static boolean beginExit(ServerPlayer p) {
        if (sessions.containsKey(p.getUUID())) return true;
        MinecraftServer srv = p.level().getServer();
        if (srv == null || !ServerPlayNetworking.canSend(p, GardenCinematicPayload.TYPE)) return false;
        Session s = new Session(p.getUUID(), srv.getTickCount());
        s.stage = Stage.CLOSING; s.cinematic = false;
        sessions.put(p.getUUID(), s);
        GardenProps.acquire(srv, p.getUUID());
        ServerPlayNetworking.send(p, new GardenCinematicPayload(GardenCinematicPayload.BEGIN_EXIT, 0f, 0f));
        return true;
    }

    /** Teleport home (the existing exit flow) and let the client wake up there. The caller keeps or drops the session. */
    private static boolean finishExit(ServerPlayer p, Session s, MinecraftServer srv) {
        s.stage = Stage.WAKING_OUT; s.stageTick = srv.getTickCount();
        GardenProps.release(p.getUUID());                          // under the white: the real blocks come back
        restoreEchidna(srv, p.getUUID());
        if (!GardenService.completeLeave(p)) return false;
        ServerPlayNetworking.send(p, new GardenCinematicPayload(GardenCinematicPayload.EXIT_ARRIVED, GardenService.RETURN_YAW, 0f));
        return true;
    }

    private static void exitOrCancel(ServerPlayer p, Session s, MinecraftServer srv) {
        if (!finishExit(p, s, srv)) { sessions.remove(s.id); sendCancel(p); }
    }

    private static void sendCancel(ServerPlayer p) {
        try { if (ServerPlayNetworking.canSend(p, GardenCinematicPayload.TYPE)) ServerPlayNetworking.send(p, new GardenCinematicPayload(GardenCinematicPayload.CANCEL, 0f, 0f)); }
        catch (Throwable ignored) { }
    }

    /** Yaw of the arrival: looking at Echidna's chair (her position is not touched). */
    public static float arrivalYaw() {
        return ViewMath.yawTo(GardenPlan.ARRIVAL[0], GardenPlan.ARRIVAL[2], TeaCeremony.ECHIDNA_CHAIR.getX() + 0.5, TeaCeremony.ECHIDNA_CHAIR.getZ() + 0.5);
    }

    public static float arrivalPitch() {
        double eyeY = GardenPlan.SURFACE_Y + GardenPlan.ARRIVAL[1] + 1.62, faceY = TeaCeremony.ECH_Y + 1.35;
        return Math.max(0f, Math.min(15f, ViewMath.pitchTo(GardenPlan.ARRIVAL[0], eyeY, GardenPlan.ARRIVAL[2],
            TeaCeremony.ECHIDNA_CHAIR.getX() + 0.5, faceY, TeaCeremony.ECHIDNA_CHAIR.getZ() + 0.5)));
    }

    /** The player is in the Garden (called by GardenService right after the teleport). {@code after} (Echidna's greeting) runs when the player is standing. */
    public static void onArrived(ServerPlayer p, float yaw, float pitch, Runnable after) {
        Session s = sessions.get(p.getUUID());
        MinecraftServer srv = p.level().getServer();
        if (s == null || srv == null) { after.run(); return; }
        s.stage = Stage.AWAKENING; s.stageTick = srv.getTickCount(); s.after = after; s.checks = 0;
        seat(p, s);
        ServerPlayNetworking.send(p, new GardenCinematicPayload(GardenCinematicPayload.ARRIVED, GardenEntryTimeline.SEAT_YAW, GardenEntryTimeline.SEAT_PITCH));
    }

    // ------------------------------------------------------------------ acks
    private static void onAck(ServerPlayer p, int action) {
        Session s = sessions.get(p.getUUID());
        MinecraftServer srv = p.level().getServer();
        if (s == null || srv == null) return;                       // nothing opened by the server: ignored
        if (s.stage == Stage.CLOSING) { exitOrCancel(p, s, srv); return; }   // white, declined or aborted: the player asked to leave
        if (s.stage == Stage.WAKING_OUT) {
            if (action == GardenCinematicAckPayload.FINISHED || action == GardenCinematicAckPayload.ABORTED) sessions.remove(s.id);
            return;
        }
        switch (action) {
            case GardenCinematicAckPayload.FADED -> { if (s.stage == Stage.FADING) startTransfer(p, s, srv); }
            case GardenCinematicAckPayload.DECLINED -> {
                if (s.stage == Stage.FADING) { s.cinematic = false; startTransfer(p, s, srv); }
            }
            case GardenCinematicAckPayload.FINISHED -> { if (s.stage == Stage.AWAKENING) complete(p, s); }
            case GardenCinematicAckPayload.ABORTED -> {
                if (s.stage == Stage.AWAKENING) complete(p, s);
                else { forget(p.getUUID()); GardenService.blockEnterFor(p, AFTER_COOLDOWN); }
            }
            default -> { }
        }
    }

    private static void startTransfer(ServerPlayer p, Session s, MinecraftServer srv) {
        if (!p.isAlive() || !p.level().dimension().equals(Level.OVERWORLD)) { cancel(p, s); return; }
        s.stage = Stage.TRANSFER; s.stageTick = srv.getTickCount();
        GardenService.beginTransfer(p);
    }

    private static void complete(ServerPlayer p, Session s) {
        sessions.remove(s.id);
        finishEntry(p, s);
    }

    /** The entry is over: the cinematic's own seat is dropped, Echidna's greeting starts and the ceremony seats the player in the same chair (same tick). */
    private static void finishEntry(ServerPlayer p, Session s) {
        dropSeat(s);
        Runnable after = s.after; s.after = null;
        if (p != null && p.isAlive() && p.level().dimension().equals(GardenService.DIM)) {
            if (after != null) after.run();
            TeaCeremony.onChair(p, TeaCeremony.PLAYER_CHAIR);
        }
    }

    // ------------------------------------------------------------------ the seat of the entry (same chair, same view as the ceremony's)
    private static void seat(ServerPlayer p, Session s) {
        try {
            if (!(p.level() instanceof ServerLevel gl)) return;
            BlockPos c = TeaCeremony.PLAYER_CHAIR;
            double x = c.getX() + 0.5, z = c.getZ() + 0.5;
            ArmorStand st = new ArmorStand(EntityType.ARMOR_STAND, gl);
            st.setPos(x, TeaCeremony.PLAYER_FEET_Y - 0.9, z);
            st.setInvisible(true); st.setNoGravity(true); st.setSilent(true); st.addTag(SEAT_TAG);
            gl.addFreshEntity(st);
            p.teleportTo(gl, x, TeaCeremony.PLAYER_FEET_Y, z, Set.<Relative>of(), GardenEntryTimeline.SEAT_YAW, GardenEntryTimeline.SEAT_PITCH, true);
            if (p.startRiding(st)) s.stand = st; else st.discard();
            GardenProps.acquire(gl.getServer(), p.getUUID());
            GardenProps.chair(true, 0.7, 0);                       // her chair is left pulled back; it slides in under him a moment later (see tick)
        } catch (Throwable t) { System.out.println("[mzcheckpoint] intro del Jardin (asiento): " + t); }
    }

    private static void dropSeat(Session s) {
        GardenProps.release(s.id);
        if (s.stand != null) { try { s.stand.discard(); } catch (Throwable ignored) { } s.stand = null; }
    }

    /** Same self-calibration the ceremony's seat does: the rider's real height settles onto the seat. */
    private static void calibrateSeat(ServerPlayer p, Session s, long age) {
        if (s.stand == null || s.stand.isRemoved() || age > 60 || age % 2 != 0 || p.getVehicle() != s.stand) return;
        double dy = TeaCeremony.PLAYER_FEET_Y - p.getY();
        if (Math.abs(dy) > 0.02) s.stand.setPos(s.stand.getX(), s.stand.getY() + dy * 0.7, s.stand.getZ());
    }

    // ------------------------------------------------------------------ the exit: Echidna's part (the client plays the camera; see GardenExitTimeline)
    /** Plays her gestures at fixed server ticks since the exit began. Left alone when she is serving another player. */
    private static void directExit(MinecraftServer srv, UUID id, long age) {
        if (TeaCeremony.busyWithOther(id)) return;
        ServerLevel gl = srv.getLevel(GardenService.DIM);
        EchidnaEntity e = gl == null ? null : TeaCeremony.echidna(gl);
        if (e == null) return;
        if (age == Math.round(GardenExitTimeline.CUP_DOWN_S * 20)) e.setCup(false);
        if (age == Math.round(GardenExitTimeline.REACH_S * 20)) { e.setExpression(EchidnaEntity.EXPR_ENIGMATIC); e.playGesture(EchidnaEntity.G_REACH, 68); }
        if (age == Math.round(GardenExitTimeline.CURTSY_S * 20) - 6) GardenProps.chair(false, 0.55, 14);   // she rises: her chair is pushed back
        if (age == Math.round(GardenExitTimeline.CURTSY_S * 20)) { e.setExpression(EchidnaEntity.EXPR_SMILE); e.playGesture(EchidnaEntity.G_CURTSY, 50); }
    }

    private static void restoreEchidna(MinecraftServer srv, UUID id) {
        if (TeaCeremony.busyWithOther(id)) return;
        ServerLevel gl = srv.getLevel(GardenService.DIM);
        EchidnaEntity e = gl == null ? null : TeaCeremony.echidna(gl);
        if (e == null) return;
        e.setCup(true); e.playGesture(EchidnaEntity.G_NONE, 0); e.setExpression(EchidnaEntity.EXPR_SMILE);
    }

    private static void cancel(ServerPlayer p, Session s) {
        sessions.remove(s.id);
        dropSeat(s);
        GardenService.cancelTransfer(s.id);
        if (p != null) {
            try { if (ServerPlayNetworking.canSend(p, GardenCinematicPayload.TYPE)) ServerPlayNetworking.send(p, new GardenCinematicPayload(GardenCinematicPayload.CANCEL, 0f, 0f)); }
            catch (Throwable ignored) { }
            GardenService.blockEnterFor(p, AFTER_COOLDOWN);
        }
    }

    private static void forget(UUID id) { Session s = sessions.remove(id); if (s != null) dropSeat(s); GardenService.cancelTransfer(id); }

    // ------------------------------------------------------------------ per tick
    private static void tick(MinecraftServer srv) {
        if (sessions.isEmpty()) return;
        long now = srv.getTickCount();
        for (Iterator<Session> it = sessions.values().iterator(); it.hasNext();) {
            Session s = it.next();
            ServerPlayer p = srv.getPlayerList().getPlayer(s.id);
            if (p == null) { it.remove(); dropSeat(s); GardenService.cancelTransfer(s.id); continue; }
            long age = now - s.stageTick;
            boolean dead = !p.isAlive() || p.isRemoved();
            switch (s.stage) {
                case FADING -> {
                    if (dead || !p.level().dimension().equals(Level.OVERWORLD)) { it.remove(); dropSeat(s); cancelQuiet(p, s); }
                    else if (age > FADE_FALLBACK) { startTransferSafe(p, s, srv); }
                }
                case TRANSFER -> {
                    if (dead || age > TRANSFER_MAX) { it.remove(); dropSeat(s); cancelQuiet(p, s); }
                }
                case CLOSING -> {
                    if (dead || !p.level().dimension().equals(GardenService.DIM)) { it.remove(); restoreEchidna(srv, s.id); sendCancel(p); }
                    else {
                        directExit(srv, s.id, age);
                        if (age > CLOSING_MAX && !finishExit(p, s, srv)) { it.remove(); sendCancel(p); }
                    }
                }
                case WAKING_OUT -> { if (dead || age > WAKING_OUT_MAX) { it.remove(); dropSeat(s); sendCancel(p); } }
                case AWAKENING -> {
                    if (dead || !p.level().dimension().equals(GardenService.DIM)) { it.remove(); dropSeat(s); cancelQuiet(p, s); }
                    else {
                        if (age == 10 || age == 30) ensureEchidna(p);   // dedupe / spawn her BEFORE the eyes open (never moves or resets an existing one)
                        calibrateSeat(p, s, age);
                        if (age == 36) GardenProps.chair(true, 0.0, 44);   // the chair is brought in under him as the iris opens
                        if (age > AWAKEN_MAX) { it.remove(); finishEntry(p, s); }
                    }
                }
            }
        }
    }

    private static void startTransferSafe(ServerPlayer p, Session s, MinecraftServer srv) {
        if (!p.isAlive() || !p.level().dimension().equals(Level.OVERWORLD)) return;
        s.stage = Stage.TRANSFER; s.stageTick = srv.getTickCount();
        GardenService.beginTransfer(p);
    }

    /** Iterator-safe variant of {@link #cancel}: the session is already removed by the caller. */
    private static void cancelQuiet(ServerPlayer p, Session s) {
        GardenService.cancelTransfer(s.id);
        try { if (ServerPlayNetworking.canSend(p, GardenCinematicPayload.TYPE)) ServerPlayNetworking.send(p, new GardenCinematicPayload(GardenCinematicPayload.CANCEL, 0f, 0f)); }
        catch (Throwable ignored) { }
        GardenService.blockEnterFor(p, AFTER_COOLDOWN);
    }

    /** Echidna is made present (see TeaCeremony#ensurePresent) as soon as the player is in the Garden. */
    public static void ensureEchidna(ServerPlayer p) {
        if (p.level() instanceof ServerLevel gl && gl.dimension().equals(GardenService.DIM)) TeaCeremony.ensurePresent(gl);
    }
}
