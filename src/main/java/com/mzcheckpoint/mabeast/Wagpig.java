package com.mzcheckpoint.mabeast;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wagpig ("rock pig"): slow, very tough (stone-hard hide: armour + knockback resistance), territorial. It ignores the player until they come within
 * {@link MabeastRules#WAGPIG_WARN} blocks of it or hit it, then charges; it never strays more than {@link MabeastRules#WAGPIG_LEASH} blocks from where it first stood.
 * Not affected by the Witch scent. UNVERIFIED APIs: Attributes.ATTACK_KNOCKBACK/ARMOR.
 */
public final class Wagpig extends PathfinderMob implements com.mzcheckpoint.RewindAware {
    private BlockPos home;
    private int lastCharge = -100, lastAlert = -200;

    public Wagpig(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ARMOR, 8.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.ATTACK_KNOCKBACK, 1.5).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new MabeastGoals.AvoidPerimeter(this));                // crystal perimeters
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.7, true));                  // the charge
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new MabeastGoals.NoticePlayer(this, scent -> MabeastRules.WAGPIG_WARN, true));
    }

    // ---- territory persistence (M3): saved with the entity and restored by Return by Death, so it never adopts a new spot
    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("HasHome", home != null);
        if (home != null) { out.putInt("HomeX", home.getX()); out.putInt("HomeY", home.getY()); out.putInt("HomeZ", home.getZ()); }
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        home = in.getBooleanOr("HasHome", false) ? new BlockPos(in.getIntOr("HomeX", 0), in.getIntOr("HomeY", 0), in.getIntOr("HomeZ", 0)) : null;
    }

    @Override public Object rewindState() { return home; }
    @Override public void restoreRewind(Object o) { if (o instanceof BlockPos b) home = b; }

    /** Territory = where it was first seen (lazy: the spawn position is not known in the constructor), enforced here because Mob#restrictTo does not exist in 1.21.11. Saved since M3 (older Wagpigs without it adopt their current spot once). */
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        var tgt = getTarget();
        if (tgt != null && tickCount - lastCharge >= 100 && distanceToSqr(tgt) < 100.0 && distanceToSqr(tgt) > 16.0) {
            lastCharge = tickCount;
            MabeastSounds.play(this, MabeastSounds.WAGPIG_CHARGE, 1.0F);
        }
        if (home == null) { home = blockPosition(); return; }
        if (com.mzcheckpoint.crystal.CrystalService.isProtected(level(), home)) home = blockPosition();   // never walk back into a crystal perimeter
        double d2 = distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        int leash = MabeastRules.WAGPIG_LEASH;
        if (getTarget() != null && d2 > (leash + 10.0) * (leash + 10.0)) setTarget(null);                       // do not chase beyond the territory
        if (getTarget() == null && d2 > (double) leash * leash && tickCount % 20 == 0)
            getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.9);                      // walk back home
    }

    /** The grunt-and-snort that comes before a charge, the first time it spots a threat (not more than once every 5 s). */
    @Override
    public void setTarget(LivingEntity target) {
        boolean had = getTarget() != null;
        super.setTarget(target);
        if (!had && target != null && tickCount - lastAlert >= 100) {
            lastAlert = tickCount;
            MabeastSounds.play(this, MabeastSounds.WAGPIG_ALERT, 1.0F);
        }
    }

    /** Replaces the vanilla step sound: heavy stomps, harder and with stone cracks during a charge. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        boolean run = MabeastSounds.running(this);
        MabeastSounds.play(this, run ? MabeastSounds.WAGPIG_STEP_RUN : MabeastSounds.WAGPIG_STEP, run ? 1.0F : 0.8F);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) MabeastSounds.play(this, MabeastSounds.WAGPIG_IMPACT, 1.0F);
        return hit;
    }

    /** Angry (has a target): the warning; otherwise heavy breathing, snorts and grunts. */
    @Override protected SoundEvent getAmbientSound() { return getTarget() != null ? MabeastSounds.WAGPIG_WARN : MabeastSounds.WAGPIG_AMBIENT; }

    /** Crystal perimeters: no automatic spawn inside an active perimeter (UNVERIFIED API: Mob#checkSpawnRules(LevelAccessor,EntitySpawnReason), EntitySpawnReason constants). */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.EntitySpawnReason reason) {
        return com.mzcheckpoint.crystal.CrystalService.spawnAllowed(level, reason, blockPosition()) && super.checkSpawnRules(level, reason);
    }

    /** Crystal perimeters: this mob can never step into an active perimeter (UNVERIFIED API: Entity#move(MoverType,Vec3)). */
    @Override
    public void move(net.minecraft.world.entity.MoverType type, net.minecraft.world.phys.Vec3 movement) { super.move(type, MabeastGoals.keepOut(this, movement)); }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return MabeastSounds.WAGPIG_HURT; }
    @Override protected SoundEvent getDeathSound() { return MabeastSounds.WAGPIG_DEATH; }
}
