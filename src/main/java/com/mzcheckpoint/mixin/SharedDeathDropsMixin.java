package com.mzcheckpoint.mixin;

import com.mzcheckpoint.ZeroCheckpoint;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With two or more players nothing is rewound on death, so the dead player must not drop anything either: the
 * belongings stay on the old player entity and are copied to the new one on respawn.
 * UNVERIFIED (1.21.11): LivingEntity#dropAllDeathLoot(ServerLevel, DamageSource).
 */
@Mixin(LivingEntity.class)
public abstract class SharedDeathDropsMixin {
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void mzcheckpoint$keepBelongings(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer p && ZeroCheckpoint.keepBelongings(p)) ci.cancel();
    }
}
