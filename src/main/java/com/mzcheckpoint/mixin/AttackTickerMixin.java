package com.mzcheckpoint.mixin;

import com.mzcheckpoint.arsenal.TickerAccess;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LivingEntity.class)
public abstract class AttackTickerMixin implements TickerAccess {
    @Shadow protected int attackStrengthTicker;

    @Override
    public void mzcheckpoint$setAttackTicker(int ticks) { attackStrengthTicker = ticks; }
}
