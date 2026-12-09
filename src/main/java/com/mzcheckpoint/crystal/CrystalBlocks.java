package com.mzcheckpoint.crystal;

import java.util.List;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registers the one and only crystal: block + item {@code mzcheckpoint:protection_crystal}. Textures/models/recipe/lang come from tools/art/gen_crystal_resources.py.
 * Small non-cube gem (see ProtectionCrystalBlock). Mined with a pickaxe (drops itself), so a broken crystal can be re-placed; light 5 when idle, 12 while its perimeter is active.
 * UNVERIFIED APIs: Item.Properties#component(DataComponentType,T), ItemLore(List), ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS), BlockBehaviour.Properties#lightLevel/requiresCorrectToolForDrops/noOcclusion/pushReaction.
 */
public final class CrystalBlocks implements ModInitializer {
    public static final String MOD_ID = "mzcheckpoint";
    public static Block CRYSTAL;

    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "protection_crystal");
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, id);
        CRYSTAL = new ProtectionCrystalBlock(BlockBehaviour.Properties.of().strength(3.0F, 9.0F).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.DESTROY).sound(SoundType.AMETHYST)
            .lightLevel(s -> s.getValue(ProtectionCrystalBlock.ACTIVE) ? 12 : 5).setId(bk));
        Registry.register(BuiltInRegistries.BLOCK, bk, CRYSTAL);
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(CRYSTAL, new Item.Properties().setId(ik).useBlockDescriptionPrefix()
            .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.mzcheckpoint.protection_crystal.lore"))))));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(e -> e.accept(CRYSTAL));
    }
}
