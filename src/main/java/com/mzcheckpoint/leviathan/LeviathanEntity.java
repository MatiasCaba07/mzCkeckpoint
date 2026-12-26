package com.mzcheckpoint.leviathan;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Leviathan, the giant flying whale (STAGE 1: model, entity, rendering, basic flight). No combat, phases, boss bar or rewards yet (stages 4-8).
 *
 * Flight is steered directly (no pathfinding: a 40-block body cannot use vanilla navigation): the server picks patrol waypoints on a ring around the nearest
 * player (<= 96 blocks) or around its home, turns at {@link LeviathanFlight#MAX_YAW_STEP} deg/tick, flies at {@link LeviathanFlight#CRUISE}, keeps
 * {@link LeviathanFlight#CLEARANCE} blocks above the terrain ahead, and climbs when it bumps into blocks. The lower jaw is a synced float (0 closed .. 1 fully open,
 * about 52 degrees); it opens during a periodic roar when a player is within 80 blocks, and can be forced with /zeroleviathan mouth.
 * HITBOXES: three separate things. SELECTION = {@link LeviathanPart} entities (head, body, tail, fins...), re-sized every tick from the real pose by {@link LeviathanHitboxes}; the main box
 * ({@link LeviathanEntities}, 16 x 11) is NOT pickable. PHYSICAL COLLISION = the main box only against terrain while flying (nothing collides with players; the back platform is stage 6). IMPACT ZONES =
 * {@link #lastHitZone()}. Clones never lose health ({@link #hurtServer}).
 * UNVERIFIED APIs (no Minecraft jars here): SynchedEntityData.Builder#define, LivingEntity#travel(Vec3), Entity#noCulling,
 * Level#getHeight(Heightmap.Types,int,int), Level#hasChunkAt(BlockPos), Level#getNearestPlayer(Entity,double), Mob#removeWhenFarAway(double), ValueOutput#putInt/putBoolean and
 * ValueInput#getIntOr/getBooleanOr (same pattern as Wolgarm), Entity#causeFallDamage(double,float,DamageSource), WhaleSounds.CALL.
 */
public final class LeviathanEntity extends Mob {
    /** Assembly progress of the cinematic appearance (0 = nothing drawn, 1 = complete; default 1: every normal whale is complete). Only the stand-in of the intro animates it. */
    public static final EntityDataAccessor<Float> REVEAL = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> MOUTH = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    /** Horn Beam, synced to every client (the renderer draws the glow and the beam from these): CHARGE 0..1 (eyes, halo and horn glow), BEAM_LEN blocks from the horn tip, BEAM_PWR 0..1 (rise/fade), AIM_YAW/AIM_PITCH of the beam (Minecraft convention, see BeamGeom). */
    public static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> BEAM_LEN = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> BEAM_PWR = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> AIM_YAW = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Float> AIM_PITCH = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    /** Attack pose, synced: ANIM_ID (0 none, see {@link #ANIM_CHARGE}...) and ANIM_T 0..1 = wind-up, 1..2 = execution (the renderer bends head, jaw, wings, torso and tail from them). */
    public static final EntityDataAccessor<Integer> ANIM_ID = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Float> ANIM_T = SynchedEntityData.defineId(LeviathanEntity.class, EntityDataSerializers.FLOAT);
    public static final int ANIM_CHARGE = 1, ANIM_BITE = 2, ANIM_BEAM = 3, ANIM_HOWL = 4, ANIM_PLUNGE = 5, ANIM_TAIL = 6, ANIM_PASS = 7;
    /** Maximum jaw rotation in radians (52 degrees) at mouth = 1. */
    public static final float JAW_MAX_RAD = 0.9076F;

    private Vec3 waypoint;
    private BlockPos home;
    private double speed;
    private int waypointAge, blocked, roarLeft, roarCooldown = 100;
    private float mouthForced = -1F;

    /** Client + server, for the renderer: banking in degrees (old and new) and speed in blocks/tick. */
    public float bank, bankO, speedBpt;

    private static final LeviathanHitboxes.Slice[] SLICES = LeviathanHitboxes.slices();
    private final LeviathanPart[] parts = new LeviathanPart[SLICES.length];
    private int lastHitZone = -1, hitCooldown;
    private boolean clone, combatOn, finaleKill;
    private boolean cine; private net.minecraft.world.phys.Vec3 cineDir; private double cineSpeed;   // temporary cinematic stand-in: same model, scripted path, no AI/parts/damage
    private int stage = 4;     // 4 = phase 1 (100-60%), 5 = original + two clones (60-30%), 6 = held at 30% (next stage connects here)
    private EncounterDirector combat;
    /** Total health of the original whale (was 1000). Per-hit cap is a fraction of it (EncounterDirector.MAX_HIT_FRACTION), so phases scale with it. */
    public static final double MAX_HP = 2000.0;

    public LeviathanEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        // MAX_HEALTH is a placeholder: stage 4 defines the real boss health and damage model.
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, MAX_HP).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 128.0).add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MOUTH, 0.0F);
        b.define(REVEAL, 1.0F);
        b.define(CHARGE, 0.0F);
        b.define(BEAM_LEN, 0.0F);
        b.define(BEAM_PWR, 0.0F);
        b.define(AIM_YAW, 0.0F);
        b.define(AIM_PITCH, 0.0F);
        b.define(ANIM_ID, 0);
        b.define(ANIM_T, 0.0F);
    }

    public int animId() { return entityData.get(ANIM_ID); }
    public float animT() { return entityData.get(ANIM_T); }
    /** Server: attack pose (id 0 = none). Only sent when it changes visibly. */
    public void setAnim(int id, float t) {
        if (id != animId()) entityData.set(ANIM_ID, id);
        if (Math.abs(t - animT()) > 0.015F || (t == 0F && animT() != 0F)) entityData.set(ANIM_T, t);
    }
    public float reveal() { return entityData.get(REVEAL); }
    public float charge() { return entityData.get(CHARGE); }
    public float beamLen() { return entityData.get(BEAM_LEN); }
    public float beamPwr() { return entityData.get(BEAM_PWR); }
    public float aimYaw() { return entityData.get(AIM_YAW); }
    public float aimPitch() { return entityData.get(AIM_PITCH); }
    /** Server: glow level of eyes, halo and horn (0 = off). Only sent when it changes by more than a hair. */
    public void setCharge(float v) { float c = Math.max(0F, Math.min(1F, v)); if (Math.abs(c - charge()) > 0.004F || (c == 0F && charge() != 0F)) entityData.set(CHARGE, c); }
    /** Server: the fired beam (length from the horn tip, intensity and direction). pwr 0 = no beam. */
    public void setBeam(float len, float pwr, float yaw, float pitch) {
        if (Math.abs(len - beamLen()) > 0.05F) entityData.set(BEAM_LEN, len);
        if (Math.abs(pwr - beamPwr()) > 0.01F || (pwr == 0F && beamPwr() != 0F)) entityData.set(BEAM_PWR, pwr);
        if (Math.abs(yaw - aimYaw()) > 0.05F) entityData.set(AIM_YAW, yaw);
        if (Math.abs(pitch - aimPitch()) > 0.05F) entityData.set(AIM_PITCH, pitch);
    }
    /** Server: everything of the Horn Beam off (end of the attack, interruption, phase change, ride, finale). */
    public void clearHornFx() { setCharge(0F); setBeam(0F, 0F, aimYaw(), aimPitch()); }
    public void setReveal(float v) { float c = Math.max(0F, Math.min(1F, v)); if (c != reveal()) entityData.set(REVEAL, c); }

    /** 0 = closed, 1 = fully open. */
    public float mouth() { return entityData.get(MOUTH); }

    /** Server: force the jaw (0..1) until {@link #releaseMouth()}; used by /zeroleviathan mouth and by later stages (swallow). */
    public void forceMouth(float v) { mouthForced = Mth.clamp(v, 0F, 1F); }
    public void releaseMouth() { mouthForced = -1F; }

    // ------------------------------------------------------------------------------------------ behaviour
    @Override
    public void tick() {
        if (!level().isClientSide() && cine) {
            if (cineDir == null) { discard(); return; }                    // a saved stand-in (reload mid-cinematic) never survives
            setPos(getX() + cineDir.x * cineSpeed, getY() + cineDir.y * cineSpeed, getZ() + cineDir.z * cineSpeed);
            setYRot(LeviathanFlight.yawTo(cineDir.x, cineDir.z)); setXRot((float) -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, cineDir.y)))));
            yBodyRot = getYRot(); yHeadRot = getYRot();
        } else if (!level().isClientSide() && stage == 9) {                  // CORPSE: static, no AI, no zones, no combat (the finale's persistent remains)
            noPhysics = true; setNoGravity(true); setDeltaMovement(Vec3.ZERO);
            if (mouthForced < 0F) forceMouth(0.55F);
            jaw();
            if (tickCount % 80 == 0 && level() instanceof ServerLevel sl) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + 6, getZ(), 6, 6, 3, 14, 0.0);
        } else if (!level().isClientSide()) {
            if (home == null) home = blockPosition();
            if (combatOn && combat == null) combat = new EncounterDirector(this);   // also resumes after a reload
            if (stage == 5 && !clone && combatOn) LeviathanClones.register(this);      // resumes stage 5 after a reload
            if (combat != null && level() instanceof ServerLevel sl) combat.tick(sl);
            steer();
            jaw();
        }
        float yawBefore = getYRot();
        super.tick();
        // renderer helpers (both sides): speed from the real displacement, banking from the yaw change
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        speedBpt = Mth.lerp(0.2F, speedBpt, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        bankO = bank;
        bank = Mth.lerp(0.1F, bank, LeviathanFlight.bankFor(Mth.wrapDegrees(getYRot() - yRotO)));
        if (!level().isClientSide() && !cine) { if (hitCooldown > 0) hitCooldown--; syncParts(); }
    }

    // ------------------------------------------------------------------ hit zones (see LeviathanPart: vanilla has no generic multipart API)
    /** Server: creates missing zones and puts every zone on the live pose (yaw, pitch, bank), exactly as the renderer poses the model. */
    private void syncParts() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (stage == 9 || isRemoved() || !isAlive()) { discardParts(); return; }     // dead/removed whale: no zone is ever (re)created
        if ((tickCount & 1) != 0) return;                              // zones follow the pose every 2nd tick: halves entity moves + network packets (22 zones)
        for (int i = 0; i < parts.length; i++) {
            LeviathanHitboxes.Box b = LeviathanHitboxes.world(SLICES[i], getYRot(), getXRot(), bank);
            double cx = getX() + (b.minX() + b.maxX()) / 2.0, cy = getY() + b.minY(), cz = getZ() + (b.minZ() + b.maxZ()) / 2.0;
            float w = (float) Math.max(b.sx(), b.sz()), h = (float) b.sy();      // an entity box is square on the ground: use the larger side
            LeviathanPart p = parts[i];
            if (p == null || p.isRemoved()) {
                if (!sl.hasChunkAt(BlockPos.containing(cx, cy, cz))) continue;
                p = new LeviathanPart(LeviathanEntities.PART, sl);
                p.bind(this, i, SLICES[i].zone());
                p.place(cx, cy, cz, w, h);
                sl.addFreshEntity(p);
                parts[i] = p;
            } else p.place(cx, cy, cz, w, h);
        }
    }

    /** Server: removes every zone and drops its reference to this whale (death, unload, removal). Safe to call repeatedly. */
    public void discardParts() {
        for (int i = 0; i < parts.length; i++) {
            LeviathanPart p = parts[i];
            if (p != null) { p.release(); parts[i] = null; }
        }
    }

    /** The parent itself is not a target: only the zones are, so there is no invisible oversized box. */
    @Override public boolean isPickable() { return false; }

    /** Damage dealt through a zone. Clones (stage 5) react visually but never lose health: only the original takes real damage. */
    public boolean hurtPart(LeviathanPart part, ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        lastHitZone = part.zone();
        WhaleFinale.onPartHit(this, part.zone(), source);                  // eye strike (phase 3 transition); no damage is involved
        return hurtServer(level, source, amount);
    }

    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (stage == 9) return false;                                      // the corpse can never be hurt, healed or killed by gameplay (only /zerowhale reset removes it)
        if (cine) return false;
        if (finaleKill) return super.hurtServer(level, source, amount);     // the tree falls on it: the only way the finale ends the whale
        float real = LeviathanHitboxes.appliedDamage(clone, amount);
        if (real <= 0F) {
            if (clone && hitCooldown <= 0) { hitCooldown = 12; level.broadcastEntityEvent(this, (byte) 2); level.playSound(null, getX(), getY(), getZ(), WhaleSounds.HURT, SoundSource.HOSTILE, 3.0F, 0.8F); }   // visual/audio reaction only, never health
            return false;
        }
        if (combat != null) {                                              // stage 4: single health pool, server side
            if (combat.untouchable() || WhaleFinale.untouchable(this)) return false;
            real *= combat.responseMultiplier();
            real /= EncounterDirector.hpScale(level, this);                                    // more fighters -> the whale lasts longer (same thresholds)                                              // the response window after an attack: the whale is slow and exposed
            real = Math.min(real, getMaxHealth() * EncounterDirector.MAX_HIT_FRACTION);        // no single hit takes more than 6% of the bar
            float floor = getMaxHealth() * (stage == 4 ? EncounterDirector.PHASE_1_FLOOR : stage == 5 ? EncounterDirector.PHASE_2_FLOOR : EncounterDirector.PHASE_3_FLOOR);   // stage 6 (wounded) stops at 20%: from there only the core of the interior lowers it
            real = Math.min(real, getHealth() - floor);                                        // phase 1 ends exactly at 60%, phase 2 at 30% (and it stays there after)
            if (real <= 0F) return false;
            boolean r = super.hurtServer(level, source, real);
            if (r) combat.onHurt(level, stage < 7 && getHealth() <= floor + 0.01F);
            return r;
        }
        return super.hurtServer(level, source, real);
    }

    // ------------------------------------------------------------------ stage 4 hooks
    /** Server: starts the phase-1 fight (boss bar, attacks, damage rules). Called when the appearance ends and by /zeroleviathan combat. */
    public void startCombat() {
        var mh = getAttribute(Attributes.MAX_HEALTH);                                    // a whale saved with the old 1000 HP keeps its fraction of health under the new maximum
        if (mh != null && Math.abs(mh.getBaseValue() - MAX_HP) > 0.5) { float fr = Math.max(0F, Math.min(1F, getHealth() / (float) Math.max(1.0, getMaxHealth()))); mh.setBaseValue(MAX_HP); setHealth(Math.max(1F, fr * (float) MAX_HP)); }
        combatOn = true; setInvulnerable(false); if (combat == null) combat = new EncounterDirector(this); }
    /** Server: end of the fight (death / unload): hides the custom boss bar. */
    public void stopCombat(boolean defeated) { if (combat != null) combat.stop(defeated); }
    /** Server: turns this entity into a cinematic stand-in flying along {@code dir} at {@code v} blocks/tick (no collision, damage, zones or AI). */
    public void startCine(net.minecraft.world.phys.Vec3 dir, double v) { cine = true; cineDir = dir.normalize(); cineSpeed = v; noPhysics = true; setNoGravity(true); setInvulnerable(true); setYRot(LeviathanFlight.yawTo(dir.x, dir.z)); yBodyRot = getYRot(); yHeadRot = getYRot(); }
    public boolean isCine() { return cine; }
    /** Initial flight speed (blocks/tick) so a real whale takes over a stand-in's motion without a visible change. */
    public void setFlightSpeed(double v) { speed = v; speedBpt = (float) v; }
    public int stage() { return stage; }
    /** Finale only (WhaleFinale.finish): lets the tree's fall kill the otherwise invulnerable whale through the normal death path (AFTER_DEATH cleans up). */
    public void finaleKill(ServerLevel sl) { finaleKill = true; setInvulnerable(false); setHealth(1.0F); hurtServer(sl, sl.damageSources().genericKill(), 10000.0F); }
    public void setStage(int st) { stage = st; }
    public boolean isCorpse() { return stage == 9; }
    /** Finale end: the combat whale stays as a STATIC corpse (same model, 'dying' texture because health is 5%), at the given spot. Persistent through entity NBT (stage 9). Not a combat entity. */
    public void makeCorpse(double x, double y, double z, float yaw) {
        if (combat != null) combat.stop(true);
        combat = null; combatOn = false; clone = false; cine = false; finaleKill = false;
        stage = 9; discardParts();
        setInvulnerable(true); noPhysics = true; setNoGravity(true);
        setPos(x, y, z); setYRot(yaw); setXRot(0F); yBodyRot = yaw; yHeadRot = yaw; setDeltaMovement(Vec3.ZERO);
        setHealth(getMaxHealth() * FinaleState.HP_FINAL);
        forceMouth(0.55F);
    }
    /** Admin reset (/zerowhale reset): back to the first phase with full health and a fresh combat machine (model, hitboxes and renderer untouched). */
    public void resetEncounter() {
        if (combat != null) combat.stop(false);
        combat = null; stage = 4; finaleKill = false; clone = false; cine = false; lastHitZone = -1; hitCooldown = 0;
        releaseMouth(); setReveal(1F); setHealth(getMaxHealth()); setInvulnerable(false); noPhysics = false;
        if (combatOn) combat = new EncounterDirector(this);
    }
    public boolean combatOn() { return combatOn; }
    public EncounterDirector.State combatState() { return combat == null ? EncounterDirector.State.IDLE : combat.state(); }
    LeviathanPart[] parts() { return parts; }

    /** Server: swept hit test of the REAL body (same slices and pose maths as the hit zones and the renderer), sampled along the last tick's movement, so what the player sees hitting is what hits.
     *  Independent of the zone entities (those follow the pose only every 2nd tick). headOnly = head slices only; otherwise head + body + fins (never the tail). */
    boolean sweptHit(net.minecraft.world.phys.AABB pb, boolean headOnly) {
        float yaw = getYRot(), pit = getXRot();
        for (int k = 0; k <= 3; k++) {
            double u = k / 3.0, px = Mth.lerp(u, xo, getX()), py = Mth.lerp(u, yo, getY()), pz = Mth.lerp(u, zo, getZ());
            for (LeviathanHitboxes.Slice sl : SLICES) {
                int z = sl.zone();
                if (headOnly ? z != LeviathanHitboxes.HEAD : z == LeviathanHitboxes.TAIL) continue;
                if (Math.abs(sl.cx()) > 6.0) continue;                      // the wide fins (up to 21 blocks out) are visual: the dodge lane is the body width (+-9 with margin), so a dodge is always possible
                LeviathanHitboxes.Box b = LeviathanHitboxes.world(sl, yaw, pit, bank);
                if (pb.intersects(px + b.minX(), py + b.minY(), pz + b.minZ(), px + b.maxX(), py + b.maxY(), pz + b.maxZ())) return true;
            }
        }
        return false;
    }

    /** Zone of the last hit received: {@link LeviathanHitboxes#HEAD}, BODY, TAIL, or -1. */
    public int lastHitZone() { return lastHitZone; }
    public boolean isClone() { return clone; }
    /** Stage 5: a clone shows hits but is immortal and does not touch the shared boss health. */
    public void setClone(boolean c) { clone = c; }

    private void steer() {
        Vec3 pos = position();
        if (combat != null && combat.s.dive != null) {                                     // scripted strike: a fixed diagonal line down to the player, never a chase
            var dp = combat.s.dive;
            double[] n = dp.step();
            double gy = LeviathanArena.groundY(level(), n[0], n[2]) + 0.3;
            double ny = Math.max(n[1], gy);                                                  // terrain can only push the line up
            Vec3 d = new Vec3(n[0] - pos.x, ny - pos.y, n[2] - pos.z);
            noPhysics = true;
            float yaw = LeviathanFlight.yawTo(dp.dirX(), dp.dirZ()), pitch = Mth.clamp(LeviathanFlight.pitchTo(d.x, d.y, d.z), -40F, 40F);
            setYRot(yaw); setXRot(Mth.rotLerp(0.3F, getXRot(), pitch)); yBodyRot = yaw; yHeadRot = yaw;
            speed = d.length();
            setDeltaMovement(d);
            return;
        }
        if (horizontalCollision || verticalCollision) blocked++; else blocked = Math.max(0, blocked - 1);
        Vec3 forced = combat != null ? combat.s.target : null;
        if (forced != null) forced = LeviathanArena.clamp(forced, LeviathanArena.RADIUS);                       // never chase a target out of the arena
        if (combat != null && !isClone() && LeviathanArena.outside(pos, LeviathanArena.RADIUS + 30)) { Vec3 c = LeviathanArena.centre(); if (c != null) forced = new Vec3(c.x, Math.max(pos.y, c.y + 45), c.z); }   // strayed: come back
        noPhysics = (LeviathanArena.underTree(pos.x, pos.z) && pos.y < com.mzcheckpoint.map.MapTree.CROWN_TOP_Y + 12) || (combat != null && combat.ghost());   // ghost = low strike run: the belly skims the ground without bumping (blocked->climb would abort the hit)    // the foliage of the Great Tree does not stop the whale (it flew above Y207 before)
        if (waypoint == null || (forced == null && (pos.distanceTo(waypoint) < 14.0 || ++waypointAge > 600))) pickWaypoint();
        if (blocked > 8) {                         // bumped into terrain: climb out
            waypoint = new Vec3(waypoint.x, pos.y + 18.0, waypoint.z);
            blocked = 0;
        }
        double tx = forced != null ? forced.x : waypoint.x, ty = forced != null ? forced.y : waypoint.y, tz = forced != null ? forced.z : waypoint.z;
        // keep clear of the terrain 24 blocks ahead
        double[] dir = LeviathanFlight.direction(getYRot(), 0F);
        int ax = Mth.floor(pos.x + dir[0] * 24.0), az = Mth.floor(pos.z + dir[2] * 24.0);
        if (level().hasChunkAt(new BlockPos(ax, 64, az))) {
            double ground = LeviathanArena.groundY(level(), ax, az);
            ty = Math.max(ty, ground + (forced != null ? combat.s.clearance : LeviathanFlight.CLEARANCE));
        }
        double dx = tx - pos.x, dy = ty - pos.y, dz = tz - pos.z;
        float wantYaw = LeviathanFlight.yawTo(dx, dz);
        float yaw = LeviathanFlight.approachAngle(getYRot(), wantYaw, combat != null && combat.s.yawStep > 0 ? combat.s.yawStep : LeviathanFlight.MAX_YAW_STEP);
        float pMax = combat != null && combat.s.pitchMax > 0 ? combat.s.pitchMax : LeviathanFlight.MAX_PITCH, pStep = combat != null && combat.s.pitchStep > 0 ? combat.s.pitchStep : LeviathanFlight.MAX_PITCH_STEP;   // strike runs may dive steeper
        float wantPitch = Mth.clamp(LeviathanFlight.pitchTo(dx, dy, dz), -pMax, pMax);
        float pitch = LeviathanFlight.approach(getXRot(), wantPitch, pStep);
        float err = LeviathanFlight.wrap(wantYaw - yaw);
        boolean cs = combat != null && combat.s.speed >= 0;
        speed = LeviathanFlight.approach((float) speed, (float) (cs ? combat.s.speed * SPEED_MUL : LeviathanFlight.targetSpeed(err) * SPEED_MUL), (float) (cs && combat.s.accel > 0 ? combat.s.accel : LeviathanFlight.ACCEL));
        double[] d = LeviathanFlight.direction(yaw, pitch);
        setYRot(yaw); setXRot(pitch);
        yBodyRot = yaw; yHeadRot = yaw;
        setDeltaMovement(d[0] * speed, d[1] * speed, d[2] * speed);
    }

    /** Everything the whale does is 20 % faster (user request). */
    static final double SPEED_MUL = 1.2;

    private void pickWaypoint() {
        waypointAge = 0;
        Player p = level().getNearestPlayer(this, 96.0);
        double cx, cy, cz;
        if (p != null && !p.isSpectator()) { cx = p.getX(); cy = p.getY(); cz = p.getZ(); }
        else { cx = home.getX() + 0.5; cy = home.getY(); cz = home.getZ() + 0.5; }
        Vec3 ac = LeviathanArena.centre();
        double hx = ac != null ? ac.x : home.getX() + 0.5, hy = ac != null ? ac.y + 30 : home.getY(), hz = ac != null ? ac.z : home.getZ() + 0.5;
        double[] w = LeviathanFlight.pickWaypoint(new java.util.Random(random.nextLong()), cx, cy, cz, hx, hy, hz);
        waypoint = new Vec3(w[0], w[1], w[2]);
    }

    private void jaw() {
        float target = 0F;
        if (mouthForced >= 0F) target = mouthForced;
        else {
            if (roarLeft > 0) { roarLeft--; target = 1F; }
            else if (--roarCooldown <= 0) {
                roarCooldown = 240 + random.nextInt(240);
                Player p = level().getNearestPlayer(this, 80.0);
                if (p != null && !p.isSpectator()) {
                    roarLeft = 50;
                    level().playSound(null, getX(), getY(), getZ(), WhaleSounds.CALL, SoundSource.HOSTILE, 6.0F, 0.5F);   // placeholder until the stage-3 sounds
                }
            }
        }
        float m = LeviathanFlight.jaw(mouth(), target);
        if (m != mouth()) entityData.set(MOUTH, m);
    }

    /** Free flight: no gravity, no ground friction; the steering above sets the velocity every tick. */
    @Override
    public void travel(Vec3 input) {
        move(MoverType.SELF, getDeltaMovement());
    }

    // ------------------------------------------------------------------------------------------ misc
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) { }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean causeFallDamage(double distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (home != null) { out.putInt("HomeX", home.getX()); out.putInt("HomeY", home.getY()); out.putInt("HomeZ", home.getZ()); out.putBoolean("HasHome", true); }
        if (clone) out.putBoolean("Clone", true);
        if (combatOn) out.putBoolean("CombatOn", true);
        out.putInt("Stage", stage);
        if (cine) out.putBoolean("Cine", true);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        clone = in.getBooleanOr("Clone", false);
        combatOn = in.getBooleanOr("CombatOn", false);
        cine = in.getBooleanOr("Cine", false);
        stage = in.getIntOr("Stage", in.getBooleanOr("Phase1Done", false) ? 5 : 4);
        if (in.getBooleanOr("HasHome", false)) home = new BlockPos(in.getIntOr("HomeX", 0), in.getIntOr("HomeY", 0), in.getIntOr("HomeZ", 0));
    }
}
