package com.mzcheckpoint.mabeast;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Black-Winged Rat: tiny flying rat with bat-like wings. Harmless: it never attacks, flees from players that come close (and from Wolgarms), panics when hurt,
 * and with Witch scent level 2+ is drawn to the player from a distance out of curiosity.
 * UNVERIFIED APIs: FlyingMoveControl(Mob,int,boolean), FlyingPathNavigation(Mob,Level), WaterAvoidingRandomFlyingGoal, Attributes.FLYING_SPEED, PanicGoal(PathfinderMob,double).
 */
public final class BlackWingedRat extends PathfinderMob {
    public BlackWingedRat(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.FLYING_SPEED, 0.5).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new MabeastGoals.AvoidPerimeter(this, 3.0));   // crystal perimeters
        goalSelector.addGoal(0, new PanicGoal(this, 1.6));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 8.0F, 1.0, 1.5));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Wolgarm.class, 10.0F, 1.0, 1.5));
        goalSelector.addGoal(2, new MabeastGoals.Curiosity(this));
        goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 1.0));
    }

    private int alertCooldown, flapCooldown, replyAt;
    private double lastSpeed;

    /** Sounds only (no behaviour): take-off when it bursts into speed, soft wing flaps while it travels, an alert when a player comes close. */
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        double v = getDeltaMovement().length();
        if (alertCooldown > 0) alertCooldown--;
        if (flapCooldown > 0) flapCooldown--;
        if (replyAt > 0 && tickCount >= replyAt) {
            replyAt = 0;
            MabeastSounds.play(this, MabeastSounds.RAT_REPLY, 0.8F);
        }
        if (v > 0.17 && lastSpeed < 0.07 && flapCooldown == 0) {
            MabeastSounds.play(this, MabeastSounds.RAT_TAKEOFF, 0.9F);
            flapCooldown = 50;
        } else if (v > 0.2 && flapCooldown == 0 && tickCount % 7 == 0) {             // fleeing: quick beats
            MabeastSounds.play(this, MabeastSounds.RAT_FLAP_FAST, 0.6F);
            flapCooldown = 6;
        } else if (v > 0.08 && flapCooldown == 0 && tickCount % 14 == 0) {           // cruising: louder the faster it goes
            MabeastSounds.play(this, MabeastSounds.RAT_FLAP, (float) Math.min(0.55, 0.3 + v));
            flapCooldown = 12;
        }
        if (alertCooldown == 0 && tickCount % 10 == 0) {
            Player p = level().getNearestPlayer(this, 7.0);
            if (p != null && !p.isSpectator()) {
                MabeastSounds.play(this, MabeastSounds.RAT_ALERT, 1.0F);
                alertCooldown = 160;
                alarmWolgarms(p);
            }
        }
        lastSpeed = v;
    }

    /** ADAPTATION (not canon): a rat that spots a player with a strong Witch scent draws idle Wolgarms nearby toward them (walking only; real hunting still needs the pack to notice the player). */
    private void alarmWolgarms(Player p) {
        if (level().isClientSide()) return;
        int r = MabeastRules.ratAlarmRadius(MabeastGoals.scentOf(p));
        if (r <= 0) return;
        for (Wolgarm w : level().getEntitiesOfClass(Wolgarm.class, getBoundingBox().inflate(r), o -> o.isAlive() && o.getTarget() == null && !o.isRetreating()))
            if (w.distanceTo(p) > 12) w.getNavigation().moveTo(p, 1.0);
    }

    /** Now and then a call; the other rats within 24 blocks may answer a moment later. */
    @Override protected SoundEvent getAmbientSound() {
        if (getRandom().nextInt(4) != 0) return MabeastSounds.RAT_AMBIENT;
        if (!level().isClientSide())
            for (BlackWingedRat r : level().getEntitiesOfClass(BlackWingedRat.class, getBoundingBox().inflate(24.0), o -> o != this && o.isAlive()))
                if (getRandom().nextBoolean()) r.replyAt = r.tickCount + 12 + getRandom().nextInt(30);
        return MabeastSounds.RAT_CALL;
    }

    /** Crystal perimeters: no automatic spawn inside an active perimeter (UNVERIFIED API: Mob#checkSpawnRules(LevelAccessor,EntitySpawnReason), EntitySpawnReason constants). */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.EntitySpawnReason reason) {
        return com.mzcheckpoint.crystal.CrystalService.spawnAllowed(level, reason, blockPosition()) && super.checkSpawnRules(level, reason);
    }

    /** Crystal perimeters: this mob can never step into an active perimeter (UNVERIFIED API: Entity#move(MoverType,Vec3)). */
    @Override
    public void move(net.minecraft.world.entity.MoverType type, net.minecraft.world.phys.Vec3 movement) { super.move(type, MabeastGoals.keepOut(this, movement)); }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return MabeastSounds.RAT_HURT; }
    @Override protected SoundEvent getDeathSound() { return MabeastSounds.RAT_DEATH; }
}
