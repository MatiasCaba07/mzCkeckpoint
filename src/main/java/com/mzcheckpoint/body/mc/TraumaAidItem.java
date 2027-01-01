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
 * Ítems de trauma de First Aid Enhanced (férula, kit de trauma, suero, vendaje elástico, kit quirúrgico, torniquete, opio, morfina, antibióticos,
 * sangre, etanol, adrenalina, vendaje de presión), adaptados de {@code ItemTraumaAid}. Uso mantenido el tiempo del ítem; la parte se elige en la
 * pantalla del cuerpo (tecla H) y, si no hay una elegida o ya no sirve, se usa la primera que lo necesite. Ver LICENSE_FIRSTAID_ENHANCED.md.
 */
public final class TraumaAidItem extends Item {
    public enum Kind {
        SPLINT(3), STABILISATION(4), SALINE(4), ELASTIC(2), SURGERY(8), TOURNIQUET(2), OPIUM(2), MORPHINE(2), ANTIBIOTIC_PILL(2), ANTIBIOTIC_PACK(2),
        BLOOD_BAG(10), BLOOD_SYRINGE(2), ETHANOL(2), RINSE(2), ADRENALINE(2), ANTIBIOTIC_INJECTION(2), PRESSURE(2);
        public final int seconds;
        Kind(int seconds) { this.seconds = seconds; }
        public boolean reusable() { return this == SURGERY || this == ANTIBIOTIC_PACK || this == ETHANOL; }
        public boolean oral() { return this == OPIUM || this == ANTIBIOTIC_PILL || this == ANTIBIOTIC_PACK; }
        public boolean injection() { return this == MORPHINE || this == BLOOD_SYRINGE || this == ADRENALINE || this == ANTIBIOTIC_INJECTION; }
    }

    private final Kind kind;
    private final String name;
    public TraumaAidItem(Properties p, Kind kind, String name) { super(p); this.kind = kind; this.name = name; }
    public Kind kind() { return kind; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (BodyService.isDowned(sp) || BodyTrauma.pick(sp, kind) == null) {
                sp.displayClientMessage(Component.translatable("mzcheckpoint.tratamiento.sin_efecto"), true);
                return InteractionResult.FAIL;
            }
        }
        player.startUsingItem(hand);
        if (!level.isClientSide()) {
            SoundEvent s = kind.oral() ? BodyEffects.TAKE_PILLS : kind.injection() ? BodyEffects.INJECTION : BodyEffects.USE_BANDAGE;
            level.playSound(null, player, s, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer sp) {
            com.mzcheckpoint.body.BodyPart part = BodyTrauma.pick(sp, kind);
            if (part != null && BodyTrauma.treat(sp, kind, part)) {
                if (!sp.getAbilities().instabuild) consume(stack);
                sp.displayClientMessage(Component.translatable("mzcheckpoint.tratamiento.ok"), true);
            } else sp.displayClientMessage(Component.translatable("mzcheckpoint.tratamiento.sin_efecto"), true);
        }
        return stack;
    }

    private static void consume(ItemStack stack) {
        if (stack.isDamageableItem()) {
            int next = stack.getDamageValue() + 1;
            if (next >= stack.getMaxDamage()) stack.shrink(1); else stack.setDamageValue(next);
        } else stack.shrink(1);
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return kind.seconds * 20; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.NONE; }
    public String itemName() { return name; }
}
