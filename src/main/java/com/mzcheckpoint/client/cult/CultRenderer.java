package com.mzcheckpoint.client.cult;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/** Renderer shared by the three ranks (model + texture differ). UNVERIFIED APIs: as EchidnaRenderer (extractRenderState(T,S,float), createRenderState, getTextureLocation) and Mob#isAggressive. */
public final class CultRenderer extends LivingEntityRenderer<Mob, CultRenderer.State, CultModel> {
    public static final class State extends LivingEntityRenderState { public boolean aggressive; public long bits; }

    private final Identifier tex;

    public CultRenderer(EntityRendererProvider.Context ctx, CultModel.Kind k, float shadow) {
        super(ctx, new CultModel(ctx.bakeLayer(k.layer), k), shadow);
        tex = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/" + k.id + ".png");
    }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(Mob e, State s, float partialTick) { super.extractRenderState(e, s, partialTick); s.aggressive = e.isAggressive(); s.bits = e.getUUID().getLeastSignificantBits(); }
    @Override public Identifier getTextureLocation(State s) { return tex; }
}
