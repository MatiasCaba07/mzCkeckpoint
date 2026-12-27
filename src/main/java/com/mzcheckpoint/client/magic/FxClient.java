package com.mzcheckpoint.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mzcheckpoint.magic.Fx;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Crystal stakes, the binding ring, black holes, E.M.M./E.M.T. and the seal, with the original textures. */
public final class FxClient implements ClientModInitializer {
    private static final Identifier SPIKE = texture("minya_spike"), HOLE = texture("blackhole"), WARD = texture("emm_active");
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
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack.Pose pose = context.matrices().last();
        for (Live live : LIVE) {
            Fx fx = live.fx;
            double time = live.age + partial;
            Entity e = fx.entity() < 0 ? null : mc.level.getEntity(fx.entity());
            if (fx.entity() >= 0 && e == null) continue;
            Vec3 at = e == null ? new Vec3(fx.x(), fx.y(), fx.z()) : e.getPosition(partial).add(0, e.getBbHeight() / 2, 0);
            VertexConsumer out = context.consumers().getBuffer(RenderTypes.entityTranslucent(
                    fx.kind() == Fx.HOLE ? HOLE : fx.kind() == Fx.WARD ? WARD : SPIKE));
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
                        spike(out, pose, p, dir, fx.size(), time * 0.4);
                    }
                }
                case Fx.RING -> {
                    double radius = fx.size() * Math.max(0.35, 1 - time / 90.0);
                    for (int i = 0; i < 10; i++) {
                        double a = i * Math.PI / 5 + time * 0.12;
                        Vec3 out1 = new Vec3(Math.cos(a), 0, Math.sin(a));
                        spike(out, pose, c.add(out1.scale(radius)), out1.scale(-1), 0.9F, time * 0.2);
                    }
                }
                case Fx.HOLE -> {
                    float grow = (float) (Math.min(1, time / 10) * Math.min(1, (fx.duration() - time) / 10));
                    double r = fx.size() * 0.45 * grow;
                    cube(out, pose, c, r, time * 0.08);
                    disc(out, pose, c, r * 3, -time * 0.15, 48 / 256F, 0, 96 / 256F, 48 / 256F);
                }
                case Fx.WARD, Fx.SEAL -> {
                    boolean seal = fx.kind() == Fx.SEAL;
                    double r = fx.size(), height = seal ? 1.2 : 1.1;
                    for (int i = 0; i < 8; i++) {
                        double a0 = i * Math.PI / 4 + time * (seal ? -0.05 : 0.05), a1 = a0 + Math.PI / 4;
                        Vec3 p0 = c.add(Math.cos(a0) * r, -height, Math.sin(a0) * r), p1 = c.add(Math.cos(a1) * r, -height, Math.sin(a1) * r);
                        Vec3 up = new Vec3(0, height * 2, 0);
                        float u = (float) (time * 0.01) % 1;
                        quad(out, pose, p0, p1, p1.add(up), p0.add(up), u, 0, u + 0.25F, 1);
                    }
                }
                default -> { }
            }
        }
    }

    /** Two crossed planes pointing along {@code dir}. */
    private static void spike(VertexConsumer out, PoseStack.Pose pose, Vec3 at, Vec3 dir, float size, double roll) {
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        Vec3 s = side.scale(Math.cos(roll)).add(up.scale(Math.sin(roll))), t = s.cross(dir).normalize();
        Vec3 back = at.subtract(dir.scale(size * 0.45)), tip = at.add(dir.scale(size * 0.45));
        for (Vec3 w : new Vec3[] {s.scale(size * 0.16), t.scale(size * 0.16)})
            quad(out, pose, back.subtract(w), back.add(w), tip.add(w), tip.subtract(w), 10 / 32F, 11 / 32F, 15 / 32F, 0);
    }

    private static void cube(VertexConsumer out, PoseStack.Pose pose, Vec3 c, double r, double spin) {
        Vec3 x = new Vec3(Math.cos(spin) * r, 0, Math.sin(spin) * r), z = new Vec3(-x.z, 0, x.x), y = new Vec3(0, r, 0);
        float u0 = 16 / 256F, v0 = 64 / 256F, u1 = 32 / 256F, v1 = 80 / 256F;
        Vec3[] n = {x, z, x.scale(-1), z.scale(-1)};
        for (int i = 0; i < 4; i++) {
            Vec3 face = c.add(n[i]), w = n[(i + 1) % 4];
            quad(out, pose, face.subtract(w).subtract(y), face.add(w).subtract(y), face.add(w).add(y), face.subtract(w).add(y), u0, v1, u1, v0);
        }
        quad(out, pose, c.add(y).subtract(x).subtract(z), c.add(y).add(x).subtract(z), c.add(y).add(x).add(z), c.add(y).subtract(x).add(z), u0, v0, u1, v1);
        quad(out, pose, c.subtract(y).subtract(x).add(z), c.subtract(y).add(x).add(z), c.subtract(y).add(x).subtract(z), c.subtract(y).subtract(x).subtract(z), u0, v0, u1, v1);
    }

    private static void disc(VertexConsumer out, PoseStack.Pose pose, Vec3 c, double r, double spin, float u0, float v0, float u1, float v1) {
        Vec3 x = new Vec3(Math.cos(spin) * r, 0, Math.sin(spin) * r), z = new Vec3(-x.z, 0, x.x);
        quad(out, pose, c.subtract(x).subtract(z), c.add(x).subtract(z), c.add(x).add(z), c.subtract(x).add(z), u0, v0, u1, v1);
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
