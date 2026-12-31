package com.mzcheckpoint.fauna;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mzcheckpoint.RewindAware;
import com.mzcheckpoint.mabeast.BlackWingedRat;
import com.mzcheckpoint.mabeast.Wolgarm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * One class for every fauna species: what differs is {@link Species} (data) and the goal set chosen in {@link #registerGoals} (behaviour). Every animal carries
 * its own needs (hunger), its fear, its territory centre ({@link #home}), a fixed personality (boldness, from its UUID) and, when the species allows it, trust and
 * a bond with ONE owner. Everything that matters is saved with the entity AND handed to Return by Death through {@link RewindAware} (the rewind re-creates
 * mobs from scratch, so anything not in {@link State} would be lost: bond, trust, hunger, territory, age).
 * UNVERIFIED APIs (no Minecraft jars here): Animal#mobInteract/isFood/getBreedOffspring/setInLove(null), AgeableMob#setBaby/setAge/getAge, Entity#hurtServer,
 * SynchedEntityData builder, Mob#doHurtTarget(ServerLevel,Entity).
 */
public final class FaunaEntity extends Animal implements RewindAware, GeoEntity {
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(FaunaEntity.class, EntityDataSerializers.INT);
    /** What the body is doing, for the animation only (synced): idle, head down (grazing/sniffing), resting, alert/warning, sitting (ordered to stay), running (fleeing or chasing). */
    private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(FaunaEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int M_IDLE = 0, M_HEAD_DOWN = 1, M_REST = 2, M_ALERT = 3, M_SIT = 4, M_RUN = 5;

    public final Species species;
    int hunger = 20, trust = 0, fear = 0, forageFails = 0;
    UUID trustWith, owner;
    boolean stay;
    /** Ambient dragons of the cities (see AmbientDragons): never target anyone, never warn, never fight back. Saved and handed to Return by Death. */
    boolean passive;
    BlockPos home;
    private int nextTrust, nextBreed, nextEgg, nextScout, runUntil;
    /** Client-only render smoothing of the head (see FaunaClient.FaunaRenderer#addRenderData); never read or saved on the server. */
    public float smoothYaw, smoothPitch; public long smoothAt;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Everything Return by Death must give back (immutable). */
    public record State(int hunger, int trust, UUID trustWith, UUID owner, boolean stay, BlockPos home, int age, boolean saddled, boolean passive) {}

    public FaunaEntity(EntityType<? extends Animal> type, Level level, Species species) {
        super(type, level);
        this.species = species;
        this.hunger = 10 + (int) (boldness() * 30);
    }

    public static AttributeSupplier.Builder attributes(Species sp) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, sp.health).add(Attributes.MOVEMENT_SPEED, sp.speed).add(Attributes.ATTACK_DAMAGE, Math.max(0.0, sp.damage))
            .add(Attributes.FOLLOW_RANGE, 28.0).add(Attributes.ARMOR, sp.isDragon() ? 6.0 : 0.0).add(Attributes.KNOCKBACK_RESISTANCE, sp.isDragon() ? 0.6 : 0.0)
            .add(Attributes.ATTACK_KNOCKBACK, sp.isDragon() ? 1.2 : 0.0)
            .add(Attributes.STEP_HEIGHT, sp.isDragon() ? 1.1 : 0.6);
    }

    private static Species speciesFor(EntityType<?> t) { return Species.of(BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath()); }

    // ---- personality
    /** 0..1, fixed for the individual (derived from its UUID, which survives Return by Death): low = shy, high = bold. */
    public double boldness() { return ((getUUID().getLeastSignificantBits() >>> 7) & 255L) / 255.0; }
    public int mode() { return entityData.get(MODE); }
    void setMode(int m) {
        if (mode() == m) return;
        entityData.set(MODE, m);
        if (m == M_ALERT) voice(FaunaSounds.Ev.ALERT, 1.0F);
    }
    public boolean bonded() { return owner != null; }
    public UUID owner() { return owner; }
    public boolean saddled() { return entityData.get(SADDLED); }
    public boolean passive() { return passive; }
    /** Server only: puts a saddle on it (city dragons that carry a guard). */
    public void equipSaddle() { entityData.set(SADDLED, true); }
    /** Server only: makes it a calm, persistent city animal (no target ever, no territory warning). */
    public void makePassive() { passive = true; setTarget(null); }
    @Override public void setTarget(LivingEntity t) { super.setTarget(passive ? null : t); }   // Mob#setTarget(LivingEntity), public; also stops DefendOwner/HurtByTarget
    public boolean sitting() { return stay && owner != null; }
    public int trust() { return trust; }
    public int hunger() { return hunger; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MODE, M_IDLE);
        b.define(SADDLED, false);
    }

    // ---- goals: the behaviour of each species
    @Override
    protected void registerGoals() {
        Species sp = speciesFor(getType());                          // registerGoals runs inside Mob's constructor, before the 'species' field is assigned
        goalSelector.addGoal(0, new FloatGoal(this));
        if (sp.temper != Species.Temper.TERRITORIAL) goalSelector.addGoal(1, new PanicGoal(this, sp.temper == Species.Temper.PREDATOR ? 1.3 : 1.6) { @Override public boolean canUse() { return !bonded() && super.canUse(); } @Override public void tick() { super.tick(); runUntil = tickCount + 10; } });
        // fear: the player (by distance that depends on trust, boldness, crouching), the Mabeasts, and the fauna that hunts this species
        if (!sp.isDragon()) {
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 24.0F, 1.1, 1.5, e -> e instanceof Player p && startled(p)) { @Override public void tick() { super.tick(); runUntil = tickCount + 10; } });
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Wolgarm.class, 18.0F, 1.1, 1.6, e -> sp != Species.ASH_FOX || e.distanceToSqr(this) < 100.0) { @Override public void tick() { super.tick(); runUntil = tickCount + 10; } });
            goalSelector.addGoal(3, new AvoidEntityGoal<>(this, FaunaEntity.class, 14.0F, 1.1, 1.6, e -> e instanceof FaunaEntity f && FaunaRules.fears(sp, f.species) && !bonded()) { @Override public void tick() { super.tick(); runUntil = tickCount + 10; } });
        }
        switch (sp) {
            case ASH_FOX -> {
                goalSelector.addGoal(1, new FaunaGoals.DefendOwner(this));
                goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
                goalSelector.addGoal(3, new FaunaGoals.Hunt(this));
                goalSelector.addGoal(4, new FaunaGoals.FollowOwner(this, 7.0, 1.1));
                targetSelector.addGoal(1, new HurtByTargetGoal(this));
            }
            case LAND_DRAGON, DIANA_BLACK, DIANA_SCARLET, DIANA_DESERT, WATER_DRAGON -> {
                goalSelector.addGoal(1, new FaunaGoals.DefendOwner(this));
                goalSelector.addGoal(2, new FaunaGoals.Territory(this));
                goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.5, true));
                goalSelector.addGoal(4, new FaunaGoals.FollowOwner(this, 9.0, 1.0));
                targetSelector.addGoal(1, new HurtByTargetGoal(this));
            }
            default -> { }
        }
        if (!sp.isDragon()) goalSelector.addGoal(3, new FaunaGoals.Watch(this));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new FaunaGoals.FollowParent(this));
        goalSelector.addGoal(5, new FaunaGoals.Rest(this));
        goalSelector.addGoal(6, new FaunaGoals.Forage(this));
        goalSelector.addGoal(7, new FaunaGoals.FollowHerd(this));
        goalSelector.addGoal(8, new FaunaGoals.Migrate(this));
        goalSelector.addGoal(9, new FaunaGoals.Roam(this));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F, 0.04F));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F, 0.015F));          // curiosity about nearby creatures
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    /** Whether this player scares the animal right now (distance depends on species, personality, trust with THIS player, crouching, sprinting). */
    boolean startled(Player p) {
        if (owner != null && owner.equals(p.getUUID())) return false;
        if (p.isCreative() || p.isSpectator()) return false;
        int t = trustWith != null && trustWith.equals(p.getUUID()) ? trust : 0;
        double r = FaunaRules.alertRadius(species, boldness(), t, p.isShiftKeyDown(), p.isSprinting());
        return r > 0.5 && distanceToSqr(p) < r * r;
    }

    // ---- items accepted as food/gifts
    boolean isGift(ItemStack s) {
        Item i = s.getItem();
        return switch (species) {
            case FOREST_DEER -> i == Items.WHEAT || i == Items.APPLE || i == Items.CARROT;
            case MOSS_HARE -> i == Items.CARROT || i == Items.DANDELION;
            case STRIPED_PARTRIDGE -> i == Items.WHEAT_SEEDS || i == Items.BEETROOT_SEEDS || i == Items.MELON_SEEDS;
            case ASH_FOX -> i == Items.CHICKEN || i == Items.RABBIT || i == Items.COOKED_CHICKEN || i == Items.COOKED_RABBIT;
            case LAND_DRAGON, DIANA_BLACK, DIANA_SCARLET, DIANA_DESERT -> i == Items.CARROT || i == Items.GOLDEN_CARROT || i == Items.HAY_BLOCK || i == Items.WHEAT || i == Items.APPLE;
            case WATER_DRAGON -> i == Items.SALMON;
            case GLINT_FROG -> false;
        };
    }

    @Override public boolean isFood(ItemStack stack) { return isGift(stack); }

    /** All species share this class, so vanilla's same-class test is not enough: only the same species mate. */
    @Override public boolean canMate(Animal other) { return other instanceof FaunaEntity f && f.species == species && super.canMate(other); }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (species.isDragon() && owner != null && owner.equals(p.getUUID()) && !isBaby()) {
            InteractionResult r = gearInteract(p, st);
            if (r != null) return r;
        }
        boolean gift = species.tame != Species.Tame.NONE && isGift(st);
        boolean toggle = owner != null && owner.equals(p.getUUID()) && st.isEmpty() && p.isShiftKeyDown();
        if (!gift && !toggle) return super.mobInteract(p, hand);
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (toggle) {
            stay = !stay;
            getNavigation().stop();
            setMode(stay ? M_SIT : M_IDLE);
            p.displayClientMessage(Component.translatable(stay ? "message.mzcheckpoint.fauna.stay" : "message.mzcheckpoint.fauna.follow", getDisplayName()), true);
            return InteractionResult.SUCCESS;
        }
        if (tickCount < nextTrust) { p.displayClientMessage(Component.translatable("message.mzcheckpoint.fauna.not_hungry"), true); return InteractionResult.SUCCESS; }
        if (!p.getAbilities().instabuild) st.shrink(1);
        nextTrust = tickCount + FaunaRules.TRUST_COOLDOWN_TICKS;
        hunger = FaunaRules.eat(hunger, 35);
        voice(FaunaSounds.Ev.EAT, 0.8F);
        if (p instanceof ServerPlayer sp0) FaunaLoreService.unlock(sp0, species, 3);
        if (trustWith == null || !trustWith.equals(p.getUUID())) { trust /= 2; trustWith = p.getUUID(); }
        trust = Math.min(100, trust + FaunaRules.trustGain(species, boldness()));
        fear = 0;
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight() * 0.8, getZ(), 4, 0.3, 0.3, 0.3, 0.0);
        if (species.tame == Species.Tame.HABITUATE) {
            if (trust >= species.trustNeeded && getAge() == 0 && !isInLove()) setInLove(p);           // an accustomed animal may be bred with a second gift
            p.displayClientMessage(Component.translatable(trust >= species.trustNeeded ? "message.mzcheckpoint.fauna.accustomed" : "message.mzcheckpoint.fauna.warming", getDisplayName()), true);
        } else if (owner == null) {
            boolean armed = p.getMainHandItem().is(ItemTags.SWORDS) || p.getMainHandItem().is(ItemTags.AXES) || p.getOffhandItem().is(ItemTags.SWORDS) || p.getOffhandItem().is(ItemTags.AXES);
            boolean danger = !level().getEntitiesOfClass(Wolgarm.class, getBoundingBox().inflate(24)).isEmpty();
            boolean calm = !level().isRaining() && !FaunaRules.isNight(level().getDayTime());
            if (FaunaRules.canBond(species, trust, !isBaby(), getHealth() / getMaxHealth(), p.isShiftKeyDown(), armed, danger, calm)) {
                owner = p.getUUID(); stay = false;
                if (p instanceof ServerPlayer sp1 && species.isDragon()) FaunaLoreService.unlock(sp1, species, 5);
                p.displayClientMessage(Component.translatable("message.mzcheckpoint.fauna.bonded", getDisplayName()), true);
            } else {
                p.displayClientMessage(Component.translatable(trust >= species.trustNeeded ? "message.mzcheckpoint.fauna.not_yet" : "message.mzcheckpoint.fauna.warming", getDisplayName()), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Saddle (item, only the bonded owner), shears to take it off, and mounting with an empty hand (sneaking keeps its old meaning: sit / follow). Null = not a gear action. */
    private InteractionResult gearInteract(Player p, ItemStack st) {
        boolean client = level().isClientSide();
        if (!saddled() && st.is(DragonGear.SADDLE)) {
            if (client) return InteractionResult.SUCCESS;
            entityData.set(SADDLED, true);
            if (!p.getAbilities().instabuild) st.shrink(1);
            playSound(SoundEvents.HORSE_SADDLE.value(), 0.8F, 1.0F);
            p.displayClientMessage(Component.translatable("message.mzcheckpoint.dragon.saddled", getDisplayName()), true);
            return InteractionResult.SUCCESS;
        }
        if (saddled() && st.is(Items.SHEARS) && !isVehicle()) {
            if (client) return InteractionResult.SUCCESS;
            entityData.set(SADDLED, false);
            if (level() instanceof ServerLevel sl) spawnAtLocation(sl, DragonGear.SADDLE);
            return InteractionResult.SUCCESS;
        }
        if (saddled() && st.isEmpty() && !p.isShiftKeyDown() && !isVehicle()) {
            if (client) return InteractionResult.SUCCESS;
            stay = false; getNavigation().stop(); setMode(M_IDLE);
            p.startRiding(this);
            return InteractionResult.SUCCESS;
        }
        return null;
    }

    // ---- riding. Signatures checked in the Yarn 1.21.11 javadocs (Mojang names in brackets): LivingEntity#getControlledMovementInput(PlayerEntity, Vec3d) [getRiddenInput], getSaddledSpeed(PlayerEntity) [getRiddenSpeed],
    // tickControlled(PlayerEntity, Vec3d) [tickRidden], Entity#getControllingPassenger() -> LivingEntity, canAddPassenger(Entity), LivingEntity#dropEquipment(ServerWorld, DamageSource, boolean) [dropCustomDeathLoot].
    @Override
    public LivingEntity getControllingPassenger() {
        return saddled() && owner != null && getFirstPassenger() instanceof Player p && p.getUUID().equals(owner) ? p : null;
    }
    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().isEmpty() && saddled(); }
    /** The water dragon swims where the rider looks (dives and surfaces with the pitch); on land both dragons walk as before. UNVERIFIED: that the water travel of LivingEntity uses the y of this vector (the sign of the pitch term follows Minecraft: looking down = positive pitch = sink). */
    @Override protected Vec3 getRiddenInput(Player p, Vec3 travel) {
        if (species == Species.WATER_DRAGON && isInWater()) return new Vec3(p.xxa * 0.5F, p.zza > 0.0F ? -Mth.sin(p.getXRot() * Mth.DEG_TO_RAD) * p.zza : 0.0, p.zza < 0.0F ? p.zza * 0.3F : p.zza);
        return new Vec3(p.xxa * 0.5F, 0.0, p.zza < 0.0F ? p.zza * 0.3F : p.zza);
    }
    /** Water dragons breathe underwater. [Yarn LivingEntity#canBreatheInWater, public boolean] */
    @Override public boolean canBreatheUnderwater() { return species == Species.WATER_DRAGON || super.canBreatheUnderwater(); }
    @Override protected float getRiddenSpeed(Player p) { return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (p.isSprinting() ? 1.7F : 1.0F); }
    @Override
    protected void tickRidden(Player p, Vec3 travel) {
        super.tickRidden(p, travel);
        setRot(p.getYRot(), p.getXRot() * (species == Species.WATER_DRAGON && isInWater() ? 0.8F : 0.5F));
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    /** Losing the animal loses nothing: the saddle drops. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (saddled() && !passive) spawnAtLocation(level, DragonGear.SADDLE);
    }

    // ---- being pulled: while the player drives the carriage, the carriage places the dragon ahead of it (AI off, manual collision-checked movement)
    private int pulledUntil; private boolean pulledNoAi, pullRun;
    /** Server only. Moves up to 1.2 blocks per tick toward target and faces yaw. */
    public void pullTo(Vec3 target, float yaw) {
        if (!pulledNoAi) { pulledNoAi = true; setNoAi(true); }
        pulledUntil = tickCount + 5;
        getNavigation().stop();
        Vec3 d = target.subtract(position());
        double h = Math.sqrt(d.x * d.x + d.z * d.z), k = h > 1.2 ? 1.2 / h : 1.0;
        Vec3 step = new Vec3(d.x * k, -0.4, d.z * k);
        move(MoverType.SELF, step);
        setDeltaMovement(step.x, 0.0, step.z);
        pullRun = h * k > 0.35;
        setYRot(yaw); yRotO = yaw; yBodyRot = yaw; yHeadRot = yaw;
    }

    // ---- damage: hitting an animal costs trust; hitting your own companion can end the bond
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hit = super.hurtServer(level, source, amount);
        if (hit) {
            fear = Math.min(10, fear + 3);
            if (source.getEntity() instanceof Player p) {
                if (trustWith != null && trustWith.equals(p.getUUID())) trust = Math.max(0, trust - FaunaRules.TRUST_HIT_PENALTY);
                if (owner != null && owner.equals(p.getUUID()) && trust <= 0) { owner = null; stay = false; p.displayClientMessage(Component.translatable("message.mzcheckpoint.fauna.bond_broken", getDisplayName()), true); }
            }
        }
        return hit;
    }

    /** A kill feeds the hunter. */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) { triggerAnim("attack", "attack"); voice(FaunaSounds.Ev.ATTACK, 1.0F); }
        if (hit && target instanceof LivingEntity le && le.isDeadOrDying() && species.diet == Species.Diet.CARNIVORE) { hunger = FaunaRules.eat(hunger, 70); fear = 0; }
        return hit;
    }

    // ---- life: needs, rhythm, reproduction, small gifts, utility (about once a second, only on the server)
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel sl)) return;
        if (home == null) home = blockPosition();
        // running = fleeing (the flee goals refresh runUntil) or chasing a target; it starts only once it really moves and ends only when the goals stop (no flicker, few sync packets)
        if (pulledNoAi && tickCount >= pulledUntil) { pulledNoAi = false; setNoAi(false); }
        boolean pulled = tickCount < pulledUntil;
        if (getControllingPassenger() != null) { getNavigation().stop(); setTarget(null); }          // a rider overrides the AI: no path, no target of its own
        boolean ridden = getControllingPassenger() instanceof Player rp && rp.isSprinting() && (rp.zza != 0.0F || rp.xxa != 0.0F);
        boolean running = pulled ? pullRun : getControllingPassenger() != null ? ridden : (tickCount < runUntil || getTarget() != null);
        if (running && mode() == M_IDLE && getDeltaMovement().horizontalDistanceSqr() > 1.0E-3) setMode(M_RUN); else if (!running && mode() == M_RUN) setMode(M_IDLE);
        if (mode() == M_HEAD_DOWN && tickCount % 35 == 0) voice(FaunaSounds.Ev.EAT, 0.7F);
        if (tickCount % 20 != 0) return;
        if (isVehicle() && getControllingPassenger() != null) stay = false;
        // the rider of a water dragon does not drown while it swims (short effect, renewed every second)
        if (species == Species.WATER_DRAGON && isInWater() && getControllingPassenger() instanceof Player rider) rider.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 80, 0, false, false));
        if (tickCount % FaunaRules.HUNGER_STEP_TICKS == 0) hunger = FaunaRules.hungerAfter(hunger, FaunaRules.HUNGER_STEP_TICKS);
        if (fear > 0 && tickCount % 100 == 0) fear--;
        if (sitting()) { getNavigation().stop(); setMode(M_SIT); }
        else if (mode() == M_SIT) setMode(M_IDLE);
        long dt = sl.getDayTime();
        // natural breeding: a fed adult in a not-yet-full area enters love by itself (the vanilla goal does the rest)
        if (tickCount >= nextBreed && !isBaby() && getAge() == 0 && !isInLove() && !stay) {
            nextBreed = tickCount + FaunaRules.BREED_CHECK_TICKS;
            int adults = sl.getEntitiesOfClass(FaunaEntity.class, getBoundingBox().inflate(48), f -> f.species == species && !f.isBaby()).size();
            if (FaunaRules.breedAllowed(species, hunger, adults, species.cellCap * 2, FaunaRules.awake(species, dt, sl.isRaining())) && random.nextInt(100) < 35) setInLove(null);
        }
        // small gifts of an accustomed partridge
        if (species == Species.STRIPED_PARTRIDGE && trust >= species.trustNeeded && !isBaby() && tickCount >= nextEgg) {
            nextEgg = tickCount + 6000 + random.nextInt(6000);
            if (hunger < FaunaRules.HUNGRY) { spawnAtLocation(sl, Items.EGG); FaunaLoreService.witnessed(this, species, 5); }
        }
        // utility of a bonded fox: it marks Mabeasts near its owner (they glow for a few seconds)
        if (species == Species.ASH_FOX && owner != null && tickCount >= nextScout) {
            nextScout = tickCount + 100;
            Player o = sl.getPlayerByUUID(owner);
            if (o != null && o.distanceToSqr(this) < 24 * 24) {
                var near = sl.getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(22), m -> m instanceof Wolgarm || m instanceof BlackWingedRat);
                for (Mob m : near) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
                if (!near.isEmpty() && o instanceof ServerPlayer sp2) FaunaLoreService.unlock(sp2, species, 5);
                if (!near.isEmpty() && o instanceof ServerPlayer sp && random.nextInt(4) == 0) sp.displayClientMessage(Component.translatable("message.mzcheckpoint.fauna.fox_scent"), true);
            }
        }
    }

    // ---- offspring
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        EntityType<?> t = getType();
        Entity e = t.create(level, EntitySpawnReason.BREEDING);
        if (e instanceof FaunaEntity baby) { baby.home = home; return baby; }
        return null;
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(baby);
        if (baby) setAge(-FaunaRules.GROW_TICKS);
    }

    // ---- animation (GeckoLib 5.4.4, signatures checked against its source at commit 9b6862d)
    // Names: animation.<species id>.<state> in assets/mzcheckpoint/geckolib/animations/entity/<species id>.animation.json (generated by tools/art/gen_fauna_models.py).
    // RawAnimation instances are built once and reused: AnimationController#setAnimation ignores a RawAnimation equal to the current one, so calling it every frame does not restart anything.
    private static final Map<String, RawAnimation> RAW = new HashMap<>();
    /** Species that have a run / sit animation in their .animation.json (tools/art/gen_fauna_models.py); the others fall back to walk / rest. The frog hops: its walk IS the hop. */
    private static final java.util.Set<Species> HAS_RUN = java.util.EnumSet.of(Species.FOREST_DEER, Species.MOSS_HARE, Species.STRIPED_PARTRIDGE, Species.ASH_FOX, Species.LAND_DRAGON, Species.WATER_DRAGON, Species.DIANA_BLACK, Species.DIANA_SCARLET, Species.DIANA_DESERT);
    private static final java.util.Set<Species> HAS_SIT = java.util.EnumSet.of(Species.ASH_FOX, Species.LAND_DRAGON, Species.WATER_DRAGON, Species.DIANA_BLACK, Species.DIANA_SCARLET, Species.DIANA_DESERT);
    /** Species with a swim animation (water dragon only). */
    private static final java.util.Set<Species> HAS_SWIM = java.util.EnumSet.of(Species.WATER_DRAGON);
    static {
        for (Species sp : Species.values()) {
            for (String st : new String[] {"idle", "walk", "graze", "alert", "rest"}) RAW.put(sp.id + "." + st, RawAnimation.begin().thenLoop("animation." + sp.id + "." + st));
            if (HAS_RUN.contains(sp)) RAW.put(sp.id + ".run", RawAnimation.begin().thenLoop("animation." + sp.id + ".run"));
            if (HAS_SWIM.contains(sp)) RAW.put(sp.id + ".swim", RawAnimation.begin().thenLoop("animation." + sp.id + ".swim"));
            if (HAS_SIT.contains(sp)) RAW.put(sp.id + ".sit", RawAnimation.begin().thenLoop("animation." + sp.id + ".sit"));
            RAW.put(sp.id + ".attack", RawAnimation.begin().thenPlay("animation." + sp.id + ".attack"));
        }
    }

    private RawAnimation raw(String state) { RawAnimation r = RAW.get(species.id + "." + state); return r != null ? r : RAW.get(species.id + (state.equals("sit") ? ".rest" : ".walk")); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Body: state from the synced mode (what the animal is doing) + whether it moves. Short transition so poses blend.
        controllers.add(new AnimationController<FaunaEntity>("body", 5, test -> {
            FaunaEntity e = test.animatable();
            float speed = 1.0F;
            PlayState ps;
            switch (e.mode()) {
                case M_SIT -> ps = test.setAndContinue(e.raw("sit"));
                case M_REST -> ps = test.setAndContinue(e.raw("rest"));
                case M_HEAD_DOWN -> ps = test.setAndContinue(e.raw("graze"));
                case M_ALERT -> ps = test.setAndContinue(e.raw("alert"));
                case M_RUN -> { ps = test.setAndContinue(test.isMoving() ? e.raw("run") : e.raw("idle")); speed = Mth.clamp(0.8F + e.walkAnimation.speed() * 0.5F, 0.8F, 1.3F); }
                default -> {
                    if (HAS_SWIM.contains(e.species) && e.isInWater()) { ps = test.setAndContinue(e.raw("swim")); speed = test.isMoving() ? Mth.clamp(0.7F + e.walkAnimation.speed() * 1.0F, 0.8F, 1.6F) : 0.6F; }
                    else if (!test.isMoving()) ps = test.setAndContinue(e.raw("idle"));
                    else { ps = test.setAndContinue(e.raw("walk")); speed = Mth.clamp(0.6F + e.walkAnimation.speed() * 1.2F, 0.7F, 1.5F); }   // legs follow the real ground speed
                }
            }
            test.setControllerSpeed(e.isBaby() ? speed * 1.25F : speed);   // smaller legs, quicker steps
            return ps;
        }));
        // Attack: one-shot, started from the server (doHurtTarget -> triggerAnim) and synced by GeckoLib; the body controller is not touched.
        // Its handler returns STOP, so when no attack is playing this controller animates no bones.
        AnimationController<FaunaEntity> attack = new AnimationController<>("attack", 3, test -> PlayState.STOP);
        attack.triggerableAnim("attack", raw("attack"));
        controllers.add(attack);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }

    // ---- sounds: own events (FaunaSounds, synthesised files in sounds/fauna). Vanilla only calls these on the server; they are played for everyone nearby.
    private SoundEvent snd(FaunaSounds.Ev ev) { return FaunaSounds.get(species, ev); }
    @Override protected SoundEvent getAmbientSound() { return snd(mode() == M_REST || mode() == M_SIT ? FaunaSounds.Ev.REST : FaunaSounds.Ev.AMBIENT); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return snd(FaunaSounds.Ev.HURT); }
    @Override protected SoundEvent getDeathSound() { return snd(FaunaSounds.Ev.DEATH); }
    @Override protected void playStepSound(BlockPos pos, BlockState state) {
        if (!state.getFluidState().isEmpty()) return;
        playSound(snd(FaunaSounds.Ev.STEP), species.isDragon() ? 0.9F : 0.5F, 1.0F);
    }
    /** Eating, attacking and the warning have their own one-shot sounds (server side). */
    private void voice(FaunaSounds.Ev ev, float vol) { SoundEvent e = snd(ev); if (e != null && !level().isClientSide()) playSound(e, vol, getVoicePitch()); }

    // ---- persistence
    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Hunger", hunger); out.putInt("Trust", trust);
        out.putString("TrustWith", trustWith == null ? "" : trustWith.toString());
        out.putString("Owner", owner == null ? "" : owner.toString());
        out.putBoolean("Stay", stay);
        out.putBoolean("Saddled", saddled());
        out.putBoolean("Passive", passive);
        if (pulledNoAi) out.putBoolean("NoAI", false);          // NoAI is only a temporary state of being pulled: never saved
        out.putBoolean("HasHome", home != null);
        if (home != null) { out.putInt("HomeX", home.getX()); out.putInt("HomeY", home.getY()); out.putInt("HomeZ", home.getZ()); }
    }

    private static UUID uuid(String s) { try { return s == null || s.isEmpty() ? null : UUID.fromString(s); } catch (IllegalArgumentException e) { return null; } }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        hunger = in.getIntOr("Hunger", hunger); trust = in.getIntOr("Trust", 0);
        trustWith = uuid(in.getStringOr("TrustWith", "")); owner = uuid(in.getStringOr("Owner", ""));
        stay = in.getBooleanOr("Stay", false);
        entityData.set(SADDLED, in.getBooleanOr("Saddled", false));
        passive = in.getBooleanOr("Passive", false);
        home = in.getBooleanOr("HasHome", false) ? new BlockPos(in.getIntOr("HomeX", 0), in.getIntOr("HomeY", 0), in.getIntOr("HomeZ", 0)) : null;
    }

    @Override public Object rewindState() { return new State(hunger, trust, trustWith, owner, stay, home, getAge(), saddled(), passive); }

    @Override
    public void restoreRewind(Object o) {
        if (!(o instanceof State s)) return;
        hunger = s.hunger(); trust = s.trust(); trustWith = s.trustWith(); owner = s.owner(); stay = s.stay(); home = s.home();
        entityData.set(SADDLED, s.saddled()); passive = s.passive();
        setAge(s.age());
    }

    /** Bonded companions never despawn; wild ones are handled by the service (population control), not by vanilla distance despawn. */
    @Override public boolean removeWhenFarAway(double dist) { return false; }
}
