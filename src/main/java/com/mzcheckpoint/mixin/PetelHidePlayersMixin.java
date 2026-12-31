package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.petelgeuse.PetelClient;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Oculta a los jugadores durante las cinemáticas de Petelgeuse y de la Ballena (solo en este cliente, sin efectos de estado). */
@Mixin(EntityRenderDispatcher.class)
public class PetelHidePlayersMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void mzcheckpoint$hidePlayers(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player && (PetelClient.hidingPlayers() || com.mzcheckpoint.client.cinematic.SceneClient.hidingPlayers())) cir.setReturnValue(false);
    }
}
