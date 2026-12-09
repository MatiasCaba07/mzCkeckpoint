package com.mzcheckpoint.lifaus;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Blocks of the Great Tree of Flugel (Ballena Blanca, stage 2). Original textures from tools/art/gen_flugel_resources.py.
 *
 * - {@code flugel_bark}: pillar block, UNBREAKABLE (strength -1): a normal axe must never fell or hollow the Great Tree; only the
 *   encounter (stage 8) changes it, from code.
 * - {@code flugel_resonance_plate}: the panel where the Resonance Wedge will be used (stage 8). Unbreakable, faint light. Inert in stage 2.
 * - {@code flugel_leaves} / {@code flugel_leaves_pale}: canopy. Plain blocks (never decay), breakable by hand, opaque textures, light still
 *   passes (noOcclusion), no mob spawning on them.
 *
 * UNVERIFIED APIs (no Minecraft jars here): {@code BlockBehaviour.Properties#isValidSpawn((state,level,pos,type)->boolean)}, {@code #isSuffocating},
 * {@code #isViewBlocking}, {@code #lightLevel}, {@code #noOcclusion}, the rest follows SanctuaryBlocks/EcoBlocks.
 */
public final class LifausBlocks implements ModInitializer {
    public static final String MOD_ID = "mzcheckpoint";
    public static final Map<String, Block> ALL = new LinkedHashMap<>();
    public static Block BARK, LEAVES, LEAVES_PALE, PLATE;

    @Override
    public void onInitialize() {
        BARK = reg("flugel_bark", p -> new RotatedPillarBlock(p.strength(-1.0F, 3_600_000.0F).sound(SoundType.WOOD)
            .isValidSpawn((s, l, pos, t) -> false)));
        PLATE = reg("flugel_resonance_plate", p -> new Block(p.strength(-1.0F, 3_600_000.0F).sound(SoundType.AMETHYST)
            .lightLevel(s -> 5).isValidSpawn((s, l, pos, t) -> false)));
        LEAVES = reg("flugel_leaves", p -> new Block(p.strength(0.4F).sound(SoundType.GRASS).noOcclusion()
            .isValidSpawn((s, l, pos, t) -> false).isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos) -> false)));
        LEAVES_PALE = reg("flugel_leaves_pale", p -> new Block(p.strength(0.4F).sound(SoundType.GRASS).noOcclusion()
            .isValidSpawn((s, l, pos, t) -> false).isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos) -> false)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(e -> ALL.values().forEach(b -> e.accept(b)));
    }

    private static Block reg(String path, Function<BlockBehaviour.Properties, Block> make) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, path);
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, id);
        Block b = make.apply(BlockBehaviour.Properties.of().setId(bk));
        Registry.register(BuiltInRegistries.BLOCK, bk, b);
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(b, new Item.Properties().setId(ik).useBlockDescriptionPrefix()));
        ALL.put(path, b);
        return b;
    }

    /** Block state for a {@link GreatTreeModel} material, or null for AIR / unknown. */
    public static BlockState state(int material) {
        return switch (material) {
            case GreatTreeModel.BARK_Y -> BARK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
            case GreatTreeModel.BARK_X -> BARK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
            case GreatTreeModel.BARK_Z -> BARK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
            case GreatTreeModel.LEAVES -> LEAVES.defaultBlockState();
            case GreatTreeModel.LEAVES_PALE -> LEAVES_PALE.defaultBlockState();
            case GreatTreeModel.PLATE -> PLATE.defaultBlockState();
            default -> null;
        };
    }
}
