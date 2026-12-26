package com.mzcheckpoint.arsenal;

import com.mzcheckpoint.power.PowerService;
import java.util.*;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;

/**
 * Weapons and equipment ported from hahueuh 2.6.3 by NoiiLive (with the author's permission): Elsa's blades, the spiked club,
 * Subaru's tracksuit, glintstone and salt. The Dragon Sword is in {@link DragonSword}. Also the dual wielding rule.
 */
public class Arsenal implements ModInitializer {
    public static Item KUKRI, WHITE_BLADE, BLACK_BLADE, CLUB, GLINTSTONE, SALT, JACKET, PANTS, SHOES;
    public static Block GLINTSTONE_ORE, DEEPSLATE_GLINTSTONE_ORE;

    /** Last swing tick of each hand, per player and side (the key separates the client and server copies). */
    private static final Map<String, long[]> GRIPS = new HashMap<>();

    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties p) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(p.setId(key)));
    }

    private static ItemAttributeModifiers.Builder attributes(double damage, double speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage - 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }

    private static Item blade(String name, ToolMaterial material, double damage, double speed) {
        return item(name, Item::new, new Item.Properties().sword(material, 0, 0).rarity(Rarity.EPIC).attributes(attributes(damage, speed).build()));
    }

    private static Item armor(String name, ArmorMaterial material, ArmorType type, int durability) {
        return item(name, Item::new, new Item.Properties().humanoidArmor(material, type).durability(durability).rarity(Rarity.UNCOMMON).fireResistant());
    }

    private static Block ore(String name, BlockBehaviour.Properties p) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, new DropExperienceBlock(UniformInt.of(3, 7), p.requiresCorrectToolForDrops().setId(key)));
        item(name, q -> new BlockItem(block, q), new Item.Properties().useBlockDescriptionPrefix());
        return block;
    }

    @Override
    public void onInitialize() {
        KUKRI = blade("bowel_hunter_kukri", ToolMaterial.IRON, 8, 2.0);
        WHITE_BLADE = blade("bowel_hunter_white_blade", ToolMaterial.DIAMOND, 16, 1.2);
        BLACK_BLADE = blade("bowel_hunter_black_blade", ToolMaterial.DIAMOND, 16, 1.2);

        CLUB = item("spiked_club", Item::new, new Item.Properties().durability(500).enchantable(15).attributes(attributes(24, 0.6)
                .add(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(id("spiked_club_knockback"), 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build()));

        ArmorMaterial tracksuit = new ArmorMaterial(37,
                Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 6, ArmorType.CHESTPLATE, 8, ArmorType.HELMET, 3, ArmorType.BODY, 11),
                15, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.1F, ItemTags.REPAIRS_NETHERITE_ARMOR,
                ResourceKey.create(EquipmentAssets.ROOT_ID, id("subaru_tracksuit")));
        JACKET = armor("subaru_jacket", tracksuit, ArmorType.CHESTPLATE, 592);
        PANTS = armor("subaru_pants", tracksuit, ArmorType.LEGGINGS, 555);
        SHOES = armor("subaru_shoes", tracksuit, ArmorType.BOOTS, 481);

        GLINTSTONE = item("glintstone", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
        SALT = item("salt", Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.5F).build()));
        GLINTSTONE_ORE = ore("glintstone_ore", BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0F, 3.0F));
        DEEPSLATE_GLINTSTONE_ORE = ore("deepslate_glintstone_ore",
                BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5F, 3.0F).sound(SoundType.DEEPSLATE));
        // only chunks that are generated from now on get the ore
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, id("ore_glintstone")));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> {
            for (Item i : new Item[]{KUKRI, WHITE_BLADE, BLACK_BLADE, CLUB, JACKET, PANTS, SHOES}) e.accept(i);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(e -> {
            e.accept(GLINTSTONE);
            e.accept(SALT);
            e.accept(GLINTSTONE_ORE);
            e.accept(DEEPSLATE_GLINTSTONE_ORE);
        });
        registerDualWield();
        PowerService.PASSIVES.add(DragonSword.SWORD_SAINT);
    }

    /** Two kukris, or one white and one black blade. */
    public static boolean dualWielding(LivingEntity e) {
        Item a = e.getMainHandItem().getItem(), b = e.getOffhandItem().getItem();
        return (a == KUKRI && b == KUKRI) || (a == WHITE_BLADE && b == BLACK_BLADE) || (a == BLACK_BLADE && b == WHITE_BLADE);
    }

    private static String grip(Player p) { return p.getUUID() + (p.level().isClientSide() ? "c" : "s"); }

    private static void registerDualWield() {
        // Hands alternate and each one recharges on its own, so two blades attack twice as often.
        // Both blades of a valid pair have the same damage, so the items never change hands.
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!dualWielding(player)) return InteractionResult.PASS;
            long now = level.getGameTime();
            long[] g = GRIPS.computeIfAbsent(grip(player), k -> new long[]{now - 1000, now - 1000, 0});
            int used = (int) g[2];
            ((TickerAccess) player).mzcheckpoint$setAttackTicker((int) Math.max(0, Math.min(1000, now - g[used])));
            g[used] = now;
            g[2] = 1 - used;
            player.swingingArm = used == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            return InteractionResult.PASS;
        });
        // shorter invulnerability so the second blade is not swallowed
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (source.getEntity() instanceof Player p && source.getDirectEntity() == p && dualWielding(p))
                entity.invulnerableTime = Math.min(entity.invulnerableTime, 15);
        });
    }
}
