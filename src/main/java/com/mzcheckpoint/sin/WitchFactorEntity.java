package com.mzcheckpoint.sin;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A loose Witch Factor: a dark wisp that drifts towards a player who can host it. Cannot be hurt. */
public class WitchFactorEntity extends PathfinderMob {
    private String sin = "sloth";

    public WitchFactorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    public String sin() { return sin; }
    public void setSin(String s) { sin = s; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.4, getZ(), 2, 0.12, 0.12, 0.12, 0.005);
        level.sendParticles(ParticleTypes.WITCH, getX(), getY() + 0.4, getZ(), 1, 0.2, 0.2, 0.2, 0);
        if (tickCount < 60) return;                 // lingers a moment where it appeared
        if (Sins.holder(level.getServer(), sin) != null) { discard(); return; }     // someone already bears it
        ServerPlayer best = null;
        double bestDist = 48 * 48;
        for (ServerPlayer p : level.players()) {
            double d = p.distanceToSqr(this);
            if (d < bestDist && Sins.canHost(p, sin)) { best = p; bestDist = d; }
        }
        if (best == null) { setDeltaMovement(Vec3.ZERO); return; }
        Vec3 to = best.position().add(0, 1, 0).subtract(position());
        setDeltaMovement(to.normalize().scale(0.08));
        if (to.lengthSqr() < 1.2) {
            Sins.grant(best, sin);
            discard();
        }
    }

    @Override public boolean isPushable() { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("Sin", sin);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        sin = in.getStringOr("Sin", "sloth");
    }
}
