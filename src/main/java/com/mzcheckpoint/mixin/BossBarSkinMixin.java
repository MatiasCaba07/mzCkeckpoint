package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.rpg.ZeroBossBars;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dibuja las barras de jefe con el estilo propio; los envoltorios del HUD (Petelgeuse, cinemáticas) siguen valiendo. */
@Mixin(BossHealthOverlay.class)
public abstract class BossBarSkinMixin {
    @Shadow @Final
    Map<UUID, LerpingBossEvent> events;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void mzcheckpoint$zeroBars(GuiGraphics graphics, CallbackInfo ci) {
        if (!ZeroBossBars.active()) return;
        ZeroBossBars.render(graphics, events.values());
        ci.cancel();
    }
}
