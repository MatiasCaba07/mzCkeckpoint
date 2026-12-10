package com.mzcheckpoint.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** The vanilla overworld biome source, unchanged. Its only job is to mark (and persist in level.dat) a RezeroMap (full regions) world. */
public final class RezeroRegionsBiomeSource extends BiomeSource {
    public static final MapCodec<RezeroRegionsBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i ->
        i.group(BiomeSource.CODEC.fieldOf("source").forGetter(s -> s.source)).apply(i, RezeroRegionsBiomeSource::new));
    private final BiomeSource source;

    public RezeroRegionsBiomeSource(BiomeSource source) { this.source = source; }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return source.possibleBiomes().stream(); }
    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) { return source.getNoiseBiome(x, y, z, sampler); }
}
