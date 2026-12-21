package com.mzcheckpoint.client.leviathan;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mzcheckpoint.leviathan.WhaleRay;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Quaternionf;

/** Draws the stomach core's ray with the same vanilla beacon-beam geometry as the whale's horn beam (green copy of its texture). Same APIs as {@link LeviathanRenderer#submit}. */
public final class WhaleRayRenderer extends EntityRenderer<WhaleRay, WhaleRayRenderer.State> {
    public static final class State extends EntityRenderState { public float yaw, len, pwr; }
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/core_beam.png");
    private static final double START = 3.0;

    public WhaleRayRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(WhaleRay e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.yaw = e.yawDeg(); s.len = e.len(); s.pwr = e.pwr();
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector c, CameraRenderState cam) {
        super.submit(s, ps, c, cam);
        if (s.pwr < 0.01F || s.len < 0.5F) return;
        double a = Math.toRadians(s.yaw), dx = Math.cos(a), dz = Math.sin(a);
        ps.pushPose();
        ps.translate((float) (dx * START), 0.0F, (float) (dz * START));
        ps.mulPose(new Quaternionf().rotationTo(0F, 1F, 0F, (float) dx, 0F, (float) dz));      // the vanilla beam grows along +y: lay it down along the ray
        ps.translate(-0.5F, 0.0F, -0.5F);
        BeaconRenderer.submitBeaconBeam(ps, c, TEXTURE, 1.0F, s.ageInTicks, 0, (int) Math.ceil(s.len), ARGB.color(255, 255, 255, 255), 0.5F * s.pwr, 1.0F * s.pwr);
        ps.popPose();
    }
}
