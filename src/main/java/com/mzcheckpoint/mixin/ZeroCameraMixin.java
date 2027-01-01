package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.rpg.ZeroCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cámara de aventura (sobre el hombro). Las cinemáticas tienen sus propios enganches; {@link ZeroCamera} les cede. */
@Mixin(Camera.class)
public abstract class ZeroCameraMixin {
    @Inject(method = "setup", at = @At("TAIL"))
    private void mzcheckpoint$shoulder(Level level, Entity entity, boolean detached, boolean thirdPersonReverse,
                                       float partialTick, CallbackInfo ci) {
        Vec3 at = ZeroCamera.place(level, entity, partialTick);
        if (at != null) ((CameraAccessor) (Object) this).mzcheckpoint$setPosition(at.x, at.y, at.z);
    }
}
