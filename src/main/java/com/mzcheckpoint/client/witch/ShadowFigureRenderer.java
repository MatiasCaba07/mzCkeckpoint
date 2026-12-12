package com.mzcheckpoint.client.witch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mzcheckpoint.witch.ShadowFigure;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** Draws the shadow silhouette ONLY for its owner (other players' clients skip it entirely) and with a faint emissive layer so it reads in the dark. */
final class ShadowFigureRenderer extends LivingEntityRenderer<ShadowFigure, ShadowFigureRenderer.State, ShadowFigureModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/shadow_figure.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/shadow_figure_glow.png");

    static final class State extends LivingEntityRenderState { boolean running; }

    ShadowFigureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ShadowFigureModel(ctx.bakeLayer(ShadowFigureModel.LAYER)), 0.0F);
        addLayer(new Glow(this));
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State s) { return TEX; }

    @Override
    public void extractRenderState(ShadowFigure e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.running = e.mode() == ShadowFigure.Mode.CROSSING;
    }

    @Override
    public boolean shouldRender(ShadowFigure e, Frustum frustum, double camX, double camY, double camZ) {
        var p = Minecraft.getInstance().player;
        return p != null && e.ownerId() == p.getId() && super.shouldRender(e, frustum, camX, camY, camZ);
    }

    @Override protected void scale(State s, PoseStack ps) { ps.scale(0.95F, 1.12F, 0.95F); }

    private static final class Glow extends RenderLayer<State, ShadowFigureModel> {
        Glow(RenderLayerParent<State, ShadowFigureModel> parent) { super(parent); }

        @Override
        public void submit(PoseStack ps, SubmitNodeCollector c, int light, State s, float yRot, float xRot) {
            if (s.isInvisible) return;
            c.order(1).submitModel(getParentModel(), s, ps, RenderTypes.eyes(GLOW), 0xF000F0, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1.0F, 0.8F, 0.8F, 0.8F), null, s.outlineColor, null);
        }
    }
}
