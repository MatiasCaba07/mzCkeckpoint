package com.mzcheckpoint.mabeast;

import com.mzcheckpoint.worldgen.atlas.LugunicaBiomes;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mzcheckpoint.fauna.FaunaService;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Registers the large Mabeasts: entity types, attributes, sounds, drops and natural spawning. */
public final class BeastService implements ModInitializer {
    public static final Map<BeastKind, EntityType<Beast>> TYPES = new EnumMap<>(BeastKind.class);
    private static final Map<String, SoundEvent> SOUNDS = new HashMap<>();

    public static SoundEvent sound(BeastKind k, String ev) { return SOUNDS.get(k.id + "." + ev); }

    @Override
    public void onInitialize() {
        for (BeastKind k : BeastKind.values()) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", k.id));
            EntityType.Builder<Beast> builder = EntityType.Builder.<Beast>of((t, l) -> new Beast(t, l, k), k.harmless() ? MobCategory.AMBIENT : MobCategory.MONSTER)
                .sized(k.width, k.height).clientTrackingRange(k == BeastKind.SANDWORM ? 16 : 10);
            if (k == BeastKind.EMBER_SALAMANDER || k == BeastKind.HUNGRY_HORSE_KING) builder.fireImmune();
            EntityType<Beast> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
            TYPES.put(k, type);
            FabricDefaultAttributeRegistry.register(type, Beast.attributes(k));
            SpawnPlacements.register(type, k == BeastKind.RIVER_BITER || k == BeastKind.LAKE_TURTLE ? SpawnPlacementTypes.IN_WATER : SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BeastService::canSpawn);
            for (String ev : List.of("ambient", "alert", "attack", "hurt", "death", "step", "throw")) {
                if (ev.equals("throw") && k != BeastKind.SNOW_BLIGHT) continue;
                Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "beast." + k.id + "." + ev);
                SOUNDS.put(k.id + "." + ev, Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
            }
        }
        for (String id : ITEMS) item(id);

        // Weights are far below vanilla monsters (zombie = 100).
        spawn(BeastKind.GUILTYLOWE, 3, 1, 1, Biomes.DARK_FOREST, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA);
        spawn(BeastKind.ORTHRUS, 2, 1, 1, Biomes.SNOWY_TAIGA, Biomes.GROVE);
        spawn(BeastKind.SNOW_BLIGHT, 2, 1, 1, Biomes.SNOWY_TAIGA, Biomes.SNOWY_PLAINS, Biomes.SNOWY_SLOPES, Biomes.GROVE);
        spawn(BeastKind.HORNED_MOUSE, 8, 2, 4, Biomes.PLAINS, Biomes.FOREST, Biomes.MEADOW, Biomes.BIRCH_FOREST);
        spawn(BeastKind.POSSUM, 5, 2, 3, Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.DARK_FOREST);
        spawn(BeastKind.BENESCY, 2, 1, 1, Biomes.DARK_FOREST, Biomes.WINDSWEPT_FOREST);
        spawn(BeastKind.COURTESAN_BEAR, 3, 1, 1, Biomes.FLOWER_FOREST, Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.DARK_FOREST);
        spawn(BeastKind.ABONSCONDA, 4, 1, 2, Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES);
        spawn(BeastKind.MISFORTUNE_BIRD, 3, 1, 2, Biomes.PLAINS, Biomes.DARK_FOREST, Biomes.SWAMP, Biomes.WINDSWEPT_HILLS);
        // own species
        spawn(BeastKind.HORNED_WOLF, 4, 2, 4, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.STONY_PEAKS, Biomes.TAIGA);
        spawn(BeastKind.THORN_DEER, 3, 1, 2, Biomes.FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.TAIGA);
        spawn(BeastKind.FROST_FOX, 6, 1, 3, Biomes.SNOWY_TAIGA, Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES);
        spawn(BeastKind.SWAMP_TOAD, 5, 1, 3, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        spawn(BeastKind.BORER_MOLE, 3, 1, 1, Biomes.DRIPSTONE_CAVES, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_FOREST);
        spawn(BeastKind.RIVER_BITER, 4, 1, 1, Biomes.RIVER);
        spawn(BeastKind.LAKE_TURTLE, 2, 1, 1, Biomes.PLAINS, Biomes.FOREST, Biomes.SWAMP);
        spawn(BeastKind.PLAINS_RUNNER, 3, 1, 2, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        spawn(BeastKind.CLIFF_STALKER, 3, 1, 1, Biomes.STONY_PEAKS, Biomes.JAGGED_PEAKS, Biomes.WINDSWEPT_HILLS, Biomes.STONY_SHORE);
        spawn(BeastKind.RUIN_LIZARD, 4, 1, 2, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BADLANDS);
        spawn(BeastKind.ROOT_BEETLE, 2, 1, 1, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.DARK_FOREST);
        spawn(BeastKind.CAVE_SPIDER, 4, 1, 2, Biomes.DRIPSTONE_CAVES, Biomes.LUSH_CAVES);
        spawn(BeastKind.EMBER_SALAMANDER, 4, 1, 2, Biomes.BASALT_DELTAS);
        spawn(BeastKind.ASH_CROW, 3, 1, 2, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.BADLANDS);
        // Augria (desert)
        spawn(BeastKind.SANDWORM, 3, 1, 1, Biomes.DESERT);
        spawn(BeastKind.FEATHERED_MOLE, 2, 1, 1, Biomes.DESERT);
        spawn(BeastKind.HUNGRY_HORSE_KING, 1, 1, 1, Biomes.DESERT);
    }

    private static final String[] ITEMS = {"ember_gland", "root_carapace", "guiltylowe_fang", "orthrus_horn", "snow_blight_pelt", "courtesan_flower", "abonsconda_scale"};

    @SafeVarargs
    private static void spawn(BeastKind k, int weight, int min, int max, ResourceKey<Biome>... biomes) {
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(LugunicaBiomes.withOwn(biomes)), k.harmless() ? MobCategory.AMBIENT : MobCategory.MONSTER, TYPES.get(k), weight, min, max);
    }

    private static void item(String id) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", id));
        Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)
            .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.mzcheckpoint." + id + ".lore"))))));
    }

    /** Not Peaceful (and dark, for the dangerous ones) plus: outside crystals, protected areas and anything somebody built, and only a few around. */
    private static boolean canSpawn(EntityType<Beast> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource rnd) {
        var lv = level.getLevel();
        BeastKind k = TYPES.entrySet().stream().filter(e -> e.getValue() == type).findFirst().orElseThrow().getKey();
        // the small harmless ones also come out by day; the rest need darkness
        boolean light = k.harmless() ? level.getDifficulty() != Difficulty.PEACEFUL : Monster.checkMonsterSpawnRules(type, level, reason, pos, rnd);
        return light
            && !FaunaService.protectedAt(lv, pos.getX(), pos.getZ(), 16) && !FaunaService.humanMade(lv, pos)
            && lv.getEntitiesOfClass(Beast.class, new AABB(pos).inflate(96), b -> b.kind() == k).size() < k.cap;
    }
}
