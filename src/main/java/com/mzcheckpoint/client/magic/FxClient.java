package com.mzcheckpoint.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mzcheckpoint.client.anim.BlackHoleAnimations;
import com.mzcheckpoint.client.anim.EffectModels;
import com.mzcheckpoint.client.anim.YinSealAnimations;
import com.mzcheckpoint.magic.Fx;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.AnimationState;
import org.joml.Quaternionf;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Crystal stakes, the binding ring, black holes, E.M.M./E.M.T. and the seal, with the original textures. */
public final class FxClient implements ClientModInitializer {
    private static final Identifier SPIKE = texture("minya_spike"), HOLE = texture("blackhole"), WARD = texture("emm_active"),
            RING = texture("minya_ring"), BEAM = Identifier.withDefaultNamespace("textures/entity/beacon_beam.png");
    private static final int BRIGHT = 0xF000F0;

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/fx/" + name + ".png");
    }

    private static final class Live {
        final Fx fx;
        int age;
        Live(Fx fx) { this.fx = fx; }
    }

    private static final List<Live> LIVE = new ArrayList<>();
    private static ModelPart holeModel, sealModel, ringModel, spikeModel;
    private static KeyframeAnimation holeAnimation, sealAnimation;
    private static final AnimationState RUNNING = new AnimationState();

    private static void bake() {
        if (holeModel != null) return;
        holeModel = EffectModels.blackHole();
        sealModel = EffectModels.seal();
        ringModel = EffectModels.ring();
        spikeModel = EffectModels.spike();
        holeAnimation = BlackHoleAnimations.IDLE.bake(holeModel);
        sealAnimation = YinSealAnimations.IDLE.bake(sealModel);
        RUNNING.start(0);
    }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Fx.TYPE, (fx, context) -> context.client().execute(() -> {
            // a ward is renewed every second: replace the old one
            if (fx.kind() == Fx.WARD) LIVE.removeIf(l -> l.fx.kind() == Fx.WARD && l.fx.entity() == fx.entity());
            // no duration: the seal broke early
            if (fx.duration() == 0) LIVE.removeIf(l -> l.fx.kind() == fx.kind() && l.fx.entity() == fx.entity());
            else LIVE.add(new Live(fx));
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> LIVE.clear());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null) LIVE.clear();
            LIVE.removeIf(l -> ++l.age > l.fx.duration());
        });
        WorldRenderEvents.AFTER_ENTITIES.register(FxClient::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || LIVE.isEmpty()) return;
        bake();
        PoseStack matrices = context.matrices();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack.Pose pose = context.matrices().last();
        for (Live live : LIVE) {
            Fx fx = live.fx;
            double time = live.age + partial;
            Entity e = fx.entity() < 0 ? null : mc.level.getEntity(fx.entity());
            if (fx.entity() >= 0 && e == null) continue;
            Vec3 at = e == null ? new Vec3(fx.x(), fx.y(), fx.z()) : e.getPosition(partial).add(0, e.getBbHeight() / 2, 0);
            Identifier skin = switch (fx.kind()) {
                case Fx.HOLE, Fx.SEAL -> HOLE;
                case Fx.WARD -> WARD;
                case Fx.RING -> RING;
                default -> SPIKE;
            };
            VertexConsumer out = context.consumers().getBuffer(RenderTypes.entityTranslucent(skin));
            Vec3 c = at.subtract(camera);
            switch (fx.kind()) {
                case Fx.SPIKES -> {
                    // three stakes fly from where the spell was cast to the target
                    Vec3 from = new Vec3(fx.x(), fx.y(), fx.z()).subtract(camera);
                    double t = Math.min(1, time / Math.max(1, fx.duration()));
                    Vec3 dir = c.subtract(from).normalize();
                    Vec3 side = dir.cross(new Vec3(0, 1, 0)).normalize();
                    for (int i = -1; i <= 1; i++) {
                        Vec3 p = from.lerp(c, t).add(side.scale(i * 0.6 * (1 - t))).add(0, i == 0 ? 0.3 * (1 - t) : 0, 0);
                        spike(matrices, out, p, dir, 0.8F, time * 0.4);
                    }
                }
                case Fx.RING -> {
                    float formed = (float) Math.min(1, time / 10);
                    float size = fx.size() * 2 * formed;
                    model(matrices, out, ringModel, c, size, 1.5);
                    double radius = fx.size() * Math.max(0.35, 1 - time / 90.0);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4 + time * 0.12;
                        Vec3 outward = new Vec3(Math.cos(a), 0, Math.sin(a));
                        spike(matrices, out, c.add(outward.scale(radius)), outward.scale(-1), 0.8F, time * 0.2);
                    }
                    if (time > fx.duration() - 15) {       // the closing pillar of light
                        VertexConsumer beam = context.consumers().getBuffer(RenderTypes.entityTranslucent(BEAM));
                        PoseStack.Pose fxPose = matrices.last();
                        Vec3 up = new Vec3(0, 64, 0);
                        float v = (float) (time * 0.1) % 1;
                        for (Vec3 w : new Vec3[] {new Vec3(0.5, 0, 0), new Vec3(0, 0, 0.5)})
                            quad(beam, fxPose, c.subtract(w), c.add(w), c.add(w).add(up), c.subtract(w).add(up), 0, v, 1, v + 32);
                    }
                }
                case Fx.HOLE -> {
                    float grow = (float) (Math.min(1, time / 10) * Math.min(1, (fx.duration() - time) / 10));
                    holeModel.getAllParts().forEach(ModelPart::resetPose);
                    holeAnimation.apply(RUNNING, (float) time);
                    model(matrices, out, holeModel, c, fx.size() * 0.5F * grow, 1.0);
                }
                case Fx.SEAL -> {
                    sealModel.getAllParts().forEach(ModelPart::resetPose);
                    sealAnimation.apply(RUNNING, (float) time);
                    model(matrices, out, sealModel, c, fx.size() * 1.3F * (float) Math.min(1, time / 10), 1.0);
                }
                case Fx.WARD -> {
                    PoseStack.Pose fxPose = matrices.last();
                    double r = fx.size(), height = 1.1;
                    for (int i = 0; i < 8; i++) {
                        double a0 = i * Math.PI / 4 + time * 0.05, a1 = a0 + Math.PI / 4;
                        Vec3 p0 = c.add(Math.cos(a0) * r, -height, Math.sin(a0) * r), p1 = c.add(Math.cos(a1) * r, -height, Math.sin(a1) * r);
                        Vec3 up = new Vec3(0, height * 2, 0);
                        float u = (float) (time * 0.01) % 1;
                        quad(out, fxPose, p0, p1, p1.add(up), p0.add(up), u, 0, u + 0.25F, 1);
                    }
                }
                default -> { }
            }
        }
    }

    /** A model of the original mod, upright and centred on {@code at}; {@code pivot} is its height in blocks. */
    private static void model(PoseStack matrices, VertexConsumer out, ModelPart part, Vec3 at, float scale, double pivot) {
        if (scale <= 0.001F) return;
        matrices.pushPose();
        matrices.translate(at.x, at.y, at.z);
        matrices.scale(-scale, -scale, scale);
        matrices.translate(0, -pivot, 0);
        part.render(matrices, out, BRIGHT, OverlayTexture.NO_OVERLAY);
        matrices.popPose();
    }

    private static void spike(PoseStack matrices, VertexConsumer out, Vec3 at, Vec3 dir, float scale, double roll) {
        matrices.pushPose();
        matrices.translate(at.x, at.y, at.z);
        matrices.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z));
        matrices.mulPose(new Quaternionf().rotateY((float) roll));
        matrices.scale(scale, scale, scale);
        matrices.translate(0, -1.15F, 0);
        spikeModel.render(matrices, out, BRIGHT, OverlayTexture.NO_OVERLAY);
        matrices.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1) {
        vertex(out, pose, a, u0, v0);
        vertex(out, pose, b, u1, v0);
        vertex(out, pose, c, u1, v1);
        vertex(out, pose, d, u0, v1);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float u, float v) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
