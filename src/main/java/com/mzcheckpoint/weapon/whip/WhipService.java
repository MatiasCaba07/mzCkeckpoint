package com.mzcheckpoint.weapon.whip;

import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the Guiltywhip: registration, lash damage, hook pulls and mobs that carry it.
 * Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission; the code is written for this mod.
 */
public class WhipService implements ModInitializer {
    public static Item GUILTYWHIP;
    public static SoundEvent CRACK_SOUND, GRAB_SOUND;
    /** Entities the hook never drags (bosses and scene actors). The lash still follows their own damage rules. */
    public static final TagKey<EntityType<?>> IMMUNE =
            TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "whip_immune"));

    private static final class Holder {
        WhipRope rope;
        Set<Integer> hit = new HashSet<>();
        int pullTarget = -1;
        Vec3 pullPoint;                 // null and pullTarget -1: nothing to pull
        int mobCrack, mobHook;          // mob attack intervals
    }

    private static final Map<UUID, Holder> HOLDERS = new HashMap<>();
    private static final Set<UUID> ARMED_MOBS = new HashSet<>();
    private static final Map<UUID, Long> HOOK_FALL = new HashMap<>();
    private record Guard(int attacker, long until) {}
    private static final Map<UUID, Guard> GRABBED = new HashMap<>();

    @Override
    public void onInitialize() {
        register();
        PayloadTypeRegistry.playC2S().register(WhipPackets.Crack.TYPE, WhipPackets.Crack.CODEC);
        PayloadTypeRegistry.playS2C().register(WhipPackets.Anim.TYPE, WhipPackets.Anim.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(WhipPackets.Crack.TYPE, (payload, ctx) -> crack(ctx.player(), payload.sweep()));

        // the whip does not hit like a club: only the lash does damage
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) ->
                player.getMainHandItem().is(GUILTYWHIP) ? InteractionResult.FAIL : InteractionResult.PASS);

        ServerTickEvents.END_SERVER_TICK.register(WhipService::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.getMainHandItem().is(GUILTYWHIP)) ARMED_MOBS.add(mob.getUUID());
        });
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, from, to) -> {
            if (entity instanceof Mob && slot == EquipmentSlot.MAINHAND && to.is(GUILTYWHIP)) ARMED_MOBS.add(entity.getUUID());
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (source.is(DamageTypeTags.IS_FALL) && HOOK_FALL.remove(entity.getUUID()) != null) return false;
            Guard g = GRABBED.get(entity.getUUID());
            return g == null || entity.level().getGameTime() > g.until() || source.getEntity() == null || source.getEntity().getId() != g.attacker();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clearAll());
        // a death rewind drops any hook still in flight, so it cannot pull the player after returning
        Rewind.PLAYER_STATE.register("guiltywhip", p -> Boolean.TRUE, (p, s) -> {
            HOLDERS.remove(p.getUUID());
            HOOK_FALL.remove(p.getUUID());
            GRABBED.remove(p.getUUID());
        });
    }

    private static void register() {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "guiltywhip");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        ItemAttributeModifiers attributes = ItemAttributeModifiers.builder()      // 10 damage, speed 2.0
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 9.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
        GUILTYWHIP = Registry.register(BuiltInRegistries.ITEM, key, new WhipItem(new Item.Properties().setId(key)
                .rarity(Rarity.UNCOMMON).durability(400).enchantable(14).repairable(Items.LEATHER).attributes(attributes)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> e.accept(GUILTYWHIP));
        CRACK_SOUND = sound("weapon.whip_crack");
        GRAB_SOUND = sound("weapon.whip_grab");
    }

    private static SoundEvent sound(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static Holder holder(LivingEntity e) {
        Holder h = HOLDERS.computeIfAbsent(e.getUUID(), k -> new Holder());
        if (h.rope == null) h.rope = new WhipRope(WhipWorld.v(WhipWorld.hand(e, 1)), WhipWorld.solid(e));
        return h;
    }

    private static boolean holds(LivingEntity e) {
        return e.isAlive() && !e.isSpectator() && e.getMainHandItem().is(GUILTYWHIP);
    }

    static void crack(LivingEntity user, boolean sweep) {
        if (!holds(user)) return;
        Holder h = holder(user);
        if (!h.rope.ready()) return;
        Vec3 look = user.getLookAngle().normalize();
        Vec3 dir = look;
        if (!sweep) {                               // straight lash: from the hand to what the eyes aim at
            Vec3 eye = user.getEyePosition(), far = eye.add(look.scale(5));
            BlockHitResult hit = user.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user));
            Vec3 to = (hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : far).subtract(WhipWorld.hand(user, 1));
            if (to.lengthSqr() > 1e-6) dir = to.normalize();
        }
        int delay = user instanceof Player p ? (int) Math.ceil(p.getCurrentItemAttackStrengthDelay()) : 12;
        h.rope.crack(WhipWorld.v(dir), WhipWorld.forward(user), sweep, delay);
        h.hit.clear();
        user.swing(InteractionHand.MAIN_HAND, true);
        V d = h.rope.crackDir();
        announce(user, sweep ? WhipPackets.Anim.SWEEP : WhipPackets.Anim.LASH, -1, false, new Vec3(d.x(), d.y(), d.z()));
        play(user, CRACK_SOUND);
    }

    static void grapple(LivingEntity user) {
        if (!holds(user)) return;
        Holder h = holder(user);
        if (!h.rope.ready()) return;
        Vec3 hand = WhipWorld.hand(user, 1), eye = user.getEyePosition(), look = user.getLookAngle().normalize();
        Entity target = findTarget(user, eye, hand, look);
        Vec3 point = null;
        if (target == null) {
            BlockHitResult hit = user.level().clip(new ClipContext(eye, eye.add(look.scale(WhipRope.GRAPPLE_LENGTH + eye.distanceTo(hand))),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceTo(hand) <= WhipRope.GRAPPLE_LENGTH) point = hit.getLocation();
        }
        Vec3 end = target != null ? WhipWorld.centre(target) : point != null ? point : eye.add(look.scale(WhipRope.GRAPPLE_LENGTH));
        double wrap = target != null ? target.getBbWidth() * 0.5 + 0.12 : 0;
        h.rope.grapple(WhipWorld.v(hand), WhipWorld.v(end), WhipWorld.forward(user), wrap, target != null || point != null);
        h.pullTarget = target == null ? -1 : target.getId();
        h.pullPoint = point;
        user.swing(InteractionHand.MAIN_HAND, true);
        announce(user, WhipPackets.Anim.GRAPPLE, h.pullTarget, target != null || point != null, end);
        play(user, target != null || point != null ? GRAB_SOUND : CRACK_SOUND);
    }

    private static boolean grabbable(LivingEntity user, Entity e) {
        if (!e.isAlive() || e.isSpectator() || e.getType().is(IMMUNE) || e == user.getVehicle() || user.hasPassenger(e)) return false;
        if (e instanceof Player other && user instanceof Player self && !self.canHarmPlayer(other)) return false;
        return e.isPickable() || e instanceof ItemEntity;
    }

    /** Entity under the crosshair, or the closest one within one block of the line of sight. */
    private static Entity findTarget(LivingEntity user, Vec3 eye, Vec3 hand, Vec3 look) {
        Vec3 end = eye.add(look.scale(WhipRope.GRAPPLE_LENGTH + eye.distanceTo(hand)));
        AABB search = user.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1);
        Entity direct = null, near = null;
        double directDist = Double.MAX_VALUE, nearMiss = 1;
        for (Entity e : user.level().getEntities(user, search, x -> grabbable(user, x))) {
            AABB box = e.getBoundingBox().inflate(0.3);
            Vec3 contact = box.clip(eye, end).orElse(box.contains(eye) ? eye : null);
            if (contact != null) {
                double d = eye.distanceToSqr(contact);
                if (d < directDist) { directDist = d; direct = e; }
            } else {
                double along = box.getCenter().subtract(eye).dot(look);
                if (along < 0 || along > WhipRope.GRAPPLE_LENGTH) continue;
                Vec3 p = eye.add(look.scale(along));
                double dx = Math.max(Math.max(box.minX - p.x, 0), p.x - box.maxX), dy = Math.max(Math.max(box.minY - p.y, 0), p.y - box.maxY),
                        dz = Math.max(Math.max(box.minZ - p.z, 0), p.z - box.maxZ);
                double miss = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (miss < nearMiss) { nearMiss = miss; near = e; }
            }
        }
        Entity chosen = direct != null ? direct : near;
        if (chosen == null) return null;
        Vec3 grab = WhipWorld.centre(chosen);
        if (grab.distanceTo(hand) > WhipRope.GRAPPLE_LENGTH) return null;
        BlockHitResult sight = user.level().clip(new ClipContext(eye, grab, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user));
        return sight.getType() == HitResult.Type.BLOCK && sight.getLocation().distanceTo(eye) + 0.5 < grab.distanceTo(eye) ? null : chosen;
    }

    private static void announce(LivingEntity user, int kind, int target, boolean hit, Vec3 p) {
        WhipPackets.Anim anim = new WhipPackets.Anim(user.getId(), kind, target, hit, p.x, p.y, p.z);
        Set<ServerPlayer> watchers = new HashSet<>(PlayerLookup.tracking(user));
        if (user instanceof ServerPlayer self) watchers.add(self);
        for (ServerPlayer w : watchers) ServerPlayNetworking.send(w, anim);
    }

    private static void play(LivingEntity user, SoundEvent sound) {
        user.level().playSound(null, user.getX(), user.getY(), user.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) tickHolder(p);
        for (Iterator<UUID> it = ARMED_MOBS.iterator(); it.hasNext(); ) {
            UUID id = it.next();
            Mob mob = null;
            for (ServerLevel level : server.getAllLevels()) if (level.getEntity(id) instanceof Mob m) { mob = m; break; }
            if (mob == null || !holds(mob)) { it.remove(); HOLDERS.remove(id); continue; }
            mobAttack(mob);
            tickHolder(mob);
        }
        HOOK_FALL.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            return p != null && p.onGround() && p.level().getGameTime() - e.getValue() > 3;
        });
    }

    private static void mobAttack(Mob mob) {
        Holder h = holder(mob);
        if (h.mobCrack > 0) h.mobCrack--;
        if (h.mobHook > 0) h.mobHook--;
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || !h.rope.ready() || !mob.hasLineOfSight(target)) return;
        double dist = mob.distanceTo(target) - target.getBbWidth() * 0.5;
        if (dist > WhipRope.GRAPPLE_LENGTH) return;
        mob.getLookControl().setLookAt(target, 30, 30);
        double dx = target.getX() - mob.getX(), dz = target.getZ() - mob.getZ(), dy = target.getEyeY() - mob.getEyeY();
        mob.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
        mob.yBodyRot = mob.getYRot();
        mob.setYHeadRot(mob.getYRot());
        mob.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        if (dist <= 3.5) {
            if (h.mobCrack <= 0) { crack(mob, false); h.mobCrack = 20; }
        } else if (h.mobHook <= 0) {
            grapple(mob);
            h.mobHook = 120;
            h.mobCrack = 20;
        }
    }

    private static void tickHolder(LivingEntity user) {
        if (!holds(user)) { HOLDERS.remove(user.getUUID()); return; }
        Holder h = holder(user);
        WhipRope rope = h.rope;
        Entity target = h.pullTarget < 0 ? null : user.level().getEntity(h.pullTarget);
        V moved = target != null && target.isAlive() ? WhipWorld.v(WhipWorld.centre(target)) : null;
        boolean lashing = rope.crackTicks > 0;
        rope.step(WhipWorld.v(WhipWorld.hand(user, 1)), WhipWorld.forward(user), moved, WhipWorld.solid(user));
        if (rope.grappleTicks == WhipRope.PULL_AT_REMAINING) pull(user, h, target);
        if (rope.grappleTicks <= 0) { h.pullTarget = -1; h.pullPoint = null; }
        if (lashing) sweep(user, h);
    }

    private static void pull(LivingEntity user, Holder h, Entity target) {
        if (h.pullPoint != null) {
            Vec3 to = h.pullPoint.subtract(user.position());
            if (to.lengthSqr() < 1e-6) return;
            launch(user, WhipRope.pull(WhipWorld.v(to), 0.28));
            if (user instanceof ServerPlayer) HOOK_FALL.put(user.getUUID(), user.level().getGameTime());
        } else if (target != null && target.isAlive()) {
            Vec3 to = user.position().add(0, 0.2, 0).subtract(target.position());
            if (to.lengthSqr() < 1e-6) return;
            launch(target, WhipRope.pull(WhipWorld.v(to), 0.2));
            GRABBED.put(user.getUUID(), new Guard(target.getId(), user.level().getGameTime() + 15));
        }
    }

    private static void launch(Entity e, V velocity) {
        e.setDeltaMovement(e.getDeltaMovement().scale(0.2).add(WhipWorld.vec(velocity)));
        e.hurtMarked = true;
        e.resetFallDistance();
        if (e instanceof ServerPlayer p) p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }

    private static void sweep(LivingEntity user, Holder h) {
        ServerLevel level = (ServerLevel) user.level();
        WhipRope rope = h.rope;
        for (int node = WhipRope.NODES - 1; node >= 1; node--) {
            AABB box = new AABB(WhipWorld.vec(rope.prev[node]), WhipWorld.vec(rope.pos[node])).inflate(0.35);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != user && e.isAlive() && !e.isSpectator() && !h.hit.contains(e.getId()))) {
                h.hit.add(target.getId());
                DamageSource source = user instanceof Player p ? user.damageSources().playerAttack(p) : user.damageSources().mobAttack(user);
                float base = (float) (user.getAttributeValue(Attributes.ATTACK_DAMAGE) * WhipRope.damageFraction(node));
                float damage = EnchantmentHelper.modifyDamage(level, user.getMainHandItem(), target, source, base);
                if (!target.hurtServer(level, source, damage)) continue;
                int fire = EnchantmentHelper.getItemEnchantmentLevel(
                        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FIRE_ASPECT), user.getMainHandItem());
                if (fire > 0) target.igniteForSeconds(fire * 4.0F);
                user.getMainHandItem().hurtAndBreak(1, user, EquipmentSlot.MAINHAND);
                V d = rope.crackDir().scale(0.35);
                target.push(d.x(), d.y() + 0.12, d.z());
                target.hurtMarked = true;
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.7F, 1.4F);
                if (!holds(user)) return;           // the whip just broke
            }
        }
    }

    private static void clearAll() {
        HOLDERS.clear();
        ARMED_MOBS.clear();
        HOOK_FALL.clear();
        GRABBED.clear();
    }
}
