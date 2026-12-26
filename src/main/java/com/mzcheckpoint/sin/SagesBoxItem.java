package com.mzcheckpoint.sin;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Sage's Box: right click a loose Witch Factor to trap it; use it to absorb it, sneak + use to release it. */
public class SagesBoxItem extends Item {
    public SagesBoxItem(Properties p) { super(p); }

    private static String trapped(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? "" : d.copyTag().getStringOr("Sin", "");
    }

    private static void store(ItemStack stack, String sin) {
        if (sin.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
            stack.remove(DataComponents.CUSTOM_NAME);
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("Sin", sin);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.mzcheckpoint.sages_box.filled", Component.translatable("sin.mzcheckpoint." + sin)));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof WitchFactorEntity factor) || !trapped(stack).isEmpty()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer)) return InteractionResult.SUCCESS;
        store(player.getItemInHand(hand), factor.sin());
        factor.discard();
        player.displayClientMessage(Component.translatable("message.mzcheckpoint.box_trapped").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String sin = trapped(stack);
        if (sin.isEmpty()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            Sins.release((ServerLevel) level, player.position().add(player.getLookAngle().scale(3)).add(0, 1, 0), sin);
        } else if (Sins.canHost(p, sin)) {
            Sins.grant(p, sin);
        } else {
            p.displayClientMessage(Component.translatable("message.mzcheckpoint.box_refused").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        store(stack, "");
        return InteractionResult.SUCCESS;
    }
}
