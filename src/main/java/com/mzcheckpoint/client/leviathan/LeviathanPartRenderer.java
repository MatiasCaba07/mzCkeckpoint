package com.mzcheckpoint.client.leviathan;

import com.mzcheckpoint.leviathan.LeviathanPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Draws nothing: the hit zones of the Leviathan are invisible (F3+B shows their boxes). UNVERIFIED API: EntityRenderer(Context), createRenderState(). */
public final class LeviathanPartRenderer extends EntityRenderer<LeviathanPart, EntityRenderState> {
    public LeviathanPartRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
    @Override public EntityRenderState createRenderState() { return new EntityRenderState(); }
}
