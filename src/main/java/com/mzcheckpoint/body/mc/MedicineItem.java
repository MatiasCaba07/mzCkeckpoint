package com.mzcheckpoint.body.mc;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * Ítem de medicina de uso mantenido (estilo First Aid): se mantiene el clic derecho el tiempo de uso y, al terminar, el servidor aplica el efecto.
 * Soltar antes cancela sin gastar nada. Los inyectores y el desfibrilador tienen usos (durabilidad), como en First Aid.
 * UNVERIFIED APIs (1.21.11): Item#use / finishUsingItem / getUseDuration(ItemStack, LivingEntity) / getUseAnimation, ItemUseAnimation.NONE, Level#playSound(Player, Entity, SoundEvent, SoundSource, float, float).
 */
public final class MedicineItem extends Item {
    public enum Kind { BANDAGE, PLASTER, PAINKILLERS, MORPHINE, MORPHINE_INJECTOR, ADRENALINE_INJECTOR }

    private final Kind kind;
    public MedicineItem(Properties p, Kind kind) { super(p); this.kind = kind; }
    public Kind kind() { return kind; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && !BodyService.canUseMedicine(sp, kind)) return InteractionResult.FAIL;
        player.startUsingItem(hand);
        if (!level.isClientSide()) {
            SoundEvent s = startSound();
            if (s != null) level.playSound(null, player, s, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer sp) {
            if (BodyService.useMedicine(sp, kind)) {
                if (!sp.getAbilities().instabuild) consume(stack);
            }
        }
        return stack;
    }

    private static void consume(ItemStack stack) {
        if (stack.isDamageableItem()) {
            int next = stack.getDamageValue() + 1;
            if (next >= stack.getMaxDamage()) stack.shrink(1); else stack.setDamageValue(next);
        } else stack.shrink(1);
    }

    private SoundEvent startSound() {
        switch (kind) {
            case BANDAGE: case PLASTER: return BodyEffects.USE_BANDAGE;
            case PAINKILLERS: case MORPHINE: return BodyEffects.TAKE_PILLS;
            default: return BodyEffects.INJECTION;
        }
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return BodyService.useTicks(kind); }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.NONE; }

    public static Component lore(String name) { return Component.translatable("item.mzcheckpoint." + name + ".lore"); }
}
