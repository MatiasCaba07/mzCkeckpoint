package com.mzcheckpoint.mabeast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * La Mabeastia de corteza y hueso: especie desconocida, sola (no manda sobre otras). La corteza casi no deja pasar los golpes
 * hasta que se la prende: fuego o la brea de Daren la abren unos segundos. No rompe bloques. Solo existe mientras dura el
 * combate de la historia: una copia cargada de disco se descarta.
 */
public final class BarkBeast extends Monster {
    public static final String PITCH = "Brea de Daren";
    private static final int OPEN = 240;
    private static final EntityDataAccessor<String> POSE = SynchedEntityData.defineId(BarkBeast.class, EntityDataSerializers.STRING);

    /** La pone el combate; no se guarda. */
    public boolean owned;
    /** Golpes que rebotaron en la corteza desde la última vez que se abrió. */
    public int glancing;
    /** Solo cliente: ticks desde que empezó el gesto. */
    public int poseTicks;
    private String lastPose = "";
    private int openTicks, poseLeft;

    public BarkBeast(EntityType<? extends Monster> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 160.0).add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48.0)
            .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SCALE, 2.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, "");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 24.0F));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** El gesto en curso ("" si ninguno). */
    public String pose() { return entityData.get(POSE); }

    public void pose(String name, int ticks) {
        entityData.set(POSE, name);
        poseLeft = ticks;
    }

    public boolean open() { return openTicks > 0; }

    public void crack() {
        openTicks = OPEN;
        glancing = 0;
        pose("cracked", OPEN);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (!pose().equals(lastPose)) {
                lastPose = pose();
                poseTicks = 0;
            } else poseTicks++;
            return;
        }
        if (!owned) {
            discard();
            return;
        }
        if (getRemainingFireTicks() > 0 && !open()) crack();
        if (poseLeft > 0 && --poseLeft == 0) entityData.set(POSE, "");
        if (openTicks > 0) {
            openTicks--;
            if (openTicks % 5 == 0)
                ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.8, getZ(), 6, 0.8, 0.5, 0.8, 0.01);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (source.is(DamageTypeTags.IS_FIRE)) {
                if (!open()) crack();
            } else if (!open()) {
                glancing++;
                amount *= 0.1F;
            }
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.MAGMA_CREAM) || !held.getHoverName().getString().equals(PITCH)) return super.mobInteract(player, hand);
        if (!level().isClientSide() && !open()) {
            held.shrink(1);
            crack();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!open()) pose("attack", 20);
        return super.doHurtTarget(level, target);
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
}
