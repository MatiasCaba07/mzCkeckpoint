package com.mzcheckpoint.mixin;

import com.mzcheckpoint.body.mc.BodyService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crawl pose for a player with both feet lost: vanilla recomputes the pose every tick, so it is forced right after that, which makes the
 * crawling animation and the low hitbox reach every client (vanilla ones included) without any custom packet.
 * Target Player#updatePlayerPose() confirmed (NeoForge patch of Player for 1.21.x shows `protected void updatePlayerPose()` using Pose.SWIMMING); require = 0, counted by MixinProbe:
 * BodyService also sets the pose at the end of the tick as a fallback.
 */
@Mixin(Player.class)
public abstract class PlayerPoseMixin {
    @Inject(method = "updatePlayerPose", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$crawl(CallbackInfo ci) {
        com.mzcheckpoint.diag.MixinProbe.hit(com.mzcheckpoint.diag.MixinProbe.Id.POSE);
        if ((Object) this instanceof ServerPlayer p && BodyService.isCrawling(p)) p.setPose(Pose.SWIMMING);
    }
}
