package com.mzcheckpoint.client.witch;

import com.mzcheckpoint.witch.ShadowFigure;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * Client effects of Satella's apparition: dark violet shadow particles that rise from her body and crawl along the ground (only the owner sees them, like the figure),
 * and the proximity (0..1) used by {@link WitchClient} for the local screen darkening. Particles are few and slow; nothing flashes.
 */
final class ShadowFx {
    private ShadowFx() {}

    private static final DustParticleOptions SHADOW = new DustParticleOptions(0x140A24, 1.9F);
    private static final DustParticleOptions SMOKE = new DustParticleOptions(0x070310, 2.6F);
    private static final DustParticleOptions SPARK = new DustParticleOptions(0x8A4BFF, 0.55F);

    /** Called every client tick for each ShadowFigure entity. */
    static void tick(ShadowFigure e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || e.ownerId() != mc.player.getId() || mc.isPaused()) return;
        var r = e.getRandom();
        double x = e.getX(), y = e.getY(), z = e.getZ();
        int t = e.tickCount;
        if (t % 2 == 0) {                                       // shadow rising from her body
            e.level().addParticle(SHADOW, x + (r.nextDouble() - 0.5) * 1.3, y + 0.3 + r.nextDouble() * 3.2, z + (r.nextDouble() - 0.5) * 1.0, (r.nextDouble() - 0.5) * 0.01, 0.012 + r.nextDouble() * 0.014, (r.nextDouble() - 0.5) * 0.01);
        }
        if (t % 3 == 0) {                                       // black smoke crawling out along the ground
            double ang = r.nextDouble() * Math.PI * 2;
            e.level().addParticle(SMOKE, x + Math.cos(ang) * 0.6, y + 0.12, z + Math.sin(ang) * 0.6, Math.cos(ang) * 0.025, 0.002, Math.sin(ang) * 0.025);
        }
        if (t % 3 == 0) {                                       // violet sparks: the aura
            e.level().addParticle(SPARK, x + (r.nextDouble() - 0.5) * 1.6, y + 0.5 + r.nextDouble() * 2.8, z + (r.nextDouble() - 0.5) * 1.6, 0, 0.02, 0);
        }
    }

    /** 0 (none or far) .. 1 (very close) for the nearest apparition of the local player; 40-block radius. */
    static float proximity(Minecraft mc) {
        if (mc.level == null || mc.player == null) return 0F;
        double best = 40.0 * 40.0;
        AABB box = mc.player.getBoundingBox().inflate(40.0);
        for (Entity en : mc.level.getEntities((Entity) null, box, x -> x instanceof ShadowFigure f && f.ownerId() == mc.player.getId())) {
            best = Math.min(best, en.distanceToSqr(mc.player));
        }
        double d = Math.sqrt(best);
        return d >= 40.0 ? 0F : (float) (1.0 - d / 40.0);
    }
}
