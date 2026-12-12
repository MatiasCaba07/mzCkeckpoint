package com.mzcheckpoint.client.leviathan;

import com.mzcheckpoint.leviathan.WhaleParticles;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.particle.FlameParticle;

/** Client side of {@link WhaleParticles}: glowing, gravity-free sprites (same behaviour as the flame particle, own textures). */
public final class WhaleParticlesClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ParticleFactoryRegistry reg = ParticleFactoryRegistry.getInstance();
        reg.register(WhaleParticles.SHOCK, FlameParticle.Provider::new);
        reg.register(WhaleParticles.ACID, FlameParticle.Provider::new);
        reg.register(WhaleParticles.SPARK, FlameParticle.Provider::new);
    }
}
