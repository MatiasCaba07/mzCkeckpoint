package com.mzcheckpoint.client.outfit;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Draws the 3D outfit models over any humanoid renderer (players, zombies...). One model per set; each one shows only the pieces worn. Signatures as in LeviathanGlowLayer. */
@SuppressWarnings({"rawtypes", "unchecked"})
final class OutfitLayer extends RenderLayer {
    private final OutfitModel[] models = new OutfitModel[3];
    private final Identifier[] textures = new Identifier[3];

    OutfitLayer(RenderLayerParent parent, EntityModelSet set) {
        super(parent);
        for (int i = 0; i < 3; i++) {
            models[i] = new OutfitModel(set.bakeLayer(OutfitModel.layer(i)), i);
            textures[i] = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/outfit/" + OutfitModel.name(i) + ".png");
        }
    }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector c, int light, net.minecraft.client.renderer.entity.state.EntityRenderState state, float yRot, float xRot) {
        if (!(state instanceof HumanoidRenderState s) || s.isInvisible) return;
        for (int i = 0; i < 3; i++) {
            if (!models[i].any(s)) continue;
            models[i].wearer = (net.minecraft.client.model.HumanoidModel<HumanoidRenderState>) (Object) getParentModel();   // OutfitClient only adds this layer to humanoid models
            models[i].setupAnim(s);
            c.order(1).submitModel(models[i], s, ps, RenderTypes.entityCutoutNoCull(textures[i]), light, OverlayTexture.NO_OVERLAY, -1, null, s.outlineColor, null);
        }
    }
}
