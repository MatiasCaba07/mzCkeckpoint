package com.mzcheckpoint.mixin;

import com.mzcheckpoint.BlockJournal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records both Level#setBlock overloads before the world is modified. */
@Mixin(targets = "net.minecraft.class_1937", remap = false)
public abstract class WorldMixin {
    @Inject(
        method = "method_8652(Lnet/minecraft/class_2338;Lnet/minecraft/class_2680;I)Z",
        at = @At("HEAD"), remap = false, require = 1
    )
    private void mzcheckpoint$setBlock3(BlockPos pos, BlockState state, int flags,
            CallbackInfoReturnable<Boolean> cir) {
        BlockJournal.record(this, pos, state);
    }

    @Inject(
        method = "method_30092(Lnet/minecraft/class_2338;Lnet/minecraft/class_2680;II)Z",
        at = @At("HEAD"), remap = false, require = 1
    )
    private void mzcheckpoint$setBlock4(BlockPos pos, BlockState state, int flags, int maxUpdateDepth,
            CallbackInfoReturnable<Boolean> cir) {
        BlockJournal.record(this, pos, state);
    }
}
