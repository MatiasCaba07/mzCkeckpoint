package com.mzcheckpoint.client.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mzcheckpoint.weapon.whip.WhipPackets;
import com.mzcheckpoint.weapon.whip.WhipRope;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
import com.mzcheckpoint.weapon.whip.WhipService;
import com.mzcheckpoint.weapon.whip.WhipWorld;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Rope of every visible Guiltywhip holder: simulated each tick, drawn as short leather links. Left click lashes. */
public class WhipClient implements ClientModInitializer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/whip_leather.png");
    private static final Map<Integer, WhipRope> ROPES = new HashMap<>();

    @Override
    public void onInitializeClient() {
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            if (!player.getMainHandItem().is(WhipService.GUILTYWHIP) || player.isSpectator()) return false;
            if (clicks > 0) ClientPlayNetworking.send(new WhipPackets.Crack(!player.isShiftKeyDown()));
            return true;                    // no melee swing and no block breaking with the whip
        });
        ClientPlayNetworking.registerGlobalReceiver(WhipPackets.Anim.TYPE, (a, ctx) -> animate(ctx.client(), a));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> ROPES.clear());
        ClientTickEvents.END_CLIENT_TICK.register(WhipClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(WhipClient::render);
    }

    private static boolean holds(Entity e) {
        return e instanceof LivingEntity l && l.isAlive() && !l.isSpectator() && l.getMainHandItem().is(WhipService.GUILTYWHIP);
    }

    private static WhipRope rope(LivingEntity e) {
        return ROPES.computeIfAbsent(e.getId(), k -> new WhipRope(WhipWorld.v(WhipWorld.hand(e, 1)), WhipWorld.solid(e)));
    }

    private static void animate(Minecraft mc, WhipPackets.Anim a) {
        if (mc.level == null || !(mc.level.getEntity(a.owner()) instanceof LivingEntity owner)) return;
        WhipRope r = rope(owner);
        V p = new V(a.x(), a.y(), a.z()), forward = WhipWorld.forward(owner);
        if (a.kind() == WhipPackets.Anim.GRAPPLE) {
            Entity target = a.target() < 0 ? null : mc.level.getEntity(a.target());
            double wrap = target == null ? 0 : target.getBbWidth() * 0.5 + 0.12;
            r.grapple(WhipWorld.v(WhipWorld.hand(owner, 1)), p, forward, wrap, a.hit());
            TARGETS.put(a.owner(), a.target());
        } else {
            r.crack(p, forward, a.kind() == WhipPackets.Anim.SWEEP, 1);
        }
    }

    private static final Map<Integer, Integer> TARGETS = new HashMap<>();

    private static void tick(Minecraft mc) {
        if (mc.level == null) { ROPES.clear(); TARGETS.clear(); return; }
        if (mc.isPaused()) return;
        Set<Integer> live = new HashSet<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!holds(e)) continue;
            LivingEntity owner = (LivingEntity) e;
            live.add(e.getId());
            WhipRope r = rope(owner);
            Entity target = r.grappleTicks > 0 ? mc.level.getEntity(TARGETS.getOrDefault(e.getId(), -1)) : null;
            V moved = target == null ? null : WhipWorld.v(WhipWorld.centre(target));
            r.step(WhipWorld.v(WhipWorld.hand(owner, 1)), WhipWorld.forward(owner), moved, WhipWorld.solid(owner));
        }
        ROPES.keySet().retainAll(live);
        TARGETS.keySet().retainAll(live);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ROPES.isEmpty()) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.worldState().cameraRenderState.pos;
        VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = context.matrices().last();
        for (Map.Entry<Integer, WhipRope> entry : ROPES.entrySet()) {
            if (!(mc.level.getEntity(entry.getKey()) instanceof LivingEntity owner)) continue;
            WhipRope r = entry.getValue();
            Vec3 from = WhipWorld.hand(owner, partial);
            for (int i = 1; i < WhipRope.NODES; i++) {
                Vec3 to = WhipWorld.vec(r.prev[i]).lerp(WhipWorld.vec(r.pos[i]), partial);
                int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(to));
                float half = i < 11 ? 0.05F : 0.035F;       // thinner towards the tip
                link(buffer, pose, from.subtract(camera), to.subtract(camera), half, light, (i & 1) * 0.5F);
                from = to;
            }
        }
    }

    /** A square-section link from {@code a} to {@code b}; {@code u} picks one of the two leather shades. */
    private static void link(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, float half, int light, float u) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1e-6) return;
        dir = dir.normalize();
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        Vec3[] corners = {side.add(up), up.subtract(side), side.add(up).scale(-1), side.subtract(up)};
        for (int f = 0; f < 4; f++) {
            Vec3 c0 = corners[f].scale(half), c1 = corners[(f + 1) % 4].scale(half);
            Vec3 n = c0.add(c1).normalize();
            vertex(out, pose, a.add(c0), u, 0, light, n);
            vertex(out, pose, a.add(c1), u + 0.5F, 0, light, n);
            vertex(out, pose, b.add(c1), u + 0.5F, 1, light, n);
            vertex(out, pose, b.add(c0), u, 1, light, n);
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, float u, float v, int light, Vec3 n) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }
}
