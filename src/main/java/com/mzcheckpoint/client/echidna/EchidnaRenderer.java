package com.mzcheckpoint.client.echidna;

import com.mzcheckpoint.echidna.EchidnaEntity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer for {@link EchidnaEntity}. UNVERIFIED APIs (1.21.11 render-state renderers): LivingEntityRenderer(Context,M,float), createRenderState(),
 * extractRenderState(T,S,float), getTextureLocation(S), LivingEntityRenderState#ageInTicks/xRot/yRot, Entity#getId, Context#bakeLayer.
 */
public final class EchidnaRenderer extends LivingEntityRenderer<EchidnaEntity, EchidnaRenderer.State, EchidnaModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/echidna_3d.png");

    /** What the model needs, copied from the entity once per frame. */
    public static final class State extends LivingEntityRenderState {
        /** Stable per-entity seed used for staggered facial blinking. */
        public int entityId;
        public boolean sitting, cup;
        public int expr, gesture;
        public float gestureTicks;
    }

    public EchidnaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new EchidnaModel(ctx.bakeLayer(EchidnaModel.LAYER)), 0.35F);
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(EchidnaEntity e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.entityId = e.getId();
        s.sitting = e.isSeated();
        s.cup = e.hasCup();
        s.expr = e.expression();
        s.gesture = e.gesture();
        s.gestureTicks = e.gestureTicks + partialTick;
    }

    @Override public Identifier getTextureLocation(State s) { return TEXTURE; }
}
