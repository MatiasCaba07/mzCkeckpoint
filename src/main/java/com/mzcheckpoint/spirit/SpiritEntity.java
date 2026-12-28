package com.mzcheckpoint.spirit;

import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * A summoned spirit: floats beside its partner and attacks whoever the partner fights. It is never saved with the
 * world (the pact is what persists), so none is left behind.
 */
public class SpiritEntity extends PathfinderMob {
    private UUID owner;
    private Contract contract = new Contract("lesser", Element.YIN, 0);
    private int life = -1, cooldown;

    public SpiritEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40);
    }

    void bind(ServerPlayer p, Contract c, int lifeTicks) {
        owner = p.getUUID();
        contract = c;
        life = lifeTicks;
    }

    public UUID owner() { return owner; }
    Contract contract() { return contract; }

    private ParticleOptions particle() {
        return switch (contract.element()) {
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SNOWFLAKE;
            case WIND -> ParticleTypes.CLOUD;
            case EARTH -> ParticleTypes.HAPPY_VILLAGER;
            case YIN -> ParticleTypes.WITCH;
            case YANG -> ParticleTypes.END_ROD;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer p = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (p == null || !p.isAlive() || p.level() != level || (life > 0 && --life == 0)) {
            discard();
            return;
        }
        if (tickCount % 3 == 0) level.sendParticles(particle(), getX(), getY() + 0.3, getZ(), contract.named() ? 1 : 3, 0.12, 0.12, 0.12, 0);
        Vec3 beside = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2).scale(1.3))
                .add(0, 1.4 + Math.sin(tickCount * 0.1) * 0.15, 0);
        Vec3 to = beside.subtract(position());
        if (to.lengthSqr() > 400) setPos(beside.x, beside.y, beside.z);
        else setDeltaMovement(to.scale(0.15));
        LivingEntity foe = p.getLastHurtMob() != null && p.tickCount - p.getLastHurtMobTimestamp() < 200
                ? p.getLastHurtMob() : p.getLastHurtByMob();
        if (cooldown > 0) cooldown--;
        else if (foe != null && foe.isAlive() && foe != p && distanceToSqr(foe) < 400) {
            strike(p, foe);
            cooldown = 60 - contract.rank() * 8;
        }
        setShiftKeyDown(p.isShiftKeyDown());          // Beatrice sits while her partner crouches
        LivingEntity look = foe != null && foe.isAlive() ? foe : p;
        Vec3 d = look.getEyePosition().subtract(getEyePosition());
        setYRot((float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90));
        yBodyRot = yHeadRot = getYRot();
    }

    /** One blow of the spirit's attribute. */
    void strike(ServerPlayer p, LivingEntity foe) {
        ServerLevel level = (ServerLevel) level();
        float damage = 2 + contract.rank() * 2.5F;
        Vec3 from = getEyePosition(), to = foe.getEyePosition().subtract(from);
        for (int i = 1; i <= 8; i++) {
            Vec3 at = from.add(to.scale(i / 8.0));
            level.sendParticles(particle(), at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0);
        }
        foe.invulnerableTime = 0;
        foe.hurtServer(level, level.damageSources().indirectMagic(this, p), damage);
        SpiritService.afterBlow(p, foe, contract);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (owner != null && source.getEntity() != null && owner.equals(source.getEntity().getUUID())) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; }
}
