package com.mzcheckpoint.body.mc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * Medicine items of the body system (all from First Aid): bandage (4 heals, one every 18 s), plaster (2 heals, one every 22 s), painkillers, morphine,
 * morphine injector and adrenaline injector. They are used by holding the right click for the use time (see {@link MedicineItem}); a lost arm cannot use items
 * (BodyService). Same registration pattern as GardenPendant. The defibrillator (3 uses) is used on a downed player (see BodyRescue).
 */
public final class BodyItems implements ModInitializer {
    public static Item BANDAGE, PLASTER, PAINKILLERS, MORPHINE, MORPHINE_INJECTOR, ADRENALINE_INJECTOR, DEFIBRILLATOR;

    private static Item register(String name, MedicineItem.Kind kind, int stack, int uses, Rarity rarity) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", name));
        Item.Properties p = new Item.Properties().setId(key).rarity(rarity)
            .component(DataComponents.LORE, new ItemLore(List.of(MedicineItem.lore(name))));
        if (uses > 0) p = p.durability(uses); else p = p.stacksTo(stack);
        return Registry.register(BuiltInRegistries.ITEM, key, new MedicineItem(p, kind));
    }

    @Override
    public void onInitialize() {
        BodyEffects.init();
        BANDAGE = register("bandage", MedicineItem.Kind.BANDAGE, 16, 0, Rarity.COMMON);
        PLASTER = register("plaster", MedicineItem.Kind.PLASTER, 16, 0, Rarity.COMMON);
        PAINKILLERS = register("painkillers", MedicineItem.Kind.PAINKILLERS, 16, 0, Rarity.COMMON);
        MORPHINE = register("morphine", MedicineItem.Kind.MORPHINE, 16, 0, Rarity.UNCOMMON);
        MORPHINE_INJECTOR = register("morphine_injector", MedicineItem.Kind.MORPHINE_INJECTOR, 1, 2, Rarity.UNCOMMON);
        ADRENALINE_INJECTOR = register("adrenaline_injector", MedicineItem.Kind.ADRENALINE_INJECTOR, 1, 4, Rarity.UNCOMMON);
        ResourceKey<Item> dk = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", "defibrillator"));
        DEFIBRILLATOR = Registry.register(BuiltInRegistries.ITEM, dk, new Item(new Item.Properties().setId(dk).rarity(Rarity.RARE).durability(3)
            .component(DataComponents.LORE, new ItemLore(List.of(MedicineItem.lore("defibrillator"))))));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
            e.accept(BANDAGE); e.accept(PLASTER); e.accept(PAINKILLERS); e.accept(MORPHINE); e.accept(MORPHINE_INJECTOR); e.accept(ADRENALINE_INJECTOR); e.accept(DEFIBRILLATOR);
        });
    }
}
