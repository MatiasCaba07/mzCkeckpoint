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
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/satella_glow.png");

    static final class State extends LivingEntityRenderState { boolean running; }

    ShadowFigureRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SatellaModel(ctx.bakeLayer(SatellaModel.LAYER)), 0.0F);
        addLayer(new Glow(this));
    }

    /** Size factor. The Satella model taken from the friend's mod (CREDITOS_MOD_AMIGO.md) is ~3.2 blocks tall at 1.0; the entity hitbox (0.9x2.4) is not used for hits (it is invulnerable). */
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
            // the glow texture has ALPHA (only trims/eyes are opaque), so it never covers the base pass; the dress of shadows pulses with her heartbeat (lub-dub once per second, smooth, glow 0.6..1.0), never a flash
            float k = com.mzcheckpoint.witch.Heartbeat.glow(s.ageInTicks);
            c.order(1).submitModel(getParentModel(), s, ps, RenderTypes.eyes(GLOW), 0xF000F0, OverlayTexture.NO_OVERLAY, ARGB.colorFromFloat(1.0F, k, k, k), null, s.outlineColor, null);
        }
    }
}
