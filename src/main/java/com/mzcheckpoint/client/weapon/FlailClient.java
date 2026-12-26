package com.mzcheckpoint.client.weapon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mzcheckpoint.weapon.flail.Flail;
import com.mzcheckpoint.weapon.flail.FlailPackets;
import com.mzcheckpoint.weapon.flail.FlailService;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Morningstar chain and head of every visible holder. Attack throws the head; sneak + attack spins it. */
public class FlailClient implements ClientModInitializer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/morningstar_iron.png");
    private static final Map<Integer, Flail> FLAILS = new HashMap<>();

    @Override
    public void onInitializeClient() {
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            if (!player.getMainHandItem().is(FlailService.MORNINGSTAR) || player.isSpectator()) return false;
            if (clicks > 0) ClientPlayNetworking.send(new FlailPackets.Swing(player.isShiftKeyDown()));
            return true;
        });
        ClientPlayNetworking.registerGlobalReceiver(FlailPackets.Started.TYPE, (p, ctx) -> {
            if (ctx.client().level == null || !(ctx.client().level.getEntity(p.owner()) instanceof LivingEntity owner)) return;
            Flail f = flail(owner);
            if (p.spin() && f.queueSpin()) return;
            f.swing(WhipWorld.v(owner.getLookAngle()), p.spin(), 1);
        });
        ClientPlayNetworking.registerGlobalReceiver(FlailPackets.Head.TYPE, (p, ctx) -> {
            Flail f = FLAILS.get(p.owner());
            if (f != null) f.correct(new V(p.x(), p.y(), p.z()), new V(p.vx(), p.vy(), p.vz()));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> FLAILS.clear());
        ClientTickEvents.END_CLIENT_TICK.register(FlailClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(FlailClient::render);
    }

    private static Flail flail(LivingEntity e) {
        return FLAILS.computeIfAbsent(e.getId(), k -> new Flail(WhipWorld.v(WhipWorld.hand(e, 1).add(0, -1, 0))));
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null) { FLAILS.clear(); return; }
        if (mc.isPaused()) return;
        Set<Integer> live = new HashSet<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity owner) || !owner.isAlive() || owner.isSpectator() || !owner.getMainHandItem().is(FlailService.MORNINGSTAR)) continue;
            live.add(e.getId());
            Flail f = flail(owner);
            V hand = WhipWorld.v(WhipWorld.hand(owner, 1));
            f.step(hand, WhipWorld.solid(owner), FlailService.bodies(owner, f));
            f.stepChain(hand, WhipWorld.solid(owner));
        }
        FLAILS.keySet().retainAll(live);
    }

    private static Vec3 lerp(V from, V to, float t) { return WhipWorld.vec(from).lerp(WhipWorld.vec(to), t); }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || FLAILS.isEmpty()) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.worldState().cameraRenderState.pos;
        VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = context.matrices().last();
        for (Map.Entry<Integer, Flail> entry : FLAILS.entrySet()) {
            if (!(mc.level.getEntity(entry.getKey()) instanceof LivingEntity owner)) continue;
            Flail f = entry.getValue();
            if (f.chain[0] == null) continue;
            Vec3 hand = WhipWorld.hand(owner, partial), head = lerp(f.prev, f.pos, partial), from = hand;
            int count = 0;
            for (int i = 1; i < Flail.NODES; i++) {
                Vec3 to = i == Flail.NODES - 1 ? head : lerp(f.chainPrev[i], f.chain[i], partial);
                int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(to));
                boolean flat = (count++ & 1) == 0;      // links alternate between lying flat and standing
                Boxes.draw(buffer, pose, from.subtract(camera), to.subtract(camera), flat ? 0.065F : 0.022F, flat ? 0.022F : 0.065F, light, 0.5F);
                from = to;
            }
            head(buffer, pose, head.subtract(camera), LevelRenderer.getLightColor(mc.level, BlockPos.containing(head)));
        }
    }

    /** Iron block with a spike on each of its six sides. */
    private static void head(VertexConsumer out, PoseStack.Pose pose, Vec3 c, int light) {
        float r = 0.22F;
        Boxes.draw(out, pose, c.add(0, -r, 0), c.add(0, r, 0), r, r, light, 0);
        Vec3[] axes = {new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1)};
        for (Vec3 axis : axes) {
            Boxes.draw(out, pose, c.add(axis.scale(r)), c.add(axis.scale(r + 0.12)), 0.06F, 0.06F, light, 0.5F);
            Boxes.draw(out, pose, c.add(axis.scale(r + 0.12)), c.add(axis.scale(r + 0.2)), 0.028F, 0.028F, light, 0.5F);
        }
    }
}
