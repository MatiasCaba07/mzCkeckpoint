package com.mzcheckpoint.client.spirit;

import com.mzcheckpoint.spirit.SpiritEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.Identifier;

/** Puck and Beatrice share this renderer. */
public final class SpiritRenderer extends LivingEntityRenderer<SpiritEntity, SpiritRenderState, EntityModel<SpiritRenderState>> {
    private final Identifier texture;

    public SpiritRenderer(EntityRendererProvider.Context ctx, EntityModel<SpiritRenderState> model, String name) {
        super(ctx, model, 0.3F);
        texture = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/" + name + ".png");
    }

    @Override public SpiritRenderState createRenderState() { return new SpiritRenderState(); }
    @Override
    public void extractRenderState(SpiritEntity e, SpiritRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        double dx = e.getX() - e.xo, dy = e.getY() - e.yo, dz = e.getZ() - e.zo;
        s.moving = dx * dx + dy * dy + dz * dz > 0.002;
        s.grounded = e.onGround();
        s.sitting = e.isShiftKeyDown();
        s.running.startIfStopped(0);
    }

    @Override public Identifier getTextureLocation(SpiritRenderState s) { return texture; }
}
