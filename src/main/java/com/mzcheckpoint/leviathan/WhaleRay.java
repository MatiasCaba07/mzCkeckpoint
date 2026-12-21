package com.mzcheckpoint.leviathan;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The visible green ray of the stomach core: an invisible, unsaved, non-colliding carrier entity whose renderer draws the SAME beacon-beam geometry as the whale's horn beam
 * (own green copy of the horn-beam texture). The server (WhaleFinale) sets yaw / length / power every tick and removes it when the ray ends; it also removes itself after a safety timeout.
 * The big (44 x 6) box is only so the renderer's frustum culling never drops the beam when the camera looks at its far end. Same entity pattern as {@link LeviathanPart} (UNVERIFIED APIs identical).
 */
public final class WhaleRay extends Entity {
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(WhaleRay.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LEN = SynchedEntityData.defineId(WhaleRay.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PWR = SynchedEntityData.defineId(WhaleRay.class, EntityDataSerializers.FLOAT);
    private int life = 600;

    public WhaleRay(EntityType<?> type, Level level) { super(type, level); noPhysics = true; }

    public void set(float yawDeg, float len, float pwr) { entityData.set(YAW, yawDeg); entityData.set(LEN, len); entityData.set(PWR, pwr); life = 600; }
    public float yawDeg() { return entityData.get(YAW); }
    public float len() { return entityData.get(LEN); }
    public float pwr() { return entityData.get(PWR); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(YAW, 0F); b.define(LEN, 0F); b.define(PWR, 0F); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && --life <= 0) discard();
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity e) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput in) { }
    @Override protected void addAdditionalSaveData(ValueOutput out) { }
}
