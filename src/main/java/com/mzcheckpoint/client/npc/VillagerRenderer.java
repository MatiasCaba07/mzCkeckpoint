package com.mzcheckpoint.client.npc;

import com.mzcheckpoint.npc.NpcEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Un renderizador por personaje. Archivos, en assets/mzcheckpoint: npc/ID.geo.json, npc/ID.animation.json y
 * textures/entity/npc/ID.png. Se vuelven a leer al recargar recursos.
 */
public final class VillagerRenderer extends LivingEntityRenderer<NpcEntity, VillagerRenderer.State, VillagerModel> {
    public static final class State extends LivingEntityRenderState {
        public String expression = "neutral", gesture = "", previous = "";
        public float gestureSeconds, previousSeconds, blend = 1.0F, walk, walkPosition, turn;
    }

    private final Identifier texture;

    public VillagerRenderer(EntityRendererProvider.Context context, String id) {
        super(context, model(context, id), 0.45F);
        this.texture = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/npc/" + id + ".png");
    }

    private static VillagerModel model(EntityRendererProvider.Context context, String id) {
        var resources = context.getResourceManager();
        return new VillagerModel(
            BlockbenchModel.load(resources, Identifier.fromNamespaceAndPath("mzcheckpoint", "npc/" + id + ".geo.json")),
            BlockbenchAnimations.load(resources, Identifier.fromNamespaceAndPath("mzcheckpoint", "npc/" + id + ".animation.json")));
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(NpcEntity e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        // parpadeo, desfasado entre vecinos
        String face = e.expression();
        s.expression = face.equals("neutral") && (e.tickCount + e.getId() * 37) % 90 < 3 ? "blink" : face;
        s.gesture = e.animation();
        s.gestureSeconds = (e.animationTicks + partialTick) / 20.0F;
        // fundido de unos 5 ticks entre el gesto anterior y el nuevo
        s.blend = Math.min(1.0F, (e.blendTicks + partialTick) / 5.0F);
        s.previous = e.previousAnimation;
        s.previousSeconds = (e.previousTicks + e.blendTicks + partialTick) / 20.0F;
        s.walk = Math.min(1.0F, s.walkAnimationSpeed * 2.5F);
        s.walkPosition = s.walkAnimationPos;
        s.turn = Mth.lerp(partialTick, e.turnAmountO, e.turnAmount) * (1.0F - s.walk);
    }

    @Override public Identifier getTextureLocation(State s) { return texture; }
}
