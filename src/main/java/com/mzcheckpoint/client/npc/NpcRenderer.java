package com.mzcheckpoint.client.npc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mzcheckpoint.npc.CharacterNpc;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Renderer of the character NPCs (one instance per character: texture and scale come from the key). UNVERIFIED APIs: same family as EchidnaRenderer / ShadowFigureRenderer, LivingEntityRenderState#walkAnimationPos/walkAnimationSpeed. */
final class NpcRenderer extends LivingEntityRenderer<CharacterNpc, NpcRenderer.State, NpcModel> {
    static final class State extends LivingEntityRenderState { boolean riding; }

    /** Own flag (does not depend on any vanilla render-state field): true while the NPC sits on a vehicle (guards on city dragons). Same override as LeviathanRenderer. */
    @Override public void extractRenderState(CharacterNpc e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.riding = e.isPassenger();
    }

    private final Identifier texture;
    private final float scale;

    NpcRenderer(EntityRendererProvider.Context ctx, String key) {
        super(ctx, new NpcModel(ctx.bakeLayer(NpcModel.layer(key)), NpcModel.parts(key)), 0.4F);
        this.texture = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/npc_" + key + (key.equals("roswaal") || key.equals("rom") || NpcExtras.ALL.containsKey(key) || SkinnedLayouts.ALL.containsKey(key) ? "_3d" : "") + ".png");   // con piezas 3D (tools/npc/)
        this.scale = switch (key) { case "rem", "ram" -> 0.85F; case "emilia" -> 0.9F; case "felt" -> 0.62F; case "rom" -> 1.35F; default -> 1.0F; };   // Felt es bajita
    }

    @Override protected void scale(State s, PoseStack ps) { ps.scale(scale, scale, scale); }
    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State s) { return texture; }
}
