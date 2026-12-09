package com.mzcheckpoint.garden;

import java.util.LinkedHashMap;
import java.util.Map;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Own blocks of the Garden of Echidna (textures/models: tools/art/gen_garden_resources.py).
 * All are unbreakable in survival (strength -1); the Garden is also protected by {@link GardenService}.
 * UNVERIFIED APIs: BlockBehaviour#getShape signature (protected), Block#getStateForPlacement, BlockStateProperties.HORIZONTAL_FACING, Block.box.
 */
public final class GardenBlocks implements ModInitializer {
    public static final String MOD_ID = "mzcheckpoint";
    public static final Map<String, Block> ALL = new LinkedHashMap<>();
    public static Block GRASS, SOIL, TABLE, CHAIR, TEA_SET, POLE, LACE, TIP;

    /** Block whose outline/collision is a fixed box (the models are thinner than a full cube). */
    public static class Shaped extends Block {
        private final VoxelShape shape;
        public Shaped(Properties p, VoxelShape shape) { super(p); this.shape = shape; }
        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) { return shape; }
    }

    /** White iron chair; FACING is the direction the sitter looks at (the back is on the opposite side). */
    public static final class ChairBlock extends Shaped {
        public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        public ChairBlock(Properties p) {
            super(p, Block.box(1, 0, 1, 15, 9, 15));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }
        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
    }

    @Override
    public void onInitialize() {
        GRASS = reg("garden_grass", p -> new Block(p.sound(SoundType.GRASS)), false);
        SOIL = reg("garden_soil", p -> new Block(p.sound(SoundType.GRAVEL)), false);
        TABLE = reg("garden_table", p -> new Shaped(p.noOcclusion().sound(SoundType.METAL), Block.box(0, 0, 0, 16, 16, 16)), false);
        CHAIR = reg("garden_chair", p -> new ChairBlock(p.noOcclusion().sound(SoundType.METAL)), false);
        TEA_SET = reg("garden_tea_set", p -> new Shaped(p.noOcclusion().sound(SoundType.GLASS), Block.box(2, 0, 2, 14, 6, 14)), false);
        POLE = reg("garden_parasol_pole", p -> new Shaped(p.noOcclusion().sound(SoundType.METAL), Block.box(6, 0, 6, 10, 16, 10)), false);
        LACE = reg("garden_parasol_lace", p -> new Block(p.noOcclusion().sound(SoundType.WOOL)), false);
        TIP = reg("garden_parasol_tip", p -> new Shaped(p.noOcclusion().sound(SoundType.METAL), Block.box(6, 0, 6, 10, 16, 10)), false);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(e -> ALL.values().forEach(b -> e.accept(b)));
    }

    private static Block reg(String path, java.util.function.Function<BlockBehaviour.Properties, Block> make, boolean unused) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, id);
        Block b = make.apply(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).setId(bk));
        Registry.register(BuiltInRegistries.BLOCK, bk, b);
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(b, new Item.Properties().setId(ik).useBlockDescriptionPrefix()));
        ALL.put(path, b);
        return b;
    }
}
