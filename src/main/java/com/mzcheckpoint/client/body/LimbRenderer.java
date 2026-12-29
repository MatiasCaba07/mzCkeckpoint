package com.mzcheckpoint.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mzcheckpoint.body.mc.DetachedLimb;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;

/**
 * Draws a {@link DetachedLimb} with the skin of the player it came from (same texture as his model, so it matches his skin; his armor and held items are NOT drawn on it).
 * Falls tumbling and lies flat once on the ground. Call shapes copied from LeviathanGlowLayer / WhaleRayRenderer (submitModel 10 args, submit(State, PoseStack, SubmitNodeCollector, CameraRenderState));
 * UNVERIFIED: RenderTypes.entityCutoutNoCull(Identifier) with a model submit, EntityRenderState#lightCoords / outlineColor, the skin lookup (by reflection below).
 */
public final class LimbRenderer extends EntityRenderer<DetachedLimb, LimbRenderer.State> {
    public static final class State extends EntityRenderState { public int part; public boolean ground; public float spin, rest; public Identifier skin = FALLBACK; }
    private static final Identifier FALLBACK = Identifier.parse("minecraft:textures/entity/player/wide/steve.png");
    private final LimbModel model;

    public LimbRenderer(EntityRendererProvider.Context ctx) { super(ctx); model = new LimbModel(ctx.bakeLayer(LimbModel.LAYER)); }
    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(DetachedLimb e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.part = e.part().ordinal();
        s.ground = e.onGround();
        s.spin = (e.tickCount + partialTick) * 27f;
        s.rest = (e.getId() * 53 % 360);
        s.skin = skinOf(e);
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector c, CameraRenderState cam) {
        super.submit(s, ps, c, cam);
        ps.pushPose();
        ps.translate(0.0F, 0.25F, 0.0F);
        float yaw = (float) Math.toRadians(s.ground ? s.rest : s.spin);
        Quaternionf q = new Quaternionf().rotationY(yaw);
        q.rotateX((float) (s.ground ? Math.PI / 2 : Math.toRadians(s.spin * 1.3f)));        // lying flat when it landed, tumbling while it falls
        ps.mulPose(q);
        ps.scale(-1.0F, -1.0F, 1.0F);                                                       // entity models are drawn upside down
        c.order(1).submitModel(model, s, ps, RenderTypes.entityCutoutNoCull(s.skin), s.lightCoords, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, s.outlineColor, null);
        ps.popPose();
    }

    /** Skin texture of the owner (looked up by reflection: PlayerSkin#body().texturePath(), names UNVERIFIED); the default skin when anything is missing. */
    private static Identifier skinOf(DetachedLimb e) {
        try {
            Entity o = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(e.ownerId());
            if (o == null) return FALLBACK;
            Object skin = o.getClass().getMethod("getSkin").invoke(o);
            Object body = skin.getClass().getMethod("body").invoke(skin);
            Object path = body.getClass().getMethod("texturePath").invoke(body);
            return path instanceof Identifier id ? id : FALLBACK;
        } catch (Throwable t) { return FALLBACK; }
    }
}
