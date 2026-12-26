package com.mzcheckpoint.witch;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A shadow silhouette of the Witch's presence (M2, ADAPTATION - not canon, inspired by the black shadow of the Witch of Envy).
 * It exists for ONE player (the owner): everyone else's client never draws it and never hears its sounds. It never attacks, cannot be hit,
 * is never saved (a restart or Return by Death leaves nothing behind) and is skipped by Rewind. Three behaviours:
 * CROSSING: runs across the owner's field of view at ~38 blocks and vanishes. SILHOUETTE: stands very far, turned to the owner, and vanishes
 * if looked at for a while or approached. VANISHING: stands out of the owner's view at ~22 blocks and is gone the instant the owner looks at it.
 * Behaviour is self-contained (no external timers) and it discards itself if the owner leaves.
 */
public final class ShadowFigure extends PathfinderMob {
    public enum Mode { CROSSING, SILHOUETTE, VANISHING }

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(ShadowFigure.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(ShadowFigure.class, EntityDataSerializers.INT);
    public static final double RUN_SPEED = 0.38;   // blocks/tick (~7.6 b/s)

    private double dx, dz;
    private int life = 200, age, seen;

    public ShadowFigure(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        noPhysics = true;
        setSilent(true);
        setInvulnerable(true);
    }

    /** Client-only effects (particles); set by WitchClient so this common class never touches client code. */
    public static java.util.function.Consumer<ShadowFigure> clientTick = null;

    public static AttributeSupplier.Builder attributes() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0); }

    public void start(ServerPlayer owner, Mode mode, double dx, double dz, int life) {
        entityData.set(OWNER, owner.getId());
        entityData.set(MODE, mode.ordinal());
        this.dx = dx; this.dz = dz; this.life = life;
        if (mode == Mode.CROSSING) face(dx, dz, false);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(OWNER, -1);
        b.define(MODE, 0);
    }

    public int ownerId() { return entityData.get(OWNER); }
    public Mode mode() { return Mode.values()[Mth.clamp(entityData.get(MODE), 0, Mode.values().length - 1)]; }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return true; }

    private void face(double x, double z, boolean towards) {
        float yaw = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(yaw); setYHeadRot(yaw); yBodyRot = yaw; yRotO = yaw; yHeadRotO = yaw; yBodyRotO = yaw;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) { if (clientTick != null) clientTick.accept(this); return; }
        if (!(level() instanceof ServerLevel sl)) return;
        Entity e = sl.getEntity(ownerId());
        if (!(e instanceof ServerPlayer owner) || !owner.isAlive() || owner.level() != sl || ++age >= life) { discard(); return; }
        Vec3 to = new Vec3(getX() - owner.getX(), getY() + 1.7 - owner.getEyeY(), getZ() - owner.getZ());
        double dist = to.length();
        double look = dist > 1.0E-3 ? owner.getLookAngle().dot(to.scale(1.0 / dist)) : 1.0;
        switch (mode()) {
            case CROSSING -> {
                double nx = getX() + dx, nz = getZ() + dz;
                int gy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(nx), Mth.floor(nz));
                if (Math.abs(gy - getY()) > 4 || !sl.hasChunkAt(net.minecraft.core.BlockPos.containing(nx, gy, nz))) { vanish(owner, false); return; }
                setPos(nx, gy, nz);
                if (age % 4 == 0) sound(owner, WitchSounds.SHADOW_STEP, 0.7F, 0.9F + 0.2F * random.nextFloat());
            }
            case SILHOUETTE -> {
                face(-to.x, -to.z, true);
                seen = look > 0.985 ? seen + 1 : Math.max(0, seen - 1);
                if (seen >= 25 || dist < 30.0) vanish(owner, true);
            }
            case VANISHING -> {
                face(-to.x, -to.z, true);
                if (age > 20 && look > 0.9) vanish(owner, true);
            }
        }
    }

    private void vanish(ServerPlayer owner, boolean sound) {
        if (sound) sound(owner, WitchSounds.SHADOW_GONE, 0.9F, 1.0F);
        discard();
    }

    /** Only the owner hears it, from the figure's position (so the direction follows it). */
    private void sound(ServerPlayer owner, SoundEvent ev, float vol, float pitch) {
        if (ev == null || owner.connection == null) return;
        owner.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ev), SoundSource.AMBIENT, getX(), getY() + 1.0, getZ(), vol, pitch, random.nextLong()));
    }
}
