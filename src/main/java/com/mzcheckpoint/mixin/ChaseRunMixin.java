package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.petelgeuse.ChaseClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * En las huidas el juego no registra los pasos (movemos al jugador por posicion), asi que la zancada se escribe directamente en el
 * estado de dibujo. Descriptor: el mismo que usaba BodyExtractMixin (comprobado contra Fabric API 1.21.11). require = 0: sin el, no se cae el juego.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class ChaseRunMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$running(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        if (!ChaseClient.running(entity)) return;
        state.walkAnimationPos = ChaseClient.stride(partialTick);
        state.walkAnimationSpeed = 1.0F;
    }
}
