package com.mzcheckpoint.spirit;

import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Puck or Beatrice as an ally: floats beside its owner and looks at whoever the owner fights. It has no pact, mana or
 * spells any more (that system was removed); it is never saved with the world, so none is left behind.
 */
public class SpiritEntity extends PathfinderMob {
    private UUID owner;
    /** La Beatrice de la historia: sin dueño, quieta en la biblioteca y con quien se puede hablar. */
    public boolean story;

    public SpiritEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40);
    }

    void bind(ServerPlayer p) { owner = p.getUUID(); }

    public UUID owner() { return owner; }

    private ParticleOptions particle() {
        return getType() == SpiritService.PUCK ? ParticleTypes.SNOWFLAKE : ParticleTypes.WITCH;
    }

    @Override
    public void tick() {
        super.tick();
        if (story || !(level() instanceof ServerLevel level)) return;
        ServerPlayer p = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (p == null || !p.isAlive() || p.level() != level) {
            discard();
            return;
        }
        if (tickCount % 3 == 0) level.sendParticles(particle(), getX(), getY() + 0.3, getZ(), 1, 0.12, 0.12, 0.12, 0);
        Vec3 beside = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2).scale(1.3))
                .add(0, 1.4 + Math.sin(tickCount * 0.1) * 0.15, 0);
        Vec3 to = beside.subtract(position());
        if (to.lengthSqr() > 400) setPos(beside.x, beside.y, beside.z);
        else setDeltaMovement(to.scale(0.15));
        LivingEntity foe = p.getLastHurtMob() != null && p.tickCount - p.getLastHurtMobTimestamp() < 200
                ? p.getLastHurtMob() : p.getLastHurtByMob();
        setShiftKeyDown(p.isShiftKeyDown());          // Beatrice sits while her partner crouches
        LivingEntity look = foe != null && foe.isAlive() ? foe : p;
        Vec3 d = look.getEyePosition().subtract(getEyePosition());
        setYRot((float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90));
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (story && player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND) {
            com.mzcheckpoint.npc.MathersArc3.beatrice(p);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (owner != null && source.getEntity() != null && owner.equals(source.getEntity().getUUID())) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
}
