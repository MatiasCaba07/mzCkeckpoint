package com.mzcheckpoint.greed;

import com.mojang.serialization.Codec;
import com.mzcheckpoint.map.MapZones;
import com.mzcheckpoint.sloth.SlothService;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lion's Heart (stopped time), Little King (pieces of the heart left in others), Material Phase and Object Freeze.
 * Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission.
 */
public class LionsHeart implements ModInitializer {
    private static final Identifier DEBT = Identifier.fromNamespaceAndPath("mzcheckpoint", "little_king_debt");
    private static final Identifier PHASE = Identifier.fromNamespaceAndPath("mzcheckpoint", "material_phase");
    private static AttachmentType<List<String>> HEARTS;

    private static final class Active {
        final int start, base;
        float health;
        int food, air;
        float saturation;
        int strainAt = -1;
        boolean phase;
        final List<MobEffectInstance> effects = new ArrayList<>();
        Active(int start, int base) { this.start = start; this.base = base; }
    }

    /** A target or thrown object in flight. */
    private static final class Flight {
        final ServerLevel level;
        final Entity entity;
        final UUID owner;
        final Vec3 velocity;
        int ticks;
        Flight(ServerLevel level, Entity entity, UUID owner, Vec3 velocity, int ticks) {
            this.level = level; this.entity = entity; this.owner = owner; this.velocity = velocity; this.ticks = ticks;
        }
    }

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final Set<UUID> BURNING = new HashSet<>();

    @Override
    public void onInitialize() {
        HEARTS = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "little_king_hearts"),
                b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Active a = ACTIVE.get(entity.getUUID());
            return a == null || a.strainAt >= 0 || BURNING.contains(entity.getUUID());
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p) end(p, false);
        });
        ServerTickEvents.END_SERVER_TICK.register(LionsHeart::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) end(p, false);
            for (Flight f : FLIGHTS) land(f);
            FLIGHTS.clear();
        });
    }

    public static boolean active(ServerPlayer p) { return ACTIVE.containsKey(p.getUUID()); }

    private static void say(ServerPlayer p, String key, ChatFormatting color, Object... args) {
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.greed." + key, args).withStyle(color), true);
    }

    // ------------------------------------------------------------------ Lion's Heart

    static boolean toggle(ServerPlayer p) {
        if (active(p)) { end(p, true); return true; }
        Active a = new Active(p.level().getServer().getTickCount(), 100 + p.getRandom().nextInt(101));
        a.health = p.getHealth();
        a.food = p.getFoodData().getFoodLevel();
        a.saturation = p.getFoodData().getSaturationLevel();
        a.air = p.getAirSupply();
        for (MobEffectInstance e : p.getActiveEffects()) a.effects.add(new MobEffectInstance(e));
        p.removeAllEffects();
        ACTIVE.put(p.getUUID(), a);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
        say(p, "heart_on", ChatFormatting.GOLD);
        return true;
    }

    /** Stops the heart; effects that were frozen start running again. */
    static void end(ServerPlayer p, boolean cooldown) {
        Active a = ACTIVE.remove(p.getUUID());
        if (a == null) return;
        AttributeInstance attack = p.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) attack.removeModifier(PHASE);
        for (MobEffectInstance e : a.effects) p.addEffect(new MobEffectInstance(e));
        if (cooldown) GreedService.cooldown(p, GreedService.HEART, 200);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
        say(p, "heart_off", ChatFormatting.GOLD);
    }

    private static void hold(ServerPlayer p, Active a, int now) {
        // time does not pass for the body: no healing, hunger, breathing, burning or new effects
        if (p.getHealth() > a.health) p.setHealth(a.health);
        a.health = p.getHealth();
        p.getFoodData().setFoodLevel(a.food);
        p.getFoodData().setSaturation(a.saturation);
        p.setAirSupply(a.air);
        p.clearFire();
        p.setTicksFrozen(0);
        if (!p.getActiveEffects().isEmpty()) p.removeAllEffects();
        if (a.phase) phaseThrough(p);

        List<UUID> hearts = hearts(p);
        int near = 0;
        for (UUID id : hearts) {
            Entity e = ((ServerLevel) p.level()).getEntity(id);
            if (e != null && e.isAlive() && e.distanceToSqr(p) <= 250 * 250) near++;
        }
        // with every heart given away and all of them close, the time never runs out
        if (!hearts.isEmpty() && near == hearts.size() && p.getMaxHealth() < 2) { a.strainAt = -1; return; }
        int duration = GreedRules.duration(a.base, near);
        if (now - a.start < duration - 20) { a.strainAt = -1; return; }
        if (a.strainAt < 0) {
            a.strainAt = now;
            say(p, "heart_strain", ChatFormatting.YELLOW);
            return;
        }
        int over = now - a.strainAt - 20;
        if (over >= 0 && over % 5 == 0) {
            BURNING.add(p.getUUID());
            p.invulnerableTime = 0;
            p.hurtServer((ServerLevel) p.level(), p.damageSources().magic(), GreedRules.burnout(over, duration));
            BURNING.remove(p.getUUID());
            a.health = p.getHealth();
        }
    }

    // ------------------------------------------------------------------ Little King

    static List<UUID> hearts(ServerPlayer p) {
        List<UUID> out = new ArrayList<>();
        for (String s : p.getAttachedOrElse(HEARTS, List.of())) out.add(UUID.fromString(s));
        return out;
    }

    static void setHearts(ServerPlayer p, List<UUID> hearts) {
        p.setAttached(HEARTS, hearts.stream().map(UUID::toString).toList());
        debt(p);
    }

    /** Every piece given away costs one point of maximum health. */
    private static void debt(ServerPlayer p) {
        AttributeInstance max = p.getAttribute(Attributes.MAX_HEALTH);
        if (max == null) return;
        int n = p.getAttachedOrElse(HEARTS, List.of()).size();
        max.removeModifier(DEBT);
        if (n > 0) max.addTransientModifier(new AttributeModifier(DEBT, -n, AttributeModifier.Operation.ADD_VALUE));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    /** Puts a piece into what is looked at (6 blocks); sneaking takes one back. */
    static boolean littleKing(ServerPlayer p) {
        LivingEntity target = GreedService.lookedAt(p, 6);
        if (target == null) { say(p, "no_target", ChatFormatting.RED); return false; }
        List<UUID> hearts = hearts(p);
        if (p.isShiftKeyDown()) {
            if (!hearts.remove(target.getUUID())) { say(p, "no_heart_there", ChatFormatting.RED); return false; }
            setHearts(p, hearts);
            say(p, "heart_returned", ChatFormatting.GOLD, hearts.size());
        } else {
            if (p.getMaxHealth() < 2) { say(p, "no_hearts_left", ChatFormatting.RED); return false; }
            hearts.add(target.getUUID());
            setHearts(p, hearts);
            say(p, "heart_implanted", ChatFormatting.GOLD, hearts.size());
        }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.5F, 0.7F);
        return true;
    }

    // ------------------------------------------------------------------ Material Phase

    static boolean phase(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        if (a == null) { say(p, "needs_heart", ChatFormatting.RED); return false; }
        a.phase = !a.phase;
        AttributeInstance attack = p.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(PHASE);
            if (a.phase) attack.addTransientModifier(new AttributeModifier(PHASE, 19, AttributeModifier.Operation.ADD_VALUE));
        }
        say(p, a.phase ? "phase_on" : "phase_off", ChatFormatting.GOLD);
        return true;
    }

    /** Whether a block may be torn: only with the world's destruction setting, never in protected zones. */
    private static boolean breakable(ServerLevel level, BlockPos pos, BlockState state) {
        return SlothService.destruction(level.getServer()) && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && state.getDestroySpeed(level, pos) >= 0 && !MapZones.contains(pos.getX(), pos.getZ(), 4);
    }

    private static void phaseThrough(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        // walls in the way of the stopped body are torn apart (never the floor)
        Vec3 ahead = p.getLookAngle().multiply(1, 0, 1).normalize().scale(0.7);
        AABB box = p.getBoundingBox().move(ahead);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 0.1, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && level.mayInteract(p, pos) && breakable(level, pos, state)) level.destroyBlock(pos.immutable(), true);
        }
    }

    // ------------------------------------------------------------------ Object Freeze

    /** Looking at a creature launches it; otherwise the held item (sneaking: the whole stack) flies as a frozen object. */
    static boolean freeze(ServerPlayer p) {
        if (!active(p)) { say(p, "needs_heart", ChatFormatting.RED); return false; }
        ServerLevel level = (ServerLevel) p.level();
        LivingEntity target = GreedService.lookedAt(p, 5);
        Vec3 look = p.getLookAngle();
        if (target != null) {
            if (target.getType().is(com.mzcheckpoint.weapon.whip.WhipService.IMMUNE)) { say(p, "no_target", ChatFormatting.RED); return false; }
            FLIGHTS.add(new Flight(level, target, p.getUUID(), look.scale(2).add(0, 0.3, 0), 15));
            say(p, "launched", ChatFormatting.GOLD);
        } else {
            ItemStack held = p.getItemBySlot(EquipmentSlot.MAINHAND);
            if (held.isEmpty()) { say(p, "no_target", ChatFormatting.RED); return false; }
            int count = p.isShiftKeyDown() ? held.getCount() : 1;
            ItemStack thrown = held.split(count);
            ItemEntity item = new ItemEntity(level, p.getX(), p.getEyeY() - 0.2, p.getZ(), thrown);
            item.setNoGravity(true);
            item.setNeverPickUp();
            level.addFreshEntity(item);
            FLIGHTS.add(new Flight(level, item, p.getUUID(), look.scale(2), 16));      // 32 blocks
            say(p, "thrown", ChatFormatting.GOLD);
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 0.6F);
        return true;
    }

    private static void land(Flight f) {
        f.entity.setDeltaMovement(Vec3.ZERO);
        if (f.entity instanceof ItemEntity item) {
            item.setNoGravity(false);
            item.setDefaultPickUpDelay();
        }
    }

    /** @return false when the flight is over */
    private static boolean fly(Flight f) {
        Entity e = f.entity;
        if (e.isRemoved() || !e.isAlive() || e.level() != f.level || f.ticks-- <= 0) return false;
        ServerPlayer owner = f.level.getServer().getPlayerList().getPlayer(f.owner);
        int broken = 0;
        boolean stopped = false;
        Vec3 step = f.velocity.scale(1.0 / 7);
        Vec3 pos = e.position();
        for (int i = 0; i < 7 && !stopped; i++) {
            AABB box = e.getBoundingBox().move(pos.add(step).subtract(e.position()));
            for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
                BlockState state = f.level.getBlockState(b);
                if (state.isAir() || state.getCollisionShape(f.level, b).isEmpty()) continue;
                if (breakable(f.level, b, state) && (owner == null || f.level.mayInteract(owner, b))) {
                    f.level.destroyBlock(b.immutable(), true);
                    broken++;
                } else stopped = true;
            }
            if (!stopped) pos = pos.add(step);
        }
        if (e instanceof ServerPlayer sp) sp.connection.teleport(pos.x, pos.y, pos.z, sp.getYRot(), sp.getXRot());
        else e.setPos(pos.x, pos.y, pos.z);
        e.setDeltaMovement(f.velocity);
        e.hurtMarked = true;
        e.resetFallDistance();
        if (e instanceof ServerPlayer sp) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        if (e instanceof LivingEntity living) {
            float damage = broken + (stopped ? 6 : 0);
            if (damage > 0) living.hurtServer(f.level, f.level.damageSources().magic(), damage);
        } else if (owner != null) {
            float damage = 6 + Math.min(20, ((ItemEntity) e).getItem().getCount());
            for (LivingEntity hit : f.level.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(0.6),
                    t -> t != owner && t.isAlive() && !t.isSpectator()))
                hit.hurtServer(f.level, f.level.damageSources().playerAttack(owner), damage);
        }
        f.level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 0.2, pos.z, 1, 0.05, 0.05, 0.05, 0);
        return !stopped;
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (now % 20 == 0 && p.hasAttached(HEARTS)) debt(p);       // modifiers are transient: reapply after login or death
            Active a = ACTIVE.get(p.getUUID());
            if (a != null && p.isAlive()) hold(p, a, now);
        }
        FLIGHTS.removeIf(f -> {
            if (fly(f)) return false;
            land(f);
            return true;
        });
    }
}
