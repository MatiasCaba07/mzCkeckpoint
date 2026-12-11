package com.mzcheckpoint.client.leviathan;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Emissive violet glow of the eyes, the halo and the horn during the Horn Beam (layer over the normal model, full bright, never part of the base texture which stays untouched).
 * The overlay textures come from tools/generar_glow_ballena.py; the intensity is the synced {@code charge} (0 = nothing is drawn). From 30% health only one eye lights up (the other is the lost one).
 * Signatures checked with the CI probe: RenderLayer#submit(PoseStack,SubmitNodeCollector,int,S,float,float), OrderedSubmitNodeCollector#submitModel (10 args), RenderTypes.eyes(Identifier), ARGB.colorFromFloat.
 */
final class LeviathanGlowLayer extends RenderLayer<LeviathanRenderer.State, LeviathanModel> {
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/leviathan_glow.png");
    private static final Identifier GLOW_ONE_EYE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/leviathan_glow_one_eye.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    LeviathanGlowLayer(RenderLayerParent<LeviathanRenderer.State, LeviathanModel> parent) { super(parent); }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector c, int light, LeviathanRenderer.State s, float yRot, float xRot) {
        if (s.charge <= 0.01F || s.isInvisible) return;
        float k = Mth.clamp(s.charge * (0.93F + 0.07F * Mth.sin(s.ageInTicks * 0.9F)), 0F, 1F);        // a slight electric flicker
        int tint = ARGB.colorFromFloat(1.0F, k, k, k);
        c.order(1).submitModel(getParentModel(), s, ps, RenderTypes.eyes(s.wound >= 2 ? GLOW_ONE_EYE : GLOW), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tint, null, s.outlineColor, null);
    }
}
