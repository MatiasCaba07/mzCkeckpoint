package com.mzcheckpoint.leviathan;

import java.util.List;
import java.util.Map;

import com.mzcheckpoint.leviathan.fight.AttackDef;
import com.mzcheckpoint.leviathan.fight.BeamGeom;
import com.mzcheckpoint.leviathan.fight.Role;
import com.mzcheckpoint.leviathan.fight.ShockGeom;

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

    static final String CHARGE = "charge", BITE = "bite", HORN_BEAM = "horn_beam", HOWL = "howl", PLUNGE = "plunge", TAIL = "tail_sweep", FLYBY = "flyby", LOW = "low";

    // timing + odds (weights: phase 1 = 100-60%, 2 = clones, 3 = wounded). Window = counter-attack opening inside the recovery (x1.25 damage).
    static final AttackDef D_CHARGE = AttackDef.of(CHARGE).telegraph(50, 0.7).execute(100).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 3).weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 4).weight(Role.CLONE_B, 2, 2, 2).far(1.5).build();
    static final AttackDef D_BITE = AttackDef.of(BITE).telegraph(35, 0.7).execute(75).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 1).far(0.5).build();
    /** Horn Beam: 134-tick anticipation (prep 24 + warning 40 + accumulation 30 + aiming 40, the aim frozen for the last 15), 20 ticks of beam, 12 of aftermath, then a 60-tick exposed window (x1.5 damage). Not shortened when wounded (it is a signature attack: always readable). */
    static final AttackDef D_HORN_BEAM = AttackDef.of(HORN_BEAM).approachMax(260).telegraph(134, 1.0).execute(60).consequence(12).recovery(60, 50).window(0, 60, 1.5)
        .weight(Role.ORIGINAL, 1, 3, 2.5).above(0.3).build();
    static final AttackDef D_FLYBY = AttackDef.of(FLYBY).telegraph(30, 0.7).execute(110).recovery(70, 45).window(5, 45, 1.25)
        .far(1.5).build();     // high pass removed from the rotation (no weights): only ground strikes now (log: it never reached the player)
    static final AttackDef D_LOW = AttackDef.of(LOW).telegraph(40, 0.7).execute(140).recovery(70, 45).window(5, 45, 1.25)
        .weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 3).build();

    /** Howl: the whale hovers, opens its jaw and inhales (70 ticks), then a ground shockwave expands 1.1 blocks/tick up to 55 blocks. Jump to clear it. Original only, phases 1 and 3. */
    static final AttackDef D_HOWL = AttackDef.of(HOWL).approachMax(220).telegraph(70, 0.8).execute(125).consequence(10).recovery(60, 45).window(5, 50, 1.3)
        .weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2.5).build();
    /** Plunge: climbs above the locked point (ground ring grows), dives onto it, impact burst (radius 8); stuck low and exposed afterwards. Original only, phases 1 and 3. */
    static final AttackDef D_PLUNGE = AttackDef.of(PLUNGE).approachMax(220).telegraph(80, 0.8).execute(70).consequence(25).recovery(60, 45).window(0, 55, 1.5)
        .build();      // no weights: never chosen (the dive onto a marked point read as "the whale leaves and the ground explodes")

    /** Tail Sweep: the whale hovers low at ~28 blocks, winds up against the spin (70 ticks, a wide ring on the ground shows the reach), then spins a full turn (50 ticks) and the tail whips round at ground height. Jump it or stay outside the ring. Original only, phases 1 and 3. */
    static final AttackDef D_TAIL = AttackDef.of(TAIL).approachMax(220).telegraph(70, 0.8).execute(50).consequence(15).recovery(70, 45).window(5, 50, 1.3)
        .weight(Role.ORIGINAL, 1, 1, 3.5).weight(Role.ORIGINAL, 3, 3, 3.5).build();     // log: the tail never came up in a whole fight

    static final List<AttackDef> DEFS = List.of(D_CHARGE, D_BITE, D_HORN_BEAM, D_HOWL, D_PLUNGE, D_TAIL, D_FLYBY, D_LOW);
    static final Map<String, Entry> ENTRIES = Map.of(
        CHARGE, new Entry(D_CHARGE, new Charge()), BITE, new Entry(D_BITE, new Bite()), HORN_BEAM, new Entry(D_HORN_BEAM, new HornBeam()),
        FLYBY, new Entry(D_FLYBY, new Flyby()), LOW, new Entry(D_LOW, new Low()),
        HOWL, new Entry(D_HOWL, new Howl()), PLUNGE, new Entry(D_PLUNGE, new Plunge()), TAIL, new Entry(D_TAIL, new TailSweep()));

    /** Ground warning shared by the strike attacks: lane (or ring for the bite) at the locked aim, plus sounds from the incoming side. The whale itself is usually inside the mist. */
    private static void warn(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len, boolean ring) {
        boolean late = age > len - 20;
        if (age % (late ? 3 : 6) == 0) { if (ring) d.ring(sl, d.lock, 6.0, late ? 32 : 16); else d.lane(sl, d.lock, d.dir, 60, 30); }
        if (age == 1) sl.playSound(null, p.getX() - d.dir.x * 25, p.getY() + 12, p.getZ() - d.dir.z * 25, WhaleSounds.CALL, SoundSource.HOSTILE, 8.0F, 0.7F);
        if (age == len - 20) sl.playSound(null, p.getX() - d.dir.x * 25, p.getY() + 10, p.getZ() - d.dir.z * 25, WhaleSounds.WING, SoundSource.HOSTILE, 8.0F, 0.5F);
    }

    static final class Charge implements AttackLogic {
        public double approachDist() { return 72; }          // log: it passed 7-10 blocks over the player. It now starts the descent much farther out and is already level when it reaches him
        public double approachHeight() { return 22; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, false);
            Steer s = d.s; s.target = d.lock; s.speed = 0.10; s.yawStep = 3.0F; s.pitchMax = 30F; s.pitchStep = 1.5F;
            if (age == 1) d.snd(sl, WhaleSounds.CALL, 7.0F, 0.5F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, WhaleSounds.WING, 8.0F, 0.5F); d.startDive(26, d.aggr() ? 1.5 : 1.25, 56, 30); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 pos = d.w.position();
            double ahead = d.strikeAhead(pos, 0);
            // ROOT-CAUSE FIX (measured, tools CombatDyn): aiming at lock+dir*90 made the whale cross the player ~11 blocks too high; it now homes on the player's own position (the belly skims the ground), then runs on through.
            if ((age & 1) == 0) { d.damagePlayers(sl, false, 14.0F, 1.6); d.damageNear(sl, 45.0, 7.0, 14.0F, 1.6); }
            if ((age & 3) == 0) LeviathanRide.offer(sl, d.w);                   // stage 6, opportunity A: the charge passes at body height
            if (age % 3 == 0 && d.s.dive != null && d.w.getY() - LeviathanArena.groundY(sl, d.w.getX(), d.w.getZ()) < 6) sl.sendParticles(ParticleTypes.CLOUD, d.w.getX(), d.w.getY() - 0.5, d.w.getZ(), 6, 5, 0.4, 5, 0.1);   // the belly drags a wall of dust over the ground
            if (d.diveDone() || age >= D_CHARGE.execute) { d.endDive(); return true; }
            return false;
        }
        public boolean ghost() { return true; }
    }

    static final class Bite implements AttackLogic {
        public double approachDist() { return 58; }
        public double approachHeight() { return 16; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, true);
            Steer s = d.s; s.target = d.lock; s.speed = 0.12; s.yawStep = 3.0F; s.pitchMax = 30F; s.pitchStep = 1.5F;
            if (age == 1) { d.w.forceMouth(1F); d.snd(sl, WhaleSounds.CALL, 6.0F, 0.8F); }
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, WhaleSounds.WING, 8.0F, 0.5F); d.startDive(34, d.aggr() ? 1.3 : 1.1, 30, 26); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 pos = d.w.position();
            double ahead = d.strikeAhead(pos, 18);                          // the HEAD (slices 11..28 ahead of the entity position) must arrive over the player: aim the entity 18 behind him
            if (age > 5 && age < 70) d.w.forceMouth(1F);                                   // the jaw stays open on the way down and snaps shut after the line
            if (age > 55) d.w.forceMouth(0F);
            if ((age & 1) == 0 && age > 8 && age < 65) { d.damagePlayers(sl, true, 18.0F, 1.0); d.damageNear(sl, 12.0, 6.5, 18.0F, 1.0); }   // head/jaw zones only, plus a proximity check around the head
            if (d.diveDone() || age >= D_BITE.execute) { d.endDive(); return true; }
            return false;
        }
        public boolean ghost() { return true; }
    }

    static final class Flyby implements AttackLogic {
        public double approachDist() { return 55; }
        public double approachHeight() { return 10; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, false);
            Steer s = d.s; s.target = d.lock; s.speed = 0.15; s.yawStep = 1.5F;
            if (age == 1) d.snd(sl, WhaleSounds.CALL, 6.0F, 0.6F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, WhaleSounds.WING, 8.0F, 0.5F); d.startDive(0, 1.0, 60, 30, 2.5); }   // was a level pass 9 blocks ABOVE the player (log: 'golpe NO'); now a real descent that skims over him
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 pos = d.w.position(), lock = d.lock, dir = d.dir;
            Steer s = d.s;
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
            if ((age & 1) == 0) { d.damagePlayers(sl, false, 10.0F, 1.4); d.damageNear(sl, 30.0, 4.5, 10.0F, 1.4); }
            if (d.diveDone() || age >= D_FLYBY.execute) { d.endDive(); return true; }
            return false;
        }
    }

    /** The slow descending pass at body height above the player: the back is within reach (grab opportunity B). */
    static final class Low implements AttackLogic {
        public double approachDist() { return 55; }
        public double approachHeight() { return 10; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            warn(d, sl, p, age, len, false);
            Steer s = d.s; s.target = d.lock; s.speed = 0.15; s.yawStep = 1.5F;
            if (age == 1) d.snd(sl, WhaleSounds.CALL, 6.0F, 0.6F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, WhaleSounds.WING, 8.0F, 0.5F); d.startDive(0, 0.6, 70, 25, 3.5); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            if ((age & 3) == 0) LeviathanRide.offer(sl, d.w);
            if (d.diveDone() || age >= D_LOW.execute) { d.endDive(); return true; }
            return false;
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
        static final double RADIUS = 2.2, SWEEP_DEG = 5.0, SWEEP_WIDE = 9.0, CONE_DEG = 70.0;         // the beam is aimed straight at the player (the whale turns to face him during the aiming); the cone only stops a shot backwards
        private static final DustParticleOptions VIOLET = new DustParticleOptions(0x9B4DFF, 1.6F), VIOLET_SMALL = new DustParticleOptions(0xC48BFF, 0.9F);

        public double approachDist() { return 42; }
        public double approachHeight() { return 15; }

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
                sl.sendParticles(WhaleParticles.SPARK, true, true, tip.x, tip.y, tip.z, 1 + (int) (3 * f), 0.5 + 1.1 * f, 0.5 + 1.1 * f, 0.5 + 1.1 * f, 0.0);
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

        static double[] turnToward(double[] a, double[] b, double maxDeg) {
            double c = Math.max(-1, Math.min(1, BeamGeom.dot(a, b))), ang = Math.acos(c), m = Math.toRadians(maxDeg);
            if (ang <= m) return b.clone();
            double t = m / ang;
            return BeamGeom.norm(new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t});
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
            Steer s = d.s; s.target = p != null ? p.position().add(0, 1.0, 0) : d.lock.add(0, 1.0, 0); s.speed = 0.01; s.yawStep = 1.2F; s.pitchMax = 55F; s.pitchStep = 0.6F; s.clearance = 6.0;
            Vec3 tip = d.tip();
            int total = D_HORN_BEAM.execute;
            if (age > FIXED && p != null) {                                       // the beam now FOLLOWS the player (turn-rate limited, so a sidestep and a run still beat it)
                Vec3 pc = p.getBoundingBox().getCenter();
                double[] want = BeamGeom.norm(new double[] {pc.x - tip.x, pc.y - tip.y, pc.z - tip.z}), fwd = BeamGeom.dir(d.w.getYRot(), d.w.getXRot());
                want = BeamGeom.clampCone(fwd, want, CONE_DEG + 25.0);
                d.beamDir = turnToward(d.beamDir, want, d.aggr() ? 2.8 : 2.2);
            }
            if (age % 25 == 0) d.hit.clear();                                     // a long beam can hurt again every ~1.2 s
            if (age > 0 && age % 20 == 0) sl.playSound(null, tip.x, tip.y, tip.z, WhaleSounds.HORN_BEAM, SoundSource.HOSTILE, 12.0F, 1.1F);
            double[] dir = d.beamDir;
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
                q.hurtServer(sl, sl.damageSources().magic(), d.aggr() ? 15.0F : 12.0F);
                q.setDeltaMovement(q.getDeltaMovement().add(dir[0] * 0.9, 0.5, dir[2] * 0.9)); q.hurtMarked = true;
            }
            if (pwr > 0.05F) {                                                      // the visible beam itself: a continuous column of big violet dust + a white core from the horn to the end, seen from any distance
                DustParticleOptions body = new DustParticleOptions(0xA25CFF, 2.2F + 1.2F * pwr);
                for (double k = 0.5; k < reach; k += 1.0) {
                    double px = tip.x + dir[0] * k, py = tip.y + dir[1] * k, pz = tip.z + dir[2] * k;
                    sl.sendParticles(body, true, true, px, py, pz, 1, 0.12, 0.12, 0.12, 0.0);
                    if (((int) k % 3) == 0) sl.sendParticles(WhaleParticles.SPARK, true, true, px, py, pz, 1, 0.5, 0.5, 0.5, 0.0);
                    if (((int) k & 1) == 0) sl.sendParticles(ParticleTypes.END_ROD, true, true, px, py, pz, 1, 0.05, 0.05, 0.05, 0.0);
                }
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

    /** Howl. TELEGRAPH: hovers over the player, jaw open, air is drawn into the mouth, a ring pulses on the ground below (the future wave centre, frozen). EXECUTE: ring expands; only grounded players in the band are hit. */
    static final class Howl implements AttackLogic {
        static final double SPEED = 1.1, MAX = 55, HALF = 2.0, CLEAR = 0.9;
        public double approachDist() { return 20; }
        public double approachHeight() { return 16; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            Steer s = d.s; s.target = d.lock.add(0, 16, 0); s.speed = 0.09; s.yawStep = 1.0F; s.pitchMax = 20F; s.pitchStep = 0.8F; s.clearance = 8.0;
            d.w.forceMouth(Math.min(1F, age / 30F));
            Vec3 mouth = d.tip().add(0, -3, 0);
            if (age == 1) d.snd(sl, WhaleSounds.ROAR, 9.0F, 0.6F);
            if (age % 2 == 0) d.fx(sl, ParticleTypes.CLOUD, mouth.add(d.dir.x * 6, 2, d.dir.z * 6), 3, 4.0, -0.2);   // inhale
            if (age % 6 == 0) d.ring(sl, groundCentre(d), 3.0 + 9.0 * age / len, 14 + age / 4);                       // pulsing ground ring that closes in on the centre
        }
        static Vec3 groundCentre(EncounterDirector d) { return new Vec3(d.lock.x, LeviathanArena.groundY((ServerLevel) d.w.level(), d.lock.x, d.lock.z), d.lock.z); }   // the marked point (frozen with the lock), never the whale's drifting position
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, WhaleSounds.ROAR, 14.0F, 0.5F); d.fx(sl, ParticleTypes.CLOUD, d.tip(), 30, 3.0, 0.4); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Steer s = d.s; s.target = d.lock.add(0, 16, 0); s.speed = 0.02; s.yawStep = 0.2F;
            Vec3 c = groundCentre(d);
            final int[] STARTS = {0, 40, 80};                                      // three waves (the first used to be the only one): more time under pressure, more damage if you keep standing
            for (int st : STARTS) {
                if (age == st && st > 0) d.hit.clear();
                int wa = age - st; if (wa < 0 || wa * SPEED > MAX + 3) continue;
                double r = ShockGeom.radius(wa, SPEED, MAX);
                int n = 24 + (int) r * 2;
                for (int i = 0; i < n; i++) {
                    double a = Math.PI * 2 * i / n, x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
                    double gy = LeviathanArena.groundY(sl, x, z) + 0.2;
                    sl.sendParticles(WhaleParticles.SHOCK, true, true, x, gy + 0.3, z, 1, 0.05, 0.1, 0.05, 0.0);
                    if ((i & 1) == 0) d.fx(sl, ParticleTypes.CLOUD, new Vec3(x, gy, z), 1, 0.2, 0.02);
                }
                if (wa % 8 == 1) sl.playSound(null, c.x, c.y, c.z, WhaleSounds.CALL, SoundSource.HOSTILE, 10.0F, 0.5F);
                for (ServerPlayer q : sl.players()) {
                    if (!q.isAlive() || q.isSpectator() || q.isCreative() || d.hit.contains(q.getUUID()) || LeviathanRide.isRiding(q.getUUID())) continue;
                    double dist = Math.hypot(q.getX() - c.x, q.getZ() - c.z);
                    double feet = q.getY() - LeviathanArena.groundY(sl, q.getX(), q.getZ());
                    if (!ShockGeom.hits(dist, r, HALF, feet, CLEAR)) continue;
                    d.hit.add(q.getUUID());
                    q.hurtServer(sl, sl.damageSources().magic(), d.aggr() ? 11.0F : 8.0F);
                    Vec3 push = new Vec3(q.getX() - c.x, 0, q.getZ() - c.z); push = push.lengthSqr() < 1.0E-4 ? d.dir : push.normalize();
                    q.setDeltaMovement(q.getDeltaMovement().add(push.x * 1.0, 0.35, push.z * 1.0)); q.hurtMarked = true;
                }
            }
            return age >= D_HOWL.execute;
        }
        public void consequence(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) { Steer s = d.s; s.target = d.w.position(); s.speed = 0.02; d.w.releaseMouth(); }
        public void recovery(EncounterDirector d, ServerPlayer p) {
            Steer s = d.s; s.target = d.w.position().add(0, 4, 0); s.speed = 0.03; s.yawStep = 0.3F;
            if (d.w.level() instanceof ServerLevel sl && d.w.tickCount % 4 == 0) LeviathanRide.offer(sl, d.w);
        }
    }

    /** Plunge. TELEGRAPH: climbs to ~30 above the locked point while a ring on the ground grows and closes; the point freezes 15 ticks before. EXECUTE: dives onto it; on arrival (or after 70 ticks) an impact burst hurts grounded players within 8 blocks. */
    static final class Plunge implements AttackLogic {
        static final double BURST = 8.0, CLIMB = 30;
        private boolean landed;
        public double approachDist() { return 15; }
        public double approachHeight() { return 30; }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            Steer s = d.s; s.target = d.lock.add(0, CLIMB, 0); s.speed = 0.25; s.yawStep = 2.0F; s.pitchMax = 60F; s.pitchStep = 1.5F; s.clearance = 10.0;
            if (age == 1) { landed = false; d.snd(sl, WhaleSounds.ROAR, 9.0F, 0.7F); }
            if (age % (age > len - 20 ? 3 : 6) == 0) d.ring(sl, d.lock, BURST, age > len - 20 ? 32 : 16);
            if (age == len - 20) sl.playSound(null, d.lock.x, d.lock.y + 20, d.lock.z, WhaleSounds.WING, SoundSource.HOSTILE, 10.0F, 0.4F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { landed = false; d.snd(sl, WhaleSounds.WING, 10.0F, 0.5F); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Vec3 pos = d.w.position();
            Steer s = d.s; s.target = d.lock.add(0, 1.0, 0); s.speed = 1.5; s.accel = 0.08; s.yawStep = 2.5F; s.pitchMax = 80F; s.pitchStep = 4.0F; s.clearance = 0.6;
            if ((age & 1) == 0) d.damagePlayers(sl, true, 20.0F, 1.4);
            double gy = LeviathanArena.groundY(sl, pos.x, pos.z);
            if (age >= 8 && (pos.y - gy < 6.0 || age >= D_PLUNGE.execute - 1) && !landed) { landed = true; impact(d, sl, d.lock, LeviathanArena.groundY(sl, d.lock.x, d.lock.z)); return true; }   // the burst is where the ring was marked
            return age >= D_PLUNGE.execute;
        }
        private void impact(EncounterDirector d, ServerLevel sl, Vec3 pos, double gy) {
            Vec3 c = new Vec3(pos.x, gy, pos.z);
            sl.playSound(null, c.x, c.y, c.z, WhaleSounds.IMPACT_FINAL, SoundSource.HOSTILE, 12.0F, 1.2F);
            d.fx(sl, ParticleTypes.EXPLOSION, c.add(0, 1, 0), 10, 5.0, 0.0);
            d.fx(sl, ParticleTypes.CLOUD, c.add(0, 1, 0), 60, 6.0, 0.3);
            for (ServerPlayer q : sl.players()) {
                if (!q.isAlive() || q.isSpectator() || q.isCreative() || d.hit.contains(q.getUUID()) || LeviathanRide.isRiding(q.getUUID())) continue;
                double dist = Math.hypot(q.getX() - c.x, q.getZ() - c.z);
                if (dist > BURST || ShockGeom.airborne(q.getY() - LeviathanArena.groundY(sl, q.getX(), q.getZ()), 1.2)) continue;
                d.hit.add(q.getUUID());
                q.hurtServer(sl, sl.damageSources().mobAttack(d.w), d.aggr() ? 16.0F : 12.0F);
                Vec3 push = new Vec3(q.getX() - c.x, 0, q.getZ() - c.z); push = push.lengthSqr() < 1.0E-4 ? d.dir : push.normalize();
                q.setDeltaMovement(q.getDeltaMovement().add(push.x * 1.2, 0.5, push.z * 1.2)); q.hurtMarked = true;
            }
        }
        public void consequence(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            Steer s = d.s; s.target = d.w.position(); s.speed = 0.02; s.yawStep = 0.2F;       // dazed, low: reachable
            if (age % 4 == 0) { d.fx(sl, ParticleTypes.CLOUD, d.w.position(), 6, 4.0, 0.05); LeviathanRide.offer(sl, d.w); }
        }
        public boolean ghost() { return true; }
    }

    /**
     * Tail Sweep. TELEGRAPH: low beside the player, jaw shut, the whale winds up AGAINST the spin while a big ring on the ground marks the tail's reach.
     * EXECUTE: one full turn (7.2 degrees/tick); the tail (a segment from 8 to 36 blocks behind the origin) hits grounded players within 6 blocks of it, once each; a jump clears it (feet above 0.9 over the ground).
     * The head also counts while it goes round. CONSEQUENCE: dizzy. RECOVERY: low and exposed.
     */
    static final class TailSweep implements AttackLogic {
        static final double REACH = 36, NEAR = 8, RADIUS = 6.0, CLEAR = 0.9;
        private double base; private int sign = 1;
        public double approachDist() { return 28; }
        public double approachHeight() { return 3 - 23 * 0; }      // the director does not add the stage-5 high-orbit offset for the tail (see EncounterDirector.approach)
        private static Vec3 bearing(double a) { return new Vec3(Math.cos(a), 0, Math.sin(a)); }
        /** Brings the whale down to ~4 blocks over the ground under it, so the tail really sweeps at body height (it used to start from whatever altitude it arrived at). */
        private static void settle(EncounterDirector d, ServerLevel sl) {
            Vec3 q = d.w.position(); double want = LeviathanArena.groundY(sl, q.x, q.z) + 4.0, dy = want - q.y;
            if (Math.abs(dy) > 0.2) d.w.setPos(q.x, q.y + Math.max(-0.7, Math.min(0.7, dy)), q.z);
        }
        public void telegraph(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age, int len) {
            if (age == 1) {
                base = Math.atan2(p.getZ() - d.w.getZ(), p.getX() - d.w.getX()); sign = d.w.getRandom().nextBoolean() ? 1 : -1;
                d.snd(sl, WhaleSounds.ROAR, 9.0F, 0.8F);
            }
            settle(d, sl);
            double wind = -sign * Math.toRadians(40) * Math.min(1.0, age / (double) (len - 15));       // coils back against the spin
            Steer s = d.s; s.target = d.w.position().add(bearing(base + wind).scale(60)); s.speed = 0.01; s.yawStep = 1.6F; s.clearance = 3.0;
            Vec3 c = new Vec3(d.w.getX(), d.w.getY(), d.w.getZ());
            if (age % (age > len - 20 ? 3 : 6) == 0) d.ring(sl, c, REACH, 72);   // ring() draws on the ground under its centre
            if (age == len - 20) d.snd(sl, WhaleSounds.WING, 10.0F, 0.4F);
        }
        public void begin(EncounterDirector d, ServerLevel sl) { d.snd(sl, WhaleSounds.TAIL_WHIP, 12.0F, 1.0F); }
        public boolean execute(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) {
            settle(d, sl);
            double u = Math.min(1.0, age / (double) D_TAIL.execute);
            double ang = base - sign * Math.toRadians(40) + sign * Math.toRadians(400) * u;
            Steer s = d.s; s.target = d.w.position().add(bearing(ang).scale(60)); s.speed = 0.01; s.yawStep = 9.0F; s.clearance = 3.0;
            Vec3 pos = d.w.position();
            double[] f = com.mzcheckpoint.leviathan.fight.BeamGeom.dir(d.w.getYRot(), 0F);
            double[] a = {pos.x - f[0] * NEAR, pos.y - f[1] * NEAR, pos.z - f[2] * NEAR}, b = {pos.x - f[0] * REACH, pos.y - f[1] * REACH, pos.z - f[2] * REACH};
            for (double k = NEAR; k <= REACH; k += 4.0) { Vec3 tp = new Vec3(pos.x - f[0] * k, pos.y - f[1] * k, pos.z - f[2] * k); d.fx(sl, ParticleTypes.CLOUD, tp, 2, 1.5, 0.02); sl.sendParticles(WhaleParticles.SHOCK, true, true, tp.x, tp.y, tp.z, 1, 0.6, 0.6, 0.6, 0.0); }
            if (age % 6 == 1) sl.playSound(null, pos.x - f[0] * 24, pos.y, pos.z - f[2] * 24, WhaleSounds.TAIL_WHIP, SoundSource.HOSTILE, 10.0F, 0.5F);
            for (ServerPlayer q : sl.players()) {
                if (!q.isAlive() || q.isSpectator() || q.isCreative() || d.hit.contains(q.getUUID()) || LeviathanRide.isRiding(q.getUUID())) continue;
                Vec3 c = q.getBoundingBox().getCenter();
                if (BeamGeom.segDist(a, b, new double[] {c.x, c.y, c.z}) > RADIUS) continue;
                if (ShockGeom.airborne(q.getY() - LeviathanArena.groundY(sl, q.getX(), q.getZ()), CLEAR)) continue;
                d.hit.add(q.getUUID());
                q.hurtServer(sl, sl.damageSources().mobAttack(d.w), d.aggr() ? 18.0F : 14.0F);
                Vec3 push = new Vec3(-f[2] * sign, 0, f[0] * sign); q.setDeltaMovement(q.getDeltaMovement().add(push.x * 1.3, 0.5, push.z * 1.3)); q.hurtMarked = true;
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, q.getX(), q.getY() + 1, q.getZ(), 1, 0, 0, 0, 0);
                sl.playSound(null, q.getX(), q.getY(), q.getZ(), WhaleSounds.IMPACT, SoundSource.HOSTILE, 2.0F, 1.0F);
            }
            if ((age & 1) == 0) d.damagePlayers(sl, true, 16.0F, 1.2);
            return age >= D_TAIL.execute;
        }
        public void consequence(EncounterDirector d, ServerLevel sl, ServerPlayer p, int age) { Steer s = d.s; s.target = d.w.position(); s.speed = 0.02; s.yawStep = 0.4F; }
        public void recovery(EncounterDirector d, ServerPlayer p) {
            Steer s = d.s; s.target = d.w.position().add(0, 1, 0); s.speed = 0.03; s.yawStep = 0.3F;
            if (d.w.level() instanceof ServerLevel sl && d.w.tickCount % 4 == 0) LeviathanRide.offer(sl, d.w);
        }
    }
}
