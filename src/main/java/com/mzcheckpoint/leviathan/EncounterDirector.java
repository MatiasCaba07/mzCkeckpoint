package com.mzcheckpoint.leviathan;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import com.mzcheckpoint.leviathan.Attacks.Entry;
import com.mzcheckpoint.leviathan.fight.AttackPlanner;
import com.mzcheckpoint.leviathan.fight.EncounterState;
import com.mzcheckpoint.leviathan.fight.EncounterStore;
import com.mzcheckpoint.leviathan.fight.Role;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * SERVER ONLY. The encounter director of ONE whale (the original or a clone): it replaces the old LeviathanCombat. It owns the stage machine of every attack
 * (APPROACH -> TELEGRAPH -> EXECUTE -> CONSEQUENCE -> RECOVERY, the response window lives inside RECOVERY), the choice of attacks (pure {@link AttackPlanner}, data in
 * {@link Attacks}), the boss bar, the damage rules and the phase transitions. What an attack does is an {@link AttackLogic}; the entity only reads {@link #s} to steer.
 * One attack at a time per whale (and never two whales telegraphing at once: {@link LeviathanClones#canStart}). Damage to players comes from the real body zones.
 * The attack memory and the phase are persisted in {@link EncounterStore} (the entity still owns stage + health, which are authoritative).
 * Signatures checked with the CI probe (javap on the real 1.21.11 jars): ServerLevel#sendParticles(T,boolean,boolean,x,y,z,n,dx,dy,dz,speed), ClipContext(Vec3,Vec3,Block,Fluid,Entity), ARGB, DustParticleOptions(int,float). Still unverified: Entity#hurtMarked, DamageSources#mobAttack/magic, LevelResource.ROOT.
 */
public final class EncounterDirector {
    public enum State { IDLE, FLYING, APPROACH, TELEGRAPH, ATTACK, CONSEQUENCE, RECOVERY, DAMAGED, TRANSITION, DEFEATED }

    /** Called once, on the server, when the whale reaches 60% and the transition has finished (LeviathanClones.begin). */
    public static Consumer<LeviathanEntity> PHASE_1_END = e -> { };
    /** At 30% (the clones retire first; WhaleFinale.beginEye). */
    public static Consumer<LeviathanEntity> PHASE_2_END = e -> { };
    /** At 20% (swallowed: WhaleFinale.beginInside). */
    public static Consumer<LeviathanEntity> PHASE_3_END = e -> { };
    public static final float PHASE_1_FLOOR = 0.70F, PHASE_2_FLOOR = 0.40F, PHASE_3_FLOOR = 0.20F, MAX_HIT_FRACTION = 0.06F;

    final LeviathanEntity w;
    final Steer s = new Steer();
    /** Shared with the attack logics (same package): the locked aim, the run direction and who this attack already hurt. */
    Vec3 dir = Vec3.ZERO, lock = Vec3.ZERO;
    final Set<UUID> hit = new HashSet<>();

    private State state = State.FLYING;
    private Entry cur;
    private final AttackPlanner.Memory memory = new AttackPlanner.Memory();
    private final EncounterState persisted = new EncounterState();
    private boolean loaded;
    private int timer = 120, age, damagedTicks, hurtSoundCd;
    private final Set<UUID> barPlayers = new HashSet<>();      // who currently has the custom bar (drawn by client.leviathan.LeviathanBarClient)
    private float lastSent = -1F;

    EncounterDirector(LeviathanEntity w) { this.w = w; }

    LeviathanEntity whale() { return w; }
    /** A rider boarded: whatever attack was running ends safely; the manoeuvres of LeviathanRide steer the whale. */
    void abortForRide() { s.dive = null; if (state != State.FLYING && state != State.TRANSITION) { cur = null; hit.clear(); w.releaseMouth(); state = State.FLYING; age = 0; } timer = Math.max(timer, 60); }

    /** True during a charge/bite strike run: the body skims the ground to really cross the player's height (see LeviathanEntity#steer). */
    boolean ghost() { return state == State.ATTACK && cur != null && cur.logic().ghost(); }
    /** Wounded original (stage 6+): faster, shorter telegraphs, shorter recovery. */
    boolean aggr() { return !w.isClone() && w.stage() >= 6; }
    boolean orig2() { return !w.isClone() && w.stage() == 5; }
    /** 1-based phase of the fight (stage 4 -> 1 ... stage 8 -> 5). */
    private int phase() { if (w.isClone()) return 2;          // ROOT CAUSE (log: no clone ever attacked): clones are born with stage 4 -> phase 1, where every clone weight is 0 -> choose() = null forever
        return Math.max(1, Math.min(5, w.stage() - 3)); }
    private Role role() { if (!w.isClone()) return Role.ORIGINAL; return LeviathanClones.indexOf(w) == 0 ? Role.CLONE_A : Role.CLONE_B; }

    public State state() { return damagedTicks > 0 && (state == State.FLYING || state == State.RECOVERY) ? State.DAMAGED : state; }
    public boolean untouchable() { return state == State.TRANSITION || state == State.DEFEATED || w.stage() >= 7; }
    /** Damage multiplier while the player has the response window of the last attack (the whale is slow and exposed). */
    float responseMultiplier() { return state == State.RECOVERY && cur != null && cur.def().inWindow(age) ? (float) cur.def().windowBonus : 1F; }

    void stop(boolean defeated) { hideBar(); if (defeated) state = State.DEFEATED; w.releaseMouth(); }

    // ------------------------------------------------------------------------------------------ events from the entity
    void onHurt(ServerLevel sl, boolean reachedFloor) {
        damagedTicks = 12;
        updateBar(sl, true);                                                  // immediate, so the bar reacts to the hit
        if (hurtSoundCd <= 0) { hurtSoundCd = 25; snd(sl, WhaleSounds.HURT, 4.0F, 0.6F); }
        if (reachedFloor && !w.isClone() && state != State.TRANSITION) { state = State.TRANSITION; age = 0; cur = null; hit.clear(); }
    }

    // ------------------------------------------------------------------------------------------ tick
    void tick(ServerLevel sl) {
        age++;
        if (damagedTicks > 0) damagedTicks--;
        if (hurtSoundCd > 0) hurtSoundCd--;
        s.reset();
        if (s.dive != null && state != State.ATTACK) s.dive = null;
        if ((cur == null || !Attacks.HORN_BEAM.equals(cur.def().id)) && (w.charge() > 0F || w.beamPwr() > 0F)) w.clearHornFx();     // glow and beam exist only while the Horn Beam runs (any interruption: ride, transition, finale, reload)
        if (!loaded) { loaded = true; if (!w.isClone()) loadState(sl); }
        if (w.tickCount % 10 == 0 && !w.isClone()) updateBar(sl, false);                      // sends only on change, plus a 3 s heartbeat (covers reconnects/dimension changes)
        if (state == State.DEFEATED) return;
        if (!w.isClone() && w.tickCount % 10 == 0) WhaleMusic.combat(sl, w);
        if (state == State.TRANSITION) { transition(sl); return; }
        if (!w.isClone() && w.stage() < 7 && state != State.TRANSITION) {      // restart/reload exactly at a floor: the transition would never fire (damage is clamped to 0) -> fire it now
            float floor = w.getMaxHealth() * (w.stage() == 4 ? PHASE_1_FLOOR : w.stage() == 5 ? PHASE_2_FLOOR : PHASE_3_FLOOR);
            if (w.getHealth() <= floor + 0.01F && !(w.stage() == 6 && WhaleFinale.holds(w))) { state = State.TRANSITION; age = 0; cur = null; hit.clear(); return; }
        }
        if (!w.isClone() && w.stage() >= 4 && w.stage() <= 6 && !LeviathanIntro.running()) stepFog(sl);
        if (WhaleFinale.holds(w)) { LeviathanRide.clearAll(); WhaleFinale.steer(this, sl, w); return; }     // finale steps drive the whale (no attacks, no riders)
        if (w.isClone()) {                                                    // clones: only exist while the original fights; show the original's wounds, never own health
            if (!LeviathanClones.owns(w)) { w.discard(); return; }
            var o = LeviathanClones.original();
            if (o != null && w.tickCount % 20 == 0) w.setHealth(Math.min(w.getMaxHealth(), o.getHealth()));
            ServerPlayer cp = nearestTarget(sl);                              // clones always circle the player (different radius/height/phase each): they were idle before and never reached an attack position
            if (LeviathanClones.retiring()) { s.target = w.position(); s.speed = 0.02; }          // dissolving: hold still so the hologram scene can film it
            else if (cp != null && cp.level().equals(sl) && !(state == State.APPROACH || state == State.TELEGRAPH || state == State.ATTACK || state == State.CONSEQUENCE)) {
                int ix = Math.max(0, LeviathanClones.indexOf(w)); double ca = w.tickCount * 0.014 + ix * Math.PI;
                s.target = cp.position().add(Math.cos(ca) * (44 + 12 * ix), 22 + 9 * ix, Math.sin(ca) * (44 + 12 * ix)); s.speed = LeviathanFlight.CRUISE; s.yawStep = 1.4F;
            }
            if (!LeviathanClones.attacksEnabled()) return;
            if (LeviathanRide.driving(this)) return;                          // a player is on this clone: it performs the unseating manoeuvres
        } else if (w.stage() >= 6) {                                          // stage 6: single whale, more aggressive; riders on the back take over the steering
            LeviathanRide.boss = w;
            if (LeviathanRide.driving(this)) return;
        }
        ServerPlayer p = nearestTarget(sl);
        if (p == null || !p.level().equals(sl)) { if (state != State.FLYING) endAttack(sl); return; }
        switch (state) {
            case FLYING -> flying(sl, p);
            case APPROACH -> approach(p);
            case TELEGRAPH -> telegraph(sl, p);
            case ATTACK -> attack(sl, p);
            case CONSEQUENCE -> consequence(sl, p);
            case RECOVERY -> recovery(sl, p);
            default -> { }
        }
        animTick();
    }

    /** Attack pose for the renderer: wind-up during the telegraph (0..1), execution (1..2), relaxing back during the first ticks of the consequence/recovery. */
    private void animTick() {
        int id = 0; float t = 0F;
        if (cur != null) {
            id = switch (cur.def().id) {
                case Attacks.CHARGE -> LeviathanEntity.ANIM_CHARGE; case Attacks.BITE -> LeviathanEntity.ANIM_BITE; case Attacks.HORN_BEAM -> LeviathanEntity.ANIM_BEAM;
                case Attacks.HOWL -> LeviathanEntity.ANIM_HOWL; case Attacks.PLUNGE -> LeviathanEntity.ANIM_PLUNGE; case Attacks.TAIL -> LeviathanEntity.ANIM_TAIL;
                case Attacks.FLYBY, Attacks.LOW -> LeviathanEntity.ANIM_PASS; default -> 0;
            };
            switch (state) {
                case TELEGRAPH -> t = Math.min(1F, age / (float) Math.max(1, cur.def().telegraphLen(aggr())));
                case ATTACK -> t = 1F + Math.min(1F, age / (float) Math.max(1, cur.def().execute));
                case CONSEQUENCE, RECOVERY -> { t = 2F - Math.min(2F, age / 12F); if (t <= 0F) id = 0; }
                default -> id = 0;
            }
        }
        w.setAnim(id, t);
    }

    /** One short line on the action bar of every player near the whale, said once per attack at the start of its telegraph. */
    void cue(ServerLevel sl, String text) {
        for (ServerPlayer q : sl.players()) if (q.distanceToSqr(w) < 160.0 * 160.0) q.displayClientMessage(net.minecraft.network.chat.Component.literal(text), true);
    }

    // ------------------------------------------------------------------------------------------ fog as a mechanic (cycle CLEAR -> ROLLING -> DENSE -> BREAK, see fight.FogDirector)
    private final com.mzcheckpoint.leviathan.fight.FogDirector fogDir = new com.mzcheckpoint.leviathan.fight.FogDirector();
    private final java.util.Random fogRnd = new java.util.Random();
    private com.mzcheckpoint.leviathan.fight.FogDirector.Mode fogMode = com.mzcheckpoint.leviathan.fight.FogDirector.Mode.CLEAR;
    private static volatile double fogNow = com.mzcheckpoint.lifaus.LifausFog.ENCOUNTER_DENSITY;
    /** Density the original's director wants right now (the clones' stage reads it instead of a constant). */
    static double fogNow() { return fogNow; }

    static final boolean FOG_ENABLED = false;
    private void stepFog(ServerLevel sl) {
        double want = FOG_ENABLED ? fogDir.step(phase(), fogRnd) : 0.0;          // fog disabled for now (user: it looks bad)
        if (cur != null && isStrike(cur.def().id) && (state == State.TELEGRAPH || state == State.ATTACK || state == State.APPROACH)) want = Math.min(want, 0.70);      // the dive must be seen coming: the mist thins while a strike runs
        fogNow = fogNow < want ? Math.min(want, fogNow + 0.01) : Math.max(want, fogNow - 0.01);
        if (w.tickCount % 4 == 0) com.mzcheckpoint.lifaus.LifausService.setEventFog(fogNow);
        var m = fogDir.mode();
        if (m != fogMode) {
            fogMode = m;
            if (m == com.mzcheckpoint.leviathan.fight.FogDirector.Mode.ROLLING) snd(sl, WhaleSounds.MIST_MOVE, 8.0F, 0.9F);          // the mist is closing in: audible warning
            else if (m == com.mzcheckpoint.leviathan.fight.FogDirector.Mode.BREAK) snd(sl, WhaleSounds.ROAR_FAR, 6.0F, 1.1F);        // a gap opens: the original shows itself
        }
    }

    private void go(State st) { state = st; age = 0; }

    /** Starts the scripted strike line from where the whale is now to the locked point: diagonal descent to ground level, skim, climb. {@code lead} = blocks the origin stops short of the lock. */
    void startDive(double lead, double vmax, double skim, double climb) { startDive(lead, vmax, skim, climb, 0.35); }
    /** @param lift origin height over the ground at the locked point (0.35 = belly on the ground). */
    void startDive(double lead, double vmax, double skim, double climb, double lift) {
        Vec3 pos = w.position();
        double gy = LeviathanArena.groundY(w.level(), lock.x, lock.z);
        double hitY = Math.max(gy, Math.min(lock.y, gy + 6.0)) + lift;                              // belly on the ground (or on the player's own level if he stands on something)
        s.dive = new com.mzcheckpoint.leviathan.fight.DivePath(pos.x, pos.y, pos.z, lock.x, lock.z, hitY, lead, skim, climb, 0.5, vmax * LeviathanEntity.SPEED_MUL, 0.04);
        dir = new Vec3(s.dive.dirX(), 0, s.dive.dirZ());
    }
    boolean diveDone() { return s.dive == null || s.dive.done(); }
    void endDive() { s.dive = null; }

    private void flying(ServerLevel sl, ServerPlayer p) {
        if (orig2()) {                                                        // original: slow high orbit above the mist, lost from sight
            double a = w.tickCount * 0.006;
            s.target = p.position().add(Math.cos(a) * 60, 55, Math.sin(a) * 60); s.speed = LeviathanFlight.CRUISE; s.yawStep = 1.0F;
        }
        else if (!w.isClone()) {                                              // phases 1, 3: it stalks the player in a visible circle (radius 38, height 20) instead of wandering off like a dragon
            double a = w.tickCount * 0.018;
            s.target = p.position().add(Math.cos(a) * 38, 20, Math.sin(a) * 38); s.speed = LeviathanFlight.CRUISE; s.yawStep = 1.6F;
        }
        if (orig2() && !LeviathanClones.attacksEnabled()) return;           // stage-5 entrance cinematic still running
        if (--timer > 0) return;
        if (!LeviathanClones.canStart(w)) { timer = 20; return; }              // never two telegraphed/active attacks from different whales at once
        if (!LeviathanArena.exposed(sl, p.blockPosition())) { timer = 40; return; }         // covered player: nothing here could be dodged, wait
        cur = choose(p);
        if (cur == null) { timer = 40; return; }
        System.out.println("[mzcheckpoint] ballena inicia " + cur.def().id + (w.isClone() ? " (clon)" : ""));
        double a = w.getRandom().nextDouble() * Math.PI * 2;
        dir = new Vec3(Math.cos(a), 0, Math.sin(a));
        if (isStrike(cur.def().id)) {                                          // a strike run starts from where the whale already is: it turns and comes AT the player instead of flying off to a far starting point
            Vec3 toP = new Vec3(p.getX() - w.getX(), 0, p.getZ() - w.getZ());
            if (toP.lengthSqr() > 1.0) dir = toP.normalize();
        }
        hit.clear();
        go(State.APPROACH);
    }

    static boolean isStrike(String id) { return Attacks.CHARGE.equals(id) || Attacks.BITE.equals(id) || Attacks.FLYBY.equals(id) || Attacks.LOW.equals(id); }

    private Entry choose(ServerPlayer p) {
        double dist = Math.hypot(w.getX() - p.getX(), w.getZ() - p.getZ());
        var sit = new AttackPlanner.Situation(phase(), role(), dist, p.getY() - w.getY());
        var def = AttackPlanner.pick(Attacks.DEFS, sit, memory, new java.util.Random(w.getRandom().nextLong()));
        return def == null ? null : Attacks.ENTRIES.get(def.id);
    }

    private void approach(ServerPlayer p) {
        Vec3 st = p.position().subtract(dir.scale(cur.logic().approachDist())).add(0, cur.logic().approachHeight() + (orig2() && !Attacks.TAIL.equals(cur.def().id) ? 23 : 0), 0);
        s.target = st;
        if (w.position().distanceTo(st) < 14.0 || age > cur.def().approachMax) go(State.TELEGRAPH);
    }

    private void telegraph(ServerLevel sl, ServerPlayer p) {
        int len = cur.def().telegraphLen(aggr());
        if (age < len - 15) {                                                 // the aim is frozen for the last 15 ticks (fair dodge)
            lock = p.position();
            Vec3 dd = lock.subtract(w.position()); dd = new Vec3(dd.x, 0, dd.z); if (dd.lengthSqr() > 1.0) dir = dd.normalize();
        }
        if (age == 1) cue(sl, switch (cur.def().id) {
            case Attacks.CHARGE -> "¡EMBESTIDA! Esquiva hacia un lado cuando baje";
            case Attacks.BITE -> "¡MORDISCO! Sal de la marca del suelo";
            case Attacks.HORN_BEAM -> "¡RAYO DEL CUERNO! Muévete fuera de la línea violeta";
            case Attacks.HOWL -> "¡AULLIDO! Salta cuando la onda llegue a ti";
            case Attacks.PLUNGE -> "¡CAÍDA! Aléjate del círculo";
            case Attacks.TAIL -> "¡COLA! Salta o sal del anillo";
            default -> "¡PASADA! Aléjate de su trayectoria";
        });
        cur.logic().telegraph(this, sl, p, age, len);
        if (age >= len) go(State.ATTACK);
    }

    private void attack(ServerLevel sl, ServerPlayer p) {
        if (age == 1) {
            if (!isStrike(cur.def().id) || dir.lengthSqr() < 1.0E-4) { Vec3 d = lock.subtract(w.position()); dir = new Vec3(d.x, 0, d.z); dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : dir.normalize(); }   // strikes keep the direction the lane showed
            cur.logic().begin(this, sl);
        }
        if (cur.logic().execute(this, sl, p, age)) go(cur.def().consequence > 0 ? State.CONSEQUENCE : State.RECOVERY);
    }

    private void consequence(ServerLevel sl, ServerPlayer p) {
        cur.logic().consequence(this, sl, p, age);
        if (age >= cur.def().consequence) go(State.RECOVERY);
    }

    private void recovery(ServerLevel sl, ServerPlayer p) {
        w.releaseMouth();
        cur.logic().recovery(this, p);
        if (age >= Math.max(8, (int) (cur.def().recoveryLen(aggr()) * pace(sl)))) endAttack(sl);
    }

    /** Default recovery: it climbs away slowly (the counter-attack window). */
    void climbAway(ServerPlayer p) {
        Vec3 f = new Vec3(dir.x, 0, dir.z);
        s.target = w.position().add(f.scale(60)).add(0, Math.max(0, p.getY() + 22 - w.getY()), 0); s.speed = LeviathanFlight.CRUISE; s.accel = 0.01;
    }

    private void endAttack(ServerLevel sl) {
        s.dive = null;
        if (cur != null) {
            memory.remember(cur.def().id);
            String id = cur.def().id;
            if (Attacks.CHARGE.equals(id) || Attacks.BITE.equals(id) || Attacks.FLYBY.equals(id) || Attacks.LOW.equals(id) || Attacks.PLUNGE.equals(id))      // measurable: did the strike get to the player?
                System.out.println("[mzcheckpoint] ballena " + id + (w.isClone() ? " (clon)" : "") + ": acerco minimo al jugador " + (minNear == Double.MAX_VALUE ? "sin dato" : String.format(java.util.Locale.ROOT, "%.1f bloques", minNear)) + ", golpe " + (landedHit ? "SI" : "NO"));
        }
        minNear = Double.MAX_VALUE; landedHit = false;
        cur = null; hit.clear(); w.releaseMouth();
        timer = Math.max(20, (int) ((orig2() ? 200 + w.getRandom().nextInt(120) : (!w.isClone() && w.stage() >= 6) ? 60 + w.getRandom().nextInt(50) : w.isClone() ? 90 + w.getRandom().nextInt(70) : 70 + w.getRandom().nextInt(60)) * pace(sl)));
        go(State.FLYING);
        saveState(sl);
    }

    // ------------------------------------------------------------------------------------------ persistence (attack memory + bookkeeping; the entity owns phase and health)
    private java.nio.file.Path storeDir(ServerLevel sl) { return sl.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mzcheckpoint").resolve("leviathan"); }

    private void loadState(ServerLevel sl) {
        EncounterStore.Loaded l = EncounterStore.load(storeDir(sl));
        if (l.status() == EncounterStore.Status.CORRUPT) System.out.println("[mzcheckpoint] director: encounter.txt corrupto, se usa estado nuevo (copia conservada como *.corrupt-N)");
        if (l.state().original() != null && l.state().original().equals(w.getUUID())) memory.restore(l.state().last(), l.state().last2());   // same whale (a reload): keep its rhythm; a different/new whale starts clean
        persisted.setOriginal(w.getUUID());
        persisted.setPhase(phase());
    }

    private void saveState(ServerLevel sl) {
        if (w.isClone() || !loaded) return;
        try {
            persisted.setPhase(phase()); persisted.setOriginal(w.getUUID()); persisted.setMemory(memory.last(), memory.last2());
            EncounterStore.save(storeDir(sl), persisted);
        } catch (java.io.IOException | RuntimeException e) { System.out.println("[mzcheckpoint] director: no se pudo guardar el estado: " + e); }
    }

    // ------------------------------------------------------------------------------------------ strike geometry
    double strikeAhead(Vec3 pos, double off) { return (lock.x - dir.x * off - pos.x) * dir.x + (lock.z - dir.z * off - pos.z) * dir.z; }
    /** Strike profile: home on the (shifted) lock point while it is more than 12 blocks ahead, then run on through at the same level. */
    Vec3 strikeAim(double ahead, double run, double off) {
        double ax = lock.x - dir.x * off, az = lock.z - dir.z * off;
        return ahead > 12 ? new Vec3(ax, lock.y - 0.4, az) : new Vec3(ax + dir.x * run, lock.y - 0.4, az + dir.z * run);
    }

    // ------------------------------------------------------------------------------------------ horn beam support
    /** Direction (unit) and turn sign of the beam being fired (set by the Horn Beam at the start of EXECUTE). */
    double[] beamDir = {0, 0, 1};
    int beamSign = 1;

    /** World position of the horn tip right now (same pose maths as the renderer and the body zones). */
    Vec3 tip() {
        double[] t = LeviathanHitboxes.hornTipWorld(w.getX(), w.getY(), w.getZ(), w.getYRot(), w.getXRot(), w.bank);
        return new Vec3(t[0], t[1], t[2]);
    }

    /** Distance along a ray until the first solid block (or max if the sky is clear). */
    double clipDist(ServerLevel sl, Vec3 from, double[] dir, double max) {
        Vec3 to = from.add(dir[0] * max, dir[1] * max, dir[2] * max);
        net.minecraft.world.phys.BlockHitResult r = sl.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, w));
        return r.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? max : from.distanceTo(r.getLocation());
    }

    /** Particles visible from far away (limiter overridden, not forced past the client setting). */
    <T extends net.minecraft.core.particles.ParticleOptions> void fx(ServerLevel sl, T o, Vec3 at, int n, double spread, double speed) { sl.sendParticles(o, true, false, at.x, at.y, at.z, n, spread, spread, spread, speed); }

    /** Danger lane on the ground (two rows of particles, 18 blocks apart: the fins reach +-8.6) along the charge/pass direction through the locked aim point. */
    void lane(ServerLevel sl, Vec3 c, Vec3 d, int ahead, int behind) {
        Vec3 rt = new Vec3(-d.z, 0, d.x);
        for (int st = -behind; st <= ahead; st += 6)
            for (int side = -1; side <= 1; side += 2) {
                double x = c.x + d.x * st + rt.x * 9 * side, z = c.z + d.z * st + rt.z * 9 * side;
                double gy = LeviathanArena.groundY(sl, x, z) + 0.3;
                sl.sendParticles(ParticleTypes.END_ROD, x, gy, z, 1, 0, 0.1, 0, 0.0);
            }
    }

    void ring(ServerLevel sl, Vec3 c, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
            sl.sendParticles(ParticleTypes.END_ROD, x, LeviathanArena.groundY(sl, x, z) + 0.3, z, 1, 0, 0.1, 0, 0.0);
        }
    }

    // ------------------------------------------------------------------------------------------ damage to players (from the real zones)
    /** Closest a player got to the whale's body axis during the current strike (logged at the end of the attack, so "it never reaches me" can be measured). */
    private double minNear = Double.MAX_VALUE;
    private boolean landedHit;

    /**
     * Proximity hit on top of {@link #damagePlayers}: any player within {@code radius} blocks of the body axis (from the horn tip back {@code back} blocks) is hit, so a pass that
     * clearly goes over a player always counts, whatever the slice maths say. Same once-per-player rule, same knockback and sounds.
     */
    void damageNear(ServerLevel sl, double back, double radius, float dmg, double kb) {
        Vec3 tip = tip(); double[] f = com.mzcheckpoint.leviathan.fight.BeamGeom.dir(w.getYRot(), w.getXRot());
        double[] a = {tip.x, tip.y, tip.z}, b = {tip.x - f[0] * back, tip.y - f[1] * back, tip.z - f[2] * back};
        for (ServerPlayer q : sl.players()) {
            if (!q.isAlive() || q.isSpectator() || q.isCreative() || LeviathanRide.isRiding(q.getUUID())) continue;
            Vec3 c = q.getBoundingBox().getCenter();
            double dd = com.mzcheckpoint.leviathan.fight.BeamGeom.segDist(a, b, new double[] {c.x, c.y, c.z});
            minNear = Math.min(minNear, dd);
            if (dd > radius || hit.contains(q.getUUID())) continue;
            hit.add(q.getUUID()); landedHit = true;
            q.hurtServer(sl, sl.damageSources().mobAttack(w), dmg);
            Vec3 push = q.position().subtract(w.position()); push = new Vec3(push.x, 0, push.z); push = push.lengthSqr() < 1.0E-4 ? dir : push.normalize();
            q.setDeltaMovement(q.getDeltaMovement().add(push.x * kb, 0.45, push.z * kb)); q.hurtMarked = true;
            sl.sendParticles(ParticleTypes.EXPLOSION, q.getX(), q.getY() + 1, q.getZ(), 1, 0, 0, 0, 0);
            sl.playSound(null, q.getX(), q.getY(), q.getZ(), WhaleSounds.HURT, SoundSource.HOSTILE, 2.0F, 0.7F);
        }
    }

    void damagePlayers(ServerLevel sl, boolean headOnly, float dmg, double kb) {
        for (ServerPlayer q : sl.players()) {
            if (!q.isAlive() || q.isSpectator() || q.isCreative() || hit.contains(q.getUUID()) || LeviathanRide.isRiding(q.getUUID())) continue;     // riders are on the whale itself
            if (q.distanceToSqr(w) > 90.0 * 90.0) continue;
            if (!w.sweptHit(q.getBoundingBox().inflate(0.6, 0.4, 0.6), headOnly)) continue;          // the real body along the last tick's path (same maths as renderer and zones)
            hit.add(q.getUUID());
            q.hurtServer(sl, sl.damageSources().mobAttack(w), dmg);
            Vec3 push = q.position().subtract(w.position()); push = new Vec3(push.x, 0, push.z); push = push.lengthSqr() < 1.0E-4 ? dir : push.normalize();
            q.setDeltaMovement(q.getDeltaMovement().add(push.x * kb, 0.45, push.z * kb)); q.hurtMarked = true;
            sl.sendParticles(ParticleTypes.EXPLOSION, q.getX(), q.getY() + 1, q.getZ(), 1, 0, 0, 0, 0);
            sl.playSound(null, q.getX(), q.getY(), q.getZ(), WhaleSounds.HURT, SoundSource.HOSTILE, 2.0F, 0.7F);
        }
    }

    // ------------------------------------------------------------------------------------------ transition at 60 / 30 / 20 %
    private void transition(ServerLevel sl) {
        Vec3 f = new Vec3(LeviathanFlight.direction(w.getYRot(), 0F)[0], 0, LeviathanFlight.direction(w.getYRot(), 0F)[2]);
        s.target = w.position().add(f.scale(60)).add(0, 25, 0); s.speed = 0.2; s.yawStep = 0.6F;
        if (age == 1) { w.forceMouth(1F); snd(sl, WhaleSounds.CALL, 10.0F, 0.4F); }
        if (age == 60) w.forceMouth(0F);
        if (age >= 100) {                                                     // consistent end state: flying, then the next phase takes over
            w.releaseMouth(); state = State.FLYING; timer = 150; cur = null;
            if (w.stage() == 4) { w.setStage(5); saveState(sl); PHASE_1_END.accept(w); }                // 60%: stage 5 (LeviathanClones.begin)
            else if (w.stage() == 5) { w.setStage(6); saveState(sl); PHASE_2_END.accept(w); }          // the clones stay through the eye strike: WhaleFinale retires them when the whale is wounded (phase 3)    // 30%: eye-strike cinematic (WhaleFinale.beginEye), then the wounded whale
            else if (w.stage() == 6) { w.setStage(7); saveState(sl); PHASE_3_END.accept(w); }                              // 20%: swallowed, interior (WhaleFinale.beginInside)
        }
    }

    // ------------------------------------------------------------------------------------------ helpers

    /** Fighters near the whale (alive, not spectators, within 96 blocks): scales the fight to the group. */
    static int fighters(ServerLevel sl, LeviathanEntity w) {
        int n = 0; for (ServerPlayer p : sl.players()) if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(w) < 96.0 * 96.0) n++;
        return Math.max(1, Math.min(6, n));
    }
    /** Damage divisor: each extra fighter adds 60% of the whale's life (same bar, same phase thresholds). 1 player = 1.0. */
    public static float hpScale(ServerLevel sl, LeviathanEntity w) { return 1.0F + 0.6F * (fighters(sl, w) - 1); }
    /** Rhythm multiplier for the pauses between attacks and the recovery: 0.75 alone (more attacks than before), shorter with each extra fighter, never below 0.4. */
    float pace(ServerLevel sl) { return (float) Math.max(0.4, 0.75 / (1.0 + 0.2 * (fighters(sl, w) - 1))); }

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
            boolean eligible = p.isAlive() && (isParticipant(p) || p.distanceToSqr(w) < 96.0 * 96.0);
            if (eligible) { barPlayers.add(p.getUUID()); send(p, new LeviathanBarPayload(prog, true)); }
            else if (barPlayers.remove(p.getUUID())) send(p, new LeviathanBarPayload(prog, false));
        }
    }

    private static boolean isParticipant(ServerPlayer p) { return com.mzcheckpoint.lifaus.LifausService.isParticipant(p.getUUID()); }

    private void hideBar() {
        if (w.level() instanceof ServerLevel sl0)
            for (UUID id : barPlayers) { ServerPlayer p = sl0.getServer().getPlayerList().getPlayer(id); if (p != null) send(p, new LeviathanBarPayload(0F, false)); }
        barPlayers.clear(); lastSent = -1F;
    }

    private static void send(ServerPlayer p, LeviathanBarPayload pl) {
        if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, LeviathanBarPayload.TYPE)) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, pl);
    }

    void snd(ServerLevel sl, SoundEvent e, float vol, float pitch) { sl.playSound(null, w.getX(), w.getY(), w.getZ(), e, SoundSource.HOSTILE, vol, pitch); }
}
