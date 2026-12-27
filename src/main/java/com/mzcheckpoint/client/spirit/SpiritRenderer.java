package com.mzcheckpoint.client.spirit;

import com.mzcheckpoint.spirit.SpiritEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Puck and Beatrice share this renderer. */
public final class SpiritRenderer extends LivingEntityRenderer<SpiritEntity, LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {
    private final Identifier texture;

    public SpiritRenderer(EntityRendererProvider.Context ctx, EntityModel<LivingEntityRenderState> model, String name) {
        super(ctx, model, 0.3F);
        texture = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/" + name + ".png");
    }

    @Override public LivingEntityRenderState createRenderState() { return new LivingEntityRenderState(); }
    @Override public Identifier getTextureLocation(LivingEntityRenderState s) { return texture; }
}
