package com.mzcheckpoint.body.mc;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.ItemLike;

/**
 * Plantas de First Aid Enhanced: planta de seda (hilo para vendas) y amapola dormida (cápsula para el opio). Versión simplificada: cultivos de 4 edades
 * con crecimiento por tick aleatorio (Enhanced usa una entidad de bloque con su propio reloj, no portada). Cosecha de la seda con clic derecho en edad 3
 * (vuelve a edad 2); la amapola se cosecha rompiéndola. Los drops están en data/loot_table/blocks. Generación solo en chunks nuevos.
 * UNVERIFIED APIs (1.21.11): CropBlock#getAgeProperty/getMaxAge/getBaseSeedId/createBlockStateDefinition (patrón de BeetrootBlock), Block#useWithoutItem,
 *   BiomeModifications.addFeature, Item.Properties#useItemDescriptionPrefix.
 */
public final class BodyPlants {
    private BodyPlants() {}

    public static final class Plant extends CropBlock {
        public static final IntegerProperty AGE3 = BlockStateProperties.AGE_3;
        private final boolean silk;
        Plant(Properties p, boolean silk) { super(p); this.silk = silk; }
        @Override protected IntegerProperty getAgeProperty() { return AGE3; }
        @Override public int getMaxAge() { return 3; }
        @Override protected ItemLike getBaseSeedId() { return silk ? SILK_SEEDS : POPPY_SEEDS; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE3); }
        @Override protected int getBonemealAgeIncrease(Level level) { return 1; }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (level.getRawBrightness(pos, 0) >= 9 && getAge(state) < getMaxAge() && random.nextInt(4) == 0) level.setBlock(pos, getStateForAge(getAge(state) + 1), 2);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!silk || getAge(state) < getMaxAge()) return InteractionResult.PASS;
            if (level instanceof ServerLevel sl) {
                level.setBlock(pos, getStateForAge(getMaxAge() - 1), 3);
                Block.popResource(sl, pos, new ItemStack(SILK, 2));
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static Block SILK_PLANT, SLEEPING_POPPY;
    public static Item SILK, SILK_SEEDS, POPPY_SEEDS, POPPY_CAPSULE;

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath("mzcheckpoint", n); }

    private static Block block(String n, boolean silk) {
        ResourceKey<Block> k = ResourceKey.create(Registries.BLOCK, id(n));
        return Registry.register(BuiltInRegistries.BLOCK, k, new Plant(BlockBehaviour.Properties.of().noCollision().randomTicks().instabreak().sound(SoundType.CROP)
            .pushReaction(PushReaction.DESTROY).setId(k), silk));
    }

    private static Item item(String n, java.util.function.Function<Item.Properties, Item> f) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, id(n));
        return Registry.register(BuiltInRegistries.ITEM, k, f.apply(new Item.Properties().setId(k).useItemDescriptionPrefix()));
    }

    /** Llamar después de registrar los ítems base (BodyItems.onInitialize). */
    public static void init() {
        SILK_PLANT = block("silk_plant", true);
        SLEEPING_POPPY = block("sleeping_poppy", false);
        SILK = item("silk", Item::new);
        SILK_SEEDS = item("silk_seeds", p -> new BlockItem(SILK_PLANT, p));
        POPPY_SEEDS = item("poppy_seeds", p -> new BlockItem(SLEEPING_POPPY, p));
        POPPY_CAPSULE = item("poppy_capsule", Item::new);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SWAMP), GenerationStep.Decoration.VEGETAL_DECORATION,
            ResourceKey.create(Registries.PLACED_FEATURE, id("sleeping_poppy_patch")));
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.OLD_GROWTH_SPRUCE_TAIGA),
            GenerationStep.Decoration.VEGETAL_DECORATION, ResourceKey.create(Registries.PLACED_FEATURE, id("silk_plant_patch")));
    }
}
