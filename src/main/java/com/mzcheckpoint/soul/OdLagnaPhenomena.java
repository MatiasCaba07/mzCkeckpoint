package com.mzcheckpoint.soul;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import com.mzcheckpoint.garden.GardenService;
import com.mzcheckpoint.memory.MemoryKeys;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;

/**
 * How Od Lagna and the lesser spirits show themselves in the world: rare, quiet and never harmful. What happens depends on what Od Lagna
 * holds (a departure near you) or on what it cannot hold (a soul that has come back several times). Nothing happens in Echidna's Garden.
 */
final class OdLagnaPhenomena {
    private static final long COOLDOWN = 20L * 60 * 8;

    private final Map<UUID, Long> next = new HashMap<>();
    private final Random rng = new Random();

    void clear() { next.clear(); }

    /** Call every few seconds for each living player. */
    void tick(ServerPlayer p, ServerLevel level, SoulProfile s, boolean exceptional, OdLagnaRecord lagna) {
        if (level.dimension().equals(GardenService.DIM)) return;
        long now = level.getServer().getTickCount();
        if (now < next.getOrDefault(p.getUUID(), 0L)) return;

        OdLagnaRecord.Entry near = lagna.traceNear(MemoryKeys.cleanId(level.dimension().toString()), p.getX(), p.getY(), p.getZ(), 6.0);
        if (near != null) {
            // a distorted record leaves a darker trace, and one that denies itself says so
            level.sendParticles(near.distorted() ? ParticleTypes.ASH : ParticleTypes.END_ROD, near.x() + 0.5, near.y() + 1.0, near.z() + 0.5, 10, 0.5, 0.8, 0.5, 0.01);
            SoulService.observe(p, near.has(OdLagnaRecord.Distortion.CONTRADICTED) ? SoulObservation.RECORD_CONTRADICTION
                    : near.identity() == null ? SoulObservation.RECORD_NAMELESS : SoulObservation.DEPARTURE_TRACE);
            wait(p, now);
            return;
        }
        if (exceptional && s.returns() >= 3 && rng.nextInt(60) == 0) {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 6, r = 3.0 - i * 0.1;
                level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX() + Math.cos(a) * r, p.getY() + i * 0.08, p.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.8F, 0.4F);
            SoulService.observe(p, SoulObservation.LAGNA_SEARCHES);
            SoulCharacters.react(p, SoulObservation.LAGNA_SEARCHES);
            wait(p, now);
            return;
        }
        BlockPos at = p.blockPosition();
        long day = level.getDayTime() % 24000L;
        if (day > 13000L && day < 23000L && level.canSeeSky(at) && level.getBiome(at).is(BiomeTags.IS_FOREST) && rng.nextInt(90) == 0) {
            level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.4, p.getZ(), 14, 1.6, 0.8, 1.6, exceptional ? 0.12 : 0.005);
            SoulService.observe(p, exceptional ? SoulObservation.SPIRITS_SCATTER : SoulObservation.SPIRITS_GATHER);
            wait(p, now);
        }
    }

    private void wait(ServerPlayer p, long now) { next.put(p.getUUID(), now + COOLDOWN); }
}
