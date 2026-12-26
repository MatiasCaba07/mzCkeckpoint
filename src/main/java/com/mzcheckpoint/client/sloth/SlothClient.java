package com.mzcheckpoint.client.sloth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mzcheckpoint.client.weapon.Boxes;
import com.mzcheckpoint.sin.Sins;
import com.mzcheckpoint.sloth.SlothPackets;
import com.mzcheckpoint.sloth.SlothRules;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
import com.mzcheckpoint.weapon.whip.WhipWorld;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Draws the unseen hands the server says this player can see, and sends the buttons while one's own are out. */
public class SlothClient implements ClientModInitializer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/sloth_hand.png");

    private static final class State {
        SlothPackets.Hands hands;
        double distance, previous;
        int age, sinceUpdate;
    }

    private static final Map<Integer, State> ACTIVE = new HashMap<>();
    private static int sent;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Sins.FACTOR, NoopRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(SlothPackets.Hands.TYPE, (p, ctx) -> {
            if (!p.active()) { ACTIVE.remove(p.owner()); return; }
            State s = ACTIVE.computeIfAbsent(p.owner(), k -> new State());
            s.hands = p;
            s.sinceUpdate = 0;
        });
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> ACTIVE.containsKey(player.getId()));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> ACTIVE.clear());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null) { ACTIVE.clear(); return; }
            ACTIVE.values().removeIf(s -> ++s.sinceUpdate > 20);
            for (State s : ACTIVE.values()) {
                s.age++;
                s.previous = s.distance;
                s.distance += (s.hands.distance() - s.distance) * 0.5;
            }
            if (mc.player == null) return;
            int buttons = !ACTIVE.containsKey(mc.player.getId()) || mc.screen != null ? 0
                    : (mc.options.keyAttack.isDown() ? 1 : 0) | (mc.options.keyUse.isDown() ? 2 : 0);
            if (buttons != sent) {
                sent = buttons;
                ClientPlayNetworking.send(new SlothPackets.Input(buttons));
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(SlothClient::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ACTIVE.isEmpty()) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.worldState().cameraRenderState.pos;
        VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.entityTranslucent(TEXTURE));
        PoseStack.Pose pose = context.matrices().last();
        for (Map.Entry<Integer, State> entry : ACTIVE.entrySet()) {
            Entity e = mc.level.getEntity(entry.getKey());
            if (!(e instanceof LivingEntity owner)) continue;
            State s = entry.getValue();
            int variant = s.hands.variant();
            UUID id = owner.getUUID();
            double distance = s.previous + (s.distance - s.previous) * partial;
            V anchor = SlothRules.anchor(WhipWorld.v(owner.getPosition(partial)), owner.getBbHeight(), owner.yBodyRot);
            double yaw = owner.getViewYRot(partial), pitch = owner.getViewXRot(partial), seconds = (s.age + partial) / 20.0;
            float thick = variant == SlothRules.SEKHMET ? (float) (0.06 * SlothRules.sekhmetSize(id)) : 0.09F;
            int count = SlothRules.handCount(id, variant);
            for (int i = 0; i < count; i++) {
                Vec3 from = WhipWorld.vec(anchor);
                Vec3 tip;
                if (s.hands.anchored()) {          // planted on the ground around the body
                    double a = Math.PI * 2 * i / count;
                    tip = owner.getPosition(partial).add(Math.cos(a) * 2, -3 + Math.sin(seconds * 5 + i) * 0.2, Math.sin(a) * 2);
                } else {
                    tip = WhipWorld.vec(SlothRules.tip(id, variant, i, anchor, yaw, pitch, distance, s.hands.flailing(), seconds));
                }
                Vec3 control = from.lerp(tip, 0.45).add(0, 0.8 + SlothRules.rnd(id, i, 6), 0);
                int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(tip));
                Vec3 last = from;
                for (int n = 1; n <= 10; n++) {
                    double t = n / 10.0;
                    Vec3 p = from.lerp(control, t).lerp(control.lerp(tip, t), t)
                            .add(0, Math.sin(seconds * 3 + n * 0.8 + i) * 0.06 * Math.sin(Math.PI * t), 0);
                    float w = thick * (1.0F - 0.3F * (float) t);
                    Boxes.draw(buffer, pose, last.subtract(camera), p.subtract(camera), w, w, light, 0);
                    last = p;
                }
                hand(buffer, pose, last.subtract(camera), tip.subtract(control).normalize(), thick * 1.9F, light);
            }
        }
    }

    /** Palm and four bent fingers pointing along {@code dir}. */
    private static void hand(VertexConsumer out, PoseStack.Pose pose, Vec3 at, Vec3 dir, float size, int light) {
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        Vec3 palm = at.add(dir.scale(size * 1.4));
        Boxes.draw(out, pose, at, palm, size, size * 0.45F, light, 0.5F);
        for (int f = 0; f < 4; f++) {
            Vec3 base = palm.add(side.scale(size * (f - 1.5) * 0.6));
            Vec3 mid = base.add(dir.scale(size * 1.1)).add(side.scale(size * (f - 1.5) * 0.15));
            Boxes.draw(out, pose, base, mid, size * 0.2F, size * 0.2F, light, 0.5F);
            Boxes.draw(out, pose, mid, mid.add(dir.scale(size * 0.7)).add(up.scale(-size * 0.5)), size * 0.15F, size * 0.15F, light, 0.5F);
        }
    }
}
