package com.mzcheckpoint.client.sloth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mzcheckpoint.client.anim.EffectModels;
import com.mzcheckpoint.client.anim.UnseenHandAnimations;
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
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.AnimationState;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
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
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mzcheckpoint", "textures/entity/fx/unseen_hand.png");

    private static final class State {
        SlothPackets.Hands hands;
        double distance, previous;
        int age, sinceUpdate, mode, modeAge;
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
                int mode = s.hands.flailing() ? 1 : s.hands.grabbing() ? 2 : 0;
                if (mode != s.mode) { s.mode = mode; s.modeAge = 0; } else s.modeAge++;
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

    private static ModelPart hand, tendril;
    private static KeyframeAnimation[] poses;
    private static final AnimationState RUNNING = new AnimationState();

    private static void bake() {
        if (hand != null) return;
        hand = EffectModels.hand();
        tendril = EffectModels.tendril();
        poses = new KeyframeAnimation[] {UnseenHandAnimations.idle.bake(hand), UnseenHandAnimations.fist.bake(hand),
                UnseenHandAnimations.grip.bake(hand)};
        RUNNING.start(0);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ACTIVE.isEmpty()) return;
        bake();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.worldState().cameraRenderState.pos;
        VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.entityTranslucent(TEXTURE));
        PoseStack matrices = context.matrices();
        for (Map.Entry<Integer, State> entry : ACTIVE.entrySet()) {
            Entity e = mc.level.getEntity(entry.getKey());
            if (!(e instanceof LivingEntity owner)) continue;
            State s = entry.getValue();
            int variant = s.hands.variant();
            UUID id = owner.getUUID();
            double distance = s.previous + (s.distance - s.previous) * partial;
            V anchor = SlothRules.anchor(WhipWorld.v(owner.getPosition(partial)), owner.getBbHeight(), owner.yBodyRot);
            double yaw = owner.getViewYRot(partial), pitch = owner.getViewXRot(partial), seconds = (s.age + partial) / 20.0;
            float scale = variant == SlothRules.SEKHMET ? (float) SlothRules.sekhmetSize(id) * 0.7F : 1.0F;
            int count = SlothRules.handCount(id, variant);
            // the hands close and open with the original keyframes
            hand.getAllParts().forEach(ModelPart::resetPose);
            poses[s.mode].apply(RUNNING, s.modeAge + partial);
            for (int i = 0; i < count; i++) {
                Vec3 from = WhipWorld.vec(anchor);
                Vec3 tip;
                if (s.hands.anchored()) {          // planted on the ground around the body, stepping
                    double a = Math.PI * 2 * i / count;
                    double step = seconds + (double) i / count;
                    double lift = Math.max(0, Math.sin(step * Math.PI * 2)) * 0.8;
                    tip = owner.getPosition(partial).add(Math.cos(a) * 2, -3 + lift, Math.sin(a) * 2);
                } else {
                    tip = WhipWorld.vec(SlothRules.tip(id, variant, i, anchor, yaw, pitch, distance, s.hands.flailing(), seconds));
                }
                Vec3 control = from.lerp(tip, 0.45).add(0, 0.8 + SlothRules.rnd(id, i, 6), 0);
                int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(tip));
                double wiggle = s.hands.flailing() ? 0.45 : 0.08;
                int segments = (int) Math.max(1, Math.min(200, Math.round(from.distanceTo(tip) * 1.15 / (0.375 * scale))));
                Vec3 base = from;
                for (int n = 1; n <= segments; n++) {
                    double t = (double) n / segments;
                    Vec3 p = from.lerp(control, t).lerp(control.lerp(tip, t), t)
                            .add(Math.sin(t * 3.2 + seconds * 9 + i) * wiggle * t, Math.sin(t * 4.4 + seconds * 9 + i + 2.1) * wiggle * t, 0);
                    Vec3 chord = p.subtract(base);
                    double length = chord.length();
                    if (length < 1.0E-4) continue;
                    Vec3 dir = chord.scale(1 / length);
                    Vec3 origin = base.add(dir.scale(length / 6)).subtract(camera);
                    boolean end = n == segments;
                    matrices.pushPose();
                    matrices.translate(origin.x, origin.y, origin.z);
                    matrices.mulPose(orientation(dir));
                    matrices.scale(-scale, -scale, end ? scale : (float) (length / 0.375));
                    (end ? hand : tendril).render(matrices, buffer, light, OverlayTexture.NO_OVERLAY);
                    matrices.popPose();
                    base = p;
                }
            }
        }
    }

    /** Model -Z along {@code forward}. */
    private static Quaternionf orientation(Vec3 forward) {
        Vec3 ref = Math.abs(forward.y) > 0.99 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        Vec3 r = forward.cross(ref).normalize();
        Vec3 u = r.cross(forward);
        return new Quaternionf().setFromNormalized(new Matrix3f((float) r.x, (float) r.y, (float) r.z,
                (float) u.x, (float) u.y, (float) u.z, (float) -forward.x, (float) -forward.y, (float) -forward.z));
    }
}
