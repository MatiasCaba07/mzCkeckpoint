package com.mzcheckpoint.leviathan;

import java.util.List;
import java.util.Map;

import com.mzcheckpoint.leviathan.fight.AttackDef;
import com.mzcheckpoint.leviathan.fight.Role;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Registry of the attacks (definition + logic). Stage 1 of the rework: the five attacks of the old machine, ported 1:1 onto the modular framework so the game keeps
 * working while the new repertoire (stage 2: new attacks incl. the Horn Beam) replaces them. Numbers are the old measured ones (see the root-cause notes kept in each attack).
 */
final class Attacks {
    private Attacks() {}

    record Entry(AttackDef def, AttackLogic logic) {}

    static final String CHARGE = "charge", BITE = "bite", SKY_BEAM = "sky_beam", FLYBY = "flyby", LOW = "low";

    // timing + odds (weights: phase 1 = 100-60%, 2 = clones, 3 = wounded). Window = counter-attack opening inside the recovery (x1.25 damage).
    static final AttackDef D_CHARGE = AttackDef.of(CHARGE).telegraph(50, 0.7).execute(100).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 3).weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 4).weight(Role.CLONE_B, 2, 2, 2).far(1.5).build();
    static final AttackDef D_BITE = AttackDef.of(BITE).telegraph(35, 0.7).execute(75).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 1).far(0.5).build();
    static final AttackDef D_SKY_BEAM = AttackDef.of(SKY_BEAM).telegraph(70, 1.0).execute(1).recovery(90, 90)
        .weight(Role.ORIGINAL, 1, 3, 3).above(0.3).build();
    static final AttackDef D_FLYBY = AttackDef.of(FLYBY).telegraph(30, 0.7).execute(110).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 1).weight(Role.CLONE_B, 2, 2, 3).far(1.5).build();
    static final AttackDef D_LOW = AttackDef.of(LOW).telegraph(40, 0.7).execute(140).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 3).build();

    static final List<AttackDef> DEFS = List.of(D_CHARGE, D_BITE, D_SKY_BEAM, D_FLYBY, D_LOW);
    static final Map<String, Entry> ENTRIES = Map.of(
        CHARGE, new Entry(D_CHARGE, new Charge()), BITE, new Entry(D_BITE, new Bite()), SKY_BEAM, new Entry(D_SKY_BEAM, new SkyBeam()),
        FLYBY, new Entry(D_FLYBY, new Flyby()), LOW, new Entry(D_LOW, new Low()));

    /** Ground warning shared by the strike attacks: lane (or ring for the bite) at the locked aim, plus sounds from the incoming side. The whale itself is usually inside the mist. */
    private static void warn(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len, boolean ring) {
        boolean late = age > len - 20;
        if (age % (late ? 3 : 6) == 0) { if (ring) d.ring(sl, d.lock, 6.0, late ? 32 : 16); else d.lane(sl, d.lock, d.dir, 60, 30); }
        if (age == 1) sl.playSound(null, p.getX() - d.dir.x * 25, p.getY() + 12, p.getZ() - d.dir.z * 25, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.7F);
        if (age == len - 20) sl.playSound(null, p.getX() - d.dir.x * 25, p.getY() + 10, p.getZ() - d.dir.z * 25, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 8.0F, 0.5F);
    }

    static final class Charge implements AttackLogic {
        public double approachDist() { return 50; }
        public double approachHeight() { return 14; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, false);
            Steer s = d.s; s.target = d.lock; s.speed = 0.10; s.yawStep = 3.0F; s.pitchMax = 30F; s.pitchStep = 1.5F;
            if (age == 1) d.snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 7.0F, 0.5F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, SoundEvents.ENDER_DRAGON_FLAP, 8.0F, 0.5F); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 pos = d.w.position();
            double ahead = d.strikeAhead(pos, 0);
            // ROOT-CAUSE FIX (measured, tools CombatDyn): aiming at lock+dir*90 made the whale cross the player ~11 blocks too high; it now homes on the player's own position (the belly skims the ground), then runs on through.
            Steer s = d.s; s.target = d.strikeAim(ahead, 90, 0); s.speed = d.aggr() ? 1.3 : 1.0; s.accel = 0.05; s.yawStep = 1.2F; s.clearance = 0.6; s.pitchMax = 35F; s.pitchStep = 2.0F;
            if ((age & 1) == 0) d.damagePlayers(sl, false, 14.0F, 1.6);
            if ((age & 3) == 0) LeviathanRide.offer(sl, d.w);                   // stage 6, opportunity A: the charge passes at body height
            return age >= D_CHARGE.execute || ahead < -45;
        }
        public boolean ghost() { return true; }
    }

    static final class Bite implements AttackLogic {
        public double approachDist() { return 45; }
        public double approachHeight() { return 10; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, true);
            Steer s = d.s; s.target = d.lock; s.speed = 0.12; s.yawStep = 3.0F; s.pitchMax = 30F; s.pitchStep = 1.5F;
            if (age == 1) { d.w.forceMouth(1F); d.snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.8F); }
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, SoundEvents.ENDER_DRAGON_FLAP, 8.0F, 0.5F); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 pos = d.w.position();
            double ahead = d.strikeAhead(pos, 18);                          // the HEAD (slices 11..28 ahead of the entity position) must arrive over the player: aim the entity 18 behind him
            Steer s = d.s; s.target = d.strikeAim(ahead, 30, 18); s.speed = d.aggr() ? 1.1 : 0.9; s.accel = 0.05; s.yawStep = 1.2F; s.clearance = 0.6; s.pitchMax = 35F; s.pitchStep = 2.0F;
            if (age > 55) d.w.forceMouth(0F);
            if ((age & 1) == 0 && age > 8 && age < 65) d.damagePlayers(sl, true, 18.0F, 1.0);   // head/jaw zones only
            return age >= D_BITE.execute || ahead < -25;
        }
        public boolean ghost() { return true; }
    }

    static final class Flyby implements AttackLogic {
        public double approachDist() { return 55; }
        public double approachHeight() { return 10; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, false);
            Steer s = d.s; s.target = d.lock; s.speed = 0.15; s.yawStep = 1.5F;
            if (age == 1) d.snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.6F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, SoundEvents.ENDER_DRAGON_FLAP, 8.0F, 0.5F); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 pos = d.w.position(), lock = d.lock, dir = d.dir;
            Steer s = d.s; s.target = new Vec3(lock.x + dir.x * 90, lock.y + 9, lock.z + dir.z * 90); s.speed = 0.8; s.accel = 0.03; s.yawStep = 0.5F;
            if (age % 4 == 0) {
                for (ServerPlayer q : sl.players()) {
                    double h = Math.hypot(q.getX() - d.w.getX(), q.getZ() - d.w.getZ());
                    if (!LeviathanRide.isRiding(q.getUUID()) && h < 26 && d.w.getY() - q.getY() < 30 && d.w.getY() > q.getY() - 2) {
                        sl.sendParticles(ParticleTypes.CLOUD, q.getX(), q.getY() + 1, q.getZ(), 6, 3, 1, 3, 0.15);   // wind / mist pushed by the pass
                        if (d.hit.add(q.getUUID()) && !q.isCreative() && !q.isSpectator()) {
                            q.hurtServer(sl, sl.damageSources().mobAttack(d.w), 6.0F);
                            Vec3 push = q.position().subtract(pos); push = new Vec3(push.x, 0, push.z); push = push.lengthSqr() < 1.0E-4 ? dir : push.normalize();
                            q.setDeltaMovement(q.getDeltaMovement().add(push.x * 1.2, 0.5, push.z * 1.2)); q.hurtMarked = true;
                        }
                    }
                }
            }
            return age >= D_FLYBY.execute || pos.distanceTo(s.target) < 10;
        }
    }

    /** The slow descending pass at body height above the player: the back is within reach (grab opportunity B). */
    static final class Low implements AttackLogic {
        public double approachDist() { return 55; }
        public double approachHeight() { return 10; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, false);
            Steer s = d.s; s.target = d.lock; s.speed = 0.15; s.yawStep = 1.5F;
            if (age == 1) d.snd(sl, SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.6F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, SoundEvents.ENDER_DRAGON_FLAP, 8.0F, 0.5F); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 lock = d.lock, dir = d.dir;
            Steer s = d.s; s.target = new Vec3(lock.x + dir.x * 100, lock.y + 2, lock.z + dir.z * 100); s.speed = 0.45; s.accel = 0.02; s.yawStep = 0.4F; s.clearance = 3.5;
            if ((age & 3) == 0) LeviathanRide.offer(sl, d.w);
            return age >= D_LOW.execute || d.w.position().distanceTo(s.target) < 10;
        }
    }

    /** The sky strike (provisional: replaced in stage 2 by the Horn Beam): the danger ring is shown on the player's ground, the bolt falls on the locked point. */
    static final class SkyBeam implements AttackLogic {
        public double approachDist() { return 45; }
        public double approachHeight() { return 32; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            Steer s = d.s; s.target = p.position().subtract(d.dir.scale(45)).add(0, d.orig2() ? 55 : 32, 0); s.speed = 0.06; s.yawStep = 1.5F;
            if (age == 1) { d.snd(sl, SoundEvents.BEACON_ACTIVATE, 8.0F, 0.5F); d.w.forceMouth(1F); }
            if (d.orig2()) {                                                // clue 4: the clouds around the original flash with energy right before the beam
                if (age == 1) LeviathanClones.dip();
                if (age % 5 == 0) { sl.sendParticles(ParticleTypes.END_ROD, d.w.getX(), d.w.getY(), d.w.getZ(), 14, 9, 3, 9, 0.02); sl.sendParticles(ParticleTypes.CLOUD, d.w.getX(), d.w.getY() + 2, d.w.getZ(), 8, 8, 2, 8, 0.01); }
            }
            if (age % (age > len - 25 ? 3 : 6) == 0) d.ring(sl, d.lock, 5.0, age > len - 25 ? 32 : 16);   // danger area, denser right before the strike
        }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) { d.strike(sl); return true; }
    }
}
