package com.mzcheckpoint.ecosystem;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Blocks with ORIGINAL textures (tools/art/gen_ecosystem_textures.py) used by the ecosystem's sites and traces. Registered the same way as the Sanctuary's blocks.
 * Natural look, no human construction: trampled earth, bedding roots, paw-printed mud, churned ground, displaced boulders, woven nest twigs, black feathers, a clawed trunk.
 * {@code clawed_log} is added to the {@code minecraft:logs} tag (data/minecraft/tags/block/logs.json) so leaves keep counting it as part of the tree and never decay around it.
 * UNVERIFIED APIs: CarpetBlock(Properties), SoundType.MUD, CreativeModeTabs.NATURAL_BLOCKS, BlockBehaviour.Properties.setId.
 */
public final class EcoBlocks implements ModInitializer {
    public static final String MOD_ID = "mzcheckpoint";
    public static final Map<String, Block> ALL = new LinkedHashMap<>();
    public static Block DEN_EARTH, DEN_TRAMPLED, DEN_HOLLOW, WALLOW_MUD, PAW_MUD, PIG_FURROW, PIG_CHURNED, BOULDER, BOULDER_MOSSY, NEST_WEAVE, BLACK_FEATHER, CLAWED_LOG;

    @Override
    public void onInitialize() {
        DEN_EARTH = reg("den_earth", p -> new Block(p.strength(0.5F).sound(SoundType.GRAVEL)));
        DEN_TRAMPLED = reg("den_trampled", p -> new Block(p.strength(0.5F).sound(SoundType.GRAVEL)));
        DEN_HOLLOW = reg("den_hollow", p -> new Block(p.strength(0.5F).sound(SoundType.ROOTED_DIRT)));
        WALLOW_MUD = reg("wallow_mud", p -> new Block(p.strength(0.5F).sound(SoundType.MUD)));
        PAW_MUD = reg("paw_mud", p -> new Block(p.strength(0.5F).sound(SoundType.MUD)));
        PIG_FURROW = reg("pig_furrow", p -> new Block(p.strength(0.5F).sound(SoundType.GRAVEL)));
        PIG_CHURNED = reg("pig_churned", p -> new Block(p.strength(0.6F).sound(SoundType.GRAVEL)));
        BOULDER = reg("boulder_rock", p -> new Block(p.strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        BOULDER_MOSSY = reg("boulder_rock_mossy", p -> new Block(p.strength(2.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        NEST_WEAVE = reg("nest_weave", p -> new Block(p.strength(0.4F).sound(SoundType.GRASS)));
        BLACK_FEATHER = reg("black_feather", p -> new CarpetBlock(p.strength(0.1F).sound(SoundType.WOOL)));
        CLAWED_LOG = reg("clawed_log", p -> new RotatedPillarBlock(p.strength(2.0F).sound(SoundType.WOOD)));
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
}
