package com.mzcheckpoint.garden;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

/**
 * The crystal pendant: a blue crystal on a black cord. Carrying it (anywhere in the inventory, hand or armor slots) is REQUIRED to enter the Garden;
 * it is not consumed. In the entry cinematic it lights up just before the player collapses ({@code GardenIntroClient}, phase GLOW).
 * Craftable (data/mzcheckpoint/recipe/garden_pendant.json) and listed in the Tools creative tab. UNVERIFIED APIs: Inventory#contains(Predicate), same item APIs as CultItems.
 */
public final class GardenPendant implements ModInitializer {
    public static Item ITEM;

    public static boolean has(ServerPlayer p) {
        return ITEM != null && p.getInventory().contains(st -> st.is(ITEM));
    }

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", "garden_pendant"));
        Item.Properties p = new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC)
            .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.mzcheckpoint.garden_pendant.lore"))));
        ITEM = Registry.register(BuiltInRegistries.ITEM, key, new Item(p));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> e.accept(ITEM));
    }
}
