package com.mzcheckpoint.client.mabeast;

import com.mzcheckpoint.mabeast.MabeastEntities;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/** Client side of the Mabeasts: one model layer + one renderer per species. UNVERIFIED APIs: as EchidnaClient/EchidnaRenderer (LivingEntityRenderer(Context,M,float), createRenderState, getTextureLocation). */
public final class MabeastClient implements ClientModInitializer {
    public static final class Renderer extends LivingEntityRenderer<Mob, LivingEntityRenderState, MabeastModel> {
        private final Identifier tex;
        Renderer(EntityRendererProvider.Context ctx, MabeastModel.Kind k, float shadow) {
            super(ctx, new MabeastModel(ctx.bakeLayer(k.layer), k), shadow);
            tex = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/" + k.id + ".png");
            if (k != MabeastModel.Kind.WAGPIG) addLayer(new MabeastEyesLayer(this, k.id));   // glowing red eyes (canon)
        }
        /** Render state with the swing progress (0..1) of the attack, read by MabeastModel to animate the bite/ram. */
        public static final class State extends LivingEntityRenderState { float attack; }
        @Override public LivingEntityRenderState createRenderState() { return new State(); }
        @Override public void extractRenderState(Mob e, LivingEntityRenderState st, float partialTick) {
            super.extractRenderState(e, st, partialTick);
            if (st instanceof State s) s.attack = e.getAttackAnim(partialTick);
        }
        @Override public Identifier getTextureLocation(LivingEntityRenderState s) { return tex; }
    }

    @Override
    public void onInitializeClient() {
        for (MabeastModel.Kind k : MabeastModel.Kind.values()) EntityModelLayerRegistry.registerModelLayer(k.layer, () -> MabeastModel.createLayer(k));
        EntityRendererRegistry.register(MabeastEntities.WOLGARM, c -> new Renderer(c, MabeastModel.Kind.WOLGARM, 0.5F));
        EntityRendererRegistry.register(MabeastEntities.RAT, c -> new Renderer(c, MabeastModel.Kind.RAT, 0.15F));
        EntityRendererRegistry.register(MabeastEntities.WAGPIG, c -> new Renderer(c, MabeastModel.Kind.WAGPIG, 0.7F));
    }
}
