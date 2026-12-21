package com.mzcheckpoint.leviathan;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.mzcheckpoint.lifaus.LifausFog;
import com.mzcheckpoint.lifaus.LifausService;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 5 (SERVER): the original whale vanishes into the mist and flies high; two immortal clones arrive one after the other and fight.
 * Entrance (no visible spawn): each clone first exists as a temporary CINEMATIC STAND-IN (same entity/model, scripted straight flight, no AI/zones/damage,
 * see LeviathanEntity#startCine) that starts 90 blocks away inside the mist, flies in while the sky opens (fog dip) and a big shadow crosses the ground,
 * and is swapped for the real clone (same pose and speed, so no visible cut) ~32 blocks from the player. Timeline (ticks after the 60% transition):
 * 10-150 roars from different directions, 80 clone 1 starts, 200 clone 2 starts, 210 camera shows the whales in turn (110 ticks, movement frozen),
 * 340 attacks are enabled. Single source of truth: the original's health (clones only mirror it for looks; they never take real damage).
 * Cleanup: {@link #clear()} (fight over) and {@link #retire()} (30% reached) discard clones, stand-ins and unfreeze players.
 * UNVERIFIED APIs: ServerLevel#sendParticles, Level#hasChunkAt, Entity#discard.
 */
public final class LeviathanClones {
    private LeviathanClones() {}

    public static final double STAGE5_FOG = LifausFog.ENCOUNTER_DENSITY;      // fog is ALWAYS the encounter level (70%): no increase, no thinning
    private static final int RETIRE_LEN = 40, HOLO_STEP = 50, HOLO_LEN = 45, READY_T = 340, CAM_T = 210, CAM_LEN = 110;
    private static LeviathanEntity original;
    private static final List<LeviathanEntity> clones = new ArrayList<>();
    private static final List<Cine> cines = new ArrayList<>();
    private static final Set<UUID> frozen = new HashSet<>();
    private static MinecraftServer srv;
    private static boolean active, retire;
    private static java.util.UUID begunFor;      // the original this entrance already ran for: a cleared encounter is never replayed by register()
    private static int retireT, nextClue;
    private static int t, started, dipLeft, nextDip, nextFlapO, nextGrowl, nextFlapC;
    private static double fogNow;

    private static final class Cine { LeviathanEntity e; int age; }

    public static void begin(LeviathanEntity orig) { begin(orig, true); }

    private static void begin(LeviathanEntity orig, boolean scene) {
        clear();
        if (scene) withdrawScene(orig);
        original = orig; begunFor = orig.getUUID(); active = true; retire = false; retireT = 0; nextClue = 600; t = 0; started = 0; dipLeft = 0; nextDip = 520; nextFlapO = 40; nextGrowl = 200; nextFlapC = 160; fogNow = LifausFog.ENCOUNTER_DENSITY;
    }

    /** Scene 2a: the original stops attacking, the camera watches it withdraw into the mist, then the silence (the next sounds only start at t=80). */
    private static void withdrawScene(LeviathanEntity o) {
        try {
            if (!(o.level() instanceof ServerLevel sl)) return;
            java.util.List<ServerPlayer> ps = new ArrayList<>();
            for (ServerPlayer p : sl.players()) if (p.isAlive() && (LifausService.isParticipant(p.getUUID()) || p.distanceToSqr(o) < 120.0 * 120.0)) ps.add(p);
            final double wx = o.getX(), wy = o.getY(), wz = o.getZ();
            WhaleScenes.play(ps, p -> { var e = p.getEyePosition(); return SceneBuilder.withdraw(wx, wy, wz, e.x, e.y, e.z); }, true);
            for (ServerPlayer p : ps) WhaleScenes.farSound(p, WhaleSounds.ROAR_FAR, p.getRandom().nextDouble() * Math.PI * 2, 90, 40, 4.0F, 0.9F);
        } catch (Throwable e) { System.out.println("[mzcheckpoint] clones: escena de retirada: " + e); }
    }

    /** After a reload the original resumes stage 5 (saved clones are orphans and remove themselves; the entrance plays again, shorter). */
    static void register(LeviathanEntity orig) { if (!active && !orig.isClone() && !orig.isCine() && orig.stage() == 5 && !orig.getUUID().equals(begunFor)) { begin(orig, false); t = 60; } }

    public static LeviathanEntity original() { return active && original != null && !original.isRemoved() ? original : null; }
    static int indexOf(LeviathanEntity e) { return clones.indexOf(e); }
    /** The original left the world (unload / death): a later reload may start stage 5 again. */
    static void forget() { begunFor = null; }
    public static boolean owns(LeviathanEntity e) { return active && clones.contains(e); }
    public static boolean attacksEnabled() { var o = original(); return o != null && !retire && o.stage() == 5 && o.combatState() != EncounterDirector.State.TRANSITION && t >= READY_T; }
    public static void dip() { }   // fog is constant (70%): kept so callers need no change
    static int holoStep = 50;
    static void retire() { retire = true; retireT = 0; holoStep = Math.max(30, 120 / Math.max(1, positions().size())); }
    /** World positions of every clone / stand-in (for the hologram scene). */
    static List<Vec3> positions() { List<Vec3> r = new ArrayList<>(); for (LeviathanEntity c : clones) if (!c.isRemoved()) r.add(c.position()); for (Cine c : cines) if (!c.e.isRemoved()) r.add(c.e.position()); return r; }
    static boolean retiring() { return active && retire; }
    /** Position / yaw of the first clone (for the 30% scene), null when there is none. */
    static Vec3 firstClonePos() { for (LeviathanEntity c : clones) if (!c.isRemoved()) return c.position(); return null; }
    static double firstCloneYaw(double dflt) { for (LeviathanEntity c : clones) if (!c.isRemoved()) return c.getYRot(); return dflt; }

    static boolean canStart(LeviathanEntity e) {
        if (!active) return true;
        if (original != null && original != e && busy(original)) return false;
        for (LeviathanEntity c : clones) if (c != e && busy(c)) return false;
        return true;
    }
    private static boolean busy(LeviathanEntity x) { var s = x.combatState(); return s == EncounterDirector.State.TELEGRAPH || s == EncounterDirector.State.ATTACK || s == EncounterDirector.State.CONSEQUENCE; }

    /** Fight over / interrupted: clones and stand-ins removed, players unfrozen, nothing keeps running. */
    public static void clear() {
        for (LeviathanEntity c : new ArrayList<>(clones)) if (!c.isRemoved()) { LeviathanRide.releaseFrom(c); c.discard(); }
        for (Cine c : new ArrayList<>(cines)) if (!c.e.isRemoved()) c.e.discard();
        clones.clear(); cines.clear(); unfreeze(); original = null; active = false; retire = false;
    }

    public static void tick(MinecraftServer server) {
        srv = server;
        if (!active) return;
        LeviathanEntity o = original;
        if (o == null || o.isRemoved() || !o.isAlive()) { clear(); return; }
        if (!(o.level() instanceof ServerLevel sl)) return;
        clones.removeIf(LeviathanEntity::isRemoved);
        if (retire) {                                           // clones retire into the mist: they disassemble (reveal 1 -> 0, no pop) over RETIRE_LEN ticks, then are removed
            retireT++;
            // hologram: each whale flickers and dissolves in turn (HOLO_STEP ticks apart), with scan sparks, instead of all fading together
            java.util.List<LeviathanEntity> all = new ArrayList<>(clones); for (Cine c : cines) all.add(c.e);
            for (int i = 0; i < all.size(); i++) {
                LeviathanEntity c = all.get(i); int lt = retireT - i * holoStep;
                if (lt < 0) continue;
                float base = Math.max(0F, 1F - lt / (float) HOLO_LEN);
                boolean glitch = lt < HOLO_LEN && (lt / 3) % 2 == 0;
                c.setReveal(glitch ? base * 0.55F : base);
                if (lt < HOLO_LEN && lt % 3 == 0) {
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, c.getX(), c.getY(), c.getZ(), 14, 9, 3, 9, 0.02);
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, c.getX(), c.getY() + 1, c.getZ(), 10, 8, 3, 8, 0.1);
                }
                if (lt == 0) sl.playSound(null, c.getX(), c.getY(), c.getZ(), WhaleSounds.WING, net.minecraft.sounds.SoundSource.HOSTILE, 10.0F, 1.8F);
            }
            if (retireT == 1) for (ServerPlayer p : sl.players()) if (LifausService.isParticipant(p.getUUID())) WhaleScenes.farSound(p, WhaleSounds.MIST_MOVE, p.getRandom().nextDouble() * Math.PI * 2, 60, 30, 4.0F, 1.0F);
            if (retireT < Math.max(1, all.size()) * holoStep + HOLO_LEN) return;
            for (LeviathanEntity c : new ArrayList<>(clones)) { LeviathanRide.releaseFrom(c); c.discard(); }
            for (Cine c : new ArrayList<>(cines)) c.e.discard();
            clones.clear(); cines.clear(); unfreeze(); active = false; retire = false; LifausService.setEventFog(EncounterDirector.FOG_ENABLED ? LifausFog.ENCOUNTER_DENSITY : 0.0); return;
        }
        t++;
        if (t % 4 == 0) fog();
        if (t == 20) farSound(sl, WhaleSounds.MIST_MOVE, 6.0F);                                          // displacement in the mist, then SILENCE until 80
        if (t == 85 || t == 130 || t == 170) farSound(sl, WhaleSounds.ROAR_FAR, 5.0F);                  // silhouettes arrive from different directions
        if (t == 80 || t == 200) startCine(sl);
        // (the separate 'every whale in turn' camera was folded into SceneBuilder.withdraw: one continuous scene)
        if (t == CAM_T + CAM_LEN) unfreeze();
        for (Cine c : new ArrayList<>(cines)) stepCine(sl, c);
        if (t % 8 == 0) { shadow(sl, o, true); for (LeviathanEntity c : clones) shadow(sl, c, false); for (Cine c : cines) shadow(sl, c.e, true); }
        if (t >= nextFlapO) { nextFlapO = t + 60 + o.getRandom().nextInt(50); snd(sl, o, 7.0F, 0.45F); }
        if (t >= nextGrowl) { nextGrowl = t + 300 + o.getRandom().nextInt(200); sl.playSound(null, o.getX(), o.getY(), o.getZ(), WhaleSounds.ROAR_FAR, SoundSource.HOSTILE, 5.0F, 1.0F); }
        if (t >= READY_T && t >= nextClue) { nextClue = t + 260 + o.getRandom().nextInt(260); clue(sl, o); }
        if (t >= nextFlapC) { nextFlapC = t + 70 + o.getRandom().nextInt(60); for (LeviathanEntity c : clones) snd(sl, c, 3.0F, 0.8F); }
    }

    private static void fog() { LifausService.setEventFog(EncounterDirector.fogNow()); }       // the original's director runs the cycle (clear / rolling / dense / break)

    private static ServerPlayer nearest(ServerLevel sl) {
        ServerPlayer p = null; double bd = 160.0 * 160.0;
        for (ServerPlayer q : sl.players()) { if (!q.isAlive() || q.isSpectator()) continue; double d = q.distanceToSqr(original); if (d < bd) { bd = d; p = q; } }
        return p;
    }

    private static void farSound(ServerLevel sl, net.minecraft.sounds.SoundEvent e, float vol) {
        for (ServerPlayer p : sl.players()) {
            if (!(LifausService.isParticipant(p.getUUID()) || p.distanceToSqr(original) < 120.0 * 120.0)) continue;
            WhaleScenes.farSound(p, e, original.getRandom().nextDouble() * Math.PI * 2, 70, 40, vol, 1.0F);
        }
    }

    /** Combat clues (no life bars, nothing to hit): the original's silhouette flashes above the mist with a sky rumble, or a spatial roar / mist movement from a random side. */
    private static void clue(ServerLevel sl, LeviathanEntity o) {
        int k = o.getRandom().nextInt(3);
        if (k == 0) {
            sl.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), o.getX(), o.getY() + 4, o.getZ(), 3, 14, 3, 14, 0.0);
            sl.playSound(null, o.getX(), o.getY(), o.getZ(), WhaleSounds.SKY_RUMBLE, SoundSource.HOSTILE, 9.0F, 1.0F);
        } else farSound(sl, k == 1 ? WhaleSounds.MIST_MOVE : WhaleSounds.ROAR_FAR, 4.0F);
    }

    /** A stand-in starts 90 blocks out and flies past the player (lateral offset 26), 22 blocks up; the sky opens while it comes. */
    private static void startCine(ServerLevel sl) {
        ServerPlayer p = nearest(sl);
        if (p == null || started >= 2) return;
        double a = original.getRandom().nextDouble() * Math.PI * 2 + started * Math.PI;
        Vec3 s = new Vec3(p.getX() + Math.cos(a) * 90, p.getY() + 16, p.getZ() + Math.sin(a) * 90);
        if (!sl.hasChunkAt(BlockPos.containing(s.x, s.y, s.z))) { t--; return; }
        Vec3 q = new Vec3(p.getX() + Math.cos(a + Math.PI / 2) * 14, p.getY() + 12, p.getZ() + Math.sin(a + Math.PI / 2) * 14);
        LeviathanEntity e = new LeviathanEntity(LeviathanEntities.LEVIATHAN, sl);
        e.setPos(s.x, s.y, s.z);
        e.setHealth(Math.min(e.getMaxHealth(), original.getHealth()));
        e.startCine(q.subtract(s), 0.8);
        if (!sl.addFreshEntity(e)) { t--; return; }
        Cine c = new Cine(); c.e = e; cines.add(c); started++;
        sl.playSound(null, s.x, s.y, s.z, WhaleSounds.ROAR, SoundSource.HOSTILE, 6.0F, 1.0F);
    }

    private static void stepCine(ServerLevel sl, Cine c) {
        if (c.e.isRemoved()) { cines.remove(c); return; }
        c.age++;
        ServerPlayer p = nearest(sl);
        double d = p == null ? 0 : Math.hypot(c.e.getX() - p.getX(), c.e.getZ() - p.getZ());
        if (c.age < 140 && d >= 22) return;
        LeviathanEntity r = new LeviathanEntity(LeviathanEntities.LEVIATHAN, sl);          // swap: same pose and speed, so the player sees no cut
        r.setClone(true);
        r.setPos(c.e.getX(), c.e.getY(), c.e.getZ());
        r.setYRot(c.e.getYRot()); r.setXRot(c.e.getXRot()); r.yBodyRot = r.getYRot(); r.yHeadRot = r.getYRot();
        r.setFlightSpeed(0.8);
        r.setHealth(Math.min(r.getMaxHealth(), original.getHealth()));
        r.startCombat();
        clones.add(r);
        if (!sl.addFreshEntity(r)) { clones.remove(r); return; }
        c.e.discard(); cines.remove(c);
    }

    /** Brief shot of the whales in turn (client mode 1); movement is frozen for its length and restored by {@link #unfreeze()}. */
    private static void camera(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            if (!p.isAlive() || !(LifausService.isParticipant(p.getUUID()) || p.distanceToSqr(original) < 120.0 * 120.0)) continue;
            if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, IntroCamPayload.TYPE)) {
                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new IntroCamPayload(CAM_LEN, p.getX(), p.getY() + 40, p.getZ(), 1));
                LeviathanIntro.lock(p, true); frozen.add(p.getUUID());
            }
        }
    }

    private static void unfreeze() {
        if (srv != null) for (UUID id : frozen) { ServerPlayer p = srv.getPlayerList().getPlayer(id); if (p != null) LeviathanIntro.lock(p, false); }
        frozen.clear();
    }

    static void shadow(ServerLevel sl, LeviathanEntity e, boolean big) {
        double gy = LeviathanArena.groundY(sl, e.getX(), e.getZ());
        double up = e.getY() - gy;
        if (up < 8 || up > 150) return;
        double[] f = LeviathanFlight.direction(e.getYRot(), 0F);
        Vec3 fw = new Vec3(f[0], 0, f[2]), rt = new Vec3(-f[2], 0, f[0]);
        int ln = big ? 14 : 5, wd = big ? 5 : 0, step = big ? 7 : 5;
        for (int l = -ln; l <= ln; l += step)
            for (int w = -wd; w <= wd; w += 5)
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX() + fw.x * l + rt.x * w, gy + 0.3, e.getZ() + fw.z * l + rt.z * w, 1, 0.3, 0.0, 0.3, 0.0);
    }

    private static void snd(ServerLevel sl, LeviathanEntity e, float vol, float pitch) { sl.playSound(null, e.getX(), e.getY(), e.getZ(), WhaleSounds.WING, SoundSource.HOSTILE, vol, pitch); }
}
