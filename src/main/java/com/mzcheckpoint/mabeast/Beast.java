package com.mzcheckpoint.mabeast;

import java.util.EnumSet;

import com.mzcheckpoint.RewindAware;
import com.mzcheckpoint.crystal.CrystalService;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * One entity class for the GeckoLib Mabeasts; behaviour follows {@link BeastKind.Temper}. The server decides a synced {@code mode} that the client only animates;
 * one-shot animations go through GeckoLib's triggerAnim. No behaviour here places or breaks blocks.
 */
public final class Beast extends Monster implements GeoEntity, RewindAware {
    public static final int M_NORMAL = 0, M_STALK = 1, M_ALERT = 2, M_REST = 3, M_EAT = 4, M_RUN = 5;
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);
    /** Snow Blight never leaves this distance from home while chasing. */
    private static final int LEASH = 24;
    /** Damage to the front that breaks the Feathered Mole's horn. */
    private static final float HORN = 20.0F;

    private final BeastKind kind;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private BlockPos home;
    private float hornDamage;
    private Vec3 flightDir = Vec3.ZERO;
    private int puffTicks, puffWait, airTicks;
    private int eatTicks, restTicks, alertTicks, retreatTicks, chaseTicks, bites, hungryAt = 2400;

    public Beast(EntityType<? extends Monster> type, Level level, BeastKind kind) {
        super(type, level);
        this.kind = kind;
        // registerGoals() runs inside the Mob constructor, before "kind" exists: the goals that depend on it are added here.
        if (!level.isClientSide()) addKindGoals();
    }

    public BeastKind kind() { return kind; }
    public int mode() { return entityData.get(MODE); }
    private void mode(int m) { if (mode() != m) entityData.set(MODE, m); }

    public static AttributeSupplier.Builder attributes(BeastKind k) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, k.health).add(Attributes.MOVEMENT_SPEED, k.speed)
            .add(Attributes.ATTACK_DAMAGE, k.damage).add(Attributes.ARMOR, k.armor).add(Attributes.KNOCKBACK_RESISTANCE, k.knockbackResistance)
            .add(Attributes.FOLLOW_RANGE, k.follow).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, M_NORMAL);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new MabeastGoals.AvoidPerimeter(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    private void addKindGoals() {
        BeastKind.Temper temper = kind.temper;
        // pack hunters: hurting one calls the others
        if (temper == BeastKind.Temper.HUNTER) targetSelector.addGoal(0, new HurtByTargetGoal(this).setAlertOthers());
        switch (temper) {
            case AMBUSH -> {
                goalSelector.addGoal(2, new Ambush());
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
                targetSelector.addGoal(3, new HungryHunt());
            }
            case PURSUIT, HUNTER -> {
                goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
                targetSelector.addGoal(2, kind == BeastKind.HUNGRY_HORSE_KING ? new Listener() : new NearestAttackableTargetGoal<>(this, Player.class, true));
                targetSelector.addGoal(3, new HungryHunt());
            }
            case TERRITORIAL -> {
                if (kind == BeastKind.SNOW_BLIGHT) goalSelector.addGoal(2, new ThrowSnow());
                goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
            }
            case CAMOUFLAGE -> goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
            case BURROW -> {
                goalSelector.addGoal(2, new Burrow());
                if (kind != BeastKind.SANDWORM) goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
                targetSelector.addGoal(2, kind == BeastKind.SANDWORM ? new Listener() : new NearestAttackableTargetGoal<>(this, Player.class, true));
            }
            case SWARM -> {                                               // the Great Rabbit is always hungry: anything alive will do
                goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
                targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Animal.class, true));
            }
            case STINGER -> {
                goalSelector.addGoal(2, new Needle());
                goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
                targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
            }
            case CARRIER -> goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));   // only hits back (HurtByTargetGoal)
            case PRESENCE -> { }
            case SKITTISH, FLYER, PUFF, BOMB -> {
                goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Wolgarm.class, 10.0F, 1.1, 1.4));
                if (temper == BeastKind.Temper.SKITTISH || temper == BeastKind.Temper.FLYER) {
                    goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 8.0F, 1.1, 1.4));
                    goalSelector.addGoal(3, new PanicGoal(this, 1.5));
                }
            }
        }
    }

    /** Borer mole: travels unseen under the ground (only dirt flies up) and bursts out next to its prey. No block changes. */
    private final class Burrow extends Goal {
        private int cooldown, time, warn;
        private Vec3 spot;
        Burrow() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (cooldown > 0) { cooldown--; return false; }
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && (kind == BeastKind.SANDWORM || distanceToSqr(t) > 36) && onGround();
        }
        @Override public boolean canContinueToUse() { return time < 100 && getTarget() != null && getTarget().isAlive() && (warn > 0 || hurtTime == 0); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { time = 0; warn = 0; setInvisible(true); sound("alert"); }
        @Override public void stop() {
            setInvisible(false);
            cooldown = 60;                                   // canUse is polled every other tick: about 6 s
        }
        @Override public void tick() {
            LivingEntity t = getTarget();
            if (t == null || !(level() instanceof ServerLevel sl)) return;
            time++;
            if (warn > 0) { telegraph(sl); return; }
            getNavigation().moveTo(t, 1.15);
            BlockState ground = level().getBlockState(blockPosition().below());
            if (!ground.isAir() && time % 2 == 0)
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 10, 0.4, 0.05, 0.4, 0.1);
            if (kind == BeastKind.SANDWORM) {                // comes out within reach of its mouth and marks where it will strike
                if (distanceToSqr(t) < 17 * 17) { warn = 1; spot = t.position(); getNavigation().stop(); setInvisible(false); triggerAnim("action", "rise"); sound("alert"); }
            } else if (distanceToSqr(t) < 7) {
                time = 100;
                setDeltaMovement(getDeltaMovement().x, 0.45, getDeltaMovement().z);
                doHurtTarget(sl, t);
            }
        }

        /** The worm rears up and a wide ring of sand marks the spot: whoever leaves it before the mouth comes down is not hit. */
        private void telegraph(ServerLevel sl) {
            time = 0;                                           // the warning does not run out of patience
            getNavigation().stop();
            float yaw = (float) (Mth.atan2(spot.z - getZ(), spot.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
            BlockState ground = level().getBlockState(BlockPos.containing(spot).below());
            if (!ground.isAir())
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), spot.x + Math.cos(a) * 5, spot.y + 0.1, spot.z + Math.sin(a) * 5, 3, 0.2, 0.05, 0.2, 0.05);
                }
            if (++warn == 34) { triggerAnim("action", "attack"); sound("attack"); }
            if (warn < 48) return;                               // the mouth lands here
            time = 100;
            if (!ground.isAir()) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), spot.x, spot.y + 0.5, spot.z, 300, 3.0, 0.6, 3.0, 0.4);
            for (Player p : sl.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(5.0, 3.0, 5.0))) {
                if (p.isCreative() || p.isSpectator() || p.distanceToSqr(spot) > 30) continue;
                if (p.hurtServer(sl, damageSources().mobAttack(Beast.this), (float) kind.damage)) p.push(0, 0.8, 0);
                p.hurtMarked = true;
            }
        }
    }

    /** Crimson Scorpion: locks a point, traces the line of light for a second and a half, then the needle arrives. Moving away avoids it. */
    private final class Needle extends Goal {
        private int time, cooldown;
        private Vec3 spot;
        Needle() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (cooldown > 0) { cooldown--; return false; }
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && distanceToSqr(t) > 64 && hasLineOfSight(t);
        }
        @Override public boolean canContinueToUse() { return time < 30 && getTarget() != null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { time = 0; spot = null; getNavigation().stop(); sound("alert"); }
        @Override public void stop() { cooldown = 50; }
        @Override public void tick() {
            LivingEntity t = getTarget();
            if (t == null || !(level() instanceof ServerLevel sl)) return;
            getLookControl().setLookAt(t, 60, 30);
            if (++time <= 14) spot = t.position().add(0, t.getBbHeight() * 0.5, 0);
            if (spot == null) return;
            Vec3 from = position().add(0, getBbHeight() * 1.5, 0);
            for (int i = 1; i <= 20; i++) {
                Vec3 p = from.lerp(spot, i / 20.0);
                sl.sendParticles(time < 28 ? ParticleTypes.CRIT : ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
            if (time == 28) {
                triggerAnim("action", "attack");
                sound("attack");
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(spot, spot).inflate(1.5))) {
                    if (e instanceof Beast || !e.hurtServer(sl, damageSources().mobAttack(Beast.this), (float) kind.damage)) continue;
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), Beast.this);
                }
            }
        }
    }

    /** Great Rabbit: the swarm keeps dividing while it has prey, never past its cap nearby. */
    private void swarm(ServerLevel sl, LivingEntity t) {
        if (t == null || tickCount % 100 != 0 || random.nextInt(3) != 0) return;
        if (sl.getEntitiesOfClass(Beast.class, getBoundingBox().inflate(48), b -> b.kind() == BeastKind.GREAT_RABBIT).size() >= kind.cap) return;
        if (!(getType().create(sl, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED) instanceof Beast b)) return;
        b.setPos(getX() + random.nextDouble() - 0.5, getY(), getZ() + random.nextDouble() - 0.5);
        if (sl.addFreshEntity(b)) sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.3, getZ(), 8, 0.2, 0.2, 0.2, 0.02);
    }

    /** Black Serpent: nobody sees it. It drags itself along, poisons whoever is near and leaves after three minutes. No block is changed. */
    private void presence(ServerLevel sl) {
        setInvisible(true);
        if (tickCount > 3600) { discard(); return; }
        if (tickCount % 3 == 0) sl.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.1, getZ(), 2, 0.8, 0.05, 0.8, 0.0);
        if (tickCount % 20 == 0) sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.3, getZ(), 12, 2.5, 0.2, 2.5, 0.0);
        if (tickCount % 40 != 0) return;
        for (Player p : sl.getEntitiesOfClass(Player.class, getBoundingBox().inflate(8.0, 3.0, 8.0))) {
            if (p.isCreative() || p.isSpectator()) continue;
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1), this);
            if (distanceToSqr(p) < 16) p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0), this);
        }
    }

    /** Eyeless beasts hunt by vibration: a crouching player is only noticed when very close. No line of sight needed. */
    private final class Listener extends NearestAttackableTargetGoal<Player> {
        Listener() { super(Beast.this, Player.class, false); }
        @Override public boolean canUse() { return super.canUse() && target != null && (!target.isShiftKeyDown() || distanceToSqr(target) < 16); }
    }

    /** Predators hunt farm and wild animals only when hungry. */
    private final class HungryHunt extends NearestAttackableTargetGoal<Animal> {
        HungryHunt() { super(Beast.this, Animal.class, true); }
        @Override public boolean canUse() { return tickCount >= hungryAt && super.canUse(); }
    }

    /** Guiltylowe: creeps while unwatched, freezes when looked at, pounces up close, strikes once and pulls away. */
    private final class Ambush extends Goal {
        private int cooldown, patience;
        Ambush() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { patience = 0; }
        @Override public void stop() { getNavigation().stop(); }

        @Override public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30, 30);
            double d = distanceTo(t);
            if (cooldown > 0) cooldown--;
            if (retreatTicks > 0) {
                mode(M_RUN);
                if (getNavigation().isDone()) {
                    Vec3 away = position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(10).add(position());
                    getNavigation().moveTo(away.x, away.y, away.z, 1.35);
                }
                return;
            }
            boolean watched = t instanceof Player p && watches(p);
            boolean exposed = d < 4.0 || hurtTime > 0 || patience > 300;        // cornered, wounded or tired of waiting: open fight
            if (!exposed && d > 7.0) {
                mode(M_STALK);
                patience++;
                if (watched) getNavigation().stop(); else getNavigation().moveTo(t, 0.55);
                return;
            }
            if (cooldown == 0 && d <= 7.0 && d > 3.0 && onGround() && hasLineOfSight(t)) {
                Vec3 v = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.95);
                setDeltaMovement(v.x, 0.45, v.z);
                triggerAnim("action", "attack");
                sound("attack");
                cooldown = 40;
                return;
            }
            mode(M_RUN);
            getNavigation().moveTo(t, 1.25);
            if (isWithinMeleeAttackRange(t) && cooldown <= 25 && level() instanceof ServerLevel sl) {
                doHurtTarget(sl, t);
                cooldown = 40;
                retreatTicks = 60;
                patience = 0;
                getNavigation().stop();
            }
        }

        private boolean watches(Player p) {
            Vec3 to = getEyePosition().subtract(p.getEyePosition()).normalize();
            return p.getViewVector(1.0F).dot(to) > 0.8 && p.hasLineOfSight(Beast.this);
        }
    }

    /** Snow Blight: scoops snow and lobs it at a spot; the spot is telegraphed, so stepping out of it avoids the hit. */
    private final class ThrowSnow extends Goal {
        private int time, cooldown;
        private Vec3 from, to;
        ThrowSnow() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            LivingEntity t = getTarget();
            if (cooldown > 0) { cooldown--; return false; }
            return t != null && t.isAlive() && distanceToSqr(t) > 49 && distanceToSqr(t) < 484 && hasLineOfSight(t);
        }
        @Override public boolean canContinueToUse() { return time < 36 && getTarget() != null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { time = 0; getNavigation().stop(); triggerAnim("action", "throw"); sound("throw"); }
        @Override public void stop() { cooldown = 60 + random.nextInt(30); }      // canUse is polled every other tick: 6-9 s

        @Override public void tick() {
            LivingEntity t = getTarget();
            if (t == null || !(level() instanceof ServerLevel sl)) return;
            time++;
            if (time <= 18) {
                getLookControl().setLookAt(t, 60, 30);
                from = position().add(0, getBbHeight() * 0.9, 0);
                to = t.position();
                return;
            }
            if (to == null) return;
            float a = (time - 18) / 16.0F;
            if (time < 34) {
                Vec3 p = from.lerp(to, a).add(0, Mth.sin(a * Mth.PI) * 2.5, 0);
                sl.sendParticles(ParticleTypes.ITEM_SNOWBALL, p.x, p.y, p.z, 14, 0.35, 0.35, 0.35, 0.02);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, to.x, to.y + 0.1, to.z, 6, 0.9, 0.05, 0.9, 0.0);
            } else if (time == 34) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE, to.x, to.y + 0.3, to.z, 80, 1.0, 0.6, 1.0, 0.08);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().move(to.subtract(position())).inflate(0.5, 0, 0.5))) {
                    if (e instanceof Beast || e.distanceToSqr(to) > 4.0) continue;
                    e.hurtServer(sl, damageSources().mobAttack(Beast.this), 6.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), Beast.this);
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (home == null) home = blockPosition();
        if (kind == BeastKind.SWAMP_TOAD || kind == BeastKind.RIVER_BITER || kind == BeastKind.LAKE_TURTLE) setAirSupply(getMaxAirSupply());   // amphibians
        if (kind == BeastKind.CLIFF_STALKER) resetFallDistance();
        LivingEntity t = getTarget();
        if (kind == BeastKind.HUNGRY_HORSE_KING && tickCount % 20 == 0 && getHealth() < getMaxHealth() && !isOnFire()) heal(2.0F);
        if (kind == BeastKind.HUNGRY_HORSE_KING && tickCount % 4 == 0) sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.4, getZ(), 2, 2.2, 0.5, 2.2, 0.0);   // small fires around it
        if (retreatTicks > 0) retreatTicks--;
        if (t != null && !t.isAlive()) {                                  // the kill feeds it
            if (t instanceof Animal) hungryAt = tickCount + 6000;
            eatTicks = 100;
            setTarget(null);
            t = null;
        }
        if (t != null) { restTicks = 0; eatTicks = 0; }
        switch (kind.temper) {
            case PURSUIT -> {                                             // gives up a chase that leads nowhere
                chaseTicks = t == null ? 0 : chaseTicks + 1;
                if (t != null && (chaseTicks > 900 || distanceToSqr(t) > 1600)) { setTarget(null); t = null; }
            }
            case TERRITORIAL -> territory(sl, t);
            case CAMOUFLAGE -> camouflage(sl, t);
            case PUFF, BOMB -> puff(sl);
            case FLYER -> fly(sl);
            case SWARM -> swarm(sl, t);
            case PRESENCE -> presence(sl);
            default -> { }
        }
        if (t != null) {
            if (kind.temper != BeastKind.Temper.AMBUSH) mode(M_RUN);
        } else if (eatTicks > 0) {
            eatTicks--;
            getNavigation().stop();
            mode(M_EAT);
        } else if (alertTicks > 0 || puffTicks > 0) {
            mode(M_ALERT);
        } else if (kind.temper == BeastKind.Temper.CAMOUFLAGE) {
            getNavigation().stop();
            mode(M_STALK);
        } else if (airTicks > 0 || kind.harmless() && getNavigation().isInProgress() && getDeltaMovement().horizontalDistanceSqr() > 0.012) {
            mode(M_RUN);
        } else {
            if (restTicks > 0) restTicks--;
            else if (tickCount % 100 == 0 && getNavigation().isDone() && random.nextInt(4) == 0) restTicks = 200 + random.nextInt(200);
            if (restTicks > 0) getNavigation().stop();
            mode(restTicks > 0 ? M_REST : M_NORMAL);
        }
    }

    /** Stays curled among the flowers until somebody comes close. */
    private void camouflage(ServerLevel sl, LivingEntity t) {
        if (t != null) { if (distanceToSqr(t) > 400) setTarget(null); return; }
        if (tickCount % 10 != 0) return;
        Player p = sl.getNearestPlayer(getX(), getY(), getZ(), 5.0, true);
        if (p != null && hasLineOfSight(p)) setTarget(p);
    }

    /** Possum: inflates as a warning and bursts with air (small damage, pushes away). Benescy: hisses and explodes; stepping back calms it. No block is ever touched. */
    private void puff(ServerLevel sl) {
        boolean bomb = kind.temper == BeastKind.Temper.BOMB;
        if (puffWait > 0) { puffWait--; return; }
        Player p = sl.getNearestPlayer(getX(), getY(), getZ(), 7.0, true);
        if (puffTicks == 0) {
            if (p != null && distanceToSqr(p) < 16 && hasLineOfSight(p)) { puffTicks = 1; sound("alert"); }
            return;
        }
        if (p == null || distanceToSqr(p) > 36) { puffTicks = 0; return; }
        getNavigation().stop();
        getLookControl().setLookAt(p, 30, 30);
        if (bomb) sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.9, getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        if (++puffTicks < 40) return;
        puffTicks = 0;
        puffWait = 100;
        double radius = bomb ? 3.0 : 2.5;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius))) {
            if (e == this || e instanceof Beast || e.distanceToSqr(this) > radius * radius) continue;
            e.hurtServer(sl, damageSources().mobAttack(this), (float) kind.damage);
            e.knockback(bomb ? 1.0 : 0.8, getX() - e.getX(), getZ() - e.getZ());
        }
        sl.sendParticles(bomb ? ParticleTypes.EXPLOSION : ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), bomb ? 4 : 30, 0.6, 0.4, 0.6, 0.05);
        sound("attack");
        if (bomb) discard();
    }

    /** Short flights: flaps away from a close player or after being hurt, then glides down. */
    private void fly(ServerLevel sl) {
        if (airTicks == 0 && tickCount % 5 == 0) {
            Player p = sl.getNearestPlayer(getX(), getY(), getZ(), 9.0, true);
            if (hurtTime > 0 || p != null && hasLineOfSight(p)) {
                airTicks = 60;
                Vec3 from = p != null ? p.position() : position().subtract(getViewVector(1.0F));
                flightDir = position().subtract(from).multiply(1, 0, 1).normalize();
                sound("alert");
            }
        }
        Vec3 v = getDeltaMovement();
        if (airTicks > 0) {
            airTicks--;
            double up = airTicks > 30 && airTicks % 8 == 0 ? 0.32 : Math.max(v.y, -0.08);
            setDeltaMovement(flightDir.x * 0.32, up, flightDir.z * 0.32);
            setYRot((float) (Mth.atan2(flightDir.z, flightDir.x) * Mth.RAD_TO_DEG) - 90.0F);
            yBodyRot = getYRot();
        } else if (!onGround() && v.y < -0.08) setDeltaMovement(v.x, -0.08, v.z);
        resetFallDistance();
    }

    /** Warns first (chest beating), attacks whoever stays, and returns home. */
    private void territory(ServerLevel sl, LivingEntity t) {
        double fromHome = distanceToSqr(Vec3.atBottomCenterOf(home));
        if (t != null) {
            if (fromHome > (double) LEASH * LEASH) { setTarget(null); getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0); }
            return;
        }
        if (alertTicks > 0) alertTicks--;
        if (tickCount % 10 != 0) return;
        Player p = sl.getNearestPlayer(getX(), getY(), getZ(), 14.0, true);     // true: ignores creative and spectator
        if (p == null || !hasLineOfSight(p)) return;
        getLookControl().setLookAt(p, 60, 30);
        if (distanceToSqr(p) < 64 && fromHome <= (double) LEASH * LEASH) setTarget(p);
        else if (alertTicks == 0) { alertTicks = 120; getNavigation().stop(); sound("alert"); }
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && kind != null && kind.harmless()) return;
        if (target instanceof Animal a && a.hasCustomName()) return;          // never a named animal
        boolean had = getTarget() != null;
        super.setTarget(target);
        if (!had && target != null && !level().isClientSide() && kind.temper != BeastKind.Temper.AMBUSH) sound("alert");
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        String anim = "attack";
        if (kind == BeastKind.ORTHRUS) {                                      // left head, right head, then the claw
            anim = switch (bites++ % 3) { case 1 -> "attack2"; case 2 -> "attack3"; default -> "attack"; };
            if (hit && anim.equals("attack3") && target instanceof LivingEntity le) le.knockback(1.2, getX() - le.getX(), getZ() - le.getZ());
        }
        if (hit && kind == BeastKind.CRIMSON_SCORPION && target instanceof LivingEntity stung) stung.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), this);
        if (hit && (kind == BeastKind.EMBER_SALAMANDER || kind == BeastKind.HUNGRY_HORSE_KING)) target.igniteForSeconds(4.0F);
        triggerAnim("action", anim);
        sound("attack");
        chaseTicks = 0;
        return hit;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (kind == BeastKind.BLACK_SERPENT && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;   // it cannot be fought
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isAlive() && kind == BeastKind.FEATHERED_MOLE && source.getEntity() instanceof LivingEntity a && inFront(a)) {
            hornDamage += amount;                              // its head is mostly horn: when the horn breaks, it dies
            if (hornDamage >= HORN) {
                sound("alert");
                level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.0, getZ(), 30, 0.4, 0.4, 0.4, 0.3);
                invulnerableTime = 0;
                super.hurtServer(level, source, getMaxHealth() * 4);
            }
        }
        if (hurt && isAlive()) {
            triggerAnim("action", "hurt");
            restTicks = 0; eatTicks = 0; alertTicks = 0;
        }
        return hurt;
    }

    private boolean inFront(LivingEntity a) {
        Vec3 to = a.position().subtract(position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, yBodyRot).dot(to) > 0.7;
    }

    // ---- animation -------------------------------------------------------------------------------------
    private RawAnimation loop(String state) { return RawAnimation.begin().thenLoop("animation." + kind.id + "." + state); }
    private RawAnimation once(String state) { return RawAnimation.begin().thenPlay("animation." + kind.id + "." + state); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Beast>("body", 5, test -> {
            Beast b = test.animatable();
            if (b.isDeadOrDying()) return test.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + kind.id + ".death"));
            float speed = 1.0F;
            String state = switch (b.mode()) {
                case M_REST -> "rest";
                case M_EAT -> "eat";
                case M_ALERT -> "alert";
                case M_STALK -> test.isMoving() ? "walk" : "stalk";
                case M_RUN -> test.isMoving() ? "run" : "idle";
                default -> test.isMoving() ? "walk" : "idle";
            };
            if (state.equals("stalk") && kind.temper != BeastKind.Temper.AMBUSH && kind.temper != BeastKind.Temper.CAMOUFLAGE) state = "idle";
            if (state.equals("walk")) speed = Mth.clamp(0.6F + b.walkAnimation.speed() * 1.2F, 0.6F, 1.5F);
            test.setControllerSpeed(speed);
            return test.setAndContinue(loop(state));
        }));
        AnimationController<Beast> action = new AnimationController<>("action", 3, test -> PlayState.STOP);
        action.triggerableAnim("attack", once("attack"));
        action.triggerableAnim("hurt", once("hurt"));
        if (kind == BeastKind.ORTHRUS) { action.triggerableAnim("attack2", once("attack2")); action.triggerableAnim("attack3", once("attack3")); }
        if (kind == BeastKind.SNOW_BLIGHT) action.triggerableAnim("throw", once("throw"));
        if (kind == BeastKind.SANDWORM) action.triggerableAnim("rise", once("rise"));
        controllers.add(action);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }

    // ---- sounds ----------------------------------------------------------------------------------------
    private void sound(String ev) {
        SoundEvent s = BeastService.sound(kind, ev);
        if (s != null && !level().isClientSide()) level().playSound(null, getX(), getY(), getZ(), s, getSoundSource(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
    }
    @Override protected SoundEvent getAmbientSound() { return mode() == M_STALK ? null : BeastService.sound(kind, "ambient"); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return BeastService.sound(kind, "hurt"); }
    @Override protected SoundEvent getDeathSound() { return BeastService.sound(kind, "death"); }
    @Override protected void playStepSound(BlockPos pos, BlockState state) {
        SoundEvent s = BeastService.sound(kind, "step");
        if (s != null) playSound(s, mode() == M_STALK ? 0.15F : 0.7F, 1.0F);
    }

    @Override public boolean onClimbable() { return kind == BeastKind.CAVE_SPIDER ? horizontalCollision : super.onClimbable(); }

    // ---- world rules -----------------------------------------------------------------------------------
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.EntitySpawnReason reason) {
        return CrystalService.spawnAllowed(level, reason, blockPosition()) && super.checkSpawnRules(level, reason);
    }
    @Override
    public void move(net.minecraft.world.entity.MoverType type, Vec3 movement) { super.move(type, MabeastGoals.keepOut((Mob) this, movement)); }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("HasHome", home != null);
        out.putFloat("HornDamage", hornDamage);
        if (home != null) { out.putInt("HomeX", home.getX()); out.putInt("HomeY", home.getY()); out.putInt("HomeZ", home.getZ()); }
    }
    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        hornDamage = in.getFloatOr("HornDamage", 0.0F);
        home = in.getBooleanOr("HasHome", false) ? new BlockPos(in.getIntOr("HomeX", 0), in.getIntOr("HomeY", 0), in.getIntOr("HomeZ", 0)) : null;
    }
    private record Rewound(BlockPos home, float horn) {}
    @Override public Object rewindState() { return new Rewound(home, hornDamage); }
    @Override public void restoreRewind(Object o) { if (o instanceof Rewound r) { home = r.home(); hornDamage = r.horn(); } }
}
