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

/** Draws Satella (the Witch of Envy) ONLY for its owner (other players' clients skip it entirely) and with a faint emissive layer so it reads in the dark. */
final class ShadowFigureRenderer extends LivingEntityRenderer<ShadowFigure, ShadowFigureRenderer.State, SatellaModel> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/satella.png");
    private static final Identifier AURA = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/satella_aura.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/satella_glow.png");

    static final class State extends LivingEntityRenderState { boolean running; }

    ShadowFigureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SatellaModel(ctx.bakeLayer(SatellaModel.LAYER)), 0.0F);
        addLayer(new Glow(this));
    }

    /** Extra height factor: Satella is tall (3.6 blocks, measured from the reference). */
    static final float SIZE = 1.0F;

    /**
     * The model is built at K texels per unit (denser texture) and is shrunk by SIZE/K. LivingEntityRenderer then translates (0,-1.501,0) in the scaled space,
     * so the extra translate makes the model's feet land on the ground: origin height = FEET_Y/16 units of the scaled space.
     */
    @Override
    protected void scale(State s, com.mojang.blaze3d.vertex.PoseStack ps) {
        float sc = SIZE / SatellaLayout.K;
        ps.scale(sc, sc, sc);
        ps.translate(0.0F, -(SatellaLayout.FEET_Y / 16F - 1.501F), 0.0F);
    }

    /** No name tag over the apparition (it showed the raw translation key when looked at). */
    @Override protected boolean shouldShowName(ShadowFigure e, double distSq) { return false; }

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

    private static final class Glow extends RenderLayer<State, SatellaModel> {
        Glow(RenderLayerParent<State, SatellaModel> parent) { super(parent); }

        @Override
        public void submit(PoseStack ps, SubmitNodeCollector c, int light, State s, float yRot, float xRot) {
            if (s.isInvisible) return;
            // the dress of shadows pulses with her heartbeat (lub-dub once per second, smooth, glow 0.6..1.0), never a flash
            float k = com.mzcheckpoint.witch.Heartbeat.glow(s.ageInTicks);
            c.order(1).submitModel(getParentModel(), s, ps, RenderTypes.eyes(GLOW), 0xF000F0, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1.0F, k, k, k), null, s.outlineColor, null);
            // violet aura: two slightly inflated additive shells (the outer one fainter) that breathe with the same slow pulse
            float[][] shells = {{1.07F, 0.34F}, {1.16F, 0.17F}};
            for (int i = 0; i < shells.length; i++) {
                ps.pushPose();
                float br = 1F + 0.025F * com.mzcheckpoint.witch.Heartbeat.beat(s.ageInTicks);   // the aura swells slightly with each beat
                ps.scale(shells[i][0] * br, 1.02F + 0.02F * i, shells[i][0] * br);
                float v = shells[i][1] * (0.7F + 0.3F * k);
                c.order(2 + i).submitModel(getParentModel(), s, ps, RenderTypes.eyes(AURA), 0xF000F0, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1.0F, v, v, v), null, s.outlineColor, null);
                ps.popPose();
            }
        }
    }
}
