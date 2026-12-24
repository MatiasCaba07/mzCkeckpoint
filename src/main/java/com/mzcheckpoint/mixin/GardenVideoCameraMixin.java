package com.mzcheckpoint.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mzcheckpoint.client.video.GardenVideoClient;

/** Camara del prototipo de video. Solo actua mientras filma; no toca las demas cinematicas. */
@Mixin(Camera.class)
public abstract class GardenVideoCameraMixin {

    @ModifyVariable(method = "setup", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean mzcheckpoint$videoDetached(boolean detached) {
        return detached || GardenVideoClient.filming();
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void mzcheckpoint$videoCamera(Level level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        double[] pos = new double[3];
        float[] rot = new float[2];
        if (GardenVideoClient.cameraPose(pos, rot)) {
            CameraAccessor camera = (CameraAccessor) (Object) this;
            camera.mzcheckpoint$setPosition(pos[0], pos[1], pos[2]);
            camera.mzcheckpoint$setRotation(rot[0], rot[1]);
        }
    }
}
