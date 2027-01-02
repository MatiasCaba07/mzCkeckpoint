package com.mzcheckpoint.worldgen.atlas;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * Biomas propios de Lugunica y el bioma vainilla al que equivalen. Los sistemas que reconocen el entorno por bioma (fauna, bestias,
 * culto, ecosistema, Lifaus) preguntan aqui para funcionar igual en un mundo de atlas. En otros mundos estos biomas no existen.
 */
public final class LugunicaBiomes {
    private LugunicaBiomes() {}

    private static ResourceKey<Biome> key(String name) {
        return ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("mzcheckpoint", name));
    }

    private static ResourceKey<Biome> own(ResourceKey<Biome> vanilla) {
        if (vanilla == Biomes.PLAINS) return key("llanura_de_lugunica");
        if (vanilla == Biomes.FOREST) return key("bosque_de_lugunica");
        if (vanilla == Biomes.DARK_FOREST) return key("bosque_velado");
        if (vanilla == Biomes.DESERT) return key("desierto_de_augria");
        if (vanilla == Biomes.WINDSWEPT_HILLS) return key("cumbres_de_lugunica");
        if (vanilla == Biomes.SNOWY_TAIGA) return key("taiga_del_norte");   // alli viven las bestias de frio
        if (vanilla == Biomes.SWAMP) return key("cienaga_de_lugunica");
        if (vanilla == Biomes.RIVER) return key("aguas_de_lugunica");
        if (vanilla == Biomes.TAIGA) return key("taiga_del_norte");
        if (vanilla == Biomes.STONY_PEAKS || vanilla == Biomes.DRIPSTONE_CAVES) return key("cumbres_de_lugunica");
        if (vanilla == Biomes.BADLANDS) return key("desierto_de_augria");
        return null;
    }

    public static boolean is(Holder<Biome> biome, ResourceKey<Biome> vanilla) {
        ResourceKey<Biome> mine = own(vanilla);
        return biome.is(vanilla) || mine != null && biome.is(mine);
    }

    /** Las mismas claves mas sus equivalentes propios, para registrar apariciones. */
    @SafeVarargs
    public static List<ResourceKey<Biome>> withOwn(ResourceKey<Biome>... vanilla) {
        List<ResourceKey<Biome>> all = new ArrayList<>();
        for (ResourceKey<Biome> v : vanilla) {
            all.add(v);
            ResourceKey<Biome> mine = own(v);
            if (mine != null) all.add(mine);
        }
        return all;
    }
}
