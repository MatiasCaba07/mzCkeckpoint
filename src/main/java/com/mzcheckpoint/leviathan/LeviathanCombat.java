package com.mzcheckpoint.leviathan;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 4 (SERVER ONLY): phase 1 of the fight, 100% -> 60% health. State machine FLYING -> APPROACH -> TELEGRAPH -> ATTACK -> RECOVERY -> FLYING,
 * plus DAMAGED (a short overlay, never interrupts an attack), TRANSITION (at 60%) and DEFEATED (reserved). One attack at a time; the entity only
 * reads {@link #target}/{@link #speed}/{@link #yawStep}/{@link #accel} to steer (null/-1 = normal patrol). Damage to players is decided here,
 * from the real hit zones (LeviathanPart boxes); one hit per player per attack. Attack data is locked at the end of the telegraph (fair dodge).
 * Stage 5 (original high in the mist + two immortal clones, see LeviathanClones) is driven by the same machine: the original only uses the beam, clones never the beam and never at the same time as another whale. {@link #PHASE_1_END}/{@link #PHASE_2_END} are the connection points. UNVERIFIED APIs (no Minecraft jars here): LightningBolt#setVisualOnly,
 * EntityType#create(Level, EntitySpawnReason), ServerLevel#sendParticles, Entity#hurtMarked, DamageSources#mobAttack/magic, Level#canSeeSky.
 */
public final class LeviathanCombat {
    public enum State { IDLE, FLYING, APPROACH, TELEGRAPH, ATTACK, RECOVERY, DAMAGED, TRANSITION, DEFEATED }
    public enum Attack { CHARGE, BITE, BEAM, FLYBY, LOW }

    /** Stage 5 plugs in here: called once, on the server, when the whale reaches 60% and the transition has finished. */
    public static Consumer<LeviathanEntity> PHASE_1_END = e -> { };
    /** Called once when the original reaches 30% and the transition ends (stage 6 connects here; the clones retire first). */
    public static Consumer<LeviathanEntity> PHASE_2_END = e -> { };
    /** Called once when the wounded whale reaches 20% and the transition ends (the interior starts here: WhaleFinale.beginInside). */
    public static Consumer<LeviathanEntity> PHASE_3_END = e -> { };
    public static final float PHASE_1_FLOOR = 0.60F, PHASE_2_FLOOR = 0.30F, PHASE_3_FLOOR = 0.20F, MAX_HIT_FRACTION = 0.06F;

    private static final int[] APPROACH_DIST = {50, 45, 45, 55, 55}, APPROACH_H = {14, 10, 32, 10, 10}, TELE = {50, 35, 70, 30, 40}, ATK = {100, 75, 1, 110, 140};

    private final LeviathanEntity w;
    private State state = State.FLYING;
    private Attack attack, last, last2;
    private int timer = 120, age, damagedTicks, hurtSoundCd;
    private Vec3 dir = Vec3.ZERO, lock = Vec3.ZERO;
    private final Set<UUID> hit = new HashSet<>();
    private final Set<UUID> barPlayers = new HashSet<>();      // who currently has the custom bar (drawn by client.leviathan.LeviathanBarClient)
    private float lastSent = -1F;

    /** Steering outputs for this tick (read by LeviathanEntity#steer). */
    Vec3 target; double speed = -1, accel = -1, clearance = 8.0; float yawStep = -1, pitchMax = -1, pitchStep = -1;     // clearance = minimum height of the body centre above the ground while an attack steers it

    LeviathanCombat(LeviathanEntity w) { this.w = w; }

    LeviathanEntity whale() { return w; }
    /** A rider boarded: whatever attack was running ends safely; the manoeuvres of LeviathanRide steer the whale. */
    void abortForRide() { if (state != State.FLYING && state != State.TRANSITION) { attack = null; hit.clear(); w.releaseMouth(); state = State.FLYING; age = 0; } timer = Math.max(timer, 60); }

    /** True during a charge/bite strike run: the body skims the ground to really cross the player's height (see LeviathanEntity#steer). */
    boolean ghost() { return state == State.ATTACK && (attack == Attack.CHARGE || attack == Attack.BITE); }
    /** Wounded original (stage 6+): faster, shorter telegraphs, shorter recovery. */
    private boolean aggr() { return !w.isClone() && w.stage() >= 6; }
    private int tele() { int t = TELE[attack.ordinal()]; return aggr() && attack != Attack.BEAM ? (int) (t * 0.7) : t; }

    private double strikeAhead(Vec3 pos, double off) { return (lock.x - dir.x * off - pos.x) * dir.x + (lock.z - dir.z * off - pos.z) * dir.z; }
    /** Strike profile: home on the (shifted) lock point while it is more than 12 blocks ahead, then run on through at the same level. */
    private Vec3 strikeAim(double ahead, double run, double off) {
        double ax = lock.x - dir.x * off, az = lock.z - dir.z * off;
        return ahead > 12 ? new Vec3(ax, lock.y - 0.4, az) : new Vec3(ax + dir.x * run, lock.y - 0.4, az + dir.z * run);
    }

    private boolean orig2() { return !w.isClone() && w.stage() == 5; }

    public State state() { return damagedTicks > 0 && (state == State.FLYING || state == State.RECOVERY) ? State.DAMAGED : state; }
    public boolean untouchable() { return state == State.TRANSITION || state == State.DEFEATED || w.stage() >= 7; }

    void stop(boolean defeated) { hideBar(); if (defeated) state = State.DEFEATED; w.releaseMouth(); }

    // ------------------------------------------------------------------------------------------ events from the entity
    void onHurt(ServerLevel sl, boolean reachedFloor) {
        damagedTicks = 12;
        updateBar(sl, true);                                                  // immediate, so the bar reacts to the hit
        if (hurtSoundCd <= 0) { hurtSoundCd = 25; snd(sl, SoundEvents.ENDER_DRAGON_HURT, 4.0F, 0.6F); }
        if (reachedFloor && !w.isClone() && state != State.TRANSITION) { state = State.TRANSITION; age = 0; attack = null; hit.clear(); }
    }

    // ------------------------------------------------------------------------------------------ tick
    void tick(ServerLevel sl) {
        age++;
        if (damagedTicks > 0) damagedTicks--;
        if (hurtSoundCd > 0) hurtSoundCd--;
        target = null; speed = -1; accel = -1; yawStep = -1; pitchMax = -1; pitchStep = -1; clearance = 8.0;
        if (w.tickCount % 10 == 0 && !w.isClone()) updateBar(sl, false);                      // sends only on change, plus a 3 s heartbeat (covers reconnects/dimension changes)
        if (state == State.DEFEATED) return;
        if (state == State.TRANSITION) { transition(sl); return; }
        if (!w.isClone() && w.stage() < 7 && state != State.TRANSITION) {      // restart/reload exactly at a floor: the transition would never fire (damage is clamped to 0) -> fire it now
            float floor = w.getMaxHealth() * (w.stage() == 4 ? PHASE_1_FLOOR : w.stage() == 5 ? PHASE_2_FLOOR : PHASE_3_FLOOR);
            if (w.getHealth() <= floor + 0.01F && !(w.stage() == 6 && WhaleFinale.holds(w))) { state = State.TRANSITION; age = 0; attack = null; hit.clear(); return; }
        }
        if (WhaleFinale.holds(w)) { LeviathanRide.clearAll(); WhaleFinale.steer(this, sl, w); return; }     // finale steps drive the whale (no attacks, no riders)
        if (w.isClone()) {                                                    // clones: only exist while the original fights; show the original's wounds, never own health
            if (!LeviathanClones.owns(w)) { w.discard(); return; }
            var o = LeviathanClones.original();
            if (o != null && w.tickCount % 20 == 0) w.setHealth(Math.min(w.getMaxHealth(), o.getHealth()));
            if (!LeviathanClones.attacksEnabled()) return;
            if (LeviathanRide.driving(this)) return;                          // a player is on this clone: it performs the unseating manoeuvres
        } else if (w.stage() >= 6) {                                          // stage 6: single whale, more aggressive; riders on the back take over the steering
            LeviathanRide.boss = w;
            if (LeviathanRide.driving(this)) return;
        }
        ServerPlayer p = nearestTarget(sl);
        if (p == null || !p.level().equals(sl)) { if (state != State.FLYING) endAttack(); return; }
        switch (state) {
            case FLYING -> flying(sl, p);
            case APPROACH -> approach(p);
            case TELEGRAPH -> telegraph(sl, p);
            case ATTACK -> attack(sl, p);
            case RECOVERY -> recovery(p);
            default -> { }
        }
    }

    private void go(State s) { state = s; age = 0; }

    private void flying(ServerLevel sl, ServerPlayer p) {
        if (orig2()) {                                                        // original: slow high orbit above the mist, lost from sight
            double a = w.tickCount * 0.006;
            target = p.position().add(Math.cos(a) * 60, 55, Math.sin(a) * 60); speed = LeviathanFlight.CRUISE; yawStep = 1.0F;
        }
        if (orig2() && !LeviathanClones.attacksEnabled()) return;           // stage-5 entrance cinematic still running
        if (--timer > 0) return;
        if (!LeviathanClones.canStart(w)) { timer = 20; return; }              // never two telegraphed/active attacks from different whales at once
        if (!LeviathanArena.exposed(sl, p.blockPosition())) { timer = 40; return; }         // covered player: nothing here could be dodged, wait
        attack = choose(sl, p);
        if (attack == null) { timer = 40; return; }
        double a = w.getRandom().nextDouble() * Math.PI * 2;
        dir = new Vec3(Math.cos(a), 0, Math.sin(a));
        hit.clear();
        go(State.APPROACH);
    }

    private Attack choose(ServerLevel sl, ServerPlayer p) {
        if (orig2()) return Attack.BEAM;
        double dist = Math.hypot(w.getX() - p.getX(), w.getZ() - p.getZ());
        double[] wt = {3, 2, w.isClone() ? 0 : 3, 2, (w.isClone() || w.stage() >= 6) ? 3 : 0};     // LOW = the low pass (grab opportunity B): stage 6 original and the stage-5 clones
        if (w.isClone()) { int ix = LeviathanClones.indexOf(w); if (ix == 0) { wt[0] = 4; wt[1] = 3; wt[3] = 1; } else { wt[0] = 2; wt[1] = 1; wt[3] = 3; } }   // clone A: charges/bites, clone B: passes
        if (dist > 100) { wt[1] *= 0.5; wt[0] *= 1.5; wt[3] *= 1.5; }
        if (p.getY() > w.getY() + 10) wt[2] *= 0.3;
        if (last != null) wt[last.ordinal()] = 0;                             // never the same attack twice in a row
        if (last2 != null) wt[last2.ordinal()] *= 0.4;
        double sum = 0; for (double d : wt) sum += d;
        if (sum <= 0) return null;
        double r = w.getRandom().nextDouble() * sum;
        for (int i = 0; i < wt.length; i++) { r -= wt[i]; if (r <= 0) return Attack.values()[i]; }
        return Attack.CHARGE;
    }

    private void approach(ServerPlayer p) {
        int i = attack.ordinal();
        Vec3 s = p.position().subtract(dir.scale(APPROACH_DIST[i])).add(0, APPROACH_H[i] + (orig2() ? 23 : 0), 0);
        target = s;
        if (w.position().distanceTo(s) < 14.0 || age > 220) go(State.TELEGRAPH);
    }

    private void telegraph(ServerLevel sl, ServerPlayer p) {
        int len = tele();
        if (age < len - 15) {                                                 // the aim is frozen for the last 15 ticks
            lock = p.position();
            Vec3 dd = lock.subtract(w.position()); dd = new Vec3(dd.x, 0, dd.z); if (dd.lengthSqr() > 1.0) dir = dd.normalize();
        }
        if (attack != Attack.BEAM) {                                          // the whale itself is usually inside the mist: warn at the PLAYER's position (lane/ring + sounds from the incoming side)
            boolean late = age > len - 20;
            if (age % (late ? 3 : 6) == 0) { if (attack == Attack.BITE) ring(sl, lock, 6.0, late ? 32 : 16); else lane(sl, lock, dir, 60, 30); }
            if (age == 1) sl.playSound(null, p.getX() - dir.x * 25, p.getY() + 12, p.getZ() - dir.z * 25, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.7F);
            if (age == len - 20) sl.playSound(null, p.getX() - dir.x * 25, p.getY() + 10, p.getZ() - dir.z * 25, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 8.0F, 0.5F);
        }
        switch (attack) {
            case CHARGE -> { target = lock; speed = 0.10; yawStep = 3.0F; pitchMax = 30F; pitchStep = 1.5F; if (age == 1) snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 7.0F, 0.5F); }
            case BITE -> { target = lock; speed = 0.12; yawStep = 3.0F; pitchMax = 30F; pitchStep = 1.5F; if (age == 1) { w.forceMouth(1F); snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.8F); } }
            case FLYBY, LOW -> { target = lock; speed = 0.15; yawStep = 1.5F; if (age == 1) snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.6F); }
            case BEAM -> {
                target = p.position().subtract(dir.scale(45)).add(0, orig2() ? 55 : 32, 0); speed = 0.06; yawStep = 1.5F;
                if (age == 1) snd(sl, SoundEvents.BEACON_ACTIVATE, 8.0F, 0.5F);
                if (age == 1) w.forceMouth(1F);
                if (orig2()) {                                                // clue 4: the clouds around the original flash with energy right before the beam
                    if (age == 1) LeviathanClones.dip();
                    if (age % 5 == 0) { sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY(), w.getZ(), 14, 9, 3, 9, 0.02); sl.sendParticles(ParticleTypes.CLOUD, w.getX(), w.getY() + 2, w.getZ(), 8, 8, 2, 8, 0.01); }
                }
                if (age % (age > len - 25 ? 3 : 6) == 0) ring(sl, lock, 5.0, age > len - 25 ? 32 : 16);   // danger area, denser right before the strike
            }
        }
        if (age >= len) go(State.ATTACK);
    }

    private void attack(ServerLevel sl, ServerPlayer p) {
        Vec3 pos = w.position();
        if (age == 1) {
            Vec3 d = lock.subtract(pos); dir = new Vec3(d.x, 0, d.z); dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : dir.normalize();
            if (attack != Attack.BEAM) snd(sl, SoundEvents.ENDER_DRAGON_FLAP, 8.0F, 0.5F);
        }
        switch (attack) {
            case CHARGE -> {
                double ahead = strikeAhead(pos, 0);
                target = strikeAim(ahead, 90, 0); speed = aggr() ? 1.3 : 1.0; accel = 0.05; yawStep = 1.2F; clearance = 0.6; pitchMax = 35F; pitchStep = 2.0F;
                // ROOT-CAUSE FIX (measured, tools CombatDyn): the old aim point was lock+dir*90 at feet y+3: the glide slope to a point 130 blocks away is ~5 deg, so the whale crossed the player ~11 blocks too high
                // (and the pitch limit was 18 deg). Now it homes on the player's own position (feet just under the player's feet: the belly skims the ground), then runs on through.
                if ((age & 1) == 0) damagePlayers(sl, false, 14.0F, 1.6);
                if ((age & 3) == 0) LeviathanRide.offer(sl, w);                   // stage 6, opportunity A: the charge passes at body height
                if (age >= ATK[0] || ahead < -45) go(State.RECOVERY);
            }
            case BITE -> {
                double ahead = strikeAhead(pos, 18);                          // the HEAD (slices 11..28 ahead of the entity position) must arrive over the player: aim the entity 18 behind him
                target = strikeAim(ahead, 30, 18); speed = aggr() ? 1.1 : 0.9; accel = 0.05; yawStep = 1.2F; clearance = 0.6; pitchMax = 35F; pitchStep = 2.0F;   // old: speed 0.6 over 45 ticks = 27 blocks for a 45-block run-in: it never arrived
                if (age > 55) w.forceMouth(0F);
                if ((age & 1) == 0 && age > 8 && age < 65) damagePlayers(sl, true, 18.0F, 1.0);   // head/jaw zones only
                if (age >= ATK[1] || ahead < -25) go(State.RECOVERY);
            }
            case FLYBY -> {
                target = new Vec3(lock.x + dir.x * 90, lock.y + 9, lock.z + dir.z * 90); speed = 0.8; accel = 0.03; yawStep = 0.5F;
                if (age % 4 == 0) {
                    for (ServerPlayer q : sl.players()) {
                        double h = Math.hypot(q.getX() - w.getX(), q.getZ() - w.getZ());
                        if (!LeviathanRide.isRiding(q.getUUID()) && h < 26 && w.getY() - q.getY() < 30 && w.getY() > q.getY() - 2) {
                            sl.sendParticles(ParticleTypes.CLOUD, q.getX(), q.getY() + 1, q.getZ(), 6, 3, 1, 3, 0.15);   // wind / mist pushed by the pass
                            if (hit.add(q.getUUID()) && !q.isCreative() && !q.isSpectator()) {
                                q.hurtServer(sl, sl.damageSources().mobAttack(w), 6.0F);
                                Vec3 push = q.position().subtract(pos); push = new Vec3(push.x, 0, push.z); push = push.lengthSqr() < 1.0E-4 ? dir : push.normalize();
                                q.setDeltaMovement(q.getDeltaMovement().add(push.x * 1.2, 0.5, push.z * 1.2)); q.hurtMarked = true;
                            }
                        }
                    }
                }
                if (age >= ATK[3] || pos.distanceTo(target) < 10) go(State.RECOVERY);
            }
            case LOW -> {                                                 // slow descending pass at body height above the player: the back is within reach
                target = new Vec3(lock.x + dir.x * 100, lock.y + 2, lock.z + dir.z * 100); speed = 0.45; accel = 0.02; yawStep = 0.4F; clearance = 3.5;
                if ((age & 3) == 0) LeviathanRide.offer(sl, w);
                if (age >= ATK[4] || pos.distanceTo(target) < 10) go(State.RECOVERY);
            }
            case BEAM -> { strike(sl); go(State.RECOVERY); }
        }
    }

    private void recovery(ServerPlayer p) {
        w.releaseMouth();
        Vec3 f = new Vec3(dir.x, 0, dir.z);
        target = w.position().add(f.scale(60)).add(0, Math.max(0, p.getY() + 22 - w.getY()), 0); speed = LeviathanFlight.CRUISE; accel = 0.01;   // counter-attack window: it climbs away slowly
        if (age >= (attack == Attack.BEAM ? 90 : aggr() ? 45 : 70)) endAttack();
    }

    private void endAttack() {
        last2 = last; last = attack; attack = null; hit.clear(); w.releaseMouth();
        timer = orig2() ? 200 + w.getRandom().nextInt(120) : (!w.isClone() && w.stage() >= 6) ? 60 + w.getRandom().nextInt(50) : w.isClone() ? 90 + w.getRandom().nextInt(70) : 70 + w.getRandom().nextInt(60);
        go(State.FLYING);
    }

    // ------------------------------------------------------------------------------------------ beam
    private void strike(ServerLevel sl) {
        double gy = LeviathanArena.groundY(sl, lock.x, lock.z);
        LightningBolt lb = EntityType.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
        if (lb != null) { lb.setPos(lock.x, gy, lock.z); lb.setVisualOnly(true); sl.addFreshEntity(lb); }   // visual only: no fire, no vanilla damage
        sl.sendParticles(ParticleTypes.END_ROD, lock.x, gy + 1, lock.z, 40, 2.5, 3.0, 2.5, 0.2);
        for (ServerPlayer q : sl.players()) {
            if (q.isCreative() || q.isSpectator() || !q.isAlive() || LeviathanRide.isRiding(q.getUUID())) continue;
            if (Math.hypot(q.getX() - lock.x, q.getZ() - lock.z) <= 5.0 && Math.abs(q.getY() - gy) < 12) q.hurtServer(sl, sl.damageSources().magic(), 18.0F);
        }
        w.forceMouth(0F);
    }

    /** Danger lane on the ground (two rows of particles, 18 blocks apart: the fins reach +-8.6) along the charge/pass direction through the locked aim point. */
    private void lane(ServerLevel sl, Vec3 c, Vec3 d, int ahead, int behind) {
        Vec3 rt = new Vec3(-d.z, 0, d.x);
        for (int s = -behind; s <= ahead; s += 6)
            for (int side = -1; side <= 1; side += 2) {
                double x = c.x + d.x * s + rt.x * 9 * side, z = c.z + d.z * s + rt.z * 9 * side;
                double gy = LeviathanArena.groundY(sl, x, z) + 0.3;
                sl.sendParticles(ParticleTypes.END_ROD, x, gy, z, 1, 0, 0.1, 0, 0.0);
            }
    }

    private void ring(ServerLevel sl, Vec3 c, double r, int n) {
        double gy = LeviathanArena.groundY(sl, c.x, c.z) + 0.3;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            sl.sendParticles(ParticleTypes.END_ROD, c.x + Math.cos(a) * r, gy, c.z + Math.sin(a) * r, 1, 0, 0.1, 0, 0.0);
        }
    }

    // ------------------------------------------------------------------------------------------ damage to players (from the real zones)
    private void damagePlayers(ServerLevel sl, boolean headOnly, float dmg, double kb) {
        for (ServerPlayer q : sl.players()) {
            if (!q.isAlive() || q.isSpectator() || q.isCreative() || hit.contains(q.getUUID()) || LeviathanRide.isRiding(q.getUUID())) continue;     // riders are on the whale itself
            if (q.distanceToSqr(w) > 90.0 * 90.0) continue;
            if (!w.sweptHit(q.getBoundingBox().inflate(0.6, 0.4, 0.6), headOnly)) continue;          // the real body along the last tick's path (same maths as renderer and zones)
            hit.add(q.getUUID());
            q.hurtServer(sl, sl.damageSources().mobAttack(w), dmg);
            Vec3 push = q.position().subtract(w.position()); push = new Vec3(push.x, 0, push.z); push = push.lengthSqr() < 1.0E-4 ? dir : push.normalize();
            q.setDeltaMovement(q.getDeltaMovement().add(push.x * kb, 0.45, push.z * kb)); q.hurtMarked = true;
            sl.sendParticles(ParticleTypes.EXPLOSION, q.getX(), q.getY() + 1, q.getZ(), 1, 0, 0, 0, 0);
            sl.playSound(null, q.getX(), q.getY(), q.getZ(), SoundEvents.ENDER_DRAGON_HURT, SoundSource.HOSTILE, 2.0F, 0.7F);
        }
    }

    // ------------------------------------------------------------------------------------------ transition at 60%
    private void transition(ServerLevel sl) {
        Vec3 f = new Vec3(LeviathanFlight.direction(w.getYRot(), 0F)[0], 0, LeviathanFlight.direction(w.getYRot(), 0F)[2]);
        target = w.position().add(f.scale(60)).add(0, 25, 0); speed = 0.2; yawStep = 0.6F;
        if (age == 1) { w.forceMouth(1F); snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 10.0F, 0.4F); }
        if (age == 60) w.forceMouth(0F);
        if (age >= 100) {                                                     // consistent end state: flying, then the next phase takes over
            w.releaseMouth(); state = State.FLYING; timer = 150; attack = null;
            if (w.stage() == 4) { w.setStage(5); PHASE_1_END.accept(w); }                // 60%: stage 5 (LeviathanClones.begin)
            else if (w.stage() == 5) { w.setStage(6); LeviathanClones.retire(); PHASE_2_END.accept(w); }    // 30%: eye-strike cinematic (WhaleFinale.beginEye), then the wounded whale
            else if (w.stage() == 6) { w.setStage(7); PHASE_3_END.accept(w); }                              // 20%: swallowed, interior (WhaleFinale.beginInside)
        }
    }

    // ------------------------------------------------------------------------------------------ helpers
    private ServerPlayer nearestTarget(ServerLevel sl) {
        ServerPlayer best = null; double bd = 96.0 * 96.0;
        for (ServerPlayer p : sl.players()) { if (!p.isAlive() || p.isSpectator()) continue; double d = p.distanceToSqr(w); if (d < bd) { bd = d; best = p; } }
        return best;
    }

    /** Sends the real health (0..1) to the participants (or anybody within 96 blocks of the fight). Not every tick: on change, on force, and every 60 ticks. */
    private void updateBar(ServerLevel sl, boolean force) {
        float prog = Math.max(0F, Math.min(1F, w.getHealth() / w.getMaxHealth()));
        boolean changed = force || Math.abs(prog - lastSent) > 0.0005F, beat = w.tickCount % 60 == 0;
        if (!changed && !beat) return;
        lastSent = prog;
        for (ServerPlayer p : sl.players()) {
            boolean eligible = p.isAlive() && (LifausService_isParticipant(p) || p.distanceToSqr(w) < 96.0 * 96.0);
            if (eligible) { barPlayers.add(p.getUUID()); send(p, new LeviathanBarPayload(prog, true)); }
            else if (barPlayers.remove(p.getUUID())) send(p, new LeviathanBarPayload(prog, false));
        }
    }

    private static boolean LifausService_isParticipant(ServerPlayer p) { return com.mzcheckpoint.lifaus.LifausService.isParticipant(p.getUUID()); }

    private void hideBar() {
        if (w.level() instanceof ServerLevel sl0)
            for (UUID id : barPlayers) { ServerPlayer p = sl0.getServer().getPlayerList().getPlayer(id); if (p != null) send(p, new LeviathanBarPayload(0F, false)); }
        barPlayers.clear(); lastSent = -1F;
    }

    private static void send(ServerPlayer p, LeviathanBarPayload pl) {
        if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, LeviathanBarPayload.TYPE)) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, pl);
    }

    private void snd(ServerLevel sl, SoundEvent s, float vol, float pitch) { sl.playSound(null, w.getX(), w.getY(), w.getZ(), s, SoundSource.HOSTILE, vol, pitch); }
}
