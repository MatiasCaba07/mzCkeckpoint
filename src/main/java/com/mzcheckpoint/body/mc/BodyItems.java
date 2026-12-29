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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Treatment items for the localized-damage system (design §10.2): bandage, tourniquet, suture kit, emergency kit and blood pack. Right click
 * uses them on yourself (needs a usable hand: a lost arm cannot use items, see BodyService). Same registration pattern as GardenPendant.
 * UNVERIFIED APIs: Item#use(Level, Player, InteractionHand) returning InteractionResult, Player#getAbilities().instabuild.
 */
public final class BodyItems implements ModInitializer {
    public static Item BANDAGE, TOURNIQUET, SUTURE, EMERGENCY, BLOOD;

    private static final class TreatmentItem extends Item {
        private final BodyService.Treatment kind;
        TreatmentItem(Properties p, BodyService.Treatment kind) { super(p); this.kind = kind; }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;   // the server decides
            boolean done = BodyService.treat(sp, kind);
            if (!done) return InteractionResult.FAIL;
            if (!player.getAbilities().instabuild) player.getItemInHand(hand).shrink(1);
            return InteractionResult.SUCCESS;
        }
    }

    private static Item register(String name, BodyService.Treatment kind, Rarity rarity) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", name));
        Item.Properties p = new Item.Properties().setId(key).stacksTo(16).rarity(rarity)
            .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.mzcheckpoint." + name + ".lore"))));
        return Registry.register(BuiltInRegistries.ITEM, key, new TreatmentItem(p, kind));
    }

    @Override
    public void onInitialize() {
        BANDAGE = register("bandage", BodyService.Treatment.BANDAGE, Rarity.COMMON);
        TOURNIQUET = register("tourniquet", BodyService.Treatment.TOURNIQUET, Rarity.COMMON);
        SUTURE = register("suture_kit", BodyService.Treatment.SUTURE, Rarity.UNCOMMON);
        EMERGENCY = register("emergency_kit", BodyService.Treatment.EMERGENCY, Rarity.UNCOMMON);
        BLOOD = register("blood_pack", BodyService.Treatment.BLOOD, Rarity.UNCOMMON);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
            e.accept(BANDAGE); e.accept(TOURNIQUET); e.accept(SUTURE); e.accept(EMERGENCY); e.accept(BLOOD);
        });
    }
}
