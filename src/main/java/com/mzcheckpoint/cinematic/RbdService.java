package com.mzcheckpoint.cinematic;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the Return by Death cinematic. It never touches checkpoints: it only tells the client how to play the
 * death and keeps the returned player safe while their controls are locked (bounded by a deadline).
 */
public final class RbdService implements ModInitializer {
    /** Per player: server tick until which damage is denied. */
    private static final Map<UUID, Long> shield = new ConcurrentHashMap<>();
    /** Server tick of the last begin() per player: a second call in the same death (same few ticks) must not start a second presentation / scene. */
    private static final Map<UUID, Long> lastBegin = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(SceneShield::tick);
        PayloadTypeRegistry.playS2C().register(RbdPayload.TYPE, RbdPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(DeathPosePayload.TYPE, DeathPosePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RbdAckPayload.TYPE, RbdAckPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RbdAckPayload.TYPE, (payload, context) -> {
            UUID id = context.player().getUUID();
            // the controls are back: from this moment the player can be hurt. Removing the entry also stops a later
            // restored() (the short blink does not wait for the restore) from shielding the player all over again
            context.server().execute(() -> shield.remove(id));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { shield.remove(h.getPlayer().getUUID()); SceneShield.forget(h.getPlayer().getUUID()); lastBegin.remove(h.getPlayer().getUUID()); DeathContext.forget(h.getPlayer().getUUID()); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { shield.clear(); SceneShield.clear(); lastBegin.clear(); DeathContext.forgetAll(); });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> {
            if (!(e instanceof ServerPlayer p) || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
            if (src.getEntity() instanceof net.minecraft.world.entity.Mob && SceneShield.active(p)) return false;
            Long until = shield.get(p.getUUID());
            return until == null || p.level().getServer().getTickCount() >= until;
        });
    }

    /** The player just died and there IS a checkpoint to return to. */
    public static void begin(ServerPlayer p, boolean loop, boolean quiet, DamageSource source) {
        MinecraftServer s = p.level().getServer();
        if (s == null || s.isHardcore() || !ServerPlayNetworking.canSend(p, RbdPayload.TYPE)) return;
        Long prev = lastBegin.put(p.getUUID(), (long) s.getTickCount());
        if (prev != null && s.getTickCount() - prev < 10L) return;           // same death reported twice: one presentation only
        RbdTimeline.Cause cause = source.is(DamageTypeTags.IS_FALL) ? RbdTimeline.Cause.FALL
                : source.is(DamageTypeTags.IS_DROWNING) ? RbdTimeline.Cause.DROWN
                : source.is(DamageTypeTags.IS_FIRE) ? RbdTimeline.Cause.FIRE
                : source.getEntity() != null && source.getEntity() != p ? RbdTimeline.Cause.MOB : RbdTimeline.Cause.OTHER;
        float from = 0f;
        Vec3 at = source.getSourcePosition();
        if (at != null) from = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-(at.x - p.getX()), at.z - p.getZ())) - p.getYRot());
        shield.put(p.getUUID(), s.getTickCount() + 20L * (long) RbdTimeline.HARD_MAX_S);
        DeathScene.Category cat = DeathContext.classify(p, source, cause.ordinal());
        int tier = DeathScene.tier(RbdTimeline.tier(loop, quiet).ordinal(), cat);      // story and boss deaths are never the quick blink
        ServerPlayNetworking.send(p, new RbdPayload(tier, cause.ordinal(), from, cat.ordinal()));
        DeathPosePayload pose = new DeathPosePayload(p.getId(), DeathScene.poseFor(cat));   // same pose for everybody who sees the body
        if (ServerPlayNetworking.canSend(p, DeathPosePayload.TYPE)) ServerPlayNetworking.send(p, pose);
        for (ServerPlayer o : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(p)) if (ServerPlayNetworking.canSend(o, DeathPosePayload.TYPE)) ServerPlayNetworking.send(o, pose);
    }

    /** The checkpoint is back: from now the client needs at most the longest return (+ margin) to finish. */
    public static void restored(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        if (s != null) shield.computeIfPresent(p.getUUID(), (id, v) -> s.getTickCount() + 20L * 20);
    }
}
