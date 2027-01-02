package com.mzcheckpoint.worldgen.atlas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mzcheckpoint.worldgen.priestella.PriestellaTerrain;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Biomas de un mundo de atlas: el rol de cada columna se traduce al bioma que indica el preset. Marca ademas el mundo en level.dat. */
public final class AtlasBiomeSource extends BiomeSource {
    public static final MapCodec<AtlasBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i ->
        i.group(Codec.STRING.fieldOf("atlas").forGetter(s -> s.name),
            Codec.unboundedMap(Codec.STRING, Biome.CODEC).fieldOf("biomes").forGetter(s -> s.biomes)).apply(i, AtlasBiomeSource::new));
    private static final int CACHE_LIMIT = 200_000;

    private final String name;
    private final Map<String, Holder<Biome>> biomes;
    private final ConcurrentHashMap<Long, Holder<Biome>> cache = new ConcurrentHashMap<>();

    public AtlasBiomeSource(String name, Map<String, Holder<Biome>> biomes) {
        this.name = name;
        this.biomes = biomes;
    }

    public String atlasName() { return name; }
    public Atlas atlas() { return Atlas.get(name); }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return biomes.values().stream().distinct(); }

    /** x, y, z en celdas de 4 bloques. El bioma no depende de la altura. */
    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        long key = ((long) x << 32) ^ (z & 0xffffffffL);
        Holder<Biome> cached = cache.get(key);
        if (cached != null) return cached;
        int bx = x * 4 + 2, bz = z * 4 + 2;
        Atlas atlas = atlas();
        int[] city = atlas.priestella();
        String role = PriestellaTerrain.distance(bx - city[0], bz - city[1]) <= PriestellaTerrain.DIKE ? "priestella" : atlas.biome(bx, bz);
        Holder<Biome> found = biomes.get(role);
        if (found == null) throw new IllegalStateException("[mzcheckpoint] el preset no define bioma para el rol " + role);
        if (cache.size() >= CACHE_LIMIT) cache.clear();
        cache.put(key, found);
        return found;
    }
}
