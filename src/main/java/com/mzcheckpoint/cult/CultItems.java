package com.mzcheckpoint.cult;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Items of the Witch Cult: three Gospels (volumes I-III), three documents (marching order, deposit ledger, rough map) and the decorative {@code cult_sigil} block.
 * Right click opens the reading screen (server sends {@link GospelPayload}; the client opens GospelScreen). Texts: {@link GospelText}.
 * UNVERIFIED APIs: Item#use(Level,Player,InteractionHand) -> InteractionResult, Item.Properties#component(DataComponentType,T) with DataComponents.LORE + ItemLore(List),
 * Item.Properties#rarity/stacksTo, ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES), PayloadTypeRegistry.playS2C.
 */
public final class CultItems implements ModInitializer {
    public static final String MOD_ID = "mzcheckpoint";
    private static final Map<GospelText.Kind, Item> ITEMS = new EnumMap<>(GospelText.Kind.class);
    public static Block SIGIL;

    public static Item item(GospelText.Kind k) { return ITEMS.get(k); }

    /** The reading item. */
    public static final class GospelItem extends Item {
        private final GospelText.Kind kind;
        public GospelItem(Properties p, GospelText.Kind kind) { super(p); this.kind = kind; }
        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) CultService.openGospel(sp, kind);
            return InteractionResult.SUCCESS;
        }
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(GospelPayload.TYPE, GospelPayload.CODEC);
        for (GospelText.Kind k : GospelText.Kind.values()) {
            Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, k.itemId);
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
            Item.Properties p = new Item.Properties().setId(key).stacksTo(1).rarity(k.isGospel() ? Rarity.RARE : Rarity.UNCOMMON)
                .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item." + MOD_ID + "." + k.itemId + ".lore"))));
            ITEMS.put(k, Registry.register(BuiltInRegistries.ITEM, key, new GospelItem(p, k)));
        }
        Identifier sid = Identifier.fromNamespaceAndPath(MOD_ID, "cult_sigil");
        ResourceKey<Block> bk = ResourceKey.create(Registries.BLOCK, sid);
        SIGIL = Registry.register(BuiltInRegistries.BLOCK, bk, new Block(BlockBehaviour.Properties.of().strength(2.0F, 6.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().setId(bk)));
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, sid);
        Registry.register(BuiltInRegistries.ITEM, ik, new BlockItem(SIGIL, new Item.Properties().setId(ik).useBlockDescriptionPrefix()));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> { ITEMS.values().forEach(e::accept); e.accept(SIGIL); });
    }
}
