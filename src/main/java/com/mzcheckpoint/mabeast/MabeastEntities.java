package com.mzcheckpoint.mabeast;

import com.mzcheckpoint.worldgen.atlas.LugunicaBiomes;
import com.mzcheckpoint.crystal.CrystalService;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Registers the Mabeasts (entity types, attributes, natural spawning) for the whole Overworld: forest biomes in general, the Sanctuary's forest included with no special
 * treatment. Population is bounded three ways: the vanilla per-category mob cap (Wolgarm MONSTER, Rat AMBIENT, Wagpig CREATURE), a per-species cap around each spawn candidate
 * ({@link MabeastRules}) and normal despawning (none is persistent).
 * Spawn weights are low next to vanilla (zombie = 100). UNVERIFIED APIs: SpawnPlacements.register(type,placement,heightmap,predicate) and its predicate signature,
 * SpawnPlacementTypes, BiomeModifications.addSpawn, BiomeSelectors.foundInOverworld/tag/includeByKey, ServerLevelAccessor#getLevel, Monster.checkMonsterSpawnRules,
 * EntityType.Builder#sized/build(ResourceKey), FabricDefaultAttributeRegistry.register.
 */
public final class MabeastEntities implements ModInitializer {
    public static EntityType<Wolgarm> WOLGARM;
    public static EntityType<BlackWingedRat> RAT;
    public static EntityType<Wagpig> WAGPIG;
    public static EntityType<BarkBeast> BARK_BEAST;

    private static <T extends Mob> EntityType<T> reg(String id, EntityType.Builder<T> b) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, b.build(key));
    }

    @Override
    public void onInitialize() {
        MabeastSounds.init();
        PackHunt.init();
        CurseService.init();
        com.mzcheckpoint.events.WorldEventService.init();
        WOLGARM = reg("wolgarm", EntityType.Builder.of(Wolgarm::new, MobCategory.MONSTER).sized(0.7F, 0.95F).clientTrackingRange(8));
        RAT = reg("black_winged_rat", EntityType.Builder.of(BlackWingedRat::new, MobCategory.AMBIENT).sized(0.4F, 0.4F).clientTrackingRange(8));
        WAGPIG = reg("wagpig", EntityType.Builder.of(Wagpig::new, MobCategory.CREATURE).sized(1.0F, 1.0F).clientTrackingRange(8));
        // de la historia: no aparece sola en el mundo
        BARK_BEAST = reg("bark_beast", EntityType.Builder.of(BarkBeast::new, MobCategory.MONSTER).sized(1.4F, 1.4F).clientTrackingRange(10));
        FabricDefaultAttributeRegistry.register(BARK_BEAST, BarkBeast.attributes());
        FabricDefaultAttributeRegistry.register(WOLGARM, Wolgarm.attributes());
        FabricDefaultAttributeRegistry.register(RAT, BlackWingedRat.attributes());
        FabricDefaultAttributeRegistry.register(WAGPIG, Wagpig.attributes());

        SpawnPlacements.register(WOLGARM, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MabeastEntities::canSpawnWolgarm);
        SpawnPlacements.register(RAT, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, MabeastEntities::canSpawnRat);
        SpawnPlacements.register(WAGPIG, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MabeastEntities::canSpawnWagpig);

        var forests = BiomeSelectors.foundInOverworld().and(BiomeSelectors.tag(BiomeTags.IS_FOREST));
        var taiga = BiomeSelectors.foundInOverworld().and(BiomeSelectors.tag(BiomeTags.IS_TAIGA));
        // Wolgarm: dense dark forest most of all, then forests and taiga; packs of 2-4.
        BiomeModifications.addSpawn(forests, MobCategory.MONSTER, WOLGARM, 4, 2, 4);
        BiomeModifications.addSpawn(taiga, MobCategory.MONSTER, WOLGARM, 3, 2, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(LugunicaBiomes.withOwn(Biomes.DARK_FOREST)), MobCategory.MONSTER, WOLGARM, 8, 3, 5);
        // Black-Winged Rat: any forest, small flocks of 2-3.
        BiomeModifications.addSpawn(forests, MobCategory.AMBIENT, RAT, 4, 2, 3);
        // Wagpig: forests and taiga, alone or in pairs.
        BiomeModifications.addSpawn(forests, MobCategory.CREATURE, WAGPIG, 3, 1, 2);
        BiomeModifications.addSpawn(taiga, MobCategory.CREATURE, WAGPIG, 3, 1, 2);
    }

    // ---- spawn rules -------------------------------------------------------------------------------
    private static boolean crowded(ServerLevelAccessor level, BlockPos pos, Class<? extends Mob> cls, int max) {
        return level.getLevel().getEntitiesOfClass(cls, new AABB(pos).inflate(MabeastRules.POP_RADIUS)).size() >= max;
    }

    /** Dark places only (vanilla monster rules: not Peaceful, dark enough) and well away from villages. */
    static boolean canSpawnWolgarm(EntityType<Wolgarm> t, ServerLevelAccessor level, EntitySpawnReason r, BlockPos pos, RandomSource rnd) {
        return !CrystalService.isProtected(level.getLevel(), pos) && Monster.checkMonsterSpawnRules(t, level, r, pos, rnd)
            && level.getLevel().getEntities((Entity) null, new AABB(pos).inflate(64), e -> e.getType() == EntityType.VILLAGER).isEmpty()
            && !crowded(level, pos, Wolgarm.class, MabeastRules.POP_WOLGARM);
    }

    /** Free air (3 high), above sea level, in forest shade rather than open sun. */
    static boolean canSpawnRat(EntityType<BlackWingedRat> t, ServerLevelAccessor level, EntitySpawnReason r, BlockPos pos, RandomSource rnd) {
        return !CrystalService.isProtected(level.getLevel(), pos) && pos.getY() > level.getSeaLevel() && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.above(2)).isAir()
            && level.getRawBrightness(pos, 0) <= 11 && !crowded(level, pos, BlackWingedRat.class, MabeastRules.POP_RAT);
    }

    /** Only on soil (grass, dirt, podzol...) with at least a little light; never in the open dark or on stone/sand. */
    static boolean canSpawnWagpig(EntityType<Wagpig> t, ServerLevelAccessor level, EntitySpawnReason r, BlockPos pos, RandomSource rnd) {
        return !CrystalService.isProtected(level.getLevel(), pos) && level.getBlockState(pos.below()).is(BlockTags.DIRT) && level.getRawBrightness(pos, 0) >= 4 && !crowded(level, pos, Wagpig.class, MabeastRules.POP_WAGPIG);
    }
}
