package com.mzcheckpoint.body.mc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Ítems médicos: venda y curita (de First Aid, con uso mantenido, ver {@link MedicineItem}), los ítems de trauma de First Aid Enhanced
 * ({@link TraumaAidItem}) y el desfibrilador. Un brazo perdido no puede usar ítems (BodyService). Mismo patrón de registro que GardenPendant.
 */
public final class BodyItems implements ModInitializer {
    public static Item SAMPLE_BOTTLE, FRESH_WATER_SAMPLE, SEA_WATER_SAMPLE, SALINE_UNPREPARED;
    public static Item BANDAGE, PLASTER, DEFIBRILLATOR, EMPTY_SYRINGE;
    public static Item SPLINT, TRAUMA_KIT, SALINE, ELASTIC_BANDAGE, SURGICAL_KIT, TOURNIQUET, OPIUM, MORPHINE, ANTIBIOTICS, ANTIBIOTICS_PACK, BLOOD_BAG,
        BLOOD_SYRINGE, ETHANOL, PURIFIED_WATER, ADRENALINE, ANTIBIOTIC_SYRINGE, PRESSURE_BANDAGE;
    private static final List<Item> ALL = new ArrayList<>();

    private static Item.Properties props(String name, Rarity rarity, boolean lore) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", name));
        Item.Properties p = new Item.Properties().setId(key).rarity(rarity);
        if (lore) p = p.component(DataComponents.LORE, new ItemLore(List.of(MedicineItem.lore(name))));
        return p;
    }

    private static Item reg(String name, Item.Properties p, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", name));
        Item i = Registry.register(BuiltInRegistries.ITEM, key, make.apply(p));
        ALL.add(i);
        return i;
    }

    private static Item medicine(String name, MedicineItem.Kind kind) { return reg(name, props(name, Rarity.COMMON, true).stacksTo(16), p -> new MedicineItem(p, kind)); }

    private static Item aid(String name, TraumaAidItem.Kind kind) {
        Item.Properties p = props(name, kind == TraumaAidItem.Kind.SURGERY || kind == TraumaAidItem.Kind.BLOOD_BAG ? Rarity.UNCOMMON : Rarity.COMMON, true);
        switch (kind) {
            case SURGERY -> p = p.durability(4);
            case ANTIBIOTIC_PACK -> p = p.durability(3);
            case ETHANOL -> p = p.durability(8);
            case ELASTIC, TOURNIQUET, OPIUM, MORPHINE, ANTIBIOTIC_PILL, BLOOD_SYRINGE -> p = p.stacksTo(16);
            default -> p = p.stacksTo(8);
        }
        return reg(name, p, q -> new TraumaAidItem(q, kind, name));
    }

    @Override
    public void onInitialize() {
        BodyEffects.init();
        BANDAGE = medicine("bandage", MedicineItem.Kind.BANDAGE);
        PLASTER = medicine("plaster", MedicineItem.Kind.PLASTER);
        SPLINT = aid("splint", TraumaAidItem.Kind.SPLINT);
        TRAUMA_KIT = aid("trauma_kit", TraumaAidItem.Kind.STABILISATION);
        SALINE = aid("saline", TraumaAidItem.Kind.SALINE);
        ELASTIC_BANDAGE = aid("elastic_bandage", TraumaAidItem.Kind.ELASTIC);
        SURGICAL_KIT = aid("surgical_kit", TraumaAidItem.Kind.SURGERY);
        TOURNIQUET = aid("tourniquet", TraumaAidItem.Kind.TOURNIQUET);
        OPIUM = aid("opium", TraumaAidItem.Kind.OPIUM);
        MORPHINE = aid("morphine", TraumaAidItem.Kind.MORPHINE);
        ANTIBIOTICS = aid("antibiotics", TraumaAidItem.Kind.ANTIBIOTIC_PILL);
        ANTIBIOTICS_PACK = aid("antibiotics_pack", TraumaAidItem.Kind.ANTIBIOTIC_PACK);
        BLOOD_BAG = aid("blood_bag", TraumaAidItem.Kind.BLOOD_BAG);
        BLOOD_SYRINGE = aid("blood_syringe", TraumaAidItem.Kind.BLOOD_SYRINGE);
        ETHANOL = aid("ethanol", TraumaAidItem.Kind.ETHANOL);
        PURIFIED_WATER = aid("purified_water", TraumaAidItem.Kind.RINSE);
        ADRENALINE = aid("adrenaline", TraumaAidItem.Kind.ADRENALINE);
        ANTIBIOTIC_SYRINGE = aid("antibiotic_syringe", TraumaAidItem.Kind.ANTIBIOTIC_INJECTION);
        PRESSURE_BANDAGE = aid("pressure_bandage", TraumaAidItem.Kind.PRESSURE);
        SAMPLE_BOTTLE = reg("sample_bottle", props("sample_bottle", Rarity.COMMON, true).stacksTo(16), WaterSamplerItem::new);
        FRESH_WATER_SAMPLE = reg("fresh_water_sample", props("fresh_water_sample", Rarity.COMMON, false).stacksTo(16), Item::new);
        SEA_WATER_SAMPLE = reg("sea_water_sample", props("sea_water_sample", Rarity.COMMON, false).stacksTo(16), Item::new);
        SALINE_UNPREPARED = reg("saline_unprepared", props("saline_unprepared", Rarity.COMMON, true).stacksTo(8), Item::new);
        BodyPlants.init();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(e -> { e.accept(BodyPlants.SILK_SEEDS); e.accept(BodyPlants.POPPY_SEEDS); });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(e -> { e.accept(BodyPlants.SILK); e.accept(BodyPlants.POPPY_CAPSULE); });
        EMPTY_SYRINGE = reg("empty_syringe", props("empty_syringe", Rarity.COMMON, false).stacksTo(16), Item::new);
        DEFIBRILLATOR = reg("defibrillator", props("defibrillator", Rarity.RARE, true).durability(3), Item::new);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> { for (Item i : ALL) e.accept(i); });
    }
}
