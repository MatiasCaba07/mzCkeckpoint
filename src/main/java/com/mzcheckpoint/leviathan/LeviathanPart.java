package com.mzcheckpoint.leviathan;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * One hit zone of the Leviathan. Vanilla 1.21.11 has NO generic multipart API (no PartEntity / isMultipartEntity / getParts: only the Ender Dragon is
 * special-cased), so each zone is an ordinary, invisible, unsaved entity ({@code mzcheckpoint:leviathan_part}) that the server moves every tick onto the
 * live pose ({@link LeviathanHitboxes}); players and arrows target it like any entity. Its box size is synced (width/height) and applied through
 * {@link #getDimensions}. SELECTION only: no physical collision (noPhysics, not collidable, not pushable). Damage is forwarded to the owner through
 * {@link LeviathanEntity#hurtPart}, which also tells the zone (head/body/tail) and applies the clone rule. It removes itself when its owner is gone and the
 * owner re-creates missing parts, so nothing is ever saved or left behind.
 * UNVERIFIED APIs (no Minecraft jars here): Entity#hurtServer(ServerLevel,DamageSource,float), Entity#isInvulnerableTo(ServerLevel,DamageSource), Entity#refreshDimensions,
 * Entity#getDimensions(Pose), Entity#shouldBeSaved, Entity#isPickable, EntityDimensions.scalable(float,float).
 */
public final class LeviathanPart extends Entity {
    private static final EntityDataAccessor<Float> W = SynchedEntityData.defineId(LeviathanPart.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> H = SynchedEntityData.defineId(LeviathanPart.class, EntityDataSerializers.FLOAT);

    private LeviathanEntity owner;
    private int index = -1, zone = -1;

    public LeviathanPart(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Server: links the zone to its whale. */
    public void bind(LeviathanEntity owner, int index, int zone) { this.owner = owner; this.index = index; this.zone = zone; }
    public LeviathanEntity owner() { return owner; }
    public int index() { return index; }
    public int zone() { return zone; }

    /** Server: detaches from the whale and disappears. */
    public void release() { owner = null; if (!isRemoved()) DEFERRED.add(this); }

    /** Discards are deferred to the end of the tick: discarding inside the chunk-unload entity iteration caused a ConcurrentModificationException crash. */
    private static final java.util.List<LeviathanPart> DEFERRED = new java.util.ArrayList<>();
    public static void flushDeferred() {
        if (DEFERRED.isEmpty()) return;
        java.util.List<LeviathanPart> l = new java.util.ArrayList<>(DEFERRED);
        DEFERRED.clear();
        for (LeviathanPart p : l) if (!p.isRemoved()) p.discard();
    }

    /** Server: moves the zone (feet-centre x, y, z) and resizes it; the size is only re-synced when it changes by a quarter block. */
    void place(double x, double y, double z, float w, float h) {
        if (Math.abs(entityData.get(W) - w) >= 0.25F) entityData.set(W, w);
        if (Math.abs(entityData.get(H) - h) >= 0.25F) entityData.set(H, h);
        setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(W, 1.0F);
        b.define(H, 1.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == W || key == H) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (entityData == null) return super.getDimensions(pose);     // called by the Entity constructor before the data exists
        return EntityDimensions.scalable(entityData.get(W), entityData.get(H));
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && (owner == null || owner.isRemoved() || !owner.isAlive())) { release(); return; }
        super.tick();
    }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) { }
    @Override public boolean shouldBeSaved() { return false; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return owner != null && !owner.isRemoved() && !isInvulnerable() && owner.hurtPart(this, level, source, amount);
    }

    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
}
