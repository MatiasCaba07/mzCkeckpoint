package com.mzcheckpoint.client.mabeast;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Emissive red eyes (canon: Wolgarm and Black-Winged Rat have red eyes) drawn full-bright over the model, so they shine in the dark.
 * The overlay texture comes from tools/generar_ojos_mabestias.py; the base texture stays untouched. A very slow breathing of the glow, no flicker.
 * Same call shapes as LeviathanGlowLayer (RenderLayer#submit, submitModel 10 args, RenderTypes.eyes, ARGB.colorFromFloat), which the CI compiles.
 */
final class MabeastEyesLayer extends RenderLayer<LivingEntityRenderState, MabeastModel> {
    private static final int FULL_BRIGHT = 0xF000F0;
    private final Identifier eyes;

    MabeastEyesLayer(RenderLayerParent<LivingEntityRenderState, MabeastModel> parent, String id) {
        super(parent);
        eyes = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/" + id + "_eyes.png");
    }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector c, int light, LivingEntityRenderState s, float yRot, float xRot) {
        if (s.isInvisible) return;
        float k = 0.85F + 0.15F * Mth.sin(s.ageInTicks * 0.08F);
        int tint = ARGB.colorFromFloat(1.0F, k, k, k);
        c.order(1).submitModel(getParentModel(), s, ps, RenderTypes.eyes(eyes), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tint, null, s.outlineColor, null);
    }
}
