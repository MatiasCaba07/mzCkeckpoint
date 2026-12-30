package com.mzcheckpoint.mabeast;

import java.util.UUID;

import com.mzcheckpoint.mabeast.PackLogic.LeaderState;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wolgarm: black wolf-like Mabeast (~1 m), red eyes, yellow horn. Hunts in packs (lowest-UUID leader), notices players from farther the more Witch scent they carry
 * (scent 3+: follows their trail), flees when badly hurt or from a healthy Wagpig, and its bite "steals prana" (Hunger) when it is hungry.
 * v9 PACK_HUNT: one wolf of each pack is the LEADER (synced + saved flag; size x1.45 through minecraft:scale, so hitbox and render scale together with no model change).
 * The leader does not fight: OBSERVE (keeps 16-26 blocks away, repositions, howls for reinforcements) -> FLEE (player closer than 10) -> DESPERATE (cornered: x1.5 damage) and back
 * to OBSERVE once safe. His death makes every wolf of the pack RETREAT (flee, then controlled despawn out of sight). Rules: {@link PackLogic}; hunt/reinforcements: {@link PackHunt}.
 * UNVERIFIED APIs: SynchedEntityData.Builder#define, ValueInput/ValueOutput (put/get*), LivingEntity#die(DamageSource), Attributes.SCALE, AttributeInstance#addOrReplacePermanentModifier/
 * addTransientModifier/removeModifier(Identifier), AttributeModifier(Identifier,double,Operation), ServerLevel#getEntity(UUID), Monster#doHurtTarget(ServerLevel,Entity), AvoidEntityGoal(PathfinderMob,Class,float,double,double,Predicate), Monster.createMonsterAttributes,
 * Mob#getAmbientSound/getHurtSound/getDeathSound.
 */
public final class Wolgarm extends Monster implements com.mzcheckpoint.RewindAware {
    private static final int HUNGER_COOLDOWN = 2400;
    private static final EntityDataAccessor<Boolean> LEADER = SynchedEntityData.defineId(Wolgarm.class, EntityDataSerializers.BOOLEAN);
    private static final Identifier MOD_SCALE = Identifier.fromNamespaceAndPath("mzcheckpoint", "leader_scale"), MOD_HEALTH = Identifier.fromNamespaceAndPath("mzcheckpoint", "leader_health"),
        MOD_FURY = Identifier.fromNamespaceAndPath("mzcheckpoint", "leader_fury");
    private int lastFed = -HUNGER_COOLDOWN;
    private int answerAt, lastAlert = -200;

    // ---- pack state (saved: leader flag, pack id, retreat, reinforcement; transient: brain, counters)
    private UUID packId;
    private boolean retreating, reinforcement, traitsApplied;
    private int retreatTicks, hiddenTicks, leaderMissing, noRoute, close;
    private LeaderState brain = LeaderState.OBSERVE;

    public Wolgarm(EntityType<? extends Monster> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.MOVEMENT_SPEED, 0.33)
            .add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.FOLLOW_RANGE, 52.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LEADER, false); }

    // ---- accessors
    public boolean isLeader() { return entityData.get(LEADER); }
    public UUID packId() { return packId; }
    public boolean isRetreating() { return retreating; }
    public boolean isReinforcement() { return reinforcement; }
    public LeaderState brain() { return brain; }
    /** Leader: melee only when cornered. Everybody: never while retreating. */
    boolean canMelee() { return !retreating && (!isLeader() || brain == LeaderState.DESPERATE); }
    void escapeFailed() { noRoute++; }
    void escapeOk() { noRoute = 0; }

    public void joinPack(UUID id, boolean reinforcement) { packId = id; this.reinforcement = reinforcement; leaderMissing = 0; }

    // ---- leader traits: scale 1.45 (hitbox + render), +35% health; applied again after loading because the flag is what is authoritative
    void makeLeader() {
        entityData.set(LEADER, true);
        packId = getUUID();
        applyLeaderTraits(true);
    }

    void unmakeLeader() {
        entityData.set(LEADER, false);
        removeMod(Attributes.SCALE, MOD_SCALE); removeMod(Attributes.MAX_HEALTH, MOD_HEALTH);
        setFury(false); brain = LeaderState.OBSERVE; traitsApplied = false;
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }

    private void applyLeaderTraits(boolean heal) {
        AttributeInstance sc = getAttribute(Attributes.SCALE), hp = getAttribute(Attributes.MAX_HEALTH);
        if (sc != null) sc.addOrReplacePermanentModifier(new AttributeModifier(MOD_SCALE, PackLogic.LEADER_SCALE_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (hp != null) hp.addOrReplacePermanentModifier(new AttributeModifier(MOD_HEALTH, PackLogic.LEADER_HEALTH_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (heal) setHealth(getMaxHealth());
        traitsApplied = true;
    }

    private void removeMod(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, Identifier id) { AttributeInstance i = getAttribute(a); if (i != null) i.removeModifier(id); }

    private void setFury(boolean on) {
        AttributeInstance atk = getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk == null) return;
        atk.removeModifier(MOD_FURY);
        if (on) atk.addTransientModifier(new AttributeModifier(MOD_FURY, PackLogic.FURY_DAMAGE_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    // ---- Return by Death (M3): the pack comes back exactly as it was at the checkpoint (a dead leader returns AS leader)
    private record RewindState(boolean leader, UUID pack, boolean retreating, boolean reinforcement) {}

    @Override public Object rewindState() { return new RewindState(isLeader(), packId, retreating, reinforcement); }

    @Override
    public void restoreRewind(Object o) {
        if (!(o instanceof RewindState s)) return;
        if (s.leader() && !isLeader()) { entityData.set(LEADER, true); applyLeaderTraits(false); }
        else if (!s.leader() && isLeader()) unmakeLeader();
        packId = s.pack(); retreating = s.retreating(); reinforcement = s.reinforcement(); leaderMissing = 0;
        brain = LeaderState.OBSERVE; setFury(false);
    }

    // ---- persistence
    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("PackLeader", isLeader());
        out.putString("PackId", packId == null ? "" : packId.toString());
        out.putBoolean("PackRetreat", retreating);
        out.putBoolean("PackReinforcement", reinforcement);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(LEADER, in.getBooleanOr("PackLeader", false));
        String p = in.getStringOr("PackId", "");
        try { packId = p.isEmpty() ? null : UUID.fromString(p); } catch (IllegalArgumentException e) { packId = null; }
        retreating = in.getBooleanOr("PackRetreat", false);
        reinforcement = in.getBooleanOr("PackReinforcement", false);
        if (isLeader()) applyLeaderTraits(false);
    }

    // ---- goals
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new MabeastGoals.AvoidPerimeter(this));                                                                               // crystal perimeters
        goalSelector.addGoal(1, new MabeastGoals.PackRetreat(this));                                     // v9: the pack flees after its leader dies
        goalSelector.addGoal(1, new MabeastGoals.LeaderCommand(this));                                   // v9: leader observes / flees (not desperate)
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 12.0F, 1.1, 1.5, e -> getHealth() < getMaxHealth() * 0.35F));   // badly hurt: flee
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Wagpig.class, 7.0F, 1.0, 1.2));                                                                              // wolves keep away from the rock pigs
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true) {
            @Override public boolean canUse() { return canMelee() && super.canUse(); }
            @Override public boolean canContinueToUse() { return canMelee() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(4, new MabeastGoals.Pack(this));
        goalSelector.addGoal(5, new MabeastGoals.FollowScent(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8) { @Override public boolean canUse() { return !retreating && super.canUse(); } });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) { @Override public boolean canUse() { return !retreating && super.canUse(); } });
        targetSelector.addGoal(2, new MabeastGoals.NoticePlayer(this, MabeastRules::wolgarmDetect, false));
        targetSelector.addGoal(5, new com.mzcheckpoint.fauna.WolgarmPrey(this));                       // fauna: hunts deer, hares and partridges when no player is near
    }

    // ---- server-side pack logic
    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl && !isRemoved() && isAlive()) serverPackTick(sl);
        answerTick();                                                                // audio: answer to the leader's howl
    }

    private void serverPackTick(ServerLevel sl) {
        if (isLeader() && !traitsApplied) applyLeaderTraits(false);
        if (tickCount % 100 == 7) CurseService.casterSeen(this);                    // curses stay bound to a living caster
        if (retreating) { if (tickCount % 5 == 0) retreatTick(sl); return; }
        int phase = (tickCount + getId()) % 20;
        if (phase == 0) maintainPack(sl);
        if (isLeader()) { if (tickCount % 5 == 0) leaderBrain(sl); }
        else if (packId != null && phase == 10 && getTarget() instanceof Player p && distanceTo(p) <= PackLogic.ENGAGE_DISTANCE) PackHunt.engage(sl, this, p);   // real hostility starts the hunt
    }

    /** Election / membership / uniqueness of the leader (every second). */
    private void maintainPack(ServerLevel sl) {
        if (packId == null) {
            java.util.List<Wolgarm> near = sl.getEntitiesOfClass(Wolgarm.class, getBoundingBox().inflate(24), w -> w != this && w.isAlive() && !w.retreating);
            Wolgarm lead = null; java.util.List<UUID> free = new java.util.ArrayList<>();
            for (Wolgarm w : near) { if (w.isLeader() && w.packId != null) lead = w; else if (w.packId == null) free.add(w.getUUID()); }
            switch (PackLogic.elect(getUUID(), lead != null, free)) {
                case JOIN -> joinPack(lead.packId, false);
                case BECOME_LEADER -> makeLeader();
                default -> { }
            }
        } else if (!isLeader()) {
            net.minecraft.world.entity.Entity l = sl.getEntity(packId);
            if (l instanceof Wolgarm w && w.isAlive() && w.isLeader()) leaderMissing = 0;
            else if ((leaderMissing += 20) >= PackLogic.LEADER_MISSING_TICKS) { packId = null; reinforcement = false; leaderMissing = 0; }   // leader gone (unloaded/despawned): forget the pack
        } else {
            java.util.List<UUID> others = new java.util.ArrayList<>();
            for (Wolgarm w : sl.getEntitiesOfClass(Wolgarm.class, getBoundingBox().inflate(40), w -> w != this && w.isAlive() && w.isLeader() && !w.retreating)) others.add(w.getUUID());
            if (PackLogic.mustAbdicate(getUUID(), others)) {                                   // two leaders (reload / rewind recreation): the higher UUID steps down and joins the other
                unmakeLeader();
                for (Wolgarm w : sl.getEntitiesOfClass(Wolgarm.class, getBoundingBox().inflate(40), w -> w != this && w.isAlive() && w.isLeader() && !w.retreating))
                    if (w.getUUID().compareTo(getUUID()) < 0) { joinPack(w.packId, false); break; }
                if (packId == getUUID()) packId = null;
            }
        }
    }

    /** The player the leader is watching: the hunt's player, else his own target. */
    Player huntPlayer() {
        if (!(level() instanceof ServerLevel sl)) return null;
        Player p = PackHunt.playerOf(sl, packId);
        return p != null ? p : (getTarget() instanceof Player t && t.isAlive() && !t.isCreative() && !t.isSpectator() ? t : null);
    }

    /** OBSERVE / FLEE / DESPERATE (the movement itself is {@link MabeastGoals.LeaderCommand}; melee is the normal goal, gated by {@link #canMelee()}). Being hit never changes the state. */
    private void leaderBrain(ServerLevel sl) {
        Player pl = huntPlayer();
        if (pl == null || retreating) { if (brain != LeaderState.OBSERVE) enter(LeaderState.OBSERVE, null); return; }
        double d = distanceTo(pl);
        if (brain == LeaderState.FLEE && d < PackLogic.FLEE_TRIGGER * 0.6) close += 5; else if (d >= PackLogic.FLEE_TRIGGER) close = Math.max(0, close - 5);
        boolean route = brain == LeaderState.DESPERATE && d >= PackLogic.SAFE_DISTANCE && MabeastGoals.escapePath(this, pl.position(), PackLogic.FLEE_MIN, PackLogic.FLEE_MAX) != null;
        LeaderState n = PackLogic.next(brain, d, noRoute, close, route);
        if (n != brain) enter(n, pl);
    }

    private void enter(LeaderState n, Player pl) {
        LeaderState old = brain; brain = n; noRoute = 0; close = 0;
        getNavigation().stop();
        if (n == LeaderState.DESPERATE) {
            setFury(true);
            if (pl != null) setTarget(pl);
            if (level() instanceof ServerLevel sl) sl.playSound(null, blockPosition(), MabeastSounds.WOLGARM_HURT, SoundSource.HOSTILE, 2.0F, 0.6F);   // cornered: a furious cry
        } else if (old == LeaderState.DESPERATE) setFury(false);
    }

    /** Called by {@link PackHunt#onLeaderDeath}: stop fighting, forget the player, run away (normal navigation) until out of sight, then despawn. */
    void startRetreat() {
        retreating = true; retreatTicks = 0; hiddenTicks = 0;
        setFury(false); brain = LeaderState.OBSERVE;
        setTarget(null); setLastHurtByMob(null); getNavigation().stop();
    }

    private void retreatTick(ServerLevel sl) {
        retreatTicks += 5;
        double nearest = Double.MAX_VALUE; boolean seen = false;
        for (Player p : sl.players()) {
            if (p.isSpectator()) continue;
            nearest = Math.min(nearest, distanceTo(p));
            if (p.hasLineOfSight(this)) seen = true;
        }
        hiddenTicks = (nearest >= PackLogic.RETREAT_DISTANCE && !seen) ? hiddenTicks + 5 : 0;
        if (PackLogic.mayDespawn(nearest, seen, hiddenTicks) || (retreatTicks > PackLogic.RETREAT_MAX_TICKS && nearest >= PackLogic.RETREAT_DISTANCE && !seen)) { if (!CurseService.isCaster(getUUID())) discard(); }
    }

    /** A leader in a live hunt never despawns for being far/idle (the hunt ends by itself if it is abandoned). */
    @Override public boolean removeWhenFarAway(double d) { return !(isLeader() && PackHunt.active(packId)) && !CurseService.isCaster(getUUID()) && super.removeWhenFarAway(d); }

    /** Leader death (any cause: player, mob, void): every wolf of his pack retreats; reinforcements stop. */
    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (isLeader() && level() instanceof ServerLevel sl) PackHunt.onLeaderDeath(sl, this);
        if (level() instanceof ServerLevel) CurseService.casterDied(this);
    }

    /** Hungry = has not bitten for a while; the curse (Hunger) is only cast then. */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) { MabeastSounds.play(this, MabeastSounds.WOLGARM_ATTACK, 1.0F); swing(net.minecraft.world.InteractionHand.MAIN_HAND); }   // drives the bite animation on the client
        // Canon: the bite leaves a curse bound to this wolf (CurseService); it only breaks when the caster dies.
        if (hit && target instanceof net.minecraft.server.level.ServerPlayer sp && tickCount - lastFed >= HUNGER_COOLDOWN) {
            lastFed = tickCount;
            CurseService.bite(sp, this);
        }
        return hit;
    }

    /** Calm: breathing. Alerted (just found a target): warning bark. Chasing: growl. Now and then the pack LEADER howls (muffled if no player is near) and the others answer. */
    @Override protected SoundEvent getAmbientSound() {
        if (getTarget() != null) return MabeastSounds.WOLGARM_GROWL;
        if (getRandom().nextInt(12) == 0 && MabeastGoals.packLeader(this) == this) {
            if (!level().isClientSide()) callPack();
            return level().getNearestPlayer(this, 28.0) == null ? MabeastSounds.WOLGARM_HOWL_FAR : MabeastSounds.WOLGARM_HOWL;
        }
        return MabeastSounds.WOLGARM_AMBIENT;
    }

    /** Other Wolgarms within 40 blocks answer the leader's howl after a short random delay (about 60% of them). */
    private void callPack() {
        for (Wolgarm w : level().getEntitiesOfClass(Wolgarm.class, getBoundingBox().inflate(40.0), o -> o != this && o.isAlive()))
            if (getRandom().nextInt(10) < 6) w.answerAt = w.tickCount + 25 + getRandom().nextInt(45);
    }

    /** Sounds only: the answer to a howl (called from {@link #tick()}). */
    private void answerTick() {
        if (level().isClientSide() || answerAt == 0 || tickCount < answerAt) return;
        answerAt = 0;
        MabeastSounds.play(this, level().getNearestPlayer(this, 28.0) == null ? MabeastSounds.WOLGARM_HOWL_FAR : MabeastSounds.WOLGARM_HOWL_ANSWER, 1.0F);
    }

    /** Warning bark the first time it finds a target (not more than once every 5 s). */
    @Override
    public void setTarget(LivingEntity target) {
        boolean had = getTarget() != null;
        super.setTarget(target);
        if (!had && target != null && tickCount - lastAlert >= 100) {
            lastAlert = tickCount;
            MabeastSounds.play(this, MabeastSounds.WOLGARM_ALERT, 0.9F);
        }
    }

    /** Replaces the vanilla step sound: soft paws when walking, harder claws when running, and a rustle when moving through plants. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        boolean run = MabeastSounds.running(this);
        MabeastSounds.play(this, run ? MabeastSounds.WOLGARM_STEP_RUN : MabeastSounds.WOLGARM_STEP_WALK, run ? 0.8F : 0.5F);
        BlockPos up = pos.above();
        BlockState above = level().getBlockState(up);
        if (!above.isAir() && above.getCollisionShape(level(), up).isEmpty() && getRandom().nextBoolean())
            MabeastSounds.play(this, MabeastSounds.WOLGARM_BRUSH, 0.45F);
    }

    /** Crystal perimeters: no automatic spawn inside an active perimeter (UNVERIFIED API: Mob#checkSpawnRules(LevelAccessor,EntitySpawnReason), EntitySpawnReason constants). */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.EntitySpawnReason reason) {
        return com.mzcheckpoint.crystal.CrystalService.spawnAllowed(level, reason, blockPosition()) && super.checkSpawnRules(level, reason);
    }

    /** Crystal perimeters: this mob can never step into an active perimeter (UNVERIFIED API: Entity#move(MoverType,Vec3)). */
    @Override
    public void move(net.minecraft.world.entity.MoverType type, net.minecraft.world.phys.Vec3 movement) { super.move(type, MabeastGoals.keepOut(this, movement)); }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return MabeastSounds.WOLGARM_HURT; }
    @Override protected SoundEvent getDeathSound() { return MabeastSounds.WOLGARM_DEATH; }
}
