package com.mzcheckpoint.client.npc;

import com.mzcheckpoint.mabeast.BarkBeast;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.Identifier;

/** La Mabeastia de corteza: usa el mismo cargador de modelos y animaciones que los vecinos. */
public final class BeastRenderer extends LivingEntityRenderer<BarkBeast, VillagerRenderer.State, VillagerModel> {
    private static final String ID = "bestia_corteza";
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/npc/" + ID + ".png");

    public BeastRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel(
            BlockbenchModel.load(context.getResourceManager(), Identifier.fromNamespaceAndPath("mzcheckpoint", "npc/" + ID + ".geo.json")),
            BlockbenchAnimations.load(context.getResourceManager(),
                Identifier.fromNamespaceAndPath("mzcheckpoint", "npc/" + ID + ".animation.json"))), 1.2F);
    }

    @Override public VillagerRenderer.State createRenderState() { return new VillagerRenderer.State(); }

    @Override
    public void extractRenderState(BarkBeast e, VillagerRenderer.State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.gesture = e.pose();
        s.gestureSeconds = (e.poseTicks + partialTick) / 20.0F;
        s.walk = Math.min(1.0F, s.walkAnimationSpeed * 2.5F);
        s.walkPosition = s.walkAnimationPos;
    }

    @Override public Identifier getTextureLocation(VillagerRenderer.State s) { return TEXTURE; }
}
