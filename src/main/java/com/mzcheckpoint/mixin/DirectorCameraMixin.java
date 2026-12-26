package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.direct.DirectorClient;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Camera hook of the cinematic engine (com.mzcheckpoint.direct). Separate from CameraCinematicMixin on purpose: that one belongs to the existing cinematics and the
 * whale scenes; this one only acts while DirectorClient is playing. Forces "detached" so the player model is drawn, then places the camera and applies the roll.
 */
@Mixin(Camera.class)
public abstract class DirectorCameraMixin {
    private static java.lang.reflect.Field mzcheckpoint$rotField;
    private static boolean mzcheckpoint$rotLooked;

    @ModifyVariable(method = "setup", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean mzcheckpoint$directorDetached(boolean detached) {
        return detached || DirectorClient.wantsDetached();
    }

    @Inject(method = "setup", at = @At("TAIL"), remap = true)
    private void mzcheckpoint$directorPose(Level level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        double[] p = new double[3]; float[] r = new float[2];
        if (!DirectorClient.pose(Minecraft.getInstance(), partialTick, p, r)) return;
        CameraAccessor acc = (CameraAccessor) (Object) this;
        acc.mzcheckpoint$setPosition(p[0], p[1], p[2]);
        acc.mzcheckpoint$setRotation(r[0], r[1]);
        float roll = DirectorClient.roll();
        if (Math.abs(roll) < 0.01f) return;
        try {                                              // the rotation quaternion is found by TYPE (names differ between mappings); without it the roll is just skipped
            if (!mzcheckpoint$rotLooked) {
                mzcheckpoint$rotLooked = true;
                for (var f : Camera.class.getDeclaredFields())
                    if (f.getType() == org.joml.Quaternionf.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); mzcheckpoint$rotField = f; break; }
            }
            if (mzcheckpoint$rotField != null) ((org.joml.Quaternionf) mzcheckpoint$rotField.get(this)).rotateZ((float) Math.toRadians(roll));
        } catch (Throwable ignored) { mzcheckpoint$rotField = null; }
    }
}
