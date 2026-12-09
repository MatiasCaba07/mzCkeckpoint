package com.mzcheckpoint.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraAccessor {

    @Invoker("setPosition")
    void mzcheckpoint$setPosition(double x, double y, double z);

    @Invoker("setRotation")
    void mzcheckpoint$setRotation(float yaw, float pitch);
}