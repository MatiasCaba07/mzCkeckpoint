package com.mzcheckpoint.mixin;

import com.mzcheckpoint.body.BodyMask;
import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.client.body.BodyVisualClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client half of the crawl pose (see PlayerPoseMixin for the server half). The client also runs Player#updatePlayerPose every tick on every player it knows
 * (its own and the remote ones) and sets the pose back to STANDING between the server's updates, so a player with both feet lost blinked between crawling and
 * standing. Here the pose is forced to SWIMMING right after it, from the lost-parts mask the server sends, the same rule as MovementRules#crawl.
 * Client-only mixin (listed under "client"), so the dedicated server never loads BodyVisualClient. require = 0 like the server half.
 */
@Mixin(Player.class)
public abstract class PlayerPoseClientMixin {
    @Inject(method = "updatePlayerPose", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$crawlClient(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (!self.level().isClientSide()) return;
        int m = BodyVisualClient.mask(self.getId());
        if (m != 0 && BodyMask.has(m, BodyPart.FOOT_L) && BodyMask.has(m, BodyPart.FOOT_R)) self.setPose(Pose.SWIMMING);
    }
}
