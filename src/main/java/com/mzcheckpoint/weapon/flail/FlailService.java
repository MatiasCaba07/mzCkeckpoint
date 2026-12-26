package com.mzcheckpoint.weapon.flail;

import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
import com.mzcheckpoint.weapon.whip.WhipWorld;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the Morningstar: throw, spin, damage and mobs that carry it.
 * Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission; the code is written for this mod.
 */
public class FlailService implements ModInitializer {
    public static Item MORNINGSTAR;
    private static SoundEvent SWOOSH, SPIN, THROW, HIT, HEAD_RATTLE, CHAIN_RATTLE;

    private static final class Holder {
        Flail flail;
        final Set<Integer> hit = new HashSet<>();
        int mobWait;
    }

    private static final Map<UUID, Holder> HOLDERS = new HashMap<>();
    private static final Set<UUID> ARMED_MOBS = new HashSet<>();

    @Override
    public void onInitialize() {
        register();
        PayloadTypeRegistry.playC2S().register(FlailPackets.Swing.TYPE, FlailPackets.Swing.CODEC);
        PayloadTypeRegistry.playS2C().register(FlailPackets.Started.TYPE, FlailPackets.Started.CODEC);
        PayloadTypeRegistry.playS2C().register(FlailPackets.Head.TYPE, FlailPackets.Head.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FlailPackets.Swing.TYPE, (payload, ctx) -> swing(ctx.player(), payload.spin()));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) ->
                player.getMainHandItem().is(MORNINGSTAR) ? InteractionResult.FAIL : InteractionResult.PASS);
        ServerTickEvents.END_SERVER_TICK.register(FlailService::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.getMainHandItem().is(MORNINGSTAR)) ARMED_MOBS.add(mob.getUUID());
        });
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, from, to) -> {
            if (entity instanceof Mob && slot == EquipmentSlot.MAINHAND && to.is(MORNINGSTAR)) ARMED_MOBS.add(entity.getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { HOLDERS.clear(); ARMED_MOBS.clear(); });
        // a death rewind drops the swing in progress
        Rewind.PLAYER_STATE.register("morningstar", p -> Boolean.TRUE, (p, s) -> HOLDERS.remove(p.getUUID()));
    }

    private static void register() {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "morningstar");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        ItemAttributeModifiers attributes = ItemAttributeModifiers.builder()      // 20 damage, speed 1.0
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 19.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -3.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
        MORNINGSTAR = Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)
                .rarity(Rarity.UNCOMMON).durability(500).enchantable(15).repairable(Items.IRON_INGOT).attributes(attributes)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> e.accept(MORNINGSTAR));
        SWOOSH = sound("weapon.flail_swoosh");
        SPIN = sound("weapon.flail_spin");
        THROW = sound("weapon.flail_throw");
        HIT = sound("weapon.flail_hit");
        HEAD_RATTLE = sound("weapon.flail_head_rattle");
        CHAIN_RATTLE = sound("weapon.flail_chain_rattle");
    }

    private static SoundEvent sound(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static boolean holds(LivingEntity e) {
        return e.isAlive() && !e.isSpectator() && e.getMainHandItem().is(MORNINGSTAR);
    }

    private static Holder holder(LivingEntity e) {
        Holder h = HOLDERS.computeIfAbsent(e.getUUID(), k -> new Holder());
        if (h.flail == null) h.flail = new Flail(WhipWorld.v(WhipWorld.hand(e, 1).add(0, -1, 0)));
        return h;
    }

    private static void swing(LivingEntity user, boolean spin) {
        if (!holds(user)) return;
        Holder h = holder(user);
        if (spin && h.flail.queueSpin()) {
            play(user, SPIN, 0.9F);
        } else if (h.flail.canSwing()) {
            int delay = user instanceof Player p ? (int) Math.ceil(p.getCurrentItemAttackStrengthDelay()) : 12;
            h.flail.swing(WhipWorld.v(user.getLookAngle()), spin, delay);
            h.hit.clear();
            user.swing(InteractionHand.MAIN_HAND, true);
            play(user, SWOOSH, 1);
            if (spin) play(user, SPIN, 0.9F);
        } else {
            return;
        }
        send(user, new FlailPackets.Started(user.getId(), spin));
    }

    private static void send(LivingEntity user, CustomPacketPayload payload) {
        Set<ServerPlayer> watchers = new HashSet<>(PlayerLookup.tracking(user));
        if (user instanceof ServerPlayer self) watchers.add(self);
        for (ServerPlayer w : watchers) ServerPlayNetworking.send(w, payload);
    }

    private static void play(LivingEntity user, SoundEvent sound, float volume) {
        user.level().playSound(null, user.getX(), user.getY(), user.getZ(), sound, SoundSource.PLAYERS, volume, 1.0F);
    }

    private static void playAt(LivingEntity user, V p, SoundEvent sound, float volume, float pitch) {
        user.level().playSound(null, p.x(), p.y(), p.z(), sound, SoundSource.PLAYERS, volume, pitch);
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
    }

    private static void mobAttack(Mob mob) {
        Holder h = holder(mob);
        if (h.mobWait > 0) { h.mobWait--; return; }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || !mob.hasLineOfSight(target) || mob.distanceTo(target) - target.getBbWidth() * 0.5 > 4) return;
        double dx = target.getX() - mob.getX(), dz = target.getZ() - mob.getZ(), dy = target.getEyeY() - mob.getEyeY();
        mob.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
        mob.yBodyRot = mob.getYRot();
        mob.setYHeadRot(mob.getYRot());
        mob.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        swing(mob, false);
        h.mobWait = 25;
    }

    /** Living bodies the head can bounce on this tick. */
    public static List<Flail.Box> bodies(LivingEntity owner, Flail f) {
        AABB search = new AABB(WhipWorld.vec(f.pos), WhipWorld.vec(f.pos.add(f.vel))).inflate(1.5);
        List<Flail.Box> out = new ArrayList<>();
        for (LivingEntity e : owner.level().getEntitiesOfClass(LivingEntity.class, search, e -> e != owner && e.isAlive() && !e.isSpectator())) {
            AABB b = e.getBoundingBox();
            out.add(new Flail.Box(new V(b.minX, b.minY, b.minZ), new V(b.maxX, b.maxY, b.maxZ)));
        }
        return out;
    }

    private static void tickHolder(LivingEntity user) {
        if (!holds(user)) { HOLDERS.remove(user.getUUID()); return; }
        Holder h = holder(user);
        Flail f = h.flail;
        V hand = WhipWorld.v(WhipWorld.hand(user, 1));
        boolean wasReeling = f.reeling();
        f.step(hand, WhipWorld.solid(user), bodies(user, f));
        if (f.takeNewTurn()) h.hit.clear();
        if (wasReeling && !f.reeling()) play(user, THROW, 1);
        if (f.spinning && f.swingTicks > 0 && f.spinElapsed % 24 == 0) playAt(user, f.pos, SPIN, 0.7F, 1);
        rattle(user, hand, f);
        if (f.swingTicks > 0) {
            strike(user, hand, h);
            if (holds(user))
                send(user, new FlailPackets.Head(user.getId(), f.pos.x(), f.pos.y(), f.pos.z(), f.vel.x(), f.vel.y(), f.vel.z()));
        }
    }

    private static void rattle(LivingEntity user, V hand, Flail f) {
        if (f.blockImpact > 0) {
            playAt(user, f.pos, HIT, (float) Math.min(1, 0.5 + f.blockImpact * 0.3), 1);
            return;
        }
        double moved = f.pos.sub(f.prev).length();
        float pitch = 0.9F + user.getRandom().nextFloat() * 0.3F;
        if (moved > 0.2 && f.active() && user.tickCount % 3 == 0) playAt(user, f.pos, HEAD_RATTLE, (float) Math.min(0.6, 0.12 + moved * 0.18), pitch);
        else if (moved > 0.06 && user.tickCount % 7 == 0) playAt(user, hand.add(f.pos).scale(0.5), CHAIN_RATTLE, (float) Math.min(0.4, 0.08 + moved * 0.2), pitch);
    }

    private static int enchant(ServerLevel level, ResourceKey<Enchantment> key, LivingEntity user) {
        return EnchantmentHelper.getItemEnchantmentLevel(
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), user.getMainHandItem());
    }

    /** Throw: only the head hits. Spin: the chain hits for 3 and the head for 10 to 35. */
    private static void strike(LivingEntity user, V hand, Holder h) {
        Flail f = h.flail;
        ServerLevel level = (ServerLevel) user.level();
        DamageSource source = user instanceof Player p ? user.damageSources().playerAttack(p) : user.damageSources().mobAttack(user);
        for (int i = f.spinning ? 1 : 5; i <= 5; i++) {
            boolean head = i == 5;
            double k = i / 5.0;
            V from = hand.add(f.prev.sub(hand).scale(k)), to = hand.add(f.pos.sub(hand).scale(k));
            AABB box = new AABB(WhipWorld.vec(from), WhipWorld.vec(to)).inflate(f.spinning ? 0.4 : 0.75);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != user && e.isAlive() && !e.isSpectator() && !h.hit.contains(e.getId()))) {
                if (!holds(user)) return;               // the weapon just broke
                h.hit.add(target.getId());
                float damage;
                if (!head) damage = 3.0F;
                else {
                    float base = (float) (f.spinning ? f.spinDamage() : user.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    damage = EnchantmentHelper.modifyDamage(level, user.getMainHandItem(), target, source, base);
                    if (!f.spinning) damage += (float) Flail.closeness(f.pos.sub(hand).length(), enchant(level, Enchantments.DENSITY, user));
                }
                if (damage <= 0 || !target.hurtServer(level, source, damage)) continue;
                V push = f.vel.normalize().scale(head ? 0.5 : 0.3);
                target.push(push.x(), push.y() + (f.spinning ? 0.15 : 0.25), push.z());
                target.hurtMarked = true;
                playAt(user, WhipWorld.v(target.position()), HIT, head ? 1 : 0.7F, 1);
                if (head) effects(level, user, target);
                user.getMainHandItem().hurtAndBreak(1, user, EquipmentSlot.MAINHAND);
            }
        }
    }

    private static void effects(ServerLevel level, LivingEntity user, LivingEntity target) {
        int fire = enchant(level, Enchantments.FIRE_ASPECT, user);
        if (fire > 0) target.igniteForSeconds(fire * 4.0F);
        int wind = enchant(level, Enchantments.WIND_BURST, user);
        if (wind <= 0) return;
        target.push(0, 0.6 + 0.2 * wind, 0);
        target.hurtMarked = true;
        if (target instanceof ServerPlayer p) p.connection.send(new ClientboundSetEntityMotionPacket(p));
        Vec3 c = WhipWorld.centre(target);
        level.sendParticles(ParticleTypes.GUST, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
    }
}
