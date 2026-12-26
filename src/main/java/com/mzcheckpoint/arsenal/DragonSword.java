package com.mzcheckpoint.arsenal;

import com.mzcheckpoint.power.PowerService;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/**
 * Dragon Sword Reid. Holding use blocks attacks; sneak + use draws or sheathes it. Only the Sword Saint can draw it,
 * and only against a worthy opponent (a boss, or one with at least twice their maximum health) that attacked them.
 */
public class DragonSword implements ModInitializer {
    /** Passive id in the powers system: {@code /zeropower otorgar protection.sword_saint}. */
    public static final String SWORD_SAINT = "protection.sword_saint";
    /** Entities that always count as worthy (bosses, witch factor users). */
    public static final TagKey<EntityType<?>> WORTHY = TagKey.create(Registries.ENTITY_TYPE, Arsenal.id("dragon_sword_worthy"));
    public static Item REID;
    private static final Map<UUID, UUID> OPPONENT = new HashMap<>();

    private static ItemAttributeModifiers attributes(boolean drawn) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, drawn ? 39 : 9, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -3.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(Arsenal.id("dragon_sword_knockback"), drawn ? 3 : 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public static boolean drawn(ItemStack stack) {
        CustomModelData d = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return d != null && Boolean.TRUE.equals(d.getBoolean(0));
    }

    private static void setDrawn(ItemStack stack, boolean drawn) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(drawn), List.of(), List.of()));
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(drawn));
    }

    private static final class SwordItem extends Item {
        SwordItem(Properties p) { super(p); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!player.isShiftKeyDown()) {
                player.startUsingItem(hand);
                return InteractionResult.CONSUME;
            }
            if (player instanceof ServerPlayer p) toggle(p, stack);
            return InteractionResult.SUCCESS;
        }

        @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.BLOCK; }
        @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }
    }

    private static void toggle(ServerPlayer p, ItemStack stack) {
        if (!PowerService.has(p, SWORD_SAINT)) {
            say(p, "message.mzcheckpoint.sword_not_saint", ChatFormatting.RED);
        } else if (drawn(stack)) {
            setDrawn(stack, false);
            sound(p, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 0.8F);
        } else if (p.isCreative() || OPPONENT.containsKey(p.getUUID())) {
            setDrawn(stack, true);
            sound(p, SoundEvents.NETHERITE_BLOCK_HIT, 1.4F);
        } else {
            say(p, "message.mzcheckpoint.sword_unworthy", ChatFormatting.RED);
        }
    }

    private static void say(ServerPlayer p, String key, ChatFormatting color) {
        p.displayClientMessage(Component.translatable(key).withStyle(color), true);
    }

    private static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 0.9F, pitch);
    }

    private static ItemStack held(Player p) {
        if (p.getMainHandItem().is(REID)) return p.getMainHandItem();
        return p.getOffhandItem().is(REID) ? p.getOffhandItem() : ItemStack.EMPTY;
    }

    private static boolean worthy(Entity e, LivingEntity holder) {
        if (e instanceof EnderDragon || e instanceof WitherBoss || e.getType().is(WORTHY)) return true;
        return e instanceof LivingEntity l && l.getMaxHealth() >= holder.getMaxHealth() * 2;
    }

    @Override
    public void onInitialize() {
        REID = Arsenal.item("dragon_sword_reid", SwordItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .component(DataComponents.LORE, new ItemLore(List.of(
                        Component.translatable("item.mzcheckpoint.dragon_sword_reid.lore_1"),
                        Component.translatable("item.mzcheckpoint.dragon_sword_reid.lore_2"),
                        Component.translatable("item.mzcheckpoint.dragon_sword_reid.lore_3"))))
                .attributes(attributes(false)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> e.accept(REID));

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> {
            Entity attacker = source.getEntity();
            if (attacker == null || attacker == victim) return true;
            if (victim instanceof ServerPlayer p && !held(p).isEmpty() && worthy(attacker, p)
                    && !attacker.getUUID().equals(OPPONENT.put(p.getUUID(), attacker.getUUID())))
                say(p, "message.mzcheckpoint.sword_can_draw", ChatFormatting.GOLD);
            if (victim.isUsingItem() && victim.getUseItem().is(REID)) {     // blocked
                victim.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.SHIELD_BLOCK.value(), victim.getSoundSource(), 1.0F, 1.0F);
                return false;
            }
            return true;
        });
        ServerTickEvents.END_SERVER_TICK.register(DragonSword::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> OPPONENT.clear());
    }

    /** The sword returns to its sheath once the opponent dies or gets more than 32 blocks away. */
    private static void tick(MinecraftServer server) {
        if (OPPONENT.isEmpty() || server.getTickCount() % 10 != 0) return;
        OPPONENT.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) return true;
            ItemStack sword = held(p);
            Entity foe = p.level().getEntity(e.getValue());
            if (!sword.isEmpty() && foe != null && foe.isAlive() && foe.distanceTo(p) <= 32) return false;
            if (!sword.isEmpty() && drawn(sword) && !p.isCreative()) {
                setDrawn(sword, false);
                say(p, "message.mzcheckpoint.sword_resheath", ChatFormatting.GRAY);
            }
            return true;
        });
    }
}
