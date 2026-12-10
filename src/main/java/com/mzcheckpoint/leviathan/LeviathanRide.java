package com.mzcheckpoint.leviathan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 6 (SERVER, authoritative): grab opportunities, per-player QTE and ride state machine, and the whale's unseating manoeuvres.
 * Per player: GRAB_QTE -> CLIMBING -> ON_BACK <-> BALANCE_QTE -> LOSING_BALANCE -> FALLING -> RECOVERING (entry removed). One entry per player = never two QTE at
 * once; ids are per QTE, so a press of one player can never complete another's. Whale side: the existing combat machine (EncounterDirector) provides the
 * opportunities (A: CHARGE pass at body height, B: LOW pass, a slow descending pass) and, while somebody is on the back, hands the steering to {@link #driving}.
 * Falling never kills: slow falling is applied until landing, no damage. Everything is dropped on death, disconnect, dimension change, whale loss or end of fight.
 * UNVERIFIED APIs: ServerGamePacketListenerImpl#resetFlyingTicks, MobEffectInstance(Holder,int,int,boolean,boolean,boolean), Entity#hurtMarked.
 */
public final class LeviathanRide {
    private LeviathanRide() {}

    public enum State { GRAB_QTE, CLIMBING, ON_BACK, BALANCE_QTE, LOSING_BALANCE, FALLING, RECOVERING }
    /** Configurable windows (ticks) and cool-down after a failed/finished ride. */
    public static int GRAB_WINDOW = 30, BALANCE_WINDOW = 40, COOLDOWN = 140;
    static final int CLIMB_TICKS = 14;

    private static final class Ride { State state = State.GRAB_QTE; int age, qteId, kind, need, got, window; LeviathanEntity whale; }
    private static final Map<UUID, Ride> rides = new HashMap<>();
    private static final Map<UUID, Long> cooldown = new HashMap<>();
    private static MinecraftServer srv;
    private static int nextQte = 1;
    /** The boss (set by EncounterDirector every tick while it is in stage 6). */
    static LeviathanEntity boss;
    // whale manoeuvre machine: 0 idle, 1 telegraph, 2 active
    private static int mState, mTimer = 100, mKind = -1, mAge;
    private static final String[] MANEUVER_TXT = {"La ballena se inclina a la izquierda...", "La ballena se inclina a la derecha...", "La ballena va a descender de golpe...", "La ballena va a ascender con fuerza...", "La ballena se prepara para sacudirse..."};
    private static final int[] MANEUVER_QTE = {1, 2, 3, 0, 4};          // key kind per manoeuvre: left, right, sneak, jump, sprint-mash
    private static final int[] MANEUVER_NEED = {1, 1, 1, 1, 4};

    // ------------------------------------------------------------------------------------------ queries
    private static boolean onBack(Ride r) { return r.state == State.ON_BACK || r.state == State.BALANCE_QTE; }
    public static boolean isRiding(UUID id) { Ride r = rides.get(id); return r != null && (onBack(r) || r.state == State.CLIMBING || r.state == State.LOSING_BALANCE); }
    private static int ridersOn(LeviathanEntity w) { int n = 0; for (Ride r : rides.values()) if (r.whale == w && (onBack(r) || r.state == State.CLIMBING || r.state == State.LOSING_BALANCE)) n++; return n; }
    private static int riders() { int n = 0; for (Ride r : rides.values()) if (onBack(r) || r.state == State.CLIMBING || r.state == State.LOSING_BALANCE) n++; return n; }

    // ------------------------------------------------------------------------------------------ opportunities (called by the combat machine during CHARGE / LOW passes)
    static void offer(ServerLevel sl, LeviathanEntity w) {
        if (!(w.isClone() || w.stage() >= 6)) return;                                   // stage-5 clones (phase 2) and the stage-6 original can be boarded
        for (Ride x : rides.values()) if (x.whale != null && x.whale != w && !x.whale.isRemoved()) return;   // one mounted whale at a time (one manoeuvre machine)
        long now = sl.getGameTime();
        double[] o = LeviathanPlatform.fromLocal(0, LeviathanPlatform.TOP, LeviathanPlatform.ZMID, w.getYRot(), w.getXRot(), w.bank);
        double cx = w.getX() + o[0], cy = w.getY() + o[1], cz = w.getZ() + o[2];
        for (ServerPlayer p : sl.players()) {
            if (!p.isAlive() || p.isSpectator() || rides.containsKey(p.getUUID()) || cooldown.getOrDefault(p.getUUID(), 0L) > now) continue;
            double dy = cy - p.getY();
            if (Math.hypot(p.getX() - cx, p.getZ() - cz) > 14.0 || dy < -1.0 || dy > 14.0) continue;       // only when the back is really within reach
            Ride r = new Ride(); r.whale = w; rides.put(p.getUUID(), r);
            startQte(p, r, 0, 1, GRAB_WINDOW);
            sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 6.0F, 0.6F);
            p.displayClientMessage(Component.literal("¡Ahora! Salta hacia el lomo"), true);
        }
    }

    private static void startQte(ServerPlayer p, Ride r, int kind, int need, int window) {
        r.qteId = nextQte++; r.kind = kind; r.need = need; r.got = 0; r.window = window; r.age = 0;
        send(p, new RidePackets.Qte(r.qteId, kind, need, window));
    }
    private static void hideQte(ServerPlayer p) { send(p, new RidePackets.Qte(0, -1, 0, 0)); }

    /** Client -> server key press. Counted only for THIS player's active QTE with the matching id. */
    public static void onPress(ServerPlayer p, int id) {
        Ride r = rides.get(p.getUUID());
        if (r == null || (r.state != State.GRAB_QTE && r.state != State.BALANCE_QTE) || id != r.qteId || r.got >= r.need) return;
        r.got++;
    }

    // ------------------------------------------------------------------------------------------ tick
    public static void tick(MinecraftServer s) {
        srv = s;
        if (rides.isEmpty()) { mState = 0; mTimer = 100; return; }
        for (UUID id : new ArrayList<>(rides.keySet())) {
            Ride r = rides.get(id);
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p == null) { rides.remove(id); continue; }                                           // disconnected: nothing left behind
            LeviathanEntity boss = r.whale;
            if (boss == null || boss.isRemoved() || !boss.isAlive()) { drop(p, true); continue; }    // the whale vanished (clone retired / fight over): released, slow falling kept while airborne
            if (!p.isAlive() || p.level() != boss.level()) { drop(p, true); continue; }              // death / Return by Death / dimension change
            if (p.distanceToSqr(boss) > 200.0 * 200.0) { drop(p, true); continue; }
            r.age++;
            switch (r.state) {
                case GRAB_QTE -> {
                    if (r.got >= r.need) { r.state = State.CLIMBING; r.age = 0; hideQte(p); send(p, new RidePackets.State(r.whale.getId(), true, true)); }
                    else if (r.age > r.window) { hideQte(p); cooldown.put(id, r.whale.level().getGameTime() + COOLDOWN / 2); rides.remove(id); }   // missed: no damage, another chance later
                }
                case CLIMBING -> { keepAlive(p); if (r.age >= CLIMB_TICKS) { r.state = State.ON_BACK; r.age = 0; p.displayClientMessage(Component.literal("¡Estás sobre la ballena!"), true); } }
                case ON_BACK -> { keepAlive(p); checkFall(p, r); }
                case BALANCE_QTE -> {
                    keepAlive(p);
                    if (r.got >= r.need) { r.state = State.ON_BACK; hideQte(p); p.displayClientMessage(Component.literal("¡Te estabilizas!"), true); }
                    else if (r.age > r.window) { r.state = State.LOSING_BALANCE; r.age = 0; hideQte(p); p.displayClientMessage(Component.literal("¡Pierdes el equilibrio!"), true); }
                    else checkFall(p, r);
                }
                case LOSING_BALANCE -> {
                    keepAlive(p);
                    if (r.age % 3 == 0) { Vec3 d = awayFromCentre(p, r.whale); p.setDeltaMovement(p.getDeltaMovement().add(d.x * 0.18, 0, d.z * 0.18)); p.hurtMarked = true; }
                    if (r.age >= 12) startFall(p, r);
                }
                case FALLING -> { if ((p.onGround() && r.age > 5) || r.age > 300) finishRide(p); }
                case RECOVERING -> rides.remove(id);
            }
        }
    }

    private static void keepAlive(ServerPlayer p) { p.connection.resetFlyingTicks(); p.fallDistance = 0; }      // standing on air as far as the server world is concerned: no "flying" kick, no fall damage

    private static Vec3 awayFromCentre(ServerPlayer p, LeviathanEntity boss) {
        double[] o = LeviathanPlatform.fromLocal(0, LeviathanPlatform.TOP, LeviathanPlatform.ZMID, boss.getYRot(), boss.getXRot(), boss.bank);
        double dx = p.getX() - (boss.getX() + o[0]), dz = p.getZ() - (boss.getZ() + o[2]), l = Math.hypot(dx, dz);
        return l < 1.0E-3 ? new Vec3(1, 0, 0) : new Vec3(dx / l, 0, dz / l);
    }

    /** Server validation of the (client-carried) position: outside the footprint and below the surface, or far below it = fell off. */
    private static void checkFall(ServerPlayer p, Ride r) {
        LeviathanEntity boss = r.whale;
        double[] l = LeviathanPlatform.toLocal(p.getX() - boss.getX(), p.getY() - boss.getY(), p.getZ() - boss.getZ(), boss.getYRot(), boss.getXRot(), boss.bank);
        boolean off = !LeviathanPlatform.onSurface(l[0], l[2], 1.0);
        if ((off && l[1] < LeviathanPlatform.TOP - 2.0) || l[1] < LeviathanPlatform.TOP - 8.0 || Math.hypot(l[0], l[2]) > 40) startFall(p, r);
    }

    private static void startFall(ServerPlayer p, Ride r) {
        LeviathanEntity boss = r.whale;
        r.state = State.FALLING; r.age = 0;
        hideQte(p); send(p, new RidePackets.State(boss.getId(), false, false));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false, true));        // falling never kills
        Vec3 d = awayFromCentre(p, boss); p.setDeltaMovement(d.x * 0.5, 0.25, d.z * 0.5); p.hurtMarked = true;
    }

    private static void finishRide(ServerPlayer p) {
        p.removeEffect(MobEffects.SLOW_FALLING);
        cooldown.put(p.getUUID(), p.level().getGameTime() + COOLDOWN);
        rides.remove(p.getUUID());
    }

    private static void drop(ServerPlayer p, boolean notify) {
        rides.remove(p.getUUID());
        if (notify) { send(p, new RidePackets.State(0, false, false)); hideQte(p); }
        if (p.onGround()) p.removeEffect(MobEffects.SLOW_FALLING); else p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false, true));   // released in mid-air: never fall to death
        cooldown.put(p.getUUID(), p.level().getGameTime() + 60);
    }

    /** A whale is about to vanish (clone retiring): everybody on it is released safely. */
    static void releaseFrom(LeviathanEntity w) {
        if (srv == null) return;
        for (UUID id : new ArrayList<>(rides.keySet())) { Ride r = rides.get(id); if (r != null && r.whale == w) { ServerPlayer p = srv.getPlayerList().getPlayer(id); if (p != null) drop(p, true); else rides.remove(id); } }
    }

    /** End of the fight / boss lost: everybody is released (client state, QTE, effects). */
    public static void clearAll() {
        if (srv != null) for (UUID id : new ArrayList<>(rides.keySet())) {
            ServerPlayer p = srv.getPlayerList().getPlayer(id);
            if (p != null) drop(p, true);
        }
        rides.clear(); cooldown.clear(); mState = 0; mTimer = 100; boss = null;
    }

    // ------------------------------------------------------------------------------------------ whale manoeuvres (steering for EncounterDirector while somebody rides)
    /** @return true when the whale is busy with riders: its steering (target/speed/yaw step) is set here and no attack is chosen. */
    static boolean driving(EncounterDirector c) {
        LeviathanEntity w = c.whale();
        if (ridersOn(w) == 0) return false;
        c.abortForRide();
        double[] f = LeviathanFlight.direction(w.getYRot(), 0F);
        Vec3 fw = new Vec3(f[0], 0, f[2]);
        int ground = w.level() instanceof ServerLevel sl ? (int) LeviathanArena.groundY(sl, w.getX(), w.getZ()) : (int) w.getY() - 40;
        double y = Math.max(w.getY(), ground + 35);
        c.s.target = w.position().add(fw.scale(40)).add(0, y - w.getY(), 0); c.s.speed = 0.45; c.s.clearance = 12.0;
        if (mState == 0) { if (--mTimer <= 0) { int k = w.getRandom().nextInt(5); if (k == mKind) k = (k + 1) % 5; mKind = k; mState = 1; mAge = 0; } return true; }
        mAge++;
        if (mState == 1) {                                               // warning: sound + text, nobody is thrown yet
            if (mAge == 1) {
                w.level().playSound(null, w.getX(), w.getY(), w.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.5F);
                for (Map.Entry<UUID, Ride> e : rides.entrySet()) { ServerPlayer p = srv.getPlayerList().getPlayer(e.getKey()); if (p != null && e.getValue().whale == w && onBack(e.getValue())) p.displayClientMessage(Component.literal(MANEUVER_TXT[mKind]), true); }
            }
            if (mAge >= 30) { mState = 2; mAge = 0; startBalance(w); }
            return true;
        }
        switch (mKind) {                                                 // active manoeuvre (50 ticks)
            case 0, 1 -> { double a = Math.toRadians(mKind == 0 ? 90 : -90); c.s.target = w.position().add(rot(fw, a).scale(40)).add(0, y - w.getY(), 0); c.s.yawStep = 4.0F; }
            case 2 -> { c.s.target = new Vec3(w.getX() + fw.x * 20, Math.max(ground + 14, w.getY() - 35), w.getZ() + fw.z * 20); c.s.speed = 0.8; }
            case 3 -> { c.s.target = new Vec3(w.getX() + fw.x * 20, w.getY() + 35, w.getZ() + fw.z * 20); c.s.speed = 0.5; }
            default -> { double a = Math.toRadians(((mAge / 8) % 2 == 0) ? 60 : -60); c.s.target = w.position().add(rot(fw, a).scale(30)).add(0, y - w.getY(), 0); c.s.yawStep = 6.0F; }
        }
        if (mAge >= 50) { mState = 0; mTimer = 120 + w.getRandom().nextInt(80); }
        return true;
    }

    private static Vec3 rot(Vec3 v, double a) { return new Vec3(v.x * Math.cos(a) - v.z * Math.sin(a), 0, v.x * Math.sin(a) + v.z * Math.cos(a)); }

    private static void startBalance(LeviathanEntity w) {
        for (Map.Entry<UUID, Ride> e : rides.entrySet()) {
            Ride r = e.getValue(); ServerPlayer p = srv.getPlayerList().getPlayer(e.getKey());
            if (p != null && r.whale == w && r.state == State.ON_BACK) { r.state = State.BALANCE_QTE; startQte(p, r, MANEUVER_QTE[mKind], MANEUVER_NEED[mKind], BALANCE_WINDOW); }
        }
    }

    private static void send(ServerPlayer p, net.minecraft.network.protocol.common.custom.CustomPacketPayload pl) {
        if (ServerPlayNetworking.canSend(p, pl.type())) ServerPlayNetworking.send(p, pl);
    }
}
