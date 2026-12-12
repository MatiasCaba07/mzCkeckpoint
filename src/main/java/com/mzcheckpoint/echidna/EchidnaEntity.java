package com.mzcheckpoint.echidna;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Echidna, Witch of Greed. A fixed, invulnerable, silent NPC with her own 3D model (client/echidna). All behaviour is driven by the server
 * ({@link TeaCeremony}); the client only receives four synced values: pose, expression, gesture, cup.
 * Expressions / gestures are plain ints shared with the model (see constants). She always sits in her chair (west-facing) and looks at players.
 * UNVERIFIED APIs: SynchedEntityData.Builder#define, LookAtPlayerGoal(Mob,Class,float), Mob#mobInteract(Player,InteractionHand), Mob#removeWhenFarAway,
 * LivingEntity#yBodyRot/yBodyRotO fields, Entity#setInvulnerable, onSyncedDataUpdated, Mob#hurtServer(ServerLevel,DamageSource,float), Entity#noPhysics,
 * LivingEntity#getMaxHeadYRot.
 */
public final class EchidnaEntity extends PathfinderMob {
    public static final int EXPR_SMILE = 0, EXPR_OPEN = 1, EXPR_CONTENT = 2, EXPR_CURIOUS = 3, EXPR_ENIGMATIC = 4;
    public static final int G_NONE = 0, G_WAVE = 1, G_SIP = 2, G_THINK = 3, G_LEAN = 4, G_NOD = 5, G_POUR = 6,
        /** Garden exit: leans over the table and reaches toward the player's chest (hold ~68 ticks), and a seated curtsy (~50 ticks). */
        G_REACH = 7, G_CURTSY = 8;
    public static final int POSE_STAND = 0, POSE_SIT = 1;
    /** Yaw that faces west (toward the table and the player's chair). */
    public static final float SEAT_YAW = 90.0F;

    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(EchidnaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EXPR = SynchedEntityData.defineId(EchidnaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GESTURE = SynchedEntityData.defineId(EchidnaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CUP = SynchedEntityData.defineId(EchidnaEntity.class, EntityDataSerializers.BOOLEAN);

    /** Ticks since the current gesture started (client + server). */
    public int gestureTicks;
    private int gestureLeft;

    public EchidnaEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
        setNoGravity(false);
        setSilent(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(POSE, POSE_SIT);
        b.define(EXPR, EXPR_SMILE);
        b.define(GESTURE, G_NONE);
        b.define(CUP, true);
    }

    @Override
    protected void registerGoals() { goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 12.0F)); }

    public int pose() { return entityData.get(POSE); }
    public int expression() { return entityData.get(EXPR); }
    public int gesture() { return entityData.get(GESTURE); }
    public boolean hasCup() { return entityData.get(CUP); }
    public boolean isSeated() { return pose() == POSE_SIT; }

    // ---- server-side controls (called by TeaCeremony)
    public void setPoseId(int p) {
        entityData.set(POSE, p);
        noPhysics = p == POSE_SIT;               // seated: she is inside the chair's volume, nothing may push her out
        setNoGravity(p == POSE_SIT);
    }
    public void setExpression(int e) { entityData.set(EXPR, Math.max(0, Math.min(4, e))); }
    public void setCup(boolean c) { entityData.set(CUP, c); }
    /** Starts a gesture for {@code ticks} ticks (0 = until replaced); the client animates from {@link #gestureTicks}. */
    public void playGesture(int g, int ticks) {
        gestureTicks = 0;
        gestureLeft = g == G_NONE ? 0 : Math.max(ticks, 10);
        entityData.set(GESTURE, g);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GESTURE.equals(key)) gestureTicks = 0;
    }

    @Override
    public void tick() {
        super.tick();
        gestureTicks++;
        if (isSeated()) {                        // body locked to the chair; only the head follows players (LookAtPlayerGoal)
            yBodyRot = SEAT_YAW; yBodyRotO = SEAT_YAW;
            setYRot(SEAT_YAW); yRotO = SEAT_YAW;
        }
        if (!level().isClientSide() && gestureLeft > 0 && --gestureLeft == 0) entityData.set(GESTURE, G_NONE);
    }

    @Override public int getMaxHeadYRot() { return 70; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) { }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed() { return false; }

    /** Nothing hurts her, creative players included; only /kill and the void (cleanup by admins). */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, amount);
    }

    /** Right click on her = ask to talk (starts/restarts the tea ceremony for that player). */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) TeaCeremony.onTalk(sp, this);
        return InteractionResult.SUCCESS;
    }
}
