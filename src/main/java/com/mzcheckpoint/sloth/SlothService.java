package com.mzcheckpoint.sloth;

import com.mojang.serialization.Codec;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.map.MapZones;
import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
import com.mzcheckpoint.weapon.whip.WhipService;
import com.mzcheckpoint.weapon.whip.WhipWorld;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Sloth's authority: the unseen hands. Abilities {@code sloth.hand} (keep them out: left click strikes, right click grabs,
 * sneaking walks on them), {@code sloth.strike} and {@code sloth.grasp} (quick uses).
 * Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission.
 */
public class SlothService implements ModInitializer {
    public static final String HAND = "sloth.hand", STRIKE = "sloth.strike", GRASP = "sloth.grasp";
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "sloth"));
    private static final int ATTACK = 1, GRAB = 2;

    private static AttachmentType<Integer> VARIANT, COMPATIBILITY;
    /** World setting: Sekhmet breaks real blocks (default only plants). */
    private static AttachmentType<Boolean> DESTRUCTION;

    private static final class Session {
        int buttons;
        double distance = 1;
        int quick, quickTicks;          // quick use: forced buttons for a few ticks, then the hands leave
        UUID[] grabbed = new UUID[2 + 14];
        boolean anchored;
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    @Override
    public void onInitialize() {
        VARIANT = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "sloth_variant"),
                b -> b.persistent(Codec.INT).copyOnDeath());
        COMPATIBILITY = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "sloth_compatibility"),
                b -> b.persistent(Codec.INT).copyOnDeath());
        DESTRUCTION = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "sloth_destruction"),
                b -> b.persistent(Codec.BOOL));
        PayloadTypeRegistry.playC2S().register(SlothPackets.Input.TYPE, SlothPackets.Input.CODEC);
        PayloadTypeRegistry.playS2C().register(SlothPackets.Hands.TYPE, SlothPackets.Hands.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SlothPackets.Input.TYPE, (p, ctx) -> {
            Session s = SESSIONS.get(ctx.player().getUUID());
            if (s != null) s.buttons = p.buttons() & 3;
        });

        PowerService.ABILITIES.register(HAND, 0, SlothService::toggle);
        PowerService.ABILITIES.register("sloth.finger_grant", 600, SlothService::fingerGrant);
        PowerService.ABILITIES.register(STRIKE, 100, p -> quick(p, ATTACK, 14));
        PowerService.ABILITIES.register(GRASP, 100, p -> quick(p, GRAB, 30));

        // while the hands are out, the player's own hands do nothing
        AttackEntityCallback.EVENT.register((p, l, h, e, r) -> busy(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseItemCallback.EVENT.register((p, l, h) -> busy(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, l, h, r) -> busy(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, l, h, e, r) -> busy(p) ? InteractionResult.FAIL : InteractionResult.PASS);

        ServerTickEvents.END_SERVER_TICK.register(SlothService::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> SESSIONS.clear());
        Rewind.PLAYER_STATE.register("sloth_hands", p -> Boolean.TRUE, (p, snap) -> stop(p, false));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            // letting companions do the work suits Sloth
            if (source.getEntity() instanceof net.minecraft.world.entity.TamableAnimal pet && pet.getOwner() instanceof ServerPlayer owner)
                attune(owner, 5);
        });
    }

    /** Unseen Hands only: lends the strike and the grasp to another player, or takes them back. */
    private static boolean fingerGrant(ServerPlayer p) {
        if (variant(p) != SlothRules.UNSEEN_HANDS) return false;
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(6));
        for (ServerPlayer other : ((ServerLevel) p.level()).players()) {
            if (other == p || other.getBoundingBox().inflate(0.3).clip(eye, end).isEmpty()) continue;
            PowerState s = PowerService.state(other);
            if (PowerService.has(other, HAND)) return false;          // they bear Sloth themselves
            if (PowerService.has(other, STRIKE)) {
                s.revoke(STRIKE);
                s.revoke(GRASP);
            } else {
                for (String id : new String[]{STRIKE, GRASP}) {
                    s.grant(id);
                    for (int i = 0; i < PowerState.SLOTS; i++)
                        if (s.slot(i).isEmpty()) { s.assign(i, id); break; }
                }
            }
            PowerService.sync(other);
            com.mzcheckpoint.port.PortSounds.play(other, "unseen_hand_use");
            return true;
        }
        return false;
    }

    public static boolean isSloth(ServerPlayer p) {
        return PowerService.has(p, HAND) || PowerService.has(p, STRIKE) || PowerService.has(p, GRASP);
    }

    private static boolean busy(Player p) {
        return !p.level().isClientSide() && SESSIONS.containsKey(p.getUUID()) && SESSIONS.get(p.getUUID()).quick == 0;
    }

    public static int variant(ServerPlayer p) {
        Integer v = p.getAttached(VARIANT);
        if (v == null) {
            v = SlothRules.variant(p.getRandom().nextInt(100));
            p.setAttached(VARIANT, v);
        }
        return v;
    }

    /** Gives the abilities (factor absorbed, or command). */
    public static void grant(ServerPlayer p) {
        PowerState s = PowerService.state(p);
        int slot = 0;
        for (String id : new String[]{HAND, STRIKE, GRASP, "sloth.finger_grant"}) {
            if (s.grant(id)) {
                while (slot < PowerState.SLOTS && !s.slot(slot).isEmpty()) slot++;
                if (slot < PowerState.SLOTS) s.assign(slot, id);
            }
        }
        variant(p);
        if (p.getAttached(COMPATIBILITY) == null) p.setAttached(COMPATIBILITY, p.getRandom().nextInt(101));
        PowerService.sync(p);
    }

    public static int compatibility(ServerPlayer p) {
        Integer c = p.getAttached(COMPATIBILITY);
        return c == null ? 100 : c;
    }

    public static void setCompatibility(ServerPlayer p, int value) { p.setAttached(COMPATIBILITY, Math.max(0, Math.min(100, value))); }

    private static void attune(ServerPlayer p, int points) {
        if (p.getAttached(COMPATIBILITY) != null) setCompatibility(p, compatibility(p) + points);
    }

    public static void setDestruction(MinecraftServer server, boolean value) { server.overworld().setAttached(DESTRUCTION, value); }

    public static boolean destruction(MinecraftServer server) { return Boolean.TRUE.equals(server.overworld().getAttached(DESTRUCTION)); }

    private static boolean toggle(ServerPlayer p) {
        if (SESSIONS.containsKey(p.getUUID())) {
            stop(p, true);
            return true;
        }
        SESSIONS.put(p.getUUID(), new Session());
        com.mzcheckpoint.port.PortSounds.play(p, "unseen_hand_summon");
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2F, 0.6F);
        return true;
    }

    private static boolean quick(ServerPlayer p, int buttons, int ticks) {
        if (SESSIONS.containsKey(p.getUUID())) return false;
        Session s = new Session();
        s.quick = buttons;
        s.quickTicks = ticks;
        SESSIONS.put(p.getUUID(), s);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 0.9F);
        return true;
    }

    private static void stop(ServerPlayer p, boolean cooldown) {
        Session s = SESSIONS.remove(p.getUUID());
        if (s == null) return;
        if (cooldown && s.quick == 0 && !p.isCreative()) {
            PowerService.state(p).setCooldown(HAND, 200);
            PowerService.sync(p);
        }
        send(p, new SlothPackets.Hands(p.getId(), false, 0, 0, false, false, false));
    }

    /** Only those who bear Sloth see the hands. */
    private static void send(ServerPlayer owner, SlothPackets.Hands packet) {
        for (ServerPlayer viewer : ((ServerLevel) owner.level()).players())
            if ((viewer == owner || isSloth(viewer)) && ServerPlayNetworking.canSend(viewer, SlothPackets.Hands.TYPE))
                ServerPlayNetworking.send(viewer, packet);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            // travelling without walking, every 30 seconds
            if (now % 600 == 0 && p.isPassenger()) attune(p, 1);
            Session s = SESSIONS.get(p.getUUID());
            if (s == null) continue;
            if (!p.isAlive() || p.isSpectator()) { stop(p, false); continue; }
            drawbacks(p, now);
            tickHands(p, s);
            if (s.quick != 0 && --s.quickTicks <= 0) stop(p, false);
        }
        SESSIONS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }

    private static void drawbacks(ServerPlayer p, int now) {
        int c = compatibility(p);
        if (p.isCreative() || c >= 100) return;
        if (now % 20 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, c < 90 ? 1 : 0));
            if (c < 50) p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
            if (c < 25) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
        }
        int every = SlothRules.damageInterval(c);
        if (every > 0 && now % every == 0) p.hurtServer((ServerLevel) p.level(), p.damageSources().magic(), 1.0F);
    }

    private static double aim(ServerPlayer p, double max) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(max));
        BlockHitResult hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double d = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().distanceTo(eye) : max;
        for (Entity e : p.level().getEntities(p, p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1), e -> e.isAlive() && e.isPickable())) {
            Optional<Vec3> clip = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isPresent()) d = Math.min(d, clip.get().distanceTo(eye));
        }
        return Math.max(SlothRules.MIN_DISTANCE, d);
    }

    private static void tickHands(ServerPlayer p, Session s) {
        ServerLevel level = (ServerLevel) p.level();
        int variant = variant(p);
        int buttons = s.quick != 0 ? s.quick : s.buttons;
        boolean anchored = s.quick == 0 && variant == SlothRules.UNSEEN_HANDS && p.isShiftKeyDown();
        if (anchored) buttons = 0;
        boolean holding = false;
        for (UUID u : s.grabbed) holding |= u != null;
        // a grab keeps its reach; a quick grasp pulls back after taking hold; otherwise the hands follow the eyes
        double want = s.quick == GRAB && holding ? 2.5 : buttons == GRAB && holding ? s.distance : aim(p, SlothRules.maxDistance(variant));
        s.distance += Math.max(-1.0, Math.min(2.0, want - s.distance));
        if (anchored) hover(p);
        s.anchored = anchored;
        if ((buttons & GRAB) == 0) Arrays.fill(s.grabbed, null);

        int count = SlothRules.handCount(p.getUUID(), variant);
        V anchor = SlothRules.anchor(WhipWorld.v(p.position()), p.getBbHeight(), p.getYRot());
        boolean attack = (buttons & ATTACK) != 0;
        double size = variant == SlothRules.SEKHMET ? SlothRules.sekhmetSize(p.getUUID()) : 1;
        double radius = variant == SlothRules.SEKHMET ? 0.6 + 0.35 * size : 0.8;
        float damage = (float) (variant == SlothRules.PROVIDENCE ? 4 : variant == SlothRules.UNSEEN_HANDS ? 2 : 2 * size);
        Set<Entity> struck = new HashSet<>();
        for (int i = 0; i < count; i++) {
            Vec3 tip = WhipWorld.vec(SlothRules.tip(p.getUUID(), variant, i, anchor, p.getYRot(), p.getXRot(), s.distance,
                    attack && variant == SlothRules.UNSEEN_HANDS, level.getGameTime() / 20.0));
            AABB reach = new AABB(tip, tip).inflate(radius);
            if (attack) {
                struck.addAll(level.getEntitiesOfClass(LivingEntity.class, reach, e -> e != p && e.isAlive() && !e.isSpectator()));
                if (variant == SlothRules.SEKHMET) breakBlocks(level, p, tip, 0.25 + 0.25 * size);
            } else if ((buttons & GRAB) != 0) {
                hold(p, s, i, tip, reach);
            }
            if (p.tickCount % 3 == 0) level.sendParticles(p, ParticleTypes.SMOKE, false, false, tip.x, tip.y, tip.z, 2, 0.15, 0.15, 0.15, 0.0);
        }
        for (Entity e : struck) {
            if (!e.hurtServer(level, level.damageSources().source(DAMAGE, p), damage)) continue;
            if (variant == SlothRules.SEKHMET) {
                Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                e.push(away.x * (0.4 + 0.125 * size), 0.225 + 0.05 * size, away.z * (0.4 + 0.125 * size));
                e.hurtMarked = true;
                level.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 1, 0.2, 0.2, 0.2, 0);
            }
        }
        if (p.tickCount % 2 == 0 || s.quick != 0)
            send(p, new SlothPackets.Hands(p.getId(), true, variant, (float) s.distance, attack, anchored, (buttons & GRAB) != 0));
    }

    /** Keeps hand {@code i} closed on something, dragging it along. */
    private static void hold(ServerPlayer p, Session s, int i, Vec3 tip, AABB reach) {
        ServerLevel level = (ServerLevel) p.level();
        Entity e = s.grabbed[i] == null ? null : level.getEntity(s.grabbed[i]);
        if (e == null || !e.isAlive()) {
            s.grabbed[i] = null;
            Set<UUID> taken = new HashSet<>(Arrays.asList(s.grabbed));
            for (Entity c : level.getEntities(p, reach, c -> grabbable(p, c) && !taken.contains(c.getUUID()))) {
                e = c;
                break;
            }
            if (e == null) return;
            s.grabbed[i] = e.getUUID();
        }
        Vec3 to = tip.subtract(0, e.getBbHeight() / 2, 0).subtract(e.position());
        if (to.lengthSqr() > 9) to = to.normalize().scale(3);
        e.setDeltaMovement(to);
        e.hurtMarked = true;
        e.resetFallDistance();
        if (e instanceof ServerPlayer other) other.connection.send(new ClientboundSetEntityMotionPacket(other));
    }

    private static boolean grabbable(ServerPlayer p, Entity e) {
        if (!e.isAlive() || e.isSpectator() || e.getType().is(WhipService.IMMUNE) || e == p.getVehicle() || p.hasPassenger(e)) return false;
        if (e instanceof Player other && !p.canHarmPlayer(other)) return false;
        return e.isPickable() || e instanceof net.minecraft.world.entity.item.ItemEntity;
    }

    /** Standing on the unseen hands: floats 3 blocks above the ground and glides where it looks. */
    private static void hover(ServerPlayer p) {
        BlockHitResult ground = p.level().clip(new ClipContext(p.position(), p.position().subtract(0, 48, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
        if (ground.getType() != HitResult.Type.BLOCK) return;
        double vy = Math.max(-0.6, Math.min(0.6, (ground.getLocation().y + 3 - p.getY()) * 0.4));
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        p.setDeltaMovement(look.x * 0.4, vy, look.z * 0.4);
        p.hurtMarked = true;
        p.resetFallDistance();
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }

    /**
     * Sekhmet tears plants, and real blocks only when the world allows it. Protected map zones, containers and unbreakable
     * blocks are never touched. The changes go through the normal block update, so Return by Death undoes them.
     */
    private static void breakBlocks(ServerLevel level, ServerPlayer p, Vec3 tip, double radius) {
        boolean full = Boolean.TRUE.equals(level.getServer().overworld().getAttached(DESTRUCTION));
        int r = (int) Math.ceil(radius);
        BlockPos centre = BlockPos.containing(tip);
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            if (pos.distSqr(centre) > radius * radius || MapZones.contains(pos.getX(), pos.getZ(), 4) || !level.mayInteract(p, pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0) continue;
            boolean plant = state.is(BlockTags.FLOWERS) || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.LEAVES);
            if (plant || full) level.destroyBlock(pos.immutable(), true, p);
        }
    }
}
