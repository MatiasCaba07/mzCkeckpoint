package com.mzcheckpoint.leviathan;

import java.util.List;
import java.util.Map;

import com.mzcheckpoint.leviathan.fight.AttackDef;
import com.mzcheckpoint.leviathan.fight.BeamGeom;
import com.mzcheckpoint.leviathan.fight.Role;

import net.minecraft.core.particles.DustParticleOptions;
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

    static final String CHARGE = "charge", BITE = "bite", HORN_BEAM = "horn_beam", FLYBY = "flyby", LOW = "low";

    // timing + odds (weights: phase 1 = 100-60%, 2 = clones, 3 = wounded). Window = counter-attack opening inside the recovery (x1.25 damage).
    static final AttackDef D_CHARGE = AttackDef.of(CHARGE).telegraph(50, 0.7).execute(100).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 3).weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 4).weight(Role.CLONE_B, 2, 2, 2).far(1.5).build();
    static final AttackDef D_BITE = AttackDef.of(BITE).telegraph(35, 0.7).execute(75).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 1).far(0.5).build();
    /** Horn Beam: 134-tick anticipation (prep 24 + warning 40 + accumulation 30 + aiming 40, the aim frozen for the last 15), 20 ticks of beam, 12 of aftermath, then a 60-tick exposed window (x1.5 damage). Not shortened when wounded (it is a signature attack: always readable). */
    static final AttackDef D_HORN_BEAM = AttackDef.of(HORN_BEAM).approachMax(260).telegraph(134, 1.0).execute(20).consequence(12).recovery(60, 50).window(0, 60, 1.5)
        .weight(Role.ORIGINAL, 1, 3, 2.5).above(0.3).build();
    static final AttackDef D_FLYBY = AttackDef.of(FLYBY).telegraph(30, 0.7).execute(110).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 1).weight(Role.CLONE_B, 2, 2, 3).far(1.5).build();
    static final AttackDef D_LOW = AttackDef.of(LOW).telegraph(40, 0.7).execute(140).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 3).build();

    static final List<AttackDef> DEFS = List.of(D_CHARGE, D_BITE, D_HORN_BEAM, D_FLYBY, D_LOW);
    static final Map<String, Entry> ENTRIES = Map.of(
        CHARGE, new Entry(D_CHARGE, new Charge()), BITE, new Entry(D_BITE, new Bite()), HORN_BEAM, new Entry(D_HORN_BEAM, new HornBeam()),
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

    /**
     * The Horn Beam (violet ray from the horn tip, never from the eyes). Stages inside the framework: TELEGRAPH = preparation (the whale slows down), warning (eyes + halo + horn glow rise to 0.55),
     * accumulation (to 1.0, energy gathers at the tip), aiming (it follows the player, the aim freezes for the last 15 ticks and the impact point is marked on the ground);
     * EXECUTE = the beam leaves the tip, reaches its range in 6 ticks, stays fixed 8 ticks and then sweeps 5 degrees; CONSEQUENCE = the glow dies down; RECOVERY = it hovers, exposed.
     * Dodgeable: ~6.7 s of warning, a lateral step of 2.5 blocks clears it, blocks stop it (nothing is destroyed). Original whale only (clones never use it).
     */
    static final class HornBeam implements AttackLogic {
        static final int PREP = 24, WARN_END = 64, ACCUM_END = 94, RANGE = 120, RISE = 3, FADE = 6, FIXED = 8;
        static final double RADIUS = 1.3, SWEEP_DEG = 5.0, CONE_DEG = 25.0;
        private static final DustParticleOptions VIOLET = new DustParticleOptions(0x9B4DFF, 1.6F), VIOLET_SMALL = new DustParticleOptions(0xC48BFF, 0.9F);

        public double approachDist() { return 55; }
        public double approachHeight() { return 26; }

        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            Steer s = d.s; s.target = d.lock.add(0, 1.0, 0); s.speed = age < PREP ? 0.06 : 0.02; s.yawStep = 1.4F; s.pitchMax = 55F; s.pitchStep = 1.2F; s.clearance = 6.0;
            d.w.setCharge(BeamGeom.charge(age, PREP, WARN_END, ACCUM_END));
            Vec3 tip = d.tip();
            if (age == 1) sl.playSound(null, tip.x, tip.y, tip.z, WhaleSounds.HORN_CHARGE, SoundSource.HOSTILE, 10.0F, 1.0F);
            if (d.orig2()) {                                                // phase 2: the original is hidden in the clouds: they flash with energy right before the beam
                if (age == 1) LeviathanClones.dip();
                if (age > WARN_END && age % 6 == 0) { d.fx(sl, ParticleTypes.END_ROD, d.w.position(), 14, 9, 0.02); d.fx(sl, ParticleTypes.CLOUD, d.w.position().add(0, 2, 0), 8, 8, 0.01); }
            }
            if (age > WARN_END) {                                           // accumulation: the energy gathers at the tip (denser, brighter and wider as it grows)
                float f = Math.min(1F, (age - WARN_END) / (float) (ACCUM_END - WARN_END));
                d.fx(sl, ParticleTypes.ELECTRIC_SPARK, tip, 1 + (int) (6 * f), 0.4 + 1.0 * f, 0.05);
                d.fx(sl, VIOLET, tip, 2 + (int) (4 * f), 0.6 + 1.0 * f, 0.0);
                if (age % 4 == 0) d.fx(sl, ParticleTypes.END_ROD, tip, 1 + (int) (2 * f), 1.2, 0.02);
            }
            if (age > ACCUM_END && age % 3 == 0) {                          // aiming: the impact point is marked on the ground and the line is dotted (readable in fog)
                double[] fwd = BeamGeom.dir(d.w.getYRot(), d.w.getXRot()), want = BeamGeom.norm(new double[] {d.lock.x - tip.x, d.lock.y + 1.0 - tip.y, d.lock.z - tip.z});
                double[] bd = BeamGeom.clampCone(fwd, want, CONE_DEG);
                double dist = d.clipDist(sl, tip, bd, RANGE);
                for (double k = 6; k < dist; k += 7) d.fx(sl, VIOLET_SMALL, tip.add(bd[0] * k, bd[1] * k, bd[2] * k), 1, 0.05, 0.0);
                if (dist < RANGE) d.ring(sl, tip.add(bd[0] * dist, bd[1] * dist, bd[2] * dist), 2.5, age > len - 25 ? 28 : 14);
            }
        }

        public void begin(EncounterDirector d, ServerLevel sl) {
            Vec3 tip = d.tip();
            double[] fwd = BeamGeom.dir(d.w.getYRot(), d.w.getXRot()), want = BeamGeom.norm(new double[] {d.lock.x - tip.x, d.lock.y + 1.0 - tip.y, d.lock.z - tip.z});
            d.beamDir = BeamGeom.clampCone(fwd, want, CONE_DEG);               // fixed now: the player has had the last 15 ticks of the telegraph to leave this line
            d.beamSign = d.w.getRandom().nextBoolean() ? 1 : -1;
            sl.playSound(null, tip.x, tip.y, tip.z, WhaleSounds.HORN_BEAM, SoundSource.HOSTILE, 14.0F, 1.0F);
            d.fx(sl, ParticleTypes.END_ROD, tip, 24, 1.5, 0.35);                  // flash of the shot
            d.fx(sl, VIOLET, tip, 16, 2.0, 0.0);
        }

        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Steer s = d.s; s.target = d.lock.add(0, 1.0, 0); s.speed = 0.01; s.yawStep = 0.2F; s.pitchMax = 55F; s.pitchStep = 0.2F; s.clearance = 6.0;
            Vec3 tip = d.tip();
            int total = D_HORN_BEAM.execute;
            double[] dir = age > FIXED ? BeamGeom.sweep(d.beamDir, d.beamSign * SWEEP_DEG * Math.min(1.0, (age - FIXED) / (double) (total - FIXED))) : d.beamDir;
            double dist = d.clipDist(sl, tip, dir, RANGE);
            double reach = Math.min(dist, RANGE * Math.min(1.0, age / 6.0));         // it leaves the horn and reaches its range in 6 ticks
            float pwr = BeamGeom.envelope(age, RISE, total, FADE);
            d.w.setCharge(1F);
            d.w.setBeam((float) reach, pwr, BeamGeom.yawOf(dir), BeamGeom.pitchOf(dir));
            Vec3 end = tip.add(dir[0] * reach, dir[1] * reach, dir[2] * reach);
            double[] a = {tip.x, tip.y, tip.z}, b = {end.x, end.y, end.z};
            if (pwr > 0.3F) for (ServerPlayer q : sl.players()) {
                if (!q.isAlive() || q.isSpectator() || q.isCreative() || d.hit.contains(q.getUUID()) || LeviathanRide.isRiding(q.getUUID())) continue;
                Vec3 c = q.getBoundingBox().getCenter();
                if (BeamGeom.segDist(a, b, new double[] {c.x, c.y, c.z}) > RADIUS) continue;
                d.hit.add(q.getUUID());
                q.hurtServer(sl, sl.damageSources().magic(), d.aggr() ? 20.0F : 16.0F);
                q.setDeltaMovement(q.getDeltaMovement().add(dir[0] * 0.9, 0.5, dir[2] * 0.9)); q.hurtMarked = true;
            }
            d.fx(sl, ParticleTypes.ELECTRIC_SPARK, tip, 6, 0.8, 0.1);
            d.fx(sl, VIOLET, tip, 6, 1.2, 0.0);
            if (dist <= reach + 0.5 && pwr > 0.3F && (age & 1) == 0) {               // impact on a block: sparks, glow, no fire, no block damage
                d.fx(sl, ParticleTypes.END_ROD, end, 6, 1.4, 0.12);
                d.fx(sl, VIOLET, end, 8, 1.6, 0.0);
                d.fx(sl, ParticleTypes.ELECTRIC_SPARK, end, 8, 1.8, 0.2);
            }
            if (age == 7 && dist <= RANGE) sl.playSound(null, end.x, end.y, end.z, WhaleSounds.HORN_IMPACT, SoundSource.HOSTILE, 10.0F, 1.0F);
            return age >= total;
        }

        public void consequence(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Steer s = d.s; s.target = d.w.position(); s.speed = 0.02; s.yawStep = 0.3F;
            int total = D_HORN_BEAM.consequence;
            d.w.setBeam(0F, 0F, d.w.aimYaw(), d.w.aimPitch());
            d.w.setCharge(Math.max(0F, 1F - age / (float) total));                  // the glow dies down
            if (age % 3 == 0) d.fx(sl, ParticleTypes.ELECTRIC_SPARK, d.tip(), 3, 0.6, 0.05);
        }

        public void recovery(EncounterDirector d, ServerPlayer p) {
            d.w.setCharge(0F); d.w.setBeam(0F, 0F, d.w.aimYaw(), d.w.aimPitch());
            Steer s = d.s; s.target = d.w.position().add(0, 6, 0); s.speed = 0.03; s.yawStep = 0.3F;          // hovers, exposed: the response window
            if (d.w.level() instanceof ServerLevel sl && d.w.tickCount % 4 == 0) LeviathanRide.offer(sl, d.w);
        }
    }
}
