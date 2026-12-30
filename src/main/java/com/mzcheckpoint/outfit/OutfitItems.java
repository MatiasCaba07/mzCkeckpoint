package com.mzcheckpoint.outfit;

import java.util.Map;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Outfits of the maids (Rem and Ram), Emilia and Reinhard, ported from "Hah! Ueuh~" by NoiiLive (CREDITOS_MOD_AMIGO.md). The items are normal armor (they equip, protect, wear out);
 * they are drawn by the vanilla armor renderer (like Subaru's tracksuit), so they move with the body. Textures: tools/mod_amigo/generar_armaduras_planas.py.
 * Protection values are ours, NOT the ones of the original mod: maid = iron-like, Emilia = iron-like, Reinhard = diamond-like.
 * PIECES[set][slot] with set 0 maid, 1 Emilia, 2 Reinhard and slot 0 head, 1 chest, 2 legs, 3 feet (null when that set has no such piece).
 */
public final class OutfitItems implements ModInitializer {
    public static final int MAID = 0, EMILIA = 1, REINHARD = 2;
    public static final Item[][] PIECES = new Item[3][4];

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    private static Item armor(String name, ArmorMaterial m, ArmorType type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().humanoidArmor(m, type).rarity(Rarity.UNCOMMON).setId(key)));
    }

    private static ArmorMaterial material(int durability, int boots, int legs, int chest, int helmet, int enchant, Holder<SoundEvent> sound, float tough, net.minecraft.tags.TagKey<Item> repair, String look) {
        return new ArmorMaterial(durability, Map.of(ArmorType.BOOTS, boots, ArmorType.LEGGINGS, legs, ArmorType.CHESTPLATE, chest, ArmorType.HELMET, helmet, ArmorType.BODY, chest),
            enchant, sound, tough, 0.0F, repair, ResourceKey.create(EquipmentAssets.ROOT_ID, id("outfit_" + look)));
    }

    @Override
    public void onInitialize() {
        ArmorMaterial light = material(15, 2, 4, 5, 2, 12, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, ItemTags.REPAIRS_LEATHER_ARMOR, "maid");
        ArmorMaterial medium = material(15, 2, 4, 5, 2, 12, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, ItemTags.REPAIRS_IRON_ARMOR, "emilia");
        ArmorMaterial strong = material(33, 3, 6, 8, 3, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, ItemTags.REPAIRS_DIAMOND_ARMOR, "reinhard");
        PIECES[MAID][0] = armor("maid_headband", light, ArmorType.HELMET);
        PIECES[MAID][1] = armor("maid_dress", light, ArmorType.CHESTPLATE);
        PIECES[MAID][2] = armor("maid_leggings", light, ArmorType.LEGGINGS);
        PIECES[MAID][3] = armor("maid_shoes", light, ArmorType.BOOTS);
        PIECES[EMILIA][0] = armor("emilia_rose", medium, ArmorType.HELMET);
        PIECES[EMILIA][1] = armor("emilia_top", medium, ArmorType.CHESTPLATE);
        PIECES[EMILIA][3] = armor("emilia_boots", medium, ArmorType.BOOTS);
        PIECES[REINHARD][1] = armor("reinhard_coat", strong, ArmorType.CHESTPLATE);
        PIECES[REINHARD][2] = armor("reinhard_pants", strong, ArmorType.LEGGINGS);
        PIECES[REINHARD][3] = armor("reinhard_shoes", strong, ArmorType.BOOTS);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> {
            for (Item[] set : PIECES) for (Item i : set) if (i != null) e.accept(i);
        });
    }
}
